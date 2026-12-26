package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.CombatGradeCalculator
import br.com.ressonancia.core.collection.MetaActionStatus
import br.com.ressonancia.core.content.CosmeticSlot
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.MetaEconomyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.journeyFallbackCaptionPt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Wave1AppRegressionTest {

    @get:Rule
    val folders = TemporaryFolder()

    @Test
    fun releaseDisablesUniversalLoanSelectsEligibleTrialCardAndLaunchesVolteriaOnJ4() {
        val dir = folders.newFolder("wave1_release")
        val saveRepo = SaveRepository(dir)
        val colRepo = CollectionRepository(dir)
        val vm = RessonanciaViewModel(
            saveRepository = saveRepo,
            collectionRepository = colRepo,
            seedGenerator = { 424242L },
            debugToolsEnabled = false
        )

        assertFalse(vm.uiState.value.j4UnlockAllTechniquesForTest)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN)

        val adv = vm.uiState.value.adventure!!
        assertEquals("5.0-J.4", adv.rulesetVersion)
        assertTrue(vm.testLoanedCardsFor(adv, unlockAll = false).isEmpty())
        assertTrue(vm.testLoanedCardsFor(adv, unlockAll = true).isEmpty())
        assertTrue(adv.journey!!.metaRewardsEnabled)

        val trialId = adv.journey!!.trialCardId
        assertNotNull("Jornada nova deve sortear 1 Carta em Teste elegível", trialId)
        assertFalse(vm.uiState.value.collection.isUnlocked(trialId!!))
        assertTrue(trialId in RulesetCatalogue.closedTestJourneyRuleset.collectibleAbilities)

        // Simula perfil com Voltéria liberada e valida que release mantém Voltéria em 5.0-J.2 (contrato vigente).
        val unlockedProfile = colRepo.load().profile.let {
            it.copy(
                collection = it.collection.copy(
                    redeemedAchievementKeys = setOf(br.com.ressonancia.core.content.AchievementCatalogue.volteriaUnlockKey)
                )
            )
        }
        assertTrue(colRepo.saveAtomic(unlockedProfile).isSuccess)
        val vmVolteria = RessonanciaViewModel(saveRepo, colRepo, seedGenerator = { 777L }, debugToolsEnabled = false)
        vmVolteria.openJourneySetup(JourneyCatalogue.VOLTERIA_ID)
        vmVolteria.startSetupJourney(GameMode.SOLO_BOT, HeroId.ILSA)
        assertEquals("5.0-J.2", vmVolteria.uiState.value.adventure!!.rulesetVersion)
    }

    @Test
    fun profileEconomyMetaProgressionActionsPersistAtomically() {
        val dir = folders.newFolder("wave1_economy")
        val colRepo = CollectionRepository(dir)
        val seeded = CollectionProfile(
            collection = colRepo.load().profile.collection.copy(diamonds = 120)
        )
        assertTrue(colRepo.saveAtomic(seeded).isSuccess)
        val economy = ProfileEconomy(colRepo, colRepo.load().profile)

        val day = 20000L
        economy.ensureDailyState(day)
        assertEquals(3, economy.collection.meta.dailyContracts.size)

        val streak = economy.claimDailyStreak(day)
        assertEquals(MetaActionStatus.SUCCESS, streak.status)
        assertTrue(economy.collection.meta.masteryEmbers > 0)

        val grade = CombatGradeCalculator.evaluate(
            turnsTaken = 3,
            targetTurns = 4,
            heroHpPctRemaining = 90,
            fallenCount = 0,
            retriesUsedInFight = 0,
            resonanceCount = 1,
            duoBreakCount = 1,
            isElite = false,
            isBoss = false,
            eloStreak = 2,
            riftLevel = 1
        )
        assertEquals(CombatGrade.S, grade.grade)
        val combatOut = economy.recordCombatMeta(
            grantId = "c_1",
            epochDay = day,
            gradeResult = grade,
            embersToCreditNow = 200,
            usedCardsByHero = mapOf(HeroId.RHEN to emptyList()),
            bridgesPlayed = 1,
            resonancesTriggered = 1
        )
        assertEquals(MetaActionStatus.SUCCESS, combatOut.status)

        val cosmeticId = MetaEconomyCatalogue.cosmetics.minBy { it.emberPrice }.id
        val buyCos = economy.purchaseCosmetic(cosmeticId)
        assertEquals(MetaActionStatus.SUCCESS, buyCos.status)
        val item = MetaEconomyCatalogue.cosmeticOf(cosmeticId)!!
        assertEquals(MetaActionStatus.SUCCESS, economy.equipCosmetic(item.slot, cosmeticId).status)
        fun equippedFor(meta: br.com.ressonancia.core.collection.MetaProgressionState, slot: CosmeticSlot): String? = when (slot) {
            CosmeticSlot.CARD_BACK -> meta.equippedCardBackId
            CosmeticSlot.HERO_FRAME -> meta.equippedFrameId
            CosmeticSlot.BRIDGE_TRAIL -> meta.equippedBridgeTrailId
        }
        assertEquals(cosmeticId, equippedFor(economy.collection.meta, item.slot))

        val bundleOut = economy.purchaseBundle("furia_de_ki", "bundle_1")
        assertEquals(ShopStatus.PURCHASED, bundleOut.status)
        assertEquals(60, bundleOut.charged)

        val endOut = economy.recordJourneyCompleted("end_1", EraCatalogue.PRESENTE, riftLevel = 1, emberPotReleased = 25)
        assertEquals(MetaActionStatus.SUCCESS, endOut.status)
        assertEquals(1, economy.collection.meta.highestRiftCleared(EraCatalogue.PRESENTE))

        val reloaded = colRepo.load().profile.collection
        assertEquals(economy.collection.meta.masteryEmbers, reloaded.meta.masteryEmbers)
        assertEquals(cosmeticId, equippedFor(reloaded.meta, item.slot))
    }

    @Test
    fun journeyFallbackCaptionCoversAllNonVoicedPhases() {
        val base = AdventureEngine.createNewJourney(
            adventureId = "adv_cap",
            sessionId = "sess_cap",
            seed = 1L,
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            definition = JourneyCatalogue.world1,
            config = RulesetCatalogue.closedTestJourneyRuleset,
            owned = emptyMap(),
            decks = null,
            provasEnabled = true
        )
        for (phase in listOf(
            JourneyPhase.LOAN_PICK,
            JourneyPhase.POST_FIGHT_LOAN_PICK,
            JourneyPhase.MERCHANT,
            JourneyPhase.DECK
        )) {
            val state = base.copy(journey = base.journey!!.copy(phase = phase))
            val caption = journeyFallbackCaptionPt(state)
            assertTrue("Fase $phase deveria ter legenda de fallback", !caption.isNullOrBlank())
        }
    }
}
