package br.com.ressonancia.prototype

import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.persistence.CollectionLoad
import br.com.ressonancia.prototype.persistence.CollectionMigrationStep
import br.com.ressonancia.prototype.persistence.CollectionMigrations
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionReadOnlyException
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.CollectionV1ToV2
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class CollectionRepositoryTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val testJson = Json { ignoreUnknownKeys = true }

    private fun profile() = CollectionProfile(
        collection = PlayerCollection(diamonds = 35)
            .unlock(CardAbilityId.CORTE_SOLAR)
            .setLastDeck(HeroId.RHEN, listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA))
            .applyRewardEvents(listOf(JourneyRewardEvent(VILA_VICTORY, VictoryRewardKind.COMMON)), JourneyCatalogue.world1).collection,
        ledger = listOf(LedgerEntry(VILA_KEY, LedgerOrigin.GAME, 5, "COMMON·$VILA_VICTORY"))
    )

    private companion object {
        const val VILA_VICTORY = "journey:t:1:act1:vila"
        val VILA_KEY = AchievementCatalogue.keyForVictoryId(VILA_VICTORY)!!.key
        const val KAEL_VICTORY = "journey:j1:5:act5:kael"
        val KAEL_KEY = AchievementCatalogue.keyForVictoryId(KAEL_VICTORY)!!.key
    }

    private fun mainFile(dir: File) = File(dir, CollectionRepository.FILE_NAME)
    private fun bakFile(dir: File) = File(dir, "${CollectionRepository.FILE_NAME}.bak")
    private fun corrupt(dir: File, index: Int = 0) = CollectionRepository.corruptFile(dir, index)
    private fun names(dir: File): Set<String> = dir.listFiles().orEmpty().map { it.name }.toSet()

    /** A file "from a newer app": schema 99, a field this app does not know, 70 Diamantes, a bought card and a ledger line. */
    private val newerReadable = """
        {
          "schemaVersion": 99,
          "campoDoFuturo": {"cronica": ["algo"]},
          "collection": {
            "diamonds": 70,
            "unlocked": {"RHEN": ["CORTE_SOLAR"]},
            "rewardedVictoryIds": ["j9:ato1"],
            "purchaseIds": ["p-futuro"],
            "outraCoisaNova": 3
          },
          "ledger": [{"entryId": "reward:j9:ato1", "origin": "GAME", "amount": 5, "reason": "COMMON"}]
        }
    """.trimIndent()

    /** Saves [first] then [second] through the repository, so the `.bak` holds [first]. */
    private fun saveTwice(dir: File, first: CollectionProfile, second: CollectionProfile) {
        val repo = CollectionRepository(dir)
        assertTrue(repo.saveAtomic(first).isSuccess)
        assertTrue(repo.saveAtomic(second).isSuccess)
    }

    @Test fun `missing file starts a fresh profile without writing anything`() {
        val dir = tempFolder.newFolder("fresh")
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.Loaded)
        assertEquals(CollectionProfile(), load.profile)
        assertEquals(0, load.profile.collection.diamonds)
        assertEquals(CollectionCatalogue.initialUnlocked, load.profile.collection.unlocked)
        assertTrue(names(dir).isEmpty())
    }

    @Test fun `profile round trips with collection ledger and last deck`() {
        val dir = tempFolder.newFolder("round_trip")
        val saved = profile()
        assertTrue(CollectionRepository(dir).saveAtomic(saved).isSuccess)
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.Loaded)
        assertEquals(saved, load.profile)
        assertEquals(40, load.profile.collection.diamonds)
        assertTrue(load.profile.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
        assertEquals(listOf(VILA_KEY), load.profile.ledger.map { it.entryId })
        assertTrue(mainFile(dir).isFile)
    }

    // 1. Newer schema: refused, never erased, every write blocked; reopening gives the same.
    @Test fun `newer schema is read only and no write attempt changes a single byte`() {
        val dir = tempFolder.newFolder("newer")
        mainFile(dir).writeText(newerReadable)
        val original = mainFile(dir).readBytes()

        val repo = CollectionRepository(dir)
        val load = repo.load()
        assertTrue(load is CollectionLoad.NewerSchemaReadOnly)
        assertEquals(99, (load as CollectionLoad.NewerSchemaReadOnly).fileSchema)
        assertTrue(repo.isReadOnly)
        assertArrayEquals(original, mainFile(dir).readBytes())

        val economy = ProfileEconomy(repo, load.profile)
        val before = economy.profile
        assertEquals(ShopStatus.READ_ONLY, economy.purchase(CardAbilityId.LANCA_DE_CRISTAL, "compra").status)
        val reward = economy.applyRewardEvents(listOf(JourneyRewardEvent(KAEL_VICTORY, VictoryRewardKind.BOSS)), JourneyCatalogue.world1)
        assertEquals(0, reward.granted)
        assertFalse(reward.saved)
        val achievement = economy.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY)
        assertEquals(0, achievement.granted)
        assertFalse(achievement.saved)
        assertFalse(economy.saveLastDeck(HeroId.RHEN, listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA)))
        assertTrue(repo.saveAtomic(CollectionProfile()).exceptionOrNull() is CollectionReadOnlyException)

        // Memory unchanged: the reward is not marked as paid anywhere (profile nor ledger), so an updated app still pays it.
        assertEquals(before, economy.profile)
        assertFalse(economy.collection.isRedeemed(KAEL_KEY))
        assertTrue(economy.profile.ledger.none { it.entryId == KAEL_KEY || it.entryId.startsWith("oneoff:") })
        assertArrayEquals(original, mainFile(dir).readBytes())
        assertEquals(setOf(CollectionRepository.FILE_NAME), names(dir))

        val reopened = CollectionRepository(dir).load()
        assertEquals(load, reopened)
        assertArrayEquals(original, mainFile(dir).readBytes())
        assertEquals(setOf(CollectionRepository.FILE_NAME), names(dir))
    }

    // 2. Newer schema still readable with unknown keys ignored: balance and cards are shown.
    @Test fun `readable newer schema shows its balance cards and ledger in memory`() {
        val dir = tempFolder.newFolder("newer_readable")
        mainFile(dir).writeText(newerReadable)
        val load = CollectionRepository(dir).load() as CollectionLoad.NewerSchemaReadOnly
        assertTrue(load.profileReadable)
        assertEquals(70, load.profile.collection.diamonds)
        assertTrue(load.profile.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
        assertEquals(setOf("p-futuro"), load.profile.collection.purchaseIds)
        assertEquals(listOf("reward:j9:ato1"), load.profile.ledger.map { it.entryId })
    }

    @Test fun `unreadable newer schema shows an empty profile that is never written`() {
        val dir = tempFolder.newFolder("newer_unreadable")
        val text = """{"schemaVersion":99,"collection":{"diamonds":"muitos"}}"""
        mainFile(dir).writeText(text)
        val repo = CollectionRepository(dir)
        val load = repo.load() as CollectionLoad.NewerSchemaReadOnly
        assertFalse(load.profileReadable)
        assertEquals(CollectionProfile(), load.profile)
        assertTrue(repo.isReadOnly)
        assertEquals(text, mainFile(dir).readText())
        assertEquals(setOf(CollectionRepository.FILE_NAME), names(dir))
    }

    // 3. Older schema without a migration step: unreadable, restored from the .bak when there is one.
    @Test fun `older schema without a migration step is unreadable and falls back to the bak`() {
        val dir = tempFolder.newFolder("older_with_bak")
        val good = profile()
        saveTwice(dir, good, good.copy(collection = good.collection.copy(diamonds = 99)))
        val old = """{"schemaVersion":0,"gems":12}"""
        mainFile(dir).writeText(old)

        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.RestoredFromBackup)
        assertEquals(good, load.profile)
        assertEquals(corrupt(dir), (load as CollectionLoad.RestoredFromBackup).corruptCopy)
        assertEquals(old, corrupt(dir).readText())
        assertEquals(good, CollectionRepository(dir).load().profile)

        val noBak = tempFolder.newFolder("older_without_bak")
        mainFile(noBak).writeText(old)
        val fresh = CollectionRepository(noBak).load()
        assertTrue(fresh is CollectionLoad.StartedFresh)
        assertEquals(old, corrupt(noBak).readText())
    }

    // 4. A fake 0 -> 1 step (test only) followed by the real 1 -> 2: migrated and written; the original file is kept as the .bak.
    @Test fun `older schema with a migration step is migrated and written`() {
        val dir = tempFolder.newFolder("migrated")
        val old = """{"schemaVersion":0,"gems":12}"""
        mainFile(dir).writeText(old)
        val fake = CollectionMigrations(mapOf(0 to CollectionMigrationStep { doc ->
            buildJsonObject {
                put("collection", buildJsonObject { put("diamonds", doc.getValue("gems").jsonPrimitive.int) })
            }
        }, 1 to CollectionV1ToV2))

        val repo = CollectionRepository(dir, migrations = fake)
        val load = repo.load()
        assertTrue(load is CollectionLoad.Migrated)
        assertEquals(0, (load as CollectionLoad.Migrated).fromSchema)
        assertEquals(12, load.profile.collection.diamonds)
        assertEquals(CollectionProfile.CURRENT_SCHEMA_VERSION, load.profile.schemaVersion)
        assertFalse(repo.isReadOnly)

        val written = Json.parseToJsonElement(mainFile(dir).readText()).jsonObject
        assertEquals(JsonPrimitive(CollectionProfile.CURRENT_SCHEMA_VERSION), written["schemaVersion"])
        assertEquals(old, bakFile(dir).readText())
        val reopened = CollectionRepository(dir).load()
        assertTrue(reopened is CollectionLoad.Loaded)
        assertEquals(load.profile, reopened.profile)
    }

    @Test fun `migration chain applies steps in order and stops when one is missing`() {
        val chain = CollectionMigrations(mapOf(
            0 to CollectionMigrationStep { JsonObject(it + ("a" to JsonPrimitive(1))) },
            1 to CollectionMigrationStep { JsonObject(it + ("b" to JsonPrimitive(2))) }
        ))
        val out = chain.migrate(JsonObject(emptyMap()), 0, 2)!!
        assertEquals(JsonPrimitive(2), out["schemaVersion"])
        assertEquals(JsonPrimitive(1), out["a"])
        assertEquals(JsonPrimitive(2), out["b"])
        assertNull(chain.migrate(JsonObject(emptyMap()), 0, 3))
        assertNull(chain.migrate(JsonObject(emptyMap()), 3, 2))
        assertNull(CollectionMigrations(mapOf(0 to CollectionMigrationStep { error("falha") })).migrate(JsonObject(emptyMap()), 0, 1))
        assertNull(CollectionMigrations.DEFAULT.migrate(JsonObject(emptyMap()), 0, 1))
    }

    // 5. Broken JSON with a valid .bak: restored, balance preserved, bad bytes in .corrupt.
    @Test fun `broken file with a valid bak restores the last good copy`() {
        val dir = tempFolder.newFolder("restore")
        val good = profile()
        val newer = good.copy(collection = good.collection.copy(diamonds = 55))
        saveTwice(dir, good, newer)
        val garbage = "{ isto nao e json ]"
        mainFile(dir).writeText(garbage)

        val repo = CollectionRepository(dir)
        val load = repo.load()
        assertTrue(load is CollectionLoad.RestoredFromBackup)
        assertEquals(40, load.profile.collection.diamonds)
        assertEquals(good, load.profile)
        assertEquals(garbage, corrupt(dir).readText())
        assertFalse(repo.isReadOnly)
        // Written back: the next start is clean and the .bak is still the good copy.
        assertTrue(CollectionRepository(dir).load() is CollectionLoad.Loaded)
        assertEquals(good, CollectionRepository(dir).load().profile)
        assertEquals(good, testJson.decodeFromString(CollectionProfile.serializer(), bakFile(dir).readText()))
    }

    // 6. Broken JSON and no .bak: fresh profile, bad bytes in .corrupt.
    @Test fun `broken file without bak starts fresh and keeps the bad bytes`() {
        val dir = tempFolder.newFolder("fresh_corrupt")
        val garbage = "{ isto nao e json ]"
        mainFile(dir).writeText(garbage)
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.StartedFresh)
        assertEquals(CollectionProfile(), load.profile)
        assertEquals(corrupt(dir), (load as CollectionLoad.StartedFresh).corruptCopy)
        assertEquals(garbage, corrupt(dir).readText())
        assertFalse(bakFile(dir).exists())
        assertTrue(CollectionRepository(dir).load() is CollectionLoad.Loaded)
    }

    // 7. Two corruptions: the first copy is never overwritten.
    @Test fun `second corruption never overwrites the first corrupt copy`() {
        val dir = tempFolder.newFolder("twice")
        mainFile(dir).writeText("primeiro lixo")
        CollectionRepository(dir).load()
        mainFile(dir).writeText("segundo lixo")
        val second = CollectionRepository(dir).load() as CollectionLoad.StartedFresh
        assertEquals("primeiro lixo", corrupt(dir).readText())
        assertEquals(corrupt(dir, 1), second.corruptCopy)
        assertEquals("segundo lixo", corrupt(dir, 1).readText())
    }

    // 8. Negative Diamantes: unreadable, never loaded.
    @Test fun `negative balance is unreadable`() {
        val dir = tempFolder.newFolder("negative")
        val text = """{"schemaVersion":1,"collection":{"diamonds":-5}}"""
        mainFile(dir).writeText(text)
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.StartedFresh)
        assertEquals(text, corrupt(dir).readText())
    }

    @Test fun `non numeric schema is unreadable and a missing schema reads as schema 1`() {
        val dir = tempFolder.newFolder("schema_values")
        for ((i, text) in listOf(
            """{"schemaVersion":"abc"}""", """{"schemaVersion":"1"}""", """{"schemaVersion":1.5}""",
            """{"schemaVersion":null}""", """{"schemaVersion":{}}""", """[1,2]"""
        ).withIndex()) {
            mainFile(dir).writeText(text)
            assertTrue(text, CollectionRepository(dir).load() is CollectionLoad.StartedFresh)
            assertEquals(text, corrupt(dir, i).readText())
        }

        val missing = tempFolder.newFolder("schema_missing")
        mainFile(missing).writeText("""{"collection":{"diamonds":15}}""")
        val load = CollectionRepository(missing).load()
        // Read as schema 1, so it goes through 1 -> 2 like any v1 document (never "newer", never an empty profile).
        assertTrue(load is CollectionLoad.Migrated)
        assertEquals(1, (load as CollectionLoad.Migrated).fromSchema)
        assertEquals(15, load.profile.collection.diamonds)
        assertEquals(CollectionProfile.CURRENT_SCHEMA_VERSION, load.profile.schemaVersion)
    }

    @Test fun `an unusable bak is kept as a corrupt copy before a fresh start`() {
        val dir = tempFolder.newFolder("bad_bak")
        mainFile(dir).writeText("lixo principal")
        bakFile(dir).writeText("""{"schemaVersion":99,"collection":{"diamonds":500}}""")
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.StartedFresh)
        assertEquals("lixo principal", corrupt(dir).readText())
        assertEquals("""{"schemaVersion":99,"collection":{"diamonds":500}}""", corrupt(dir, 1).readText())
    }

    // 9. The .bak is the last good copy: after two writes it holds the first.
    @Test fun `after two writes the bak holds the first one`() {
        val dir = tempFolder.newFolder("bak_rotation")
        val repo = CollectionRepository(dir)
        assertTrue(repo.saveAtomic(profile()).isSuccess)
        assertFalse(bakFile(dir).exists())
        val firstBytes = mainFile(dir).readBytes()
        assertTrue(repo.saveAtomic(profile().copy(collection = PlayerCollection(diamonds = 1))).isSuccess)
        assertArrayEquals(firstBytes, bakFile(dir).readBytes())
        assertFalse(File(dir, "${CollectionRepository.FILE_NAME}.bak.tmp").exists())
    }

    // 10. A failed write leaves the main file and the .bak intact and no temp file.
    @Test fun `failed write keeps the previous valid file and bak and leaves no temp file`() {
        val dir = tempFolder.newFolder("atomic")
        val repo = CollectionRepository(dir)
        val first = profile()
        assertTrue(repo.saveAtomic(first).isSuccess)
        assertTrue(repo.saveAtomic(first.copy(collection = first.collection.copy(diamonds = 7))).isSuccess)
        val main = mainFile(dir).readBytes()
        val bak = bakFile(dir).readBytes()

        repo.writeFailureInjector = { IOException("falha simulada") }
        val failed = repo.saveAtomic(first.copy(collection = first.collection.copy(diamonds = 999)))
        assertTrue(failed.isFailure)
        assertArrayEquals(main, mainFile(dir).readBytes())
        assertArrayEquals(bak, bakFile(dir).readBytes())
        assertFalse(File(dir, "${CollectionRepository.FILE_NAME}.tmp").exists())
        assertFalse(File(dir, "${CollectionRepository.FILE_NAME}.bak.tmp").exists())
        repo.writeFailureInjector = null
        assertEquals(7, repo.load().profile.collection.diamonds)
    }

    @Test fun `writing the collection never touches the adventure save bytes`() {
        val dir = tempFolder.newFolder("isolated")
        val saveFile = File(dir, "ressonancia_save_v1.json")
        val bytes = """{"sentinela":"conteudo do save da aventura"}""".toByteArray()
        saveFile.writeBytes(bytes)
        val repo = CollectionRepository(dir)
        repo.saveAtomic(profile())
        repo.saveAtomic(profile().copy(collection = PlayerCollection(diamonds = 1)))
        File(dir, CollectionRepository.FILE_NAME).writeText("lixo")
        repo.load()
        File(dir, CollectionRepository.FILE_NAME).writeText("""{"schemaVersion":99}""")
        CollectionRepository(dir).load()
        assertArrayEquals(bytes, saveFile.readBytes())
    }
}
