package br.com.ressonancia.prototype

import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.prototype.economy.DiscoveryView
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.persistence.CollectionLoad
import br.com.ressonancia.prototype.persistence.CollectionMigrations
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.CollectionV1ToV2
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

/**
 * Collection v2 (0.6.0 stage 3): the `1 -> 2` migration over the REAL v1 fixtures (`src/test/resources/collection-v1`, written by the
 * pre-v2 code), the load cases of the v1/v2 files and the payment by discovery key (local, remote, save/load, replay, partner profile).
 */
class CollectionV2MigrationTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true }

    private companion object {
        const val NOVO = "perfil-novo.json"
        const val GEADA = "perfil-compras-geada.json"
        const val REPETIDAS = "perfil-jornadas-repetidas.json"
        val FIXTURES = listOf(NOVO, GEADA, REPETIDAS)

        // Written out by hand (not computed with the catalogue the migration uses), so a wrong translation cannot agree with itself.
        const val K_VILA = "ach:presente:vila:vila:FIGHT"
        const val K_RASTROS = "ach:presente:vila:rastros:FIGHT"
        const val K_CARAVANA = "ach:presente:ponte_brasas:caravana:FIGHT"
        const val K_BONUS = "ach:presente:ponte_brasas:caravana:BONUS"
        const val K_SENTINELA = "ach:presente:ruinas_sentinela:sentinela:FIGHT"
        const val K_RAVINAS = "ach:presente:ruinas_sentinela:ravinas:FIGHT"
        const val K_KAEL = "ach:presente:sino:kael:FIGHT"
        const val K_FINAL = "ach:presente:sino:final_kael:ENDING"

        val EXPECTED_KEYS = mapOf(
            NOVO to emptyList(),
            GEADA to listOf(K_VILA, K_CARAVANA, K_BONUS, K_SENTINELA, K_KAEL, K_FINAL).sorted(),
            REPETIDAS to listOf(K_VILA, K_RASTROS, K_CARAVANA, K_BONUS, K_SENTINELA, K_RAVINAS, K_KAEL, K_FINAL).sorted()
        )
        val WORLD = JourneyCatalogue.world1
    }

    private fun fixture(name: String): ByteArray =
        requireNotNull(javaClass.getResourceAsStream("/collection-v1/$name")) { "fixture $name" }.use { it.readBytes() }

    private fun dirWithV1(name: String, folder: String = name.removeSuffix(".json")): File =
        tempFolder.newFolder(folder).also { File(it, CollectionRepository.LEGACY_V1_FILE_NAME).writeBytes(fixture(name)) }

    private fun v1(dir: File) = File(dir, CollectionRepository.LEGACY_V1_FILE_NAME)
    private fun v2(dir: File) = File(dir, CollectionRepository.FILE_NAME)
    private fun v2Bak(dir: File) = File(dir, "${CollectionRepository.FILE_NAME}.bak")

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Every file of [dir] with the hash of its bytes: "nothing written" means this map does not change. */
    private fun snapshot(dir: File): Map<String, String> =
        dir.listFiles().orEmpty().sortedBy { it.name }.associate { it.name to sha256(it.readBytes()) }

    private fun v1Document(name: String): JsonObject = json.parseToJsonElement(fixture(name).toString(Charsets.UTF_8)).jsonObject

    private fun v1Ledger(name: String): List<LedgerEntry> =
        json.decodeFromJsonElement(ListSerializer(LedgerEntry.serializer()), v1Document(name).getValue("ledger"))

    private fun v1Collection(name: String): PlayerCollection =
        json.decodeFromJsonElement(PlayerCollection.serializer(), v1Document(name).getValue("collection"))

    private fun event(id: String, kind: VictoryRewardKind) = JourneyRewardEvent(id, kind)

    /** One local journey by the vila/caravana/sentinela/Kael route, as the engine names its reward events. */
    private fun mainRoute(adventureId: String, seed: Int) = listOf(
        event("journey:$adventureId:$seed:act1:vila", VictoryRewardKind.COMMON),
        event("journey:$adventureId:$seed:act2:caravana", VictoryRewardKind.COMMON),
        event("journey:$adventureId:$seed:act2:bonus_caravana", VictoryRewardKind.CARAVAN),
        event("journey:$adventureId:$seed:act4:sentinela", VictoryRewardKind.ELITE),
        event("journey:$adventureId:$seed:act5:kael", VictoryRewardKind.BOSS),
        event("journey:$adventureId:$seed:complete", VictoryRewardKind.JOURNEY_COMPLETE)
    )

    private val mainRouteValue = CollectionCatalogue.REWARD_COMMON * 2 + CollectionCatalogue.REWARD_CARAVAN + CollectionCatalogue.REWARD_ELITE +
        CollectionCatalogue.REWARD_BOSS + CollectionCatalogue.REWARD_ENDING

    // --- Migration over the real fixtures ---------------------------------------------------------------------------------------

    @Test fun `every v1 fixture migrates keeping balance cards purchases ponte decks and every old ledger line`() {
        for (name in FIXTURES) {
            val dir = dirWithV1(name)
            val v1Hash = sha256(v1(dir).readBytes())
            val original = v1Collection(name)

            val load = CollectionRepository(dir).load()
            assertTrue(name, load is CollectionLoad.Migrated)
            assertEquals(name, 1, (load as CollectionLoad.Migrated).fromSchema)
            val c = load.profile.collection
            assertEquals(name, CollectionProfile.CURRENT_SCHEMA_VERSION, load.profile.schemaVersion)
            assertEquals(name, original.diamonds, c.diamonds)
            assertEquals(name, original.unlocked, c.unlocked)
            assertEquals(name, original.purchaseIds, c.purchaseIds)
            assertEquals(name, original.lastBridge, c.lastBridge)
            assertEquals(name, original.lastDeck, c.lastDeck)
            assertEquals(name, EXPECTED_KEYS.getValue(name), c.redeemedAchievementKeys.toList())
            assertTrue(name, c.legacyRedeemedIds.isEmpty())
            assertTrue(name, load.profile.chronicle.isEmpty)

            // Every old line, same order and values; then exactly one migration line (ADJUST, 0) listing the keys.
            val oldLines = v1Ledger(name)
            assertEquals(name, oldLines, load.profile.ledger.dropLast(1))
            val migration = load.profile.ledger.last()
            assertEquals(name, 1, load.profile.ledger.count { it.entryId == CollectionV1ToV2.LEDGER_ENTRY_ID })
            assertEquals(name, CollectionV1ToV2.LEDGER_ENTRY_ID, migration.entryId)
            assertEquals(name, LedgerOrigin.ADJUST, migration.origin)
            assertEquals(name, 0, migration.amount)
            assertEquals(name, CollectionV1ToV2.reasonFor(EXPECTED_KEYS.getValue(name), emptyList()), migration.reason)

            // The v1 file is intact, only the v2 file was created; reopening reads the v2 as is.
            assertEquals(name, v1Hash, sha256(v1(dir).readBytes()))
            assertEquals(name, setOf(CollectionRepository.LEGACY_V1_FILE_NAME, CollectionRepository.FILE_NAME), snapshot(dir).keys)
            val reopened = CollectionRepository(dir).load()
            assertTrue(name, reopened is CollectionLoad.Loaded)
            assertEquals(name, load.profile, reopened.profile)
            assertEquals(name, v1Hash, sha256(v1(dir).readBytes()))
        }
        assertEquals("v1->v2; marcadas: nenhuma; legado: nenhum", CollectionV1ToV2.reasonFor(emptyList(), emptyList()))
    }

    @Test fun `several journeys of the same route and remote ids give one key each`() {
        val load = CollectionRepository(dirWithV1(REPETIDAS)).load()
        val v1Ids = v1Document(REPETIDAS).getValue("collection").jsonObject.getValue("rewardedVictoryIds") as JsonArray
        assertEquals(22, v1Ids.size)
        assertEquals(8, load.profile.collection.redeemedAchievementKeys.size)
        // Seeds 101 and 202 and the remote room (no seed) all won the vila: one discovery.
        val local = AchievementCatalogue.keyForVictoryId("journey:adv_fx3_a:101:act1:vila")!!.key
        assertEquals(local, AchievementCatalogue.keyForVictoryId("journey:adv_fx3_b:202:act1:vila")!!.key)
        assertEquals(local, AchievementCatalogue.keyForVictoryId("journey:remote_7f3c2a10-5b6d-4e21-9a3f-0c4d5e6f7a03:act1:vila")!!.key)
        assertEquals(K_VILA, local)
        assertEquals(200, load.profile.collection.diamonds)
    }

    @Test fun `migration is idempotent and the written v2 file is deterministic`() {
        // The step applied to its own output changes nothing (no second migration line, same keys).
        val raw = v1Document(REPETIDAS)
        val once = CollectionMigrations.DEFAULT.migrate(raw, 1, 2)!!
        assertEquals(once, CollectionMigrations(mapOf(1 to CollectionV1ToV2)).migrate(once, 1, 2))
        assertEquals(once, CollectionV1ToV2.migrate(once))

        // Two migrations of the same file in two folders write the same bytes; reloading never rewrites them.
        val a = dirWithV1(REPETIDAS, "det_a")
        val b = dirWithV1(REPETIDAS, "det_b")
        CollectionRepository(a).load()
        CollectionRepository(b).load()
        val bytes = v2(a).readBytes()
        assertArrayEquals(bytes, v2(b).readBytes())
        repeat(2) { assertTrue(CollectionRepository(a).load() is CollectionLoad.Loaded) }
        assertArrayEquals(bytes, v2(a).readBytes())
        assertFalse(v2Bak(a).exists())

        // The example the report shows (copied out of build/ by hand).
        val example = File("build/collection-v2-examples/exemplo-v2-jornadas-repetidas.json")
        example.parentFile.mkdirs()
        example.writeBytes(bytes)
    }

    @Test fun `balance after migration equals the v1 balance and the ledger keeps adding up`() {
        for (name in FIXTURES) {
            val profile = CollectionRepository(dirWithV1(name)).load().profile
            assertEquals(name, v1Collection(name).diamonds, profile.collection.diamonds)
            assertEquals(name, profile.collection.diamonds, profile.ledger.sumOf { it.amount })
            val report = EconomyReport.from(profile)
            assertEquals(name, EXPECTED_KEYS.getValue(name), report.redeemedAchievementKeys)
            assertTrue(name, report.legacyRedeemedIds.isEmpty())
        }
    }

    @Test fun `after the migration the same route pays nothing and a new route pays the catalogue value`() {
        val dir = dirWithV1(GEADA)
        val economy = ProfileEconomy(CollectionRepository(dir), CollectionRepository(dir).load().profile)
        val before = economy.collection.diamonds
        assertEquals(0, economy.applyRewardEvents(mainRoute("adv_depois", 77), WORLD).granted)
        assertEquals(before, economy.collection.diamonds)
        val rastros = economy.applyRewardEvents(listOf(event("journey:adv_depois:77:act1:rastros", VictoryRewardKind.COMMON)), WORLD)
        assertEquals(CollectionCatalogue.REWARD_COMMON, rastros.granted)
        assertTrue(rastros.saved)
        assertEquals(before + CollectionCatalogue.REWARD_COMMON, economy.collection.diamonds)
        // The new line is the discovery's key, with the victory that found it in the reason.
        val line = economy.profile.ledger.last()
        assertEquals(LedgerEntry(K_RASTROS, LedgerOrigin.GAME, CollectionCatalogue.REWARD_COMMON, "COMMON·journey:adv_depois:77:act1:rastros"), line)
        assertEquals(economy.profile, CollectionRepository(dir).load().profile)
    }

    @Test fun `v1 ids without a key go to legacyRedeemedIds and never pay`() {
        val dir = tempFolder.newFolder("legacy")
        v1(dir).writeText(
            """
            {"schemaVersion":1,"collection":{"diamonds":12,
              "rewardedVictoryIds":["c1:a1","journey:x:9:act1:vila","id-desconhecido"],"purchaseIds":[]},
             "ledger":[{"entryId":"reward:journey:y:act9:zzz","origin":"GAME","amount":12,"reason":"COMMON"}]}
            """.trimIndent()
        )
        val load = CollectionRepository(dir).load() as CollectionLoad.Migrated
        val c = load.profile.collection
        assertEquals(12, c.diamonds)
        assertEquals(listOf(K_VILA), c.redeemedAchievementKeys.toList())
        assertEquals(listOf("c1:a1", "id-desconhecido", "journey:y:act9:zzz"), c.legacyRedeemedIds.toList())
        assertEquals(
            "v1->v2; marcadas: $K_VILA; legado: c1:a1,id-desconhecido,journey:y:act9:zzz",
            load.profile.ledger.single { it.entryId == CollectionV1ToV2.LEDGER_ENTRY_ID }.reason
        )
        assertEquals("reward:journey:y:act9:zzz", load.profile.ledger.first().entryId)
        assertEquals(listOf("c1:a1", "id-desconhecido", "journey:y:act9:zzz"), EconomyReport.from(load.profile).legacyRedeemedIds)
    }

    // --- Load cases ------------------------------------------------------------------------------------------------------------

    @Test fun `unreadable v2 falls back to the v2 bak`() {
        val dir = dirWithV1(GEADA)
        val repo = CollectionRepository(dir)
        val economy = ProfileEconomy(repo, repo.load().profile)
        val firstV2 = economy.profile
        // Second write: the first v2 becomes the .bak.
        assertTrue(economy.applyRewardEvents(listOf(event("journey:z:1:act1:rastros", VictoryRewardKind.COMMON)), WORLD).saved)
        val v1Hash = sha256(v1(dir).readBytes())
        v2(dir).writeText("{ quebrado")

        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.RestoredFromBackup)
        assertFalse((load as CollectionLoad.RestoredFromBackup).fromLegacyV1)
        assertEquals(firstV2, load.profile)
        assertEquals("{ quebrado", CollectionRepository.corruptFile(dir, 0).readText())
        assertEquals(v1Hash, sha256(v1(dir).readBytes()))
    }

    @Test fun `unreadable v2 without a valid bak migrates the v1 file again`() {
        for ((i, badBak) in listOf<String?>(null, "lixo no bak").withIndex()) {
            val dir = dirWithV1(REPETIDAS, "remigrate_$i")
            val migrated = CollectionRepository(dir).load().profile
            val v1Hash = sha256(v1(dir).readBytes())
            v2(dir).writeText("nao e json")
            if (badBak != null) v2Bak(dir).writeText(badBak)

            val repo = CollectionRepository(dir)
            val load = repo.load()
            assertTrue(load is CollectionLoad.RestoredFromBackup)
            assertTrue((load as CollectionLoad.RestoredFromBackup).fromLegacyV1)
            assertEquals(migrated, load.profile)
            assertEquals(200, load.profile.collection.diamonds) // never an empty profile while the v1 file is valid
            assertFalse(repo.isReadOnly)
            assertEquals("nao e json", CollectionRepository.corruptFile(dir, 0).readText())
            if (badBak != null) assertEquals(badBak, CollectionRepository.corruptFile(dir, 1).readText())
            assertEquals(v1Hash, sha256(v1(dir).readBytes()))
            assertEquals(migrated, CollectionRepository(dir).load().profile)
        }
    }

    @Test fun `newer v2 is refused without writing anything`() {
        val dir = dirWithV1(GEADA)
        v2(dir).writeText("""{"schemaVersion":3,"collection":{"diamonds":500},"ledger":[]}""")
        val before = snapshot(dir)
        val repo = CollectionRepository(dir)
        val load = repo.load()
        assertTrue(load is CollectionLoad.NewerSchemaReadOnly)
        assertEquals(3, (load as CollectionLoad.NewerSchemaReadOnly).fileSchema)
        assertEquals(500, load.profile.collection.diamonds)
        assertTrue(repo.isReadOnly)
        val economy = ProfileEconomy(repo, load.profile)
        assertEquals(ShopStatus.READ_ONLY, economy.purchase(CardAbilityId.BRADO_RUBRO, "x").status)
        assertFalse(economy.applyRewardEvents(listOf(event("journey:z:1:act1:rastros", VictoryRewardKind.COMMON)), WORLD).saved)
        assertEquals(before, snapshot(dir))
        assertEquals(load, CollectionRepository(dir).load())
        assertEquals(before, snapshot(dir))
    }

    @Test fun `newer v1 without a v2 file is refused without writing anything`() {
        val dir = tempFolder.newFolder("newer_v1")
        v1(dir).writeText("""{"schemaVersion":3,"collection":{"diamonds":80}}""")
        val before = snapshot(dir)
        val repo = CollectionRepository(dir)
        val load = repo.load()
        assertTrue(load is CollectionLoad.NewerSchemaReadOnly)
        assertEquals(80, load.profile.collection.diamonds)
        assertTrue(repo.isReadOnly)
        assertTrue(repo.saveAtomic(CollectionProfile()).isFailure)
        assertEquals(before, snapshot(dir))
    }

    @Test fun `unreadable v1 is never touched and falls back to its bak then to a fresh profile`() {
        // With the v1 .bak the stage-0 code kept: restored from it, the bad v1 file is the "corrupt copy" and stays as it was.
        val withBak = tempFolder.newFolder("bad_v1_bak")
        v1(withBak).writeText("v1 estragado")
        File(withBak, "${CollectionRepository.LEGACY_V1_FILE_NAME}.bak").writeBytes(fixture(GEADA))
        val restored = CollectionRepository(withBak).load()
        assertTrue(restored is CollectionLoad.RestoredFromBackup)
        assertTrue((restored as CollectionLoad.RestoredFromBackup).fromLegacyV1)
        assertEquals(v1(withBak), restored.corruptCopy)
        assertEquals(35, restored.profile.collection.diamonds)
        assertEquals("v1 estragado", v1(withBak).readText())
        assertArrayEquals(fixture(GEADA), File(withBak, "${CollectionRepository.LEGACY_V1_FILE_NAME}.bak").readBytes())
        assertTrue(withBak.listFiles().orEmpty().none { it.name.startsWith(CollectionRepository.LEGACY_V1_FILE_NAME + ".corrupt") })

        // Without it: a fresh v2 (over no valid file), the v1 bytes untouched, no copy of them.
        val alone = tempFolder.newFolder("bad_v1")
        v1(alone).writeText("v1 estragado")
        val fresh = CollectionRepository(alone).load()
        assertTrue(fresh is CollectionLoad.StartedFresh)
        assertEquals(v1(alone), (fresh as CollectionLoad.StartedFresh).corruptCopy)
        assertEquals("v1 estragado", v1(alone).readText())
        assertEquals(setOf(CollectionRepository.LEGACY_V1_FILE_NAME, CollectionRepository.FILE_NAME), snapshot(alone).keys)
    }

    /** A repository whose reads of the v1 file fail as an I/O error would (permission, bad sector...); every other file reads normally. */
    private fun repoWithV1ReadFailure(dir: File) = CollectionRepository(dir, readFailureInjector = {
        if (it.name == CollectionRepository.LEGACY_V1_FILE_NAME) java.io.IOException("leitura simulada falhou") else null
    })

    @Test fun `unreadable v2 and a v1 file that fails to read write nothing and the next start migrates the v1 file`() {
        val expected = CollectionRepository(dirWithV1(REPETIDAS, "v1_io_reference")).load().profile
        // Without a v1 .bak (memory: an empty profile) and with the stage-0 v1 .bak (memory: that copy, migrated).
        for ((i, withV1Bak) in listOf(false, true).withIndex()) {
            val dir = dirWithV1(REPETIDAS, "v1_io_v2_bad_$i")
            v2(dir).writeText("nao e json")
            if (withV1Bak) File(dir, "${CollectionRepository.LEGACY_V1_FILE_NAME}.bak").writeBytes(fixture(GEADA))
            val before = snapshot(dir)

            val repo = repoWithV1ReadFailure(dir)
            val load = repo.load()
            assertTrue(repo.isReadOnly)
            if (withV1Bak) {
                assertTrue(load is CollectionLoad.RestoredFromBackup)
                assertTrue((load as CollectionLoad.RestoredFromBackup).fromLegacyV1)
                assertNull(load.corruptCopy)
                assertEquals(35, load.profile.collection.diamonds)
            } else {
                assertTrue(load is CollectionLoad.StartedFresh)
                assertNull((load as CollectionLoad.StartedFresh).corruptCopy)
                assertEquals(CollectionProfile(), load.profile)
            }
            // Nothing at all was written: no v2 over the v1 file, not even a .corrupt copy; the session refuses every write.
            assertEquals(before, snapshot(dir))
            assertTrue(repo.saveAtomic(load.profile).isFailure)
            assertFalse(ProfileEconomy(repo, load.profile).applyRewardEvents(listOf(event("journey:z:1:act1:rastros", VictoryRewardKind.COMMON)), WORLD).saved)
            assertEquals(before, snapshot(dir))

            // The next start reads the v1 file again and migrates it, with its balance (never the empty or older copy).
            val next = CollectionRepository(dir)
            val reopened = next.load()
            assertTrue(reopened is CollectionLoad.RestoredFromBackup)
            assertTrue((reopened as CollectionLoad.RestoredFromBackup).fromLegacyV1)
            assertFalse(next.isReadOnly)
            assertEquals(expected, reopened.profile)
            assertEquals(200, reopened.profile.collection.diamonds)
            assertEquals(before.getValue(CollectionRepository.LEGACY_V1_FILE_NAME), sha256(v1(dir).readBytes()))
            assertEquals(expected, CollectionRepository(dir).load().profile)
        }
    }

    @Test fun `no v2 and a v1 file that fails to read write nothing, even with a valid v1 bak, and the next start migrates the v1 file`() {
        val expected = CollectionRepository(dirWithV1(REPETIDAS, "v1_io_reference_b")).load().profile
        for ((i, withV1Bak) in listOf(true, false).withIndex()) {
            val dir = dirWithV1(REPETIDAS, "v1_io_no_v2_$i")
            if (withV1Bak) File(dir, "${CollectionRepository.LEGACY_V1_FILE_NAME}.bak").writeBytes(fixture(GEADA))
            val before = snapshot(dir)

            val repo = repoWithV1ReadFailure(dir)
            val load = repo.load()
            assertTrue(repo.isReadOnly)
            if (withV1Bak) {
                // The older .bak is shown, but never written as the v2 file: that would hide the newer v1 file for good.
                assertTrue(load is CollectionLoad.RestoredFromBackup)
                assertTrue((load as CollectionLoad.RestoredFromBackup).fromLegacyV1)
                assertNull(load.corruptCopy)
                assertEquals(35, load.profile.collection.diamonds)
            } else {
                assertTrue(load is CollectionLoad.StartedFresh)
                assertNull((load as CollectionLoad.StartedFresh).corruptCopy)
            }
            assertEquals(before, snapshot(dir))
            assertTrue(repo.saveAtomic(load.profile).isFailure)
            assertEquals(before, snapshot(dir))
            assertFalse(v2(dir).exists())

            val next = CollectionRepository(dir)
            val reopened = next.load()
            assertTrue(reopened is CollectionLoad.Migrated)
            assertEquals(1, (reopened as CollectionLoad.Migrated).fromSchema)
            assertFalse(next.isReadOnly)
            assertEquals(expected, reopened.profile)
            assertEquals(200, reopened.profile.collection.diamonds)
            assertEquals(before.getValue(CollectionRepository.LEGACY_V1_FILE_NAME), sha256(v1(dir).readBytes()))
        }
    }

    @Test fun `no file at all is a fresh profile and nothing is written`() {
        val dir = tempFolder.newFolder("nothing")
        val load = CollectionRepository(dir).load()
        assertTrue(load is CollectionLoad.Loaded)
        assertEquals(CollectionProfile(), load.profile)
        assertTrue(snapshot(dir).isEmpty())
    }

    // --- Payment by discovery --------------------------------------------------------------------------------------------------

    @Test fun `the same route in two journeys pays once and the ledger says which journey found it`() {
        val dir = tempFolder.newFolder("two_journeys")
        val economy = ProfileEconomy(CollectionRepository(dir))
        val first = mainRoute("adv_a", 1)
        assertEquals(mainRouteValue, economy.applyRewardEvents(first, WORLD).granted)
        assertEquals(0, economy.applyRewardEvents(mainRoute("adv_b", 2), WORLD).granted)
        assertEquals(mainRouteValue, economy.collection.diamonds)
        assertEquals(first.size, economy.profile.ledger.size)
        assertTrue(economy.profile.ledger.all { it.origin == LedgerOrigin.GAME && it.entryId.startsWith("ach:presente:") })
        assertTrue(first.all { DiscoveryView.paidBy(economy.profile, it.victoryId) })
        assertTrue(mainRoute("adv_b", 2).none { DiscoveryView.paidBy(economy.profile, it.victoryId) })
        assertEquals(K_KAEL, DiscoveryView.paidEntry(economy.profile, "journey:adv_a:1:act5:kael")!!.entryId)
        assertNull(DiscoveryView.paidEntry(economy.profile, "journey:adv_a:1:act1:rastros"))
    }

    @Test fun `local and remote victories of the same fight are one discovery`() {
        val economy = ProfileEconomy(CollectionRepository(tempFolder.newFolder("local_remote")))
        assertEquals(CollectionCatalogue.REWARD_COMMON, economy.applyRewardEvents(listOf(event("journey:adv_l:5:act1:vila", VictoryRewardKind.COMMON)), WORLD).granted)
        assertEquals(0, economy.applyRewardEvents(listOf(event("journey:remote_r:act1:vila", VictoryRewardKind.COMMON)), WORLD).granted)
        assertEquals(CollectionCatalogue.REWARD_COMMON, economy.applyRewardEvents(listOf(event("journey:remote_r:act1:rastros", VictoryRewardKind.COMMON)), WORLD).granted)
        assertEquals(CollectionCatalogue.REWARD_COMMON * 2, economy.collection.diamonds)
    }

    @Test fun `saving and loading in the middle never pays a discovery twice`() {
        val dir = tempFolder.newFolder("mid_save")
        val events = mainRoute("adv_m", 3)
        val firstHalf = ProfileEconomy(CollectionRepository(dir))
        firstHalf.applyRewardEvents(events.take(3), WORLD)
        // A new process: the economy comes back from the file and the journey replays its whole list.
        val reopened = ProfileEconomy(CollectionRepository(dir), CollectionRepository(dir).load().profile)
        assertEquals(firstHalf.profile, reopened.profile)
        val rest = reopened.applyRewardEvents(events, WORLD).granted
        assertEquals(mainRouteValue - firstHalf.collection.diamonds, rest)
        assertEquals(mainRouteValue, reopened.collection.diamonds)
        assertEquals(mainRouteValue, CollectionRepository(dir).load().profile.collection.diamonds)
    }

    @Test fun `replaying the reward events pays nothing and adds no line`() {
        val economy = ProfileEconomy(CollectionRepository(tempFolder.newFolder("replay")))
        val events = mainRoute("adv_r", 4)
        val doubled = events + events
        assertEquals(mainRouteValue, economy.applyRewardEvents(doubled, WORLD).granted)
        val lines = economy.profile.ledger
        repeat(3) { assertEquals(0, economy.applyRewardEvents(events, WORLD).granted) }
        assertEquals(lines, economy.profile.ledger)
        assertEquals(events.size, lines.size)
    }

    @Test fun `a remote partner with a migrated v1 profile is paid only what is new for that profile`() {
        val remote = listOf(
            event("journey:remote_g:act1:rastros", VictoryRewardKind.COMMON),
            event("journey:remote_g:act4:ravinas", VictoryRewardKind.COMMON),
            event("journey:remote_g:act5:kael", VictoryRewardKind.BOSS)
        )
        // The partner already won Kael in v1 (the Geada fixture): only rastros and ravinas are new for them.
        val partnerDir = dirWithV1(GEADA, "partner")
        val partner = RessonanciaViewModel(SaveRepository(partnerDir), CollectionRepository(partnerDir))
        assertEquals(35, partner.uiState.value.diamonds)
        partner.applyRemoteJourneyRewards(remote, JourneyCatalogue.WORLD1_ID)
        assertEquals(35 + CollectionCatalogue.REWARD_COMMON * 2, partner.uiState.value.diamonds)
        assertTrue(partner.uiState.value.journeyNotice!!.contains("+${CollectionCatalogue.REWARD_COMMON * 2} ◆ por descoberta nova"))
        repeat(2) { partner.applyRemoteJourneyRewards(remote, JourneyCatalogue.WORLD1_ID) }
        assertEquals(35 + CollectionCatalogue.REWARD_COMMON * 2, partner.uiState.value.diamonds)

        // The host, with a fresh profile, is paid all three from the same view (and the first victory over Kael, a one-off feat the
        // partner had already received in v1).
        val hostDir = tempFolder.newFolder("host")
        val host = RessonanciaViewModel(SaveRepository(hostDir), CollectionRepository(hostDir))
        host.applyRemoteJourneyRewards(remote, JourneyCatalogue.WORLD1_ID)
        assertEquals(
            CollectionCatalogue.REWARD_COMMON * 2 + CollectionCatalogue.REWARD_BOSS + CollectionCatalogue.ACHIEVEMENT_BONUS,
            host.uiState.value.diamonds
        )
    }
}
