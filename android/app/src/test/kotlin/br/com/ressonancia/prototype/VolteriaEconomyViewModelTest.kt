package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.optionConsequencePt
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Etapa 4, Passo 2 (B4.3) no app: uma era sem pagamento (Voltéria em piloto) não credita nenhuma chave nem conquista avulsa
 * (`first_kael_victory` pela Aurora, `first_unison` numa luta de Voltéria), e a prévia das opções não promete Diamantes. O Presente
 * continua pagando como antes (contraste). O registro de "visto" (codexSeen) é do Passo 3.
 */
class VolteriaEconomyViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    /** Engine-only fast forward to the fight of the last act of [definition], with the fight already won and a Ressonância Dupla. */
    private fun atLastFightWon(definition: JourneyDefinition, route: Map<Int, String>): AdventureState {
        var adv = AdventureEngine.createNewJourney("adv_v_${definition.id}", "sess_v", 20261103L, GameMode.SOLO_BOT, HeroId.RHEN, definition,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        var guard = 0
        while (!(adv.journey!!.actIndex == definition.acts.lastIndex && adv.journey!!.phase == JourneyPhase.COMBAT) && guard++ < 200) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, route.getValue(j.actIndex), "fx_c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK, JourneyPhase.POST_FIGHT_LOAN_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "fx_o$guard")
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(adv, JourneyDirector.OPT_MERCHANT_DONE, "fx_m$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "fx_d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
                    "fx_v$guard", RulesetCatalogue.configFor(adv))
                JourneyPhase.PUZZLE, JourneyPhase.FINISHED -> error("fixture: ${j.phase}")
            }
        }
        assertEquals(JourneyPhase.COMBAT, adv.journey!!.phase)
        return adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY, resonanceTriggeredThisCombat = true))
    }

    private fun saved(dir: File, adv: AdventureState): RessonanciaViewModel {
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
        return vm(dir).also { it.continueSavedAdventure() }
    }

    private val volteriaRoute = mapOf(0 to "opt_v1_mercado", 1 to "opt_v2_bonde", 2 to "opt_v3_descansar", 3 to "opt_v4_executor", 4 to "opt_v5_aurora")
    private val presenteRoute = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_caravana", 2 to "opt_j3_descansar", 3 to "opt_j4_sentinela", 4 to "opt_j5_kael")

    @Test fun aWholeVolteriaJourneyCreditsNoKeyAndNoOneOffAchievement() {
        val dir = folders.newFolder("volteria")
        val vm = saved(dir, atLastFightWon(JourneyCatalogue.volteria, volteriaRoute))
        val before = vm.uiState.value.collection
        vm.confirmVictoryAndContinueAdventure()
        val adv = vm.uiState.value.adventure!!
        assertEquals(JourneyPhase.FINISHED, adv.journey!!.phase)
        val events = adv.journey!!.rewardEvents
        assertTrue("venceu a Aurora (evento de chefe)", events.any { it.kind == VictoryRewardKind.BOSS })
        assertTrue(events.all { AchievementCatalogue.keyFor(it, JourneyCatalogue.volteria) != null })
        val after = vm.uiState.value.collection
        assertEquals(0, after.diamonds)
        assertEquals(before.diamonds, after.diamonds)
        assertTrue("nada de Voltéria vai para redeemedAchievementKeys", after.redeemedAchievementKeys.isEmpty())
        val ledger = vm.uiState.value.diamondLedger
        assertTrue("nenhuma linha de descoberta: $ledger", ledger.none { it.origin == LedgerOrigin.GAME })
        assertTrue("nenhuma conquista avulsa: $ledger", ledger.none { it.origin == LedgerOrigin.ACHIEVEMENT })
        assertTrue(ledger.none { it.entryId == AchievementCatalogue.ONEOFF_PREFIX + ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY })
        assertTrue(ledger.none { it.entryId == AchievementCatalogue.ONEOFF_PREFIX + ShopPricing.ACHIEVEMENT_FIRST_UNISON })
        // Reabrir (processo novo) e sincronizar de novo continua sem pagar.
        val again = vm(dir)
        again.reloadFromDisk()
        assertEquals(0, again.uiState.value.collection.diamonds)
        assertTrue(again.uiState.value.collection.redeemedAchievementKeys.isEmpty())
    }

    @Test fun theSameEndInThePresentePaysTheKeysAndTheOneOffs() {
        val vm = saved(folders.newFolder("presente"), atLastFightWon(JourneyCatalogue.world1, presenteRoute))
        vm.confirmVictoryAndContinueAdventure()
        val ledger = vm.uiState.value.diamondLedger
        assertTrue(vm.uiState.value.collection.diamonds > 0)
        assertTrue(ledger.any { it.entryId == AchievementCatalogue.ONEOFF_PREFIX + ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY })
        assertTrue(ledger.any { it.entryId == AchievementCatalogue.ONEOFF_PREFIX + ShopPricing.ACHIEVEMENT_FIRST_UNISON })
        assertTrue(vm.uiState.value.collection.redeemedAchievementKeys.any { it.startsWith("ach:presente:") })
    }

    @Test fun theProfileEconomyPaysNothingForVolteriaEvents() {
        val economy = ProfileEconomy(null)
        val events = AchievementCatalogue.volteria.map { a ->
            JourneyRewardEvent(if (a.actNumber == null) "journey:v:1:complete" else "journey:v:1:act${a.actNumber}:${a.engineKey}", VictoryRewardKind.COMMON)
        }
        val before = economy.profile
        val r = economy.applyRewardEvents(events, JourneyCatalogue.volteria)
        assertEquals(0, r.granted)
        assertTrue(r.saved)
        assertEquals(before, economy.profile)
    }

    @Test fun theOptionPreviewOfVolteriaPromisesNoDiamantes() {
        val adv = AdventureEngine.createNewJourney("adv_vp", "sess_vp", 7L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.volteria,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        val scene = AdventureEngine.currentValidatedScene(adv)
        val collection = br.com.ressonancia.core.collection.PlayerCollection()
        for (option in scene.options) {
            val line = optionConsequencePt(adv, option, collection)
            assertFalse(line, line.contains("Diamantes pela vitória"))
            assertTrue(line, line.contains(JourneyDirector.FIGHT_UNPAID_ERA_PT))
        }
    }
}
