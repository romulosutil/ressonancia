package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.puzzle.PuzzleHintAction
import br.com.ressonancia.core.puzzle.PuzzleRules
import br.com.ressonancia.core.puzzle.SwampSolver
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.journeyNarrationClipId
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 0.5.0 Provas through the ViewModel: a new offline journey has them, entering one saves it, every move/undo/reset is saved (a new
 * ViewModel on the same folder resumes mid-Prova), the outcome is applied exactly once and the act goes on.
 */
class ProvasViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    private val route = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_caravana", 2 to "opt_j3_descansar", 3 to "opt_j4_ravinas", 4 to "opt_j5_kael")

    /** Engine-only fast forward to the SCENE of act [act] (fights won by fixture, like RemoteJourneyTest). */
    private fun advanceTo(start: AdventureState, act: Int): AdventureState {
        var adv = start
        var guard = 0
        while (!(adv.journey!!.actIndex == act && adv.journey!!.phase == JourneyPhase.SCENE) && guard++ < 200) {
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
        assertEquals(act, adv.journey!!.actIndex)
        return adv
    }

    /** A solo journey (human Rhen, bot Ilsa) saved at the SCENE of [act], opened by a fresh ViewModel. */
    private fun savedJourneyAt(dir: File, act: Int): RessonanciaViewModel {
        val fresh = AdventureEngine.createNewJourney("adv_prova", "sess_prova", 20261019L, GameMode.SOLO_BOT, HeroId.RHEN, provasEnabled = true)
        val adv = advanceTo(fresh, act)
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
        val vm = vm(dir)
        vm.continueSavedAdventure()
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
        return vm
    }

    private fun RessonanciaViewModel.adv() = uiState.value.adventure!!
    private fun RessonanciaViewModel.journey() = adv().journey!!

    @Test fun aNewOfflineJourneyHasProvasAndShowsTheSealsOption() {
        val vm = vm(folders.newFolder("new"))
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.ILSA, 20261019L)
        assertTrue(vm.journey().provasEnabled)
        vm.startNewJourney(GameMode.LOCAL_DUO, HeroId.RHEN, 20261019L)
        assertTrue("a dupla no mesmo aparelho também joga as Provas", vm.journey().provasEnabled)
        val atRuins = advanceTo(vm.adv(), 3)
        assertTrue(JourneyDirector.visibleOptions(atRuins).any { it.optionId == "opt_j4_selos" })
    }

    @Test fun theSwampIsSavedStepByStepResumesMidwayAndPaysTheRelicOnce() {
        val dir = folders.newFolder("swamp")
        val vm = savedJourneyAt(dir, 1)
        val hpBefore = vm.adv().rhenHp to vm.adv().ilsaHp
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j2_pantano")
        assertEquals(JourneyPhase.PUZZLE, vm.journey().phase)
        assertEquals(PuzzleKind.PANTANO, vm.journey().puzzle!!.kind)
        assertEquals("j_pantano", journeyNarrationClipId(vm.adv()))
        assertEquals("entrar na prova não custa Vida", hpBefore, vm.adv().rhenHp to vm.adv().ilsaHp)

        val snapshot = vm.currentPuzzle()!!
        val thorn = snapshot.cells.first { it.canBurn }
        val stone = snapshot.cells.first { it.type == br.com.ressonancia.core.puzzle.SwampCell.STONE }
        assertFalse("lance ilegal não muda nem salva nada", vm.puzzleMove(PuzzleMove.freeze(stone.row, stone.col)))
        assertTrue(vm.puzzleMove(PuzzleMove.burn(thorn.row, thorn.col)))
        assertEquals(1, vm.journey().puzzle!!.moves.size)
        assertTrue(vm.puzzleUndo())
        assertEquals(0, vm.journey().puzzle!!.moves.size)
        // The same move again after an undo is a new command (ids are sequential, never the move itself).
        assertTrue(vm.puzzleMove(PuzzleMove.burn(thorn.row, thorn.col)))
        assertEquals(1, vm.journey().puzzle!!.moves.size)

        // Resume mid-Prova: a new ViewModel on the same folder sees the same board.
        val resumed = vm(dir)
        resumed.continueSavedAdventure()
        assertEquals(AppScreen.ADVENTURE_SCENE, resumed.uiState.value.currentScreen)
        assertEquals(vm.journey().puzzle, resumed.journey().puzzle)
        assertEquals(vm.currentPuzzle()!!.cells, resumed.currentPuzzle()!!.cells)

        // Solve for the relic from the start of the layout, through the ViewModel.
        assertTrue(resumed.puzzleReset())
        val plan = SwampSolver.solve(PuzzleRules.swampBoard(resumed.journey().puzzle!!), SwampSolver.Goal.RELIC_AND_EXIT)!!
        plan.forEach { assertTrue("$it", resumed.puzzleMove(it)) }
        val solved = resumed.currentPuzzle()!!
        assertTrue(solved.canFinish)
        assertEquals(PuzzleOutcome.CROSSED_WITH_RELIC, solved.finishOutcome)
        val hint = resumed.puzzleHint()!!
        assertEquals(PuzzleHintAction.FINISH, hint.action)
        assertEquals("no solo, o parceiro do bot fala", HeroId.ILSA, hint.speaker)

        assertTrue(resumed.puzzleFinish(giveUp = false))
        val after = resumed.adv()
        assertEquals(JourneyPhase.LOAN_PICK, after.journey!!.phase)
        assertEquals(1, after.journey!!.perks.count { it == JourneyPerkId.LUZ_FATUA })
        assertEquals("atravessar não custa Vida", hpBefore, after.rhenHp to after.ilsaHp)
        assertEquals(PuzzleOutcome.CROSSED_WITH_RELIC, after.journey!!.provaResults.single().outcome)
        // Effects once: finishing again (or replaying a move) changes nothing.
        assertFalse(resumed.puzzleFinish(giveUp = false))
        assertFalse(resumed.puzzleMove(plan.first()))
        assertEquals(after, resumed.adv())
        val reloaded = vm(dir)
        assertEquals(JourneyPhase.LOAN_PICK, reloaded.journey().phase)
        assertEquals(after.journey!!.perks, reloaded.journey().perks)
    }

    @Test fun givingUpTheSwampCostsTheOldVidaLossAndGoesOn() {
        val vm = savedJourneyAt(folders.newFolder("giveup"), 1)
        val before = vm.adv()
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j2_pantano")
        assertTrue(vm.puzzleFinish(giveUp = true))
        val after = vm.adv()
        assertEquals(JourneyPhase.LOAN_PICK, after.journey!!.phase)
        assertEquals(before.rhenHp - before.rhenMaxHp * 15 / 100, after.rhenHp)
        assertEquals(PuzzleOutcome.GAVE_UP, after.journey!!.provaResults.single().outcome)
        assertFalse(JourneyPerkId.LUZ_FATUA in after.journey!!.perks)
    }

    @Test fun sealsOutOfTurnsWakeTheSentinelAndLeadToTheEliteFight() {
        val vm = savedJourneyAt(folders.newFolder("seals_fail"), 3)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j4_selos")
        assertEquals(PuzzleKind.SELOS, vm.journey().puzzle!!.kind)
        assertEquals("j_selos", journeyNarrationClipId(vm.adv()))
        var guard = 0
        while (vm.currentPuzzle()!!.turnsLeft > 0 && guard++ < 20) assertTrue(vm.puzzleMove(PuzzleMove.rotate(0, 1)))
        val out = vm.currentPuzzle()!!
        assertTrue(out.mustGiveUp)
        assertFalse(out.sealsAligned)
        assertEquals("a falha tem a sua própria fala", "j_selos_falha", journeyNarrationClipId(vm.adv()))
        assertFalse("sem giros, girar não faz nada", vm.puzzleMove(PuzzleMove.rotate(1, 1)))
        assertTrue(vm.puzzleFinish(giveUp = true))
        val after = vm.adv()
        assertEquals(JourneyPhase.DECK, after.journey!!.phase)
        assertTrue(EnemyKind.SENTINELA_ANCESTRAL in JourneyDirector.currentCombat(after)!!.enemies)
        assertEquals(PuzzleOutcome.SENTINEL_AWAKENED, after.journey!!.provaResults.single().outcome)
    }

    @Test fun followingThePartnerHintAlignsTheSealsWithoutAFight() {
        val vm = savedJourneyAt(folders.newFolder("seals_ok"), 3)
        val chargeBefore = vm.journey().kaelChargeDelta
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j4_selos")
        var guard = 0
        while (!vm.currentPuzzle()!!.sealsAligned && guard++ < 20) {
            val hint = vm.puzzleHint()!!
            assertEquals(PuzzleHintAction.MOVE, hint.action)
            assertTrue(vm.puzzleMove(hint.move!!))
        }
        val aligned = vm.currentPuzzle()!!
        assertTrue(aligned.sealsAligned)
        assertTrue(aligned.turnsUsed <= aligned.turnLimit)
        assertTrue(vm.puzzleFinish(giveUp = false))
        val after = vm.adv()
        assertEquals(PuzzleOutcome.SEALS_ALIGNED, after.journey!!.provaResults.single().outcome)
        assertEquals(chargeBefore - 1, after.journey!!.kaelChargeDelta)
        assertEquals(JourneyPhase.LOAN_PICK, after.journey!!.phase)
        assertNull(after.activeCombat)
    }
}
