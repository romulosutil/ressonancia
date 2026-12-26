package br.com.ressonancia.prototype

import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.MetaActionStatus
import br.com.ressonancia.core.wave2.BillingProductCatalogue
import br.com.ressonancia.core.wave2.DailyChallengeCatalogue
import br.com.ressonancia.prototype.billing.BillingFlowResult
import br.com.ressonancia.prototype.billing.BillingGateway
import br.com.ressonancia.core.wave2.BillingAvailability
import br.com.ressonancia.prototype.online.Wave2Client
import br.com.ressonancia.prototype.online.Wave2Repository
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Wave2AppTest {

    @get:Rule
    val folders = TemporaryFolder()

    @Test
    fun `wave2 client enforces https outside loopback and rejects embedded credentials`() {
        val client = Wave2Client()
        assertNotNull(client.validateBaseUrl("https://api.ressonancia.example", allowLoopbackHttp = false))
        assertNull(client.validateBaseUrl("http://api.ressonancia.example", allowLoopbackHttp = true))
        assertNotNull(client.validateBaseUrl("http://127.0.0.1:8080", allowLoopbackHttp = true))
        assertNull(client.validateBaseUrl("http://127.0.0.1:8080", allowLoopbackHttp = false))
        assertNull(client.validateBaseUrl("https://user:pass@api.ressonancia.example", allowLoopbackHttp = false))
        assertNull(client.validateBaseUrl("https://api.ressonancia.example?x=1", allowLoopbackHttp = false))
    }

    @Test
    fun `deck presets parental guard billing gateway and daily challenge work in viewmodel`() {
        val dir = folders.newFolder("w2_vm")
        val saveRepo = SaveRepository(dir)
        val colRepo = CollectionRepository(dir)
        val w2Repo = Wave2Repository(folders.newFolder("w2_store"), allowLoopbackHttp = true)
        val fakeGateway = object : BillingGateway {
            override val availability = BillingAvailability.READY
            override fun listProducts() = BillingProductCatalogue.products
            override fun launchPurchase(productId: String) =
                BillingFlowResult.Verified(productId, "grant_test_$productId", "Liberado no teste.")
            override fun restorePurchases() = listOf(
                BillingFlowResult.Verified(BillingProductCatalogue.PRODUCT_CLUB_SUPER_NARRATOR, "restore_club", "Restaurado.")
            )
        }
        val vm = RessonanciaViewModel(
            saveRepository = saveRepo,
            collectionRepository = colRepo,
            debugToolsEnabled = false,
            wave2Repository = w2Repo,
            billingGateway = fakeGateway
        )

        // Deck preset save/apply
        vm.saveDeckPresetFromCurrent(br.com.ressonancia.core.model.HeroId.RHEN, "Meu Padrão")
        val presets = vm.uiState.value.collection.meta.savedDeckPresets[br.com.ressonancia.core.model.HeroId.RHEN].orEmpty()
        assertEquals(1, presets.size)
        assertEquals("Meu Padrão", presets.first().name)

        // ECA parental guard
        assertFalse(vm.uiState.value.collection.meta.parentalConfirmPurchases)
        vm.setParentalPurchaseGuard(true)
        assertTrue(vm.uiState.value.collection.meta.parentalConfirmPurchases)

        // Billing verified pass + restore club
        vm.attemptBillingPurchase(BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN)
        assertTrue(vm.uiState.value.collection.meta.eloPassPremiumOwned)
        vm.restoreBillingPurchases()
        assertTrue(vm.uiState.value.collection.meta.clubSuperNarratorOwned)

        // Daily challenge starts deterministic journey on challenge rift level
        val expectedChallenge = DailyChallengeCatalogue.forEpochDay(vm.todayEpochDay())
        vm.startDailyChallenge()
        val adv = vm.uiState.value.adventure!!
        assertEquals(expectedChallenge.seed, adv.seed)
        assertEquals(expectedChallenge.riftLevel, adv.journey!!.riftLevel)
    }

    @Test
    fun `victory progress is unified into collection profile and cloud payload`() {
        val dir = folders.newFolder("w2_vp")
        val colRepo = CollectionRepository(dir)
        val saveRepo = SaveRepository(dir)
        val seededVictory = br.com.ressonancia.prototype.persistence.VictoryProgress(
            confirmedVictoryIds = setOf("comb_1:att_1"),
            unlockedAchievementIds = setOf(br.com.ressonancia.prototype.persistence.VictoryAchievement.KAEL_DERROTADO.name)
        )
        assertTrue(colRepo.saveAtomic(br.com.ressonancia.prototype.persistence.CollectionProfile(victoryProgress = seededVictory)).isSuccess)
        val vm = RessonanciaViewModel(saveRepo, colRepo, debugToolsEnabled = false)
        assertTrue(vm.uiState.value.victoryProgress.kaelBestiaryUnlocked)
        assertEquals(setOf("comb_1:att_1"), colRepo.load().profile.victoryProgress.confirmedVictoryIds)
    }
}
