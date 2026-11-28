package br.com.ressonancia.prototype

import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.CollectionNoticesPt
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class CollectionEconomyViewModelTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun vm(dir: File, repo: CollectionRepository = CollectionRepository(dir)) = RessonanciaViewModel(SaveRepository(dir), repo)

    /**
     * A ViewModel over a profile that already holds [diamonds] (one ADJUST line, written by the repository): since 0.6.0 a profile can
     * only earn each discovery once, so a test that needs an arbitrary balance seeds it instead of inventing victories.
     */
    private fun seeded(dir: File, diamonds: Int, repo: CollectionRepository = CollectionRepository(dir)): RessonanciaViewModel {
        val seed = CollectionProfile(
            collection = PlayerCollection(diamonds = diamonds),
            ledger = listOf(LedgerEntry("adjust:teste", LedgerOrigin.ADJUST, diamonds, "saldo de teste"))
        )
        assertTrue(repo.saveAtomic(seed).isSuccess)
        return vm(dir, repo)
    }

    private fun victory(id: String, kind: VictoryRewardKind) = JourneyRewardEvent(id, kind)

    @Test fun `new profile starts with zero Diamantes and the base cards`() {
        val vm = vm(tempFolder.newFolder("new"))
        assertEquals(0, vm.uiState.value.diamonds)
        assertEquals(CollectionCatalogue.initialUnlocked, vm.uiState.value.collection.unlocked)
        assertEquals(AppScreen.HOME, vm.uiState.value.currentScreen)
    }

    @Test fun `first purchase costs 20 and the next costs the catalogue price`() {
        val vm = seeded(tempFolder.newFolder("price"), 60)
        assertEquals(60, vm.uiState.value.diamonds)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, ShopPricing.priceOf(vm.uiState.value.collection, CardAbilityId.CORTE_SOLAR))

        val first = vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "p1")
        assertEquals(ShopStatus.PURCHASED, first.status)
        assertEquals(20, first.charged)
        assertEquals(40, vm.uiState.value.diamonds)
        assertTrue(vm.uiState.value.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))

        assertEquals(CollectionCatalogue.CARD_PRICE, ShopPricing.priceOf(vm.uiState.value.collection, CardAbilityId.LANCA_DE_CRISTAL))
        val second = vm.purchaseCard(CardAbilityId.LANCA_DE_CRISTAL, "p2")
        assertEquals(ShopStatus.PURCHASED, second.status)
        assertEquals(CollectionCatalogue.CARD_PRICE, second.charged)
        assertEquals(0, vm.uiState.value.diamonds)
    }

    @Test fun `19 Diamantes cannot buy the first card and an empty balance is refused after it`() {
        val pure = br.com.ressonancia.core.collection.PlayerCollection(diamonds = 19)
        val refusedFirst = ShopPricing.purchase(pure, CardAbilityId.CORTE_SOLAR, "x")
        assertEquals(br.com.ressonancia.core.collection.PurchaseStatus.INSUFFICIENT_DIAMONDS, refusedFirst.status)
        assertEquals(19, refusedFirst.collection.diamonds)
        assertEquals(1, ShopPricing.purchase(br.com.ressonancia.core.collection.PlayerCollection(diamonds = 20), CardAbilityId.CORTE_SOLAR, "x")
            .collection.purchaseIds.size)

        val vm = seeded(tempFolder.newFolder("insufficient"), 20)
        assertEquals(20, vm.uiState.value.diamonds)
        // 20 buys the first card; with 5 left the next one (40) must be refused without a charge.
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.BRADO_RUBRO, "a").status)
        assertEquals(0, vm.uiState.value.diamonds)
        val refused = vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "b")
        assertEquals(ShopStatus.INSUFFICIENT_DIAMONDS, refused.status)
        assertEquals(0, refused.charged)
        assertEquals(0, vm.uiState.value.diamonds)
        assertFalse(vm.uiState.value.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
    }

    @Test fun `the same purchase id never charges twice and an owned card is not recharged`() {
        val vm = seeded(tempFolder.newFolder("idempotent"), 100)
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "same").status)
        val afterFirst = vm.uiState.value.diamonds
        assertEquals(80, afterFirst)
        assertEquals(ShopStatus.ALREADY_PROCESSED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "same").status)
        assertEquals(ShopStatus.ALREADY_PROCESSED, vm.purchaseCard(CardAbilityId.LANCA_DE_CRISTAL, "same").status)
        assertEquals(ShopStatus.ALREADY_OWNED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "other").status)
        assertEquals(ShopStatus.NOT_FOR_SALE, vm.purchaseCard(CardAbilityId.POSTURA_LEAO, "base").status)
        assertEquals(afterFirst, vm.uiState.value.diamonds)
        assertEquals(1, vm.uiState.value.diamondLedger.count { it.origin == LedgerOrigin.SHOP })
    }

    @Test fun `a failed write changes nothing and a retry with the same id still works`() {
        val dir = tempFolder.newFolder("write_failure")
        val repo = CollectionRepository(dir)
        val vm = seeded(dir, 40, repo)
        repo.writeFailureInjector = { IOException("falha simulada") }
        val failed = vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "retry")
        assertEquals(ShopStatus.SAVE_FAILED, failed.status)
        assertEquals(40, vm.uiState.value.diamonds)
        assertFalse(vm.uiState.value.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
        repo.writeFailureInjector = null
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "retry").status)
        assertEquals(20, vm.uiState.value.diamonds)
    }

    @Test fun `reward events are idempotent by discovery and survive a restart`() {
        val dir = tempFolder.newFolder("rewards")
        val vm = vm(dir)
        val events = listOf(
            victory("journey:j1:7:act1:vila", VictoryRewardKind.COMMON),
            victory("journey:j1:7:act4:sentinela", VictoryRewardKind.ELITE),
            victory("journey:j1:7:act5:kael", VictoryRewardKind.BOSS)
        )
        assertEquals(40, vm.applyRewardEvents(events).granted)
        assertEquals(0, vm.applyRewardEvents(events).granted)
        assertEquals(40, vm.uiState.value.diamonds)
        assertEquals(3, vm.uiState.value.diamondLedger.size)
        assertTrue(vm.uiState.value.diamondLedger.all { it.origin == LedgerOrigin.GAME })

        val restarted = vm(dir)
        assertEquals(40, restarted.uiState.value.diamonds)
        assertEquals(0, restarted.applyRewardEvents(events).granted)
        assertEquals(3, restarted.uiState.value.diamondLedger.size)
    }

    @Test fun `purchase and last deck persist across restart`() {
        val dir = tempFolder.newFolder("persist")
        val vm = seeded(dir, 25)
        assertEquals(ShopStatus.PURCHASED, vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "p").status)
        val deck = listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA)
        assertTrue(vm.saveLastDeck(HeroId.RHEN, deck))
        assertFalse("not unlocked card must be refused", vm.saveLastDeck(HeroId.ILSA, listOf(CardAbilityId.LANCA_DE_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO)))

        val restarted = vm(dir)
        assertEquals(5, restarted.uiState.value.diamonds)
        assertTrue(restarted.uiState.value.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
        assertEquals(deck, restarted.uiState.value.collection.deckFor(HeroId.RHEN))
        assertEquals(CollectionCatalogue.baseAbilities(HeroId.ILSA), restarted.uiState.value.collection.deckFor(HeroId.ILSA))
    }

    @Test fun `achievement hook pays once`() {
        val vm = vm(tempFolder.newFolder("achievement"))
        assertEquals(CollectionCatalogue.ACHIEVEMENT_BONUS, vm.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY).granted)
        assertEquals(0, vm.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY).granted)
        assertEquals(10, vm.uiState.value.diamonds)
        assertEquals(LedgerOrigin.ACHIEVEMENT, vm.uiState.value.diamondLedger.single().origin)
    }

    @Test fun `corrupted collection file starts fresh with a notice and never touches the adventure save`() {
        val dir = tempFolder.newFolder("corrupt_vm")
        File(dir, CollectionRepository.FILE_NAME).writeText("nao e json")
        val vm = vm(dir)
        assertEquals(0, vm.uiState.value.diamonds)
        assertEquals(CollectionNoticesPt.STARTED_FRESH, vm.uiState.value.collectionNotice)
        assertFalse(vm.uiState.value.collectionReadOnly)
        assertEquals("nao e json", File(dir, "${CollectionRepository.FILE_NAME}.corrupt").readText())
        assertFalse(File(dir, "ressonancia_save_v1.json").exists())
    }

    @Test fun `corrupted collection file with a good copy is restored with its balance`() {
        val dir = tempFolder.newFolder("restore_vm")
        val first = seeded(dir, 40)
        first.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_UNISON) // second write: the 40 Diamantes become the .bak
        File(dir, CollectionRepository.FILE_NAME).writeText("nao e json")
        val vm = vm(dir)
        assertEquals(40, vm.uiState.value.diamonds)
        assertEquals(CollectionNoticesPt.RESTORED_FROM_BACKUP, vm.uiState.value.collectionNotice)
        assertFalse(vm.uiState.value.collectionReadOnly)
    }

    // 12. A collection from a newer app: notice shown, nothing written, no crash, rewards stay payable after the update.
    @Test fun `newer collection file is read only in the view model and nothing changes`() {
        val dir = tempFolder.newFolder("newer_vm")
        val file = File(dir, CollectionRepository.FILE_NAME)
        val newer = """{"schemaVersion":99,"novidade":true,"collection":{"diamonds":70,"purchaseIds":["p0"]},"ledger":[]}"""
        file.writeText(newer)
        val bytes = file.readBytes()

        val vm = vm(dir)
        assertEquals(
            "Esta coleção foi salva por uma versão mais nova do jogo. Atualize o app para usar seus Diamantes e cartas. Nada foi apagado.",
            vm.uiState.value.collectionNotice
        )
        assertTrue(vm.uiState.value.collectionReadOnly)
        assertEquals(70, vm.uiState.value.diamonds)

        val purchase = vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "compra")
        assertEquals(ShopStatus.READ_ONLY, purchase.status)
        assertEquals(0, purchase.charged)
        assertEquals(70, vm.uiState.value.diamonds)
        assertFalse(vm.uiState.value.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
        val events = listOf(victory("journey:j1:7:act5:kael", VictoryRewardKind.BOSS))
        val reward = vm.applyRewardEvents(events)
        assertEquals(0, reward.granted)
        assertFalse(reward.saved)
        assertFalse(vm.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY).saved)
        assertFalse(vm.saveLastDeck(HeroId.RHEN, CollectionCatalogue.baseAbilities(HeroId.RHEN).reversed()))
        assertEquals(70, vm.uiState.value.diamonds)
        assertTrue(vm.uiState.value.diamondLedger.isEmpty())
        assertEquals(70, vm.economyReport().diamondBalance)
        // The journey sync (same path as local journeys) announces the unpaid victory once, without crediting it.
        val journeyEvents = listOf(victory("journey:remote_j1:act5:kael", VictoryRewardKind.BOSS))
        vm.applyRemoteJourneyRewards(journeyEvents, JourneyCatalogue.WORLD1_ID)
        val notice = vm.uiState.value.journeyNotice
        assertTrue(notice.orEmpty().contains("não creditados"))
        vm.applyRemoteJourneyRewards(journeyEvents, JourneyCatalogue.WORLD1_ID)
        assertEquals(notice, vm.uiState.value.journeyNotice)
        assertEquals(70, vm.uiState.value.diamonds)
        assertTrue(file.readBytes().contentEquals(bytes))
        assertEquals(
            setOf(CollectionRepository.FILE_NAME),
            dir.listFiles().orEmpty().map { it.name }.filter { it.startsWith(CollectionRepository.FILE_NAME) }.toSet()
        )

        // Simulates the updated app reading the same profile: the victory was never marked as paid, so it pays now.
        file.writeText("""{"schemaVersion":1,"collection":{"diamonds":70,"purchaseIds":["p0"]},"ledger":[]}""")
        val updated = vm(dir)
        assertFalse(updated.uiState.value.collectionReadOnly)
        assertEquals(CollectionCatalogue.REWARD_BOSS, updated.applyRewardEvents(events).granted)
        assertEquals(70 + CollectionCatalogue.REWARD_BOSS, updated.uiState.value.diamonds)
    }

    @Test fun `economy report carries balance totals and ledger into the exported json`() {
        val vm = seeded(tempFolder.newFolder("report"), 60)
        vm.purchaseCard(CardAbilityId.CORTE_SOLAR, "p")
        val report = vm.economyReport()
        assertEquals(40, report.diamondBalance)
        assertEquals(60, report.earnedTotal)
        assertEquals(20, report.spentTotal)
        val merged = report.mergeIntoJson("""{"appVersion":"x","sessionId":"s"}""")
        val root = Json.parseToJsonElement(merged).jsonObject
        assertEquals("x", root.getValue("appVersion").toString().trim('"'))
        val economia = root.getValue("economia").jsonObject
        assertEquals("40", economia.getValue("diamondBalance").toString())
        assertTrue(economia.getValue("ledger").toString().contains("shop:p"))
        assertTrue(report.markdownSection().contains("## Economia"))
    }
}
