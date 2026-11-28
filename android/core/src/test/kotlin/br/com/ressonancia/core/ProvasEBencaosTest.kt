package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.puzzle.PuzzleHintAction
import br.com.ressonancia.core.puzzle.PuzzleHints
import br.com.ressonancia.core.puzzle.PuzzleRules
import br.com.ressonancia.core.puzzle.SealsSolver
import br.com.ressonancia.core.puzzle.SwampBoard
import br.com.ressonancia.core.puzzle.SwampSolver
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** APK 0.5.0 (docs/provas-e-bencaos-0.5.md sections 2 and 3): Provas in the pure engine and the trigger blessings. */
class ProvasEBencaosTest {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private var n = 0
    private fun cid() = "pb_${n++}"

    // ---------------------------------------------------------------- helpers

    private fun newJourney(seed: Long, provas: Boolean, mode: GameMode = GameMode.SOLO_BOT) =
        AdventureEngine.createNewJourney("pb_$seed", "pbs_$seed", seed, mode, HeroId.RHEN, provasEnabled = provas)

    private fun commit(a: AdventureState, option: String) = AdventureEngine.commitChoice(a, option, cid())

    private fun win(a: AdventureState): AdventureState =
        AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = a.activeCombat!!.copy(phase = CombatPhase.VICTORY)), cid())

    /** Plays the rest of the act with default decisions; a Prova is solved by following the hints. */
    private fun finishAct(start: AdventureState): AdventureState {
        var a = start
        val act = a.journey!!.actIndex
        var guard = 0
        while (a.journey!!.actIndex == act && a.journey!!.phase != JourneyPhase.FINISHED && guard++ < 80) {
            val j = a.journey!!
            a = when (j.phase) {
                JourneyPhase.PUZZLE -> followHint(a)
                JourneyPhase.LOAN_PICK -> commit(a, JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code)
                JourneyPhase.MERCHANT -> commit(a, JourneyDirector.OPT_MERCHANT_DONE)
                JourneyPhase.DECK -> commit(a, JourneyDirector.OPT_DECK_CONFIRM)
                JourneyPhase.COMBAT -> win(a)
                JourneyPhase.PERK_PICK -> commit(a, JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first { it != JourneyPerkId.VIDA_MAXIMA }.code)
                else -> error("fase inesperada ${j.phase}")
            }
        }
        return a
    }

    private fun followHint(a: AdventureState): AdventureState {
        val hint = JourneyDirector.currentPuzzle(a, HeroId.ILSA)!!.hint!!
        return when (hint.action) {
            PuzzleHintAction.MOVE -> JourneyDirector.puzzleMove(a, hint.move!!, cid())
            PuzzleHintAction.FINISH -> JourneyDirector.puzzleFinish(a, giveUp = false, commandId = cid())
            else -> JourneyDirector.puzzleFinish(a, giveUp = true, commandId = cid())
        }
    }

    /** Act 2 of a journey with Provas, the swamp Prova open. */
    private fun atSwamp(seed: Long): AdventureState {
        val a = commit(finishAct(commit(newJourney(seed, provas = true), "opt_j1_vila")), "opt_j2_pantano")
        assertEquals(JourneyPhase.PUZZLE, a.journey!!.phase)
        return a
    }

    /** Act 4 of a journey with Provas, the seals Prova open. */
    private fun atSeals(seed: Long): AdventureState {
        var a = newJourney(seed, provas = true)
        for (o in listOf("opt_j1_vila", "opt_j2_caravana", "opt_j3_descansar")) a = finishAct(commit(a, o))
        a = commit(a, "opt_j4_selos")
        assertEquals(JourneyPhase.PUZZLE, a.journey!!.phase)
        return a
    }

    private fun withLayout(a: AdventureState, layoutId: String): AdventureState {
        val j = a.journey!!
        return a.copy(journey = j.copy(puzzle = j.puzzle!!.copy(layoutId = layoutId, moves = emptyList())))
    }

    private fun play(a: AdventureState, moves: List<PuzzleMove>) = moves.fold(a) { acc, m -> JourneyDirector.puzzleMove(acc, m, cid()) }

    // ---------------------------------------------------------------- swamp layouts (exhaustive search)

    @Test fun everySwampLayoutHasExitAndRelicSolutionsAndTheNaiveOrderFails() {
        assertEquals(3, PuzzleCatalogue.swampLayouts.size)
        // Etapa 4 (B4.6): a Prova do Circuito de Voltéria tem as mesmas garantias em outros tabuleiros.
        assertEquals(3, PuzzleCatalogue.circuitLayouts.size)
        for ((swamp, circuit) in PuzzleCatalogue.swampLayouts.zip(PuzzleCatalogue.circuitLayouts)) assertTrue(circuit.id, swamp.rows != circuit.rows)
        for (layout in PuzzleCatalogue.swampLayouts + PuzzleCatalogue.circuitLayouts) {
            val start = SwampBoard.from(layout)
            assertEquals(5, start.cols); assertEquals(6, start.rows)
            assertEquals("${layout.id}: Partida no topo", 0, start.start.row)
            assertEquals("${layout.id}: Saída embaixo", 5, start.exit.row)
            assertFalse("${layout.id} não começa resolvido", start.pathExists)
            val boards = SwampSolver.reachableBoards(start)
            assertTrue("${layout.id}: a Saída tem solução", boards.any { it.pathExists })
            val relicBoards = boards.filter { it.pathExists && it.relicConnected }
            assertTrue("${layout.id}: a Relíquia tem solução", relicBoards.isNotEmpty())
            val total = layout.iceCharges + layout.emberCharges
            // The relic solution uses every charge (no relic board has a charge left).
            assertTrue("${layout.id}: a relíquia exige todas as cargas", relicBoards.all { it.iceLeft == 0 && it.emberLeft == 0 })
            assertEquals(total, SwampSolver.minMoves(start, SwampSolver.Goal.RELIC_AND_EXIT))
            // Naive order (every freeze first, then every burn) never reaches relic + exit, whatever moves are picked.
            val waters = (0 until start.rows).flatMap { r -> (0 until start.cols).map { c -> GridPosLike(r, c) } }.filter { start.cell(it.r, it.c) == br.com.ressonancia.core.puzzle.SwampCell.WATER }
            val thorns = (0 until start.rows).flatMap { r -> (0 until start.cols).map { c -> GridPosLike(r, c) } }.filter { start.cell(it.r, it.c) == br.com.ressonancia.core.puzzle.SwampCell.THORN }
            for (fs in subsets(waters, layout.iceCharges)) for (bs in subsets(thorns, layout.emberCharges)) {
                var b = start
                for (f in fs) b = b.apply(PuzzleMove.freeze(f.r, f.c))!!
                for (t in bs) b = b.apply(PuzzleMove.burn(t.r, t.c))!!
                assertFalse("${layout.id}: a ordem ingênua congelar->queimar não deveria pegar a relíquia ($fs, $bs)", b.pathExists && b.relicConnected)
            }
            // ... and the right order with the same moves works (burn first, then freeze) for the BFS solution.
            val sol = SwampSolver.solve(start, SwampSolver.Goal.RELIC_AND_EXIT)!!
            var ordered = start
            for (m in sol.sortedBy { if (it.kind == PuzzleMoveKind.BURN) 0 else 1 }) ordered = ordered.apply(m)!!
            assertTrue("${layout.id}: queimar antes de congelar resolve", ordered.pathExists && ordered.relicConnected)
        }
    }

    private data class GridPosLike(val r: Int, val c: Int)

    private fun <T> subsets(items: List<T>, maxSize: Int): List<List<T>> {
        val out = mutableListOf<List<T>>(emptyList())
        for (x in items) out += out.filter { it.size < maxSize }.map { it + x }
        return out
    }

    @Test fun burningAThornMeltsOnlyTheOrthogonallyAdjacentIce() {
        val layout = PuzzleCatalogue.swampLayout("pantano_a")
        var b = SwampBoard.from(layout)
        b = b.apply(PuzzleMove.freeze(1, 2))!!
        b = b.apply(PuzzleMove.freeze(2, 3))!!
        b = b.apply(PuzzleMove.freeze(4, 3))!!
        assertEquals(0, b.iceLeft)
        assertNull("sem carga de Gelo", b.apply(PuzzleMove.freeze(3, 1)))
        b = b.apply(PuzzleMove.burn(2, 2))!!
        assertEquals(br.com.ressonancia.core.puzzle.SwampCell.WATER, b.cell(1, 2))
        assertEquals(br.com.ressonancia.core.puzzle.SwampCell.WATER, b.cell(2, 3))
        assertEquals("gelo longe da brasa fica", br.com.ressonancia.core.puzzle.SwampCell.ICE, b.cell(4, 3))
        assertNull("lama nunca muda", b.apply(PuzzleMove.burn(0, 0)))
        assertNull("não se queima cinza", b.apply(PuzzleMove.burn(2, 2)))
    }

    // ---------------------------------------------------------------- seals

    @Test fun sealLayoutsHaveOptimal4to6AndTheLimitIsOptimalPlus2() {
        assertEquals(3, PuzzleCatalogue.sealsLayouts.size)
        assertEquals(3, PuzzleCatalogue.antennaLayouts.size)
        // Etapa 4 (B4.6): as Antenas de Voltéria começam em outras posições, com os mesmos ótimos 4, 5 e 6.
        assertEquals(PuzzleCatalogue.sealsLayouts.map { SealsSolver.distance(it.offsets) }, PuzzleCatalogue.antennaLayouts.map { SealsSolver.distance(it.offsets) })
        assertTrue(PuzzleCatalogue.antennaLayouts.map { it.offsets }.none { it in PuzzleCatalogue.sealsLayouts.map { s -> s.offsets } })
        val allSeals = PuzzleCatalogue.sealsLayouts + PuzzleCatalogue.antennaLayouts
        val optimals = allSeals.map { SealsSolver.distance(it.offsets) }
        for ((layout, opt) in allSeals.zip(optimals)) {
            assertTrue("${layout.id}: ótimo $opt em 4..6", opt in 4..6)
            val board = PuzzleRules.sealsBoard(PuzzleRules.start(PuzzleKind.SELOS, layout.id, 3))
            assertEquals(opt, board.optimalTurns)
            assertEquals(opt + PuzzleCatalogue.SEALS_TURN_SLACK, board.turnLimit)
        }
        // Unimodular gears: every one of the 216 configurations is solvable.
        for (o in 0 until 6) for (m in 0 until 6) for (i in 0 until 6) assertTrue(SealsSolver.distance(listOf(o, m, i)) >= 0)
        // The gear vectors of the spec, both directions.
        assertEquals(listOf(1, 5, 0), SealsSolver.rotate(listOf(0, 0, 0), 0, 1))
        assertEquals(listOf(5, 1, 5), SealsSolver.rotate(listOf(0, 0, 0), 1, 1))
        assertEquals(listOf(0, 5, 1), SealsSolver.rotate(listOf(0, 0, 0), 2, 1))
        assertEquals(listOf(5, 1, 0), SealsSolver.rotate(listOf(0, 0, 0), 0, -1))
    }

    @Test fun sealHintsSolveEveryLayoutInTheOptimalNumberOfTurns() {
        for (layout in PuzzleCatalogue.sealsLayouts + PuzzleCatalogue.antennaLayouts) {
            var s = PuzzleRules.start(PuzzleKind.SELOS, layout.id, 3)
            var turns = 0
            while (!PuzzleRules.isSolved(s)) {
                val h = PuzzleHints.bestMove(s, HeroId.RHEN)!!
                assertEquals(PuzzleHintAction.MOVE, h.action)
                assertTrue(h.sentencePt, h.sentencePt.contains("anel"))
                s = PuzzleRules.apply(s, h.move!!)
                turns++
            }
            assertEquals(layout.id, SealsSolver.distance(layout.offsets), turns)
            assertEquals(PuzzleOutcome.SEALS_ALIGNED, PuzzleRules.outcomeFor(s, giveUp = false))
            assertEquals(PuzzleHintAction.FINISH, PuzzleHints.bestMove(s, HeroId.ILSA)!!.action)
            assertEquals("selos alinhados não giram mais", s, PuzzleRules.apply(s, PuzzleMove.rotate(0, 1)))
        }
    }

    @Test fun sealsHaveNoUndoAndRunOutOfTurns() {
        val layout = PuzzleCatalogue.sealsLayouts.first()
        var s = PuzzleRules.start(PuzzleKind.SELOS, layout.id, 3)
        val limit = PuzzleRules.sealsBoard(s).turnLimit
        s = PuzzleRules.apply(s, PuzzleMove.rotate(1, 1))
        assertFalse(PuzzleRules.canUndo(s))
        assertEquals(s, PuzzleRules.undo(s))
        assertEquals(s, PuzzleRules.reset(s))
        assertNull("ainda há giros: não termina sem desistir", PuzzleRules.outcomeFor(s, giveUp = false))
        // Burn the turns going back and forth on one ring (never aligned).
        while (PuzzleRules.sealsBoard(s).turnsLeft > 0) {
            val next = PuzzleRules.apply(s, PuzzleMove.rotate(1, if (s.moves.size % 2 == 0) 1 else -1))
            if (PuzzleRules.isSolved(next)) break
            s = next
        }
        if (!PuzzleRules.isSolved(s)) {
            assertEquals(limit, s.moves.size)
            assertEquals(s, PuzzleRules.apply(s, PuzzleMove.rotate(0, 1)))
            assertEquals(PuzzleOutcome.SENTINEL_AWAKENED, PuzzleRules.outcomeFor(s, giveUp = false))
        }
        assertNull("giro inválido", PuzzleRules.sealsBoard(PuzzleRules.start(PuzzleKind.SELOS, layout.id, 3)).apply(PuzzleMove.rotate(3, 1)))
        assertNull("passo 2 inválido", PuzzleRules.sealsBoard(PuzzleRules.start(PuzzleKind.SELOS, layout.id, 3)).apply(PuzzleMove.rotate(0, 2)))
    }

    // ---------------------------------------------------------------- hints

    @Test fun swampHintsReachRelicAndExitOnEveryLayout() {
        for (layout in PuzzleCatalogue.swampLayouts + PuzzleCatalogue.circuitLayouts) {
            var s = PuzzleRules.start(PuzzleKind.PANTANO, layout.id, 1)
            var guard = 0
            while (guard++ < 20) {
                val h = PuzzleHints.bestMove(s, HeroId.ILSA)!!
                if (h.action == PuzzleHintAction.FINISH) break
                assertEquals("${layout.id}: ${h.sentencePt}", PuzzleHintAction.MOVE, h.action)
                assertTrue(h.score in 0.0..1.0)
                s = PuzzleRules.apply(s, h.move!!)
            }
            assertEquals(layout.id, PuzzleOutcome.CROSSED_WITH_RELIC, PuzzleRules.outcomeFor(s, giveUp = false))
            assertEquals(layout.iceCharges + layout.emberCharges, s.moves.size)
        }
        // The first hint of layout A is to burn (Rhen), not to freeze next to the thorn, and its sentence says why.
        val first = PuzzleHints.bestMove(PuzzleRules.start(PuzzleKind.PANTANO, "pantano_a", 1), HeroId.ILSA)!!
        assertEquals(PuzzleMoveKind.BURN, first.move!!.kind)
        assertTrue(first.sentencePt, first.sentencePt.startsWith("Rhen, queime"))
        assertTrue(first.sentencePt, first.sentencePt.contains("vapor"))
        // Actor-voiced (duo): the hero whose power the move uses speaks in the first person.
        val voiced = PuzzleHints.bestMove(PuzzleRules.start(PuzzleKind.PANTANO, "pantano_a", 1), null)!!
        assertEquals(HeroId.RHEN, voiced.speaker)
        assertTrue(voiced.sentencePt, voiced.sentencePt.startsWith("Deixa comigo"))
    }

    @Test fun swampHintSuggestsUndoWhenTheExitIsLost() {
        // Layout A: freezing the water under the start and then burning next to it melts it, and spends the ice the exit needs.
        var s = PuzzleRules.start(PuzzleKind.PANTANO, "pantano_a", 1)
        for (m in listOf(PuzzleMove.freeze(1, 2), PuzzleMove.freeze(2, 3), PuzzleMove.burn(2, 2))) s = PuzzleRules.apply(s, m)
        val h = PuzzleHints.bestMove(s, HeroId.RHEN)!!
        assertEquals(PuzzleHintAction.UNDO, h.action)
        assertFalse(SwampSolver.minMoves(PuzzleRules.swampBoard(s), SwampSolver.Goal.EXIT) != null)
    }

    // ---------------------------------------------------------------- undo / reset / resume

    @Test fun undoAndResetAreExactAndResumeMidPuzzleIsIdentical() {
        val a0 = withLayout(atSwamp(11L), "pantano_c")
        val sol = SwampSolver.solve(PuzzleRules.swampBoard(a0.journey!!.puzzle!!), SwampSolver.Goal.RELIC_AND_EXIT)!!
        val a1 = play(a0, sol.take(1))
        val a2 = play(a1, sol.drop(1).take(2))
        val undone = JourneyDirector.puzzleUndo(JourneyDirector.puzzleUndo(a2, cid()), cid())
        assertEquals(a1.journey!!.puzzle, undone.journey!!.puzzle)
        assertEquals(JourneyDirector.currentPuzzle(a1)!!.cells, JourneyDirector.currentPuzzle(undone)!!.cells)
        val reset = JourneyDirector.puzzleReset(a2, cid())
        assertEquals(a0.journey!!.puzzle, reset.journey!!.puzzle)
        assertEquals(JourneyDirector.currentPuzzle(a0), JourneyDirector.currentPuzzle(reset))
        // Same command id: applied once.
        val once = JourneyDirector.puzzleMove(a0, sol[0], "same")
        assertEquals(once, JourneyDirector.puzzleMove(once, sol[1], "same"))
        // Save -> load in the middle of the Prova: the same board, charges and hint.
        val text = json.encodeToString(AdventureState.serializer(), a2)
        val loaded = json.decodeFromString(AdventureState.serializer(), text)
        assertEquals(a2, loaded)
        assertEquals(JourneyDirector.currentPuzzle(a2), JourneyDirector.currentPuzzle(loaded))
        assertEquals(JourneyPhase.PUZZLE, loaded.journey!!.phase)
        val finished = JourneyDirector.puzzleFinish(play(loaded, sol.drop(3)), giveUp = false, commandId = cid())
        assertEquals(PuzzleOutcome.CROSSED_WITH_RELIC, finished.journey!!.provaResults.single().outcome)
    }

    // ---------------------------------------------------------------- outcomes (applied once)

    @Test fun crossingTheSwampCostsNoVidaAndOpensTheLoanOnce() {
        val a0 = withLayout(atSwamp(3L), "pantano_c")
        val hp = a0.rhenHp to a0.ilsaHp
        assertNull("sem caminho: não atravessa", JourneyDirector.puzzleFinish(a0, giveUp = false).journey!!.puzzle!!.outcome)
        // the cheap left route: crosses without the relic
        val left = listOf(PuzzleMove.freeze(1, 2), PuzzleMove.freeze(2, 1), PuzzleMove.burn(4, 2), PuzzleMove.freeze(4, 1))
        val crossed = play(a0, left)
        assertTrue(JourneyDirector.currentPuzzle(crossed)!!.canFinish)
        val done = JourneyDirector.puzzleFinish(crossed, giveUp = false, commandId = "fin")
        assertEquals(JourneyPhase.LOAN_PICK, done.journey!!.phase)
        assertEquals(hp, done.rhenHp to done.ilsaHp)
        assertFalse(JourneyPerkId.LUZ_FATUA in done.journey!!.perks)
        assertEquals(PuzzleOutcome.CROSSED, done.journey!!.puzzle!!.outcome)
        assertEquals(done, JourneyDirector.puzzleFinish(done, giveUp = false, commandId = "fin"))
        assertEquals(done, JourneyDirector.puzzleFinish(done, giveUp = true, commandId = "outro"))
        assertEquals(done, JourneyDirector.puzzleMove(done, PuzzleMove.freeze(1, 3)))
        assertEquals(setOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.NEVASCA_FINA), done.journey!!.pendingLoanCandidates.toSet())
        // the act goes on as before: loan, level up, blessing
        val next = finishAct(done)
        assertEquals(2, next.journey!!.actIndex)
        assertNull("a prova some no ato seguinte", next.journey!!.puzzle)
        assertEquals(1, next.journey!!.provaResults.size)
    }

    @Test fun theRelicGrantsLuzFatuaWhichIsNeverOffered() {
        val a0 = withLayout(atSwamp(5L), "pantano_b")
        val sol = SwampSolver.solve(PuzzleRules.swampBoard(a0.journey!!.puzzle!!), SwampSolver.Goal.RELIC_AND_EXIT)!!
        val ready = play(a0, sol)
        val snap = JourneyDirector.currentPuzzle(ready)!!
        assertEquals(PuzzleOutcome.CROSSED_WITH_RELIC, snap.finishOutcome)
        assertTrue(snap.relicReachable)
        val done = JourneyDirector.puzzleFinish(ready, giveUp = false)
        assertTrue(JourneyPerkId.LUZ_FATUA in done.journey!!.perks)
        assertEquals(1, done.journey!!.perks.count { it == JourneyPerkId.LUZ_FATUA })
        val later = finishAct(done)
        assertEquals("uma bênção por ato vencido, mais a relíquia", 2, later.journey!!.perks.count { it.offered }); assertTrue(JourneyPerkId.LUZ_FATUA in later.journey!!.perks)
        // never in a level-up offer, whatever the seed
        for (seed in 1L..300L) for (act in 0..3) assertFalse(JourneyPerkId.LUZ_FATUA in JourneyBalance.offerPerks(seed, act, emptyList()))
        assertTrue(JourneyBalance.perk(JourneyPerkId.LUZ_FATUA).relic)
        assertEquals("luz_fatua", JourneyPerkId.LUZ_FATUA.code)
    }

    @Test fun givingUpTheSwampIsThe030VidaLoss() {
        val a0 = atSwamp(7L)
        val done = JourneyDirector.puzzleFinish(a0, giveUp = true, commandId = "desisto")
        val pct = JourneyBalance.SWAMP_HP_LOSS_PCT
        assertEquals(maxOf(1, a0.rhenHp - a0.rhenMaxHp * pct / 100), done.rhenHp)
        assertEquals(maxOf(1, a0.ilsaHp - a0.ilsaMaxHp * pct / 100), done.ilsaHp)
        assertEquals(JourneyPhase.LOAN_PICK, done.journey!!.phase)
        assertEquals(PuzzleOutcome.GAVE_UP, done.journey!!.puzzle!!.outcome)
        assertEquals("aplicado uma vez", done, JourneyDirector.puzzleFinish(done, giveUp = true, commandId = "desisto2"))
    }

    @Test fun alignedSealsSkipTheFightLowerKaelsChargeAndLendTheRuinTechnique() {
        val a0 = atSeals(9L)
        val rewardsBefore = a0.journey!!.rewardEvents
        var a = a0
        while (!JourneyDirector.currentPuzzle(a)!!.sealsAligned) a = JourneyDirector.puzzleMove(a, JourneyDirector.currentPuzzle(a)!!.hint!!.move!!, cid())
        val done = JourneyDirector.puzzleFinish(a, giveUp = false, commandId = "selos")
        assertEquals(JourneyPhase.LOAN_PICK, done.journey!!.phase)
        assertEquals(setOf(CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL), done.journey!!.pendingLoanCandidates.toSet())
        assertEquals(a0.journey!!.kaelChargeDelta + PuzzleCatalogue.SEALS_KAEL_CHARGE_DELTA, done.journey!!.kaelChargeDelta)
        assertEquals(done, JourneyDirector.puzzleFinish(done, giveUp = false, commandId = "selos_de_novo"))
        val next = finishAct(done)
        assertEquals(4, next.journey!!.actIndex)
        assertTrue("sem luta, sem Diamantes da elite", next.journey!!.rewardEvents.none { it.kind == VictoryRewardKind.ELITE })
        assertEquals(rewardsBefore, next.journey!!.rewardEvents)
        assertTrue(next.combatSummaries.size == a0.combatSummaries.size)
        assertEquals(0, JourneyDirector.kaelOpeningCharge(next.journey!!))
    }

    @Test fun outOfTurnsWakesTheSentinelaEliteFightWithoutLoan() {
        val a0 = atSeals(13L)
        val gaveUp = JourneyDirector.puzzleFinish(a0, giveUp = true, commandId = "chega")
        assertEquals(PuzzleOutcome.SENTINEL_AWAKENED, gaveUp.journey!!.puzzle!!.outcome)
        assertEquals(JourneyPhase.DECK, gaveUp.journey!!.phase)
        assertTrue(gaveUp.journey!!.pendingLoanCandidates.isEmpty())
        val fight = JourneyDirector.currentCombat(gaveUp)!!
        assertEquals("sentinela", fight.combatKey)
        assertEquals(listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), fight.enemies)
        assertEquals(VictoryRewardKind.ELITE, fight.reward)
        assertEquals(a0.journey!!.kaelChargeDelta, gaveUp.journey!!.kaelChargeDelta)
        val inFight = commit(gaveUp, JourneyDirector.OPT_DECK_CONFIRM)
        assertEquals(JourneyPhase.COMBAT, inFight.journey!!.phase)
        assertEquals(listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), inFight.activeCombat!!.enemies.map { it.kind })
        val after = win(inFight)
        assertEquals(1, after.journey!!.rewardEvents.count { it.kind == VictoryRewardKind.ELITE })
        assertTrue(after.journey!!.loaned.values.flatten().none { it == CardAbilityId.BRADO_RUBRO || it == CardAbilityId.LANCA_DE_CRISTAL })
        assertEquals(JourneyPhase.PERK_PICK, after.journey!!.phase)
        // exhausting the turns also ends in the fight
        var b = atSeals(13L)
        val limit = JourneyDirector.currentPuzzle(b)!!.turnLimit
        var k = 0
        while (JourneyDirector.currentPuzzle(b)!!.turnsLeft > 0 && k < 50) {
            val next = JourneyDirector.puzzleMove(b, PuzzleMove.rotate(2, if (k % 2 == 0) 1 else -1), cid())
            if (JourneyDirector.currentPuzzle(next)!!.sealsAligned) break
            b = next; k++
        }
        val snap = JourneyDirector.currentPuzzle(b)!!
        if (!snap.sealsAligned) {
            assertEquals(limit, snap.turnsUsed)
            assertTrue(snap.mustGiveUp)
            assertFalse(snap.canFinish)
            val woke = JourneyDirector.puzzleFinish(b, giveUp = false)
            assertEquals(PuzzleOutcome.SENTINEL_AWAKENED, woke.journey!!.puzzle!!.outcome)
            assertEquals(JourneyPhase.DECK, woke.journey!!.phase)
        }
    }

    // ---------------------------------------------------------------- remote compatibility (provasEnabled = false)

    @Test fun withoutProvasTheJourneyIsExactlyThe030One() {
        val a = newJourney(21L, provas = false)
        // no new keys in the save
        val saved = json.encodeToString(AdventureState.serializer(), a)
        for (key in listOf("provasEnabled", "puzzle", "provaResults", "lastStandSpent")) assertFalse(key, saved.contains("\"$key\""))
        // act 2: the swamp is the 0.3.0 HP loss + loan, with the 0.3.0 text
        var b = finishAct(commit(a, "opt_j1_vila"))
        val scene = AdventureEngine.currentValidatedScene(b)
        assertEquals(listOf("opt_j2_caravana", "opt_j2_pantano"), scene.options.map { it.optionId })
        val r = b.rhenMaxHp * 15 / 100
        val i = b.ilsaMaxHp * 15 / 100
        assertEquals(
            "Sem luta · Cada herói perde 15% da Vida máx. (Rhen -$r, Ilsa -$i; nunca abaixo de 1) · Empresta 1 carta à escolha entre 2 (Lâmina Ascendente ou Nevasca Fina) até o fim da jornada.",
            scene.options[1].mechanicalConsequencePt
        )
        val swamp = commit(b, "opt_j2_pantano")
        assertEquals(JourneyPhase.LOAN_PICK, swamp.journey!!.phase)
        assertEquals(maxOf(1, b.rhenHp - r), swamp.rhenHp)
        assertNull(swamp.journey!!.puzzle)
        // act 4: only the two 0.3.0 options; "Decifrar os selos" is refused
        for (o in listOf("opt_j2_caravana", "opt_j3_descansar")) b = finishAct(commit(b, o))
        assertEquals(listOf("opt_j4_sentinela", "opt_j4_ravinas"), AdventureEngine.currentValidatedScene(b).options.map { it.optionId })
        assertEquals(b, commit(b, "opt_j4_selos"))
        assertEquals(listOf("opt_j4_sentinela", "opt_j4_ravinas"), JourneyDirector.visibleOptions(b).map { it.optionId })
        // a fight without trigger blessings keeps the 0.3.0 combat shape
        val fight = commit(b, "opt_j4_ravinas")
        val fightJson = json.encodeToString(AdventureState.serializer(), commit(fight, JourneyDirector.OPT_DECK_CONFIRM))
        assertFalse(fightJson.contains("perkTriggers"))
        assertFalse(fightJson.contains("controlIsFreeze"))
        // the server's journey view decodes to a state without Provas
        assertFalse(br.com.ressonancia.core.remote.RemoteJourneyView(definitionId = JourneyCatalogue.WORLD1_ID, actIndex = 3, level = 4, phase = JourneyPhase.SCENE).toJourneyState().provasEnabled)
    }

    @Test fun withProvasTheOptionsShowTheirStakesBeforeConfirmation() {
        var a = newJourney(17L, provas = true)
        a = finishAct(commit(a, "opt_j1_vila"))
        val swamp = AdventureEngine.currentValidatedScene(a).options.first { it.optionId == "opt_j2_pantano" }.mechanicalConsequencePt
        val layout = PuzzleCatalogue.swampLayout(PuzzleCatalogue.pickLayoutId(PuzzleKind.PANTANO, a.seed, 1))
        for (part in listOf("Prova", "${layout.iceCharges} cargas de Gelo", "${layout.emberCharges} cargas de Brasa", "ninguém perde Vida", "Luz-fátua", "Desistir", "15%"))
            assertTrue("\"$part\" em: $swamp", swamp.contains(part))
        for (o in listOf("opt_j2_caravana", "opt_j3_descansar")) a = finishAct(commit(a, o))
        val options = AdventureEngine.currentValidatedScene(a).options
        assertEquals(listOf("opt_j4_sentinela", "opt_j4_ravinas", "opt_j4_selos"), options.map { it.optionId })
        val selos = options.last()
        assertEquals("Decifrar os selos", selos.labelPt)
        val sealsLayout = PuzzleCatalogue.sealsLayout(PuzzleCatalogue.pickLayoutId(PuzzleKind.SELOS, a.seed, 3))
        val limit = SealsSolver.distance(sealsLayout.offsets) + PuzzleCatalogue.SEALS_TURN_SLACK
        for (part in listOf("até $limit giros", "sem desfazer", "sem luta", "1 de Carga a menos", "Brado Rubro", "Sentinela Ancestral", "${CollectionCatalogue.rewardFor(VictoryRewardKind.ELITE)} Diamantes", "sem carta emprestada"))
            assertTrue("\"$part\" em: ${selos.mechanicalConsequencePt}", selos.mechanicalConsequencePt.contains(part))
        // The 0.3.0 options keep their text.
        val ref = newJourney(17L, provas = false)
        var r = finishAct(commit(ref, "opt_j1_vila"))
        for (o in listOf("opt_j2_caravana", "opt_j3_descansar")) r = finishAct(commit(r, o))
        assertEquals(AdventureEngine.currentValidatedScene(r).options, options.take(2))
    }

    @Test fun layoutPickIsDeterministicAndCoversEveryLayout() {
        for (kind in PuzzleKind.entries) {
            val picks = (1L..60L).map { PuzzleCatalogue.pickLayoutId(kind, it, if (kind == PuzzleKind.PANTANO) 1 else 3) }
            assertEquals(PuzzleCatalogue.layoutIds(kind).toSet(), picks.toSet())
            assertEquals(picks, (1L..60L).map { PuzzleCatalogue.pickLayoutId(kind, it, if (kind == PuzzleKind.PANTANO) 1 else 3) })
        }
    }

    @Test fun offlineJourneysWithProvasPlayEndToEndAndSurviveSaveLoadEverywhere() {
        val scenario = JourneyPlaytestHarness.Scenario(Profile.BOT to Profile.BOT, GameMode.SOLO_BOT)
        var swamp = 0
        var seals = 0
        for (seed in 1L..12L) {
            val r = JourneyPlaytestHarness.runJourney(seed, scenario, roundTrip = seed % 3 == 0L, provas = true)
            assertTrue("seed $seed: ${r.violations}", r.violations.isEmpty())
            assertTrue(r.completed)
            swamp += r.finalAdventure.journey!!.provaResults.count { it.kind == PuzzleKind.PANTANO }
            seals += r.finalAdventure.journey!!.provaResults.count { it.kind == PuzzleKind.SELOS }
            // determinism
            assertEquals(r.digest, JourneyPlaytestHarness.runJourney(seed, scenario, provas = true).digest)
        }
        assertTrue("o pântano foi jogado ($swamp)", swamp > 0)
        assertTrue("os selos foram jogados ($seals)", seals > 0)
    }

    // ---------------------------------------------------------------- trigger blessings in the engine

    /** A fight of act 2 (3 wolves) with [perks]; enemies get a big Vida so nothing dies. */
    private fun fightWith(perks: List<JourneyPerkId>, seed: Long): CombatState {
        var a = finishAct(commit(newJourney(seed, provas = true), "opt_j1_vila"))
        a = commit(a, "opt_j2_caravana")
        a = a.copy(journey = a.journey!!.copy(perks = perks))
        val c = commit(a, JourneyDirector.OPT_DECK_CONFIRM).activeCombat!!
        return c.copy(enemies = c.enemies.map { it.copy(hp = 900, maxHp = 900, guard = 0) })
    }

    private fun damageStack(state: CombatState, hero: HeroId, attackOnly: Boolean = false): HandStack? {
        val cfg = RulesetCatalogue.configFor(state)
        return state.hero(hero).hand.firstOrNull {
            !it.inTransit && it.cardType != CardType.BRIDGE && (!attackOnly || it.cardType == CardType.ATTACK) &&
                RulesetCatalogue.cardDefinition(it.abilityId, cfg).spec(it.rank).let { s -> s.baseDamage > 0 && !s.hitsAllEnemies && s.secondaryEnemyDamage == 0 }
        }
    }

    private fun play(hero: HeroId, stack: HandStack, target: EnemyCombatState, slot: Int = 0): HeroTurnPlan {
        val actions = MutableList(3) { PlannedAction.pass() }
        actions[slot] = PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(target.instanceId))
        return HeroTurnPlan(hero, paidActions = actions, isConfirmed = true)
    }

    private fun calm(state: CombatState) = state.copy(enemies = state.enemies.map { it.copy(isControlledThisTurn = true) })

    @Test fun brasaRancorosaArmsOnVidaLostAndPaysRhensNextAttackOnce() {
        // arming: an enemy bite on Rhen (Vida lost) arms it; Guard absorbing everything does not
        val base = fightWith(listOf(JourneyPerkId.DANO_RHEN), 4L)
        val bite = EnemyIntention("t_bite", "Mordida", targetRule = IntentionTargetRule.HIGHEST_HP, damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 10)))
        val oneWolf = base.copy(enemies = base.enemies.mapIndexed { i, e -> if (i == 0) e.copy(currentIntention = bite) else e.copy(isControlledThisTurn = true) })
        val armed = EnemyRules.resolveEnemyActions(oneWolf, mutableListOf())
        assertTrue(armed.perkTriggers.grudgeArmed)
        val guarded = EnemyRules.resolveEnemyActions(oneWolf.updateHero(HeroId.RHEN) { it.copy(guard = 50) }, mutableListOf())
        assertFalse(guarded.perkTriggers.grudgeArmed)
        val withoutPerk = fightWith(emptyList(), 4L)
        val noPerk = EnemyRules.resolveEnemyActions(withoutPerk.copy(enemies = withoutPerk.enemies.mapIndexed { i, e -> if (i == 0) e.copy(currentIntention = bite) else e.copy(isControlledThisTurn = true) }), mutableListOf())
        assertEquals(PerkTriggerState(), noPerk.perkTriggers)
        // paying: Rhen's next Attack card, preview == resolution, consumed once, event emitted
        var checked = 0
        for (seed in 1L..15L) {
            val s0 = calm(fightWith(listOf(JourneyPerkId.DANO_RHEN), seed)).copy(perkTriggers = PerkTriggerState(grudgeArmed = true))
            val stack = damageStack(s0, HeroId.RHEN, attackOnly = true) ?: continue
            val target = s0.enemies.first()
            val plan = play(HeroId.RHEN, stack, target)
            val preview = GameEngine.preview(s0, plan).actionPreviews.first { it.slotLabel == "1" }
            assertTrue(preview.modifierBreakdownPt.toString(), preview.modifierBreakdownPt.any { it.startsWith("Brasa Rancorosa") })
            val res = GameEngine.resolveTurn(s0, plan, HeroTurnPlan(HeroId.ILSA, isConfirmed = true), "br_$seed")
            val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.RHEN }
            assertEquals(preview.predictedDamage, hit.receivedDamage)
            val noBonus = DamageAndEffectsRules.computeHeroHitAgainstEnemy(s0.copy(perkTriggers = PerkTriggerState()), HeroId.RHEN, target,
                RulesetCatalogue.cardDefinition(stack.abilityId, RulesetCatalogue.configFor(s0)).spec(stack.rank).baseDamage, true, false,
                RulesetCatalogue.cardDefinition(stack.abilityId, RulesetCatalogue.configFor(s0)).spec(stack.rank).removesGuardBeforeHit)
            assertTrue("o bônus aumenta o dano", hit.receivedDamage > noBonus.receivedDamage)
            val triggered = res.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().filter { it.perkId == JourneyPerkId.DANO_RHEN }
            assertEquals(1, triggered.size)
            assertEquals("Brasa Rancorosa", triggered.single().perkNamePt)
            assertFalse("consumida", res.nextState.perkTriggers.grudgeArmed)
            checked++
        }
        assertTrue(checked >= 5)
    }

    @Test fun olharDoInvernoPaysIlsaOnFrozenTargetsOnly() {
        var checked = 0
        for (seed in 1L..15L) {
            val s = fightWith(listOf(JourneyPerkId.DANO_ILSA), seed)
            val stack = damageStack(s, HeroId.ILSA) ?: continue
            val target = s.enemies.first()
            // Congelar through the engine marks the control as a freeze (only with the blessing); Atordoar does not.
            val (frozenState, ok) = DamageAndEffectsRules.applyControlToEnemy(s, target.instanceId, false, "Congelar", mutableListOf(), isFreeze = true)
            assertTrue(ok)
            assertTrue(frozenState.enemies.first().isFrozen)
            val (stunned, _) = DamageAndEffectsRules.applyControlToEnemy(s, target.instanceId, false, "Atordoar", mutableListOf())
            assertFalse(stunned.enemies.first().isFrozen)
            val calmFrozen = frozenState.copy(enemies = frozenState.enemies.map { it.copy(isControlledThisTurn = true) })
            val plan = play(HeroId.ILSA, stack, target)
            val preview = GameEngine.preview(calmFrozen, plan).actionPreviews.first { it.slotLabel == "1" }
            val res = GameEngine.resolveTurn(calmFrozen, HeroTurnPlan(HeroId.RHEN, isConfirmed = true), plan, "oi_$seed")
            val hit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.ILSA }
            assertEquals(preview.predictedDamage, hit.receivedDamage)
            assertTrue(preview.modifierBreakdownPt.any { it.startsWith("Olhar do Inverno +${JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT}%") })
            assertEquals(1, res.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().count { it.perkId == JourneyPerkId.DANO_ILSA && it.targetEnemyId == target.instanceId })
            // stunned (not frozen) target: no bonus
            val calmStunned = stunned.copy(enemies = stunned.enemies.map { it.copy(isControlledThisTurn = true) })
            val res2 = GameEngine.resolveTurn(calmStunned, HeroTurnPlan(HeroId.RHEN, isConfirmed = true), plan, "oi2_$seed")
            assertTrue(res2.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().none { it.perkId == JourneyPerkId.DANO_ILSA })
            checked++
        }
        assertTrue(checked >= 5)
        // without the blessing a freeze never writes the flag (0.3.0 combat shape)
        val plain = fightWith(emptyList(), 1L)
        assertFalse(DamageAndEffectsRules.applyControlToEnemy(plain, plain.enemies.first().instanceId, false, "Congelar", mutableListOf(), isFreeze = true).first.enemies.first().controlIsFreeze)
    }

    @Test fun olharDoInvernoFrostLingersAfterTheFreezeAndPreviewMatchesResolution() {
        val linger = JourneyBalance.PERK_FROZEN_TARGET_ILSA_LINGER_TURNS
        assertTrue("a geada dura além do turno do Congelar", linger >= 1)
        var checked = 0
        for (seed in 1L..15L) {
            val s = fightWith(listOf(JourneyPerkId.DANO_ILSA), seed)
            val stack = damageStack(s, HeroId.ILSA) ?: continue
            val target = s.enemies.first()
            val t0 = s.turnNumber
            val (frozen, ok) = DamageAndEffectsRules.applyControlToEnemy(s, target.instanceId, false, "Congelar", mutableListOf(), isFreeze = true)
            assertTrue(ok)
            assertEquals(t0 + linger, frozen.perkTriggers.frostUntilTurnByEnemy[target.instanceId])
            // An Atordoar never leaves frost.
            assertTrue(DamageAndEffectsRules.applyControlToEnemy(s, target.instanceId, false, "Atordoar", mutableListOf()).first.perkTriggers.frostUntilTurnByEnemy.isEmpty())
            val spec = RulesetCatalogue.cardDefinition(stack.abilityId, RulesetCatalogue.configFor(s)).spec(stack.rank)
            fun later(turn: Int) = frozen.copy(turnNumber = turn, enemies = frozen.enemies.map { it.copy(isControlledThisTurn = true, controlIsFreeze = false) })
            fun hit(state: CombatState, hero: HeroId) = DamageAndEffectsRules.computeHeroHitAgainstEnemy(state, hero, state.enemies.first(),
                spec.baseDamage, stack.cardType == CardType.ATTACK, false, spec.removesGuardBeforeHit)
            for (turn in t0 + 1..t0 + linger) {
                val st = later(turn)
                assertFalse("já não está Congelado", st.enemies.first().isFrozen)
                assertTrue("turno $turn: ainda com geada", JourneyPerkId.DANO_ILSA in hit(st, HeroId.ILSA).triggeredPerks)
                assertFalse("só os golpes de Ilsa", JourneyPerkId.DANO_ILSA in hit(st, HeroId.RHEN).triggeredPerks)
            }
            assertFalse("a geada acabou", JourneyPerkId.DANO_ILSA in hit(later(t0 + linger + 1), HeroId.ILSA).triggeredPerks)
            // preview == resolution on a lingering turn, the event says "ainda com geada", and the frost survives the turn change
            val st = later(t0 + 1)
            val plan = play(HeroId.ILSA, stack, target)
            val preview = GameEngine.preview(st, plan).actionPreviews.first { it.slotLabel == "1" }
            assertTrue(preview.modifierBreakdownPt.any { it.startsWith("Olhar do Inverno +${JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT}%") })
            val res = GameEngine.resolveTurn(st, HeroTurnPlan(HeroId.RHEN, isConfirmed = true), plan, "oil_$seed")
            assertEquals(preview.predictedDamage, res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.ILSA }.receivedDamage)
            val ev = res.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().single { it.perkId == JourneyPerkId.DANO_ILSA }
            assertTrue(ev.detailPt, ev.detailPt.contains("ainda com geada"))
            if (res.nextState.phase == CombatPhase.PLANNING) assertEquals(t0 + linger, res.nextState.perkTriggers.frostUntilTurnByEnemy[target.instanceId])
            // resume-safe
            val text = json.encodeToString(CombatState.serializer(), frozen)
            assertEquals(frozen, json.decodeFromString(CombatState.serializer(), text))
            checked++
        }
        assertTrue(checked >= 5)
        // A fight saved by 0.5.0 (modifiers without the linger) keeps the "Congelado this turn only" rule and its exact shape.
        val old = fightWith(listOf(JourneyPerkId.DANO_ILSA), 1L).let { it.copy(modifiers = it.modifiers!!.copy(frozenTargetIlsaLingerTurns = 0)) }
        val oldFrozen = DamageAndEffectsRules.applyControlToEnemy(old, old.enemies.first().instanceId, false, "Congelar", mutableListOf(), isFreeze = true).first
        assertEquals(PerkTriggerState(), oldFrozen.perkTriggers)
        assertFalse(json.encodeToString(CombatState.serializer(), oldFrozen).contains("frostUntilTurnByEnemy"))
        assertFalse(json.encodeToString(CombatState.serializer(), old).contains("frozenTargetIlsaLingerTurns"))
    }

    @Test fun marteloEBigornaPaysTheSecondHeroOncePerEnemyAndTurnAndMatchesTheRules() {
        var checked = 0
        for (seed in 1L..20L) {
            val s0 = calm(fightWith(listOf(JourneyPerkId.DANO_DUPLA), seed))
            assertEquals(HeroId.ILSA, s0.initiative)
            val rStack = damageStack(s0, HeroId.RHEN) ?: continue
            val iStack = damageStack(s0, HeroId.ILSA) ?: continue
            val target = s0.enemies.first()
            // slot 1: Ilsa passes, Rhen hits; slot 2: Ilsa hits the same enemy (second hero) -> bonus
            val rPlan = play(HeroId.RHEN, rStack, target, slot = 0)
            val iPlan = play(HeroId.ILSA, iStack, target, slot = 1)
            val mid = GameEngine.simulateOwnActionForBot(s0, HeroId.RHEN, "1", rPlan.paidActions[0], RulesetCatalogue.configFor(s0))
            val predicted = GameEngine.previewCardHitAgainstEnemy(mid, HeroId.ILSA, iStack, mid.enemies.first { it.instanceId == target.instanceId })!!
            assertTrue(predicted.breakdownPt.any { it.startsWith("Martelo e Bigorna +${JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT}%") })
            val res = GameEngine.resolveTurn(s0, rPlan, iPlan, "mb_$seed")
            val ilsaHit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.ILSA }
            assertEquals("regra única: o cálculo antes do golpe = a resolução", predicted.receivedDamage, ilsaHit.receivedDamage)
            val events = res.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().filter { it.perkId == JourneyPerkId.DANO_DUPLA }
            assertEquals(1, events.size)
            assertEquals(HeroId.ILSA, events.single().heroId)
            assertEquals(target.instanceId, events.single().targetEnemyId)
            // Rhen alone (first hitter) never gets it, and the next turn starts clean
            val firstHit = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.RHEN }
            assertEquals(DamageAndEffectsRules.computeHeroHitAgainstEnemy(s0, HeroId.RHEN, target,
                RulesetCatalogue.cardDefinition(rStack.abilityId, RulesetCatalogue.configFor(s0)).spec(rStack.rank).baseDamage, rStack.cardType == CardType.ATTACK, false,
                RulesetCatalogue.cardDefinition(rStack.abilityId, RulesetCatalogue.configFor(s0)).spec(rStack.rank).removesGuardBeforeHit).receivedDamage, firstHit.receivedDamage)
            val nextTurn = res.nextState
            if (nextTurn.phase == CombatPhase.PLANNING) {
                assertNull(nextTurn.perkTriggers.firstHitter(nextTurn.turnNumber, target.instanceId))
            }
            checked++
        }
        assertTrue(checked >= 5)
    }

    @Test fun luzFatuaSavesTheFirstHeroOncePerFight() {
        val s = fightWith(listOf(JourneyPerkId.LUZ_FATUA), 6L)
        val bite = EnemyIntention("t_bite", "Mordida", targetRule = IntentionTargetRule.HIGHEST_HP, damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 60)))
        val deadly = s.copy(
            rhen = s.rhen.copy(hp = 20, guard = 0),
            ilsa = s.ilsa.copy(hp = 20, guard = 0),
            enemies = s.enemies.map { it.copy(currentIntention = bite, isControlledThisTurn = false) }
        )
        val events = mutableListOf<CombatDomainEvent>()
        val after = EnemyRules.resolveEnemyActions(deadly, events)
        val saves = events.filterIsInstance<CombatDomainEvent.PerkTriggered>().filter { it.perkId == JourneyPerkId.LUZ_FATUA }
        assertEquals(1, saves.size)
        assertEquals(HeroId.RHEN, saves.single().heroId)
        assertTrue(after.perkTriggers.lastStandUsed)
        val firstHit = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().first()
        assertEquals(JourneyBalance.PERK_LAST_STAND_HP, firstHit.remainingHp)
        assertEquals(20 - JourneyBalance.PERK_LAST_STAND_HP, firstHit.hpLost)
        // the second lethal bite is not saved: the relic works once per fight
        assertEquals(2, events.count { it is CombatDomainEvent.HeroFallen })
        assertEquals(CombatPhase.DEFEAT, after.phase)
        // without the relic the first bite already kills
        val plain = fightWith(emptyList(), 6L)
        val plainEvents = mutableListOf<CombatDomainEvent>()
        EnemyRules.resolveEnemyActions(plain.copy(rhen = plain.rhen.copy(hp = 20, guard = 0), ilsa = plain.ilsa.copy(hp = 20, guard = 0),
            enemies = plain.enemies.map { it.copy(currentIntention = bite, isControlledThisTurn = false) }), plainEvents)
        assertEquals(0, plainEvents.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().first().remainingHp)
        // remote rooms (no Provas): the relic acts the same but no PerkTriggered travels (0.3.0 event set)
        val silentEvents = mutableListOf<CombatDomainEvent>()
        val silent = EnemyRules.resolveEnemyActions(deadly.copy(modifiers = deadly.modifiers!!.copy(announcePerks = false)), silentEvents)
        assertTrue(silent.perkTriggers.lastStandUsed)
        assertEquals(JourneyBalance.PERK_LAST_STAND_HP, silentEvents.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().first().remainingHp)
        assertTrue(silentEvents.none { it is CombatDomainEvent.PerkTriggered })
        assertTrue(deadly.modifiers!!.announcePerks)
        // resume-safe: the used flag survives a save
        val text = json.encodeToString(CombatState.serializer(), after)
        assertTrue(json.decodeFromString(CombatState.serializer(), text).perkTriggers.lastStandUsed)
    }

    @Test fun luzFatuaOnlyHoldsAHeroWhoStillHadTheMinimumVida() {
        val s = fightWith(listOf(JourneyPerkId.LUZ_FATUA), 6L)
        val bite = EnemyIntention("t_bite", "Mordida", targetRule = IntentionTargetRule.HIGHEST_HP, damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 200)))
        val max = s.rhen.maxHp
        val minHp = (JourneyBalance.PERK_LAST_STAND_MIN_HP_PCT * max + 99) / 100 // smallest Vida with at least the minimum %
        assertTrue(minHp in 2 until max)
        fun blow(hp: Int): Pair<CombatState, List<CombatDomainEvent>> {
            val st = s.copy(rhen = s.rhen.copy(hp = hp, guard = 0), ilsa = s.ilsa.copy(hp = s.ilsa.maxHp),
                enemies = s.enemies.mapIndexed { i, e -> if (i == 0) e.copy(currentIntention = bite, isControlledThisTurn = false) else e.copy(isControlledThisTurn = true) })
            val ev = mutableListOf<CombatDomainEvent>()
            return EnemyRules.resolveEnemyActions(st, ev) to ev
        }
        // at the minimum: held at PERK_LAST_STAND_HP, relic used
        val (held, heldEv) = blow(minHp)
        assertTrue(held.perkTriggers.lastStandUsed)
        assertEquals(JourneyBalance.PERK_LAST_STAND_HP, held.rhen.hp)
        assertEquals(1, heldEv.count { it is CombatDomainEvent.PerkTriggered && it.perkId == JourneyPerkId.LUZ_FATUA })
        // below the minimum (a slow bleed): falls, and the relic stays unused for a later blow
        val (fell, fellEv) = blow(minHp - 1)
        assertFalse(fell.perkTriggers.lastStandUsed)
        assertTrue(fell.rhen.isFallen)
        assertTrue(fellEv.none { it is CombatDomainEvent.PerkTriggered })
        // the rule is the catalogue's single function
        assertTrue(JourneyBalance.lastStandHolds(minHp, max, minHp))
        assertFalse(JourneyBalance.lastStandHolds(minHp - 1, max, minHp - 1))
        assertFalse("não letal: nada a segurar", JourneyBalance.lastStandHolds(minHp, max, minHp - 1))
    }

    @Test fun luzFatuaIsOncePerJourneyAcrossFightsAndSurvivesSaveResume() {
        var a = finishAct(commit(newJourney(31L, provas = true), "opt_j1_vila"))
        a = a.copy(journey = a.journey!!.copy(perks = a.journey!!.perks + JourneyPerkId.LUZ_FATUA)) // as if won in the swamp
        a = commit(commit(a, "opt_j2_caravana"), JourneyDirector.OPT_DECK_CONFIRM)
        assertTrue(a.activeCombat!!.modifiers!!.lastStand)
        assertTrue(JourneyDirector.modifiersForCurrentAct(a).lastStand)
        // A lost attempt in which the relic flared is discarded by "Repetir com Vida cheia": the relic is not spent.
        val lost = a.activeCombat!!.copy(phase = CombatPhase.DEFEAT, perkTriggers = PerkTriggerState(lastStandUsed = true))
        val retried = AdventureEngine.retryCurrentCombatWithFullHp(a.copy(activeCombat = lost), cid())
        assertFalse(retried.journey!!.lastStandSpent)
        assertTrue(retried.activeCombat!!.modifiers!!.lastStand)
        assertFalse(retried.activeCombat!!.perkTriggers.lastStandUsed)
        // A confirmed victory in which it flared spends it, once.
        val winning = retried.copy(activeCombat = retried.activeCombat!!.copy(phase = CombatPhase.VICTORY, perkTriggers = PerkTriggerState(lastStandUsed = true)))
        val won = AdventureEngine.confirmCombatVictoryAndAdvance(winning, "vitoria")
        assertTrue(won.journey!!.lastStandSpent)
        assertEquals(won, AdventureEngine.confirmCombatVictoryAndAdvance(won, "vitoria"))
        // save -> resume keeps it spent
        val text = json.encodeToString(AdventureState.serializer(), won)
        assertTrue(text.contains("\"lastStandSpent\""))
        val resumed = json.decodeFromString(AdventureState.serializer(), text)
        assertEquals(won, resumed)
        // The next fight (act 4) has no Luz-fátua: a lethal bite kills and nothing is announced.
        var b = finishAct(resumed)
        b = finishAct(commit(b, "opt_j3_descansar"))
        b = commit(commit(b, "opt_j4_ravinas"), JourneyDirector.OPT_DECK_CONFIRM)
        val f = b.activeCombat!!
        assertTrue(JourneyPerkId.LUZ_FATUA in b.journey!!.perks)
        assertFalse(f.modifiers!!.lastStand)
        assertFalse(JourneyDirector.modifiersForCurrentAct(b).lastStand)
        val bite = EnemyIntention("t_bite", "Mordida", targetRule = IntentionTargetRule.HIGHEST_HP, damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 60)))
        val events = mutableListOf<CombatDomainEvent>()
        EnemyRules.resolveEnemyActions(f.copy(rhen = f.rhen.copy(hp = 20, guard = 0), enemies = f.enemies.mapIndexed { i, e -> if (i == 0) e.copy(currentIntention = bite, isControlledThisTurn = false) else e.copy(isControlledThisTurn = true) }), events)
        assertEquals(0, events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().first().remainingHp)
        assertTrue(events.none { it is CombatDomainEvent.PerkTriggered })
        // A victory in which it did not flare keeps it for later fights.
        var c = finishAct(commit(newJourney(32L, provas = true), "opt_j1_vila"))
        c = c.copy(journey = c.journey!!.copy(perks = c.journey!!.perks + JourneyPerkId.LUZ_FATUA))
        c = win(commit(commit(c, "opt_j2_caravana"), JourneyDirector.OPT_DECK_CONFIRM))
        assertFalse(c.journey!!.lastStandSpent)
        c = finishAct(commit(finishAct(c), "opt_j3_descansar"))
        c = commit(commit(c, "opt_j4_ravinas"), JourneyDirector.OPT_DECK_CONFIRM)
        assertTrue(c.activeCombat!!.modifiers!!.lastStand)
    }

    @Test fun ponteProtetoraAndGeloEBrasaAnnounceThemselves() {
        // Gelo e Brasa: Rhen's Attack on the armed enemy
        var checked = 0
        for (seed in 1L..15L) {
            val s0 = calm(fightWith(listOf(JourneyPerkId.DUPLA_GELO_E_BRASA), seed))
            val stack = damageStack(s0, HeroId.RHEN, attackOnly = true) ?: continue
            val target = s0.enemies.first()
            val armed = s0.copy(enemies = s0.enemies.map { if (it.instanceId == target.instanceId) it.copy(followupArmed = true) else it })
            val res = GameEngine.resolveTurn(armed, play(HeroId.RHEN, stack, target), HeroTurnPlan(HeroId.ILSA, isConfirmed = true), "gb_$seed")
            assertEquals(1, res.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().count { it.perkId == JourneyPerkId.DUPLA_GELO_E_BRASA })
            checked++
        }
        assertTrue(checked >= 5)
        // Ponte Protetora: sending a Ponte
        var bridges = 0
        for (seed in 1L..20L) {
            val s0 = calm(fightWith(listOf(JourneyPerkId.DUPLA_PONTE_PROTETORA), seed))
            val bridge = s0.rhen.hand.firstOrNull { it.cardType == CardType.BRIDGE && !it.inTransit } ?: continue
            val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE, bridge.primaryPhysicalId), PlannedAction.pass(), PlannedAction.pass()), isConfirmed = true)
            val res = GameEngine.resolveTurn(s0, plan, HeroTurnPlan(HeroId.ILSA, isConfirmed = true), "pp_$seed")
            if (res.events.none { it is CombatDomainEvent.BridgeTransferred }) continue
            val ev = res.events.filterIsInstance<CombatDomainEvent.PerkTriggered>().single { it.perkId == JourneyPerkId.DUPLA_PONTE_PROTETORA }
            assertEquals(HeroId.ILSA, ev.heroId)
            assertNull(ev.targetEnemyId)
            bridges++
        }
        assertTrue(bridges >= 3)
    }

    @Test fun everyPerkHasIdentityLoreAndEmblem() {
        assertEquals(JourneyPerkId.entries.size, JourneyBalance.perks.size)
        for (p in JourneyBalance.perks) {
            assertTrue(p.id.code, p.lorePt.isNotBlank())
            assertTrue(p.id.code, p.emblemKey.startsWith("perk_"))
            assertNotNull(p.affinity)
        }
        assertEquals("Brasa Rancorosa", JourneyBalance.perk(JourneyPerkId.DANO_RHEN).namePt)
        assertEquals("Olhar do Inverno", JourneyBalance.perk(JourneyPerkId.DANO_ILSA).namePt)
        assertEquals("Martelo e Bigorna", JourneyBalance.perk(JourneyPerkId.DANO_DUPLA).namePt)
        assertEquals("Luz-fátua", JourneyBalance.perk(JourneyPerkId.LUZ_FATUA).namePt)
        assertEquals(br.com.ressonancia.core.content.PerkAffinity.RHEN, JourneyBalance.perk(JourneyPerkId.DANO_RHEN).affinity)
        assertEquals(br.com.ressonancia.core.content.PerkAffinity.ILSA, JourneyBalance.perk(JourneyPerkId.DANO_ILSA).affinity)
        assertEquals(br.com.ressonancia.core.content.PerkAffinity.DUPLA, JourneyBalance.perk(JourneyPerkId.DANO_DUPLA).affinity)
        // the saved codes did not change
        assertEquals(listOf("dano_rhen", "dano_ilsa", "dano_dupla"), listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_ILSA, JourneyPerkId.DANO_DUPLA).map { it.code })
        assertEquals(JourneyCatalogue.world1.acts[3].options.size, 3)
    }
}
