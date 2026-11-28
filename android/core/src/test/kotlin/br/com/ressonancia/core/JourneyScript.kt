package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.puzzle.PuzzleHintAction

/**
 * Roteiro determinístico de uma jornada de mundo1 pelo caminho do app (AdventureEngine/JourneyDirector), para os testes de conquistas e
 * da Crônica. As lutas são vencidas por cirurgia de estado (o motor confirma como uma vitória real); as Provas são resolvidas pela dica
 * do parceiro (sucesso) ou abandonadas (falha). Cada instância tem o próprio contador de ids de comando: o mesmo roteiro com o mesmo
 * prefixo gera exatamente os mesmos comandos.
 */
internal class JourneyScript(private val prefix: String = "s") {
    private var n = 0
    fun id(): String = "${prefix}_${n++}"

    fun create(
        seed: Long,
        provas: Boolean,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
        chronicle: Chronicle = Chronicle(),
        mode: GameMode = GameMode.SOLO_BOT,
        adventureId: String = "jsc_$seed",
        definition: JourneyDefinition = JourneyCatalogue.world1
    ): AdventureState = AdventureEngine.createNewJourney(
        adventureId, "ssc_$seed", seed, mode, HeroId.RHEN, definition = definition, config = config, owned = CollectionCatalogue.initialUnlocked,
        decks = DeckSelection.default(), provasEnabled = provas, chronicle = chronicle
    )

    fun commit(a: AdventureState, optionId: String): AdventureState = AdventureEngine.commitChoice(a, optionId, id())

    fun win(a: AdventureState): AdventureState {
        val c = a.activeCombat!!
        return AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = c.copy(phase = CombatPhase.VICTORY)), id())
    }

    /** Ends the Prova in progress: [success] follows the partner hint to the end; false gives up (the failure branch). */
    fun finishPuzzle(a: AdventureState, success: Boolean): AdventureState {
        if (!success) return JourneyDirector.puzzleFinish(a, giveUp = true, commandId = id())
        var x = a
        var guard = 0
        while (x.journey!!.phase == JourneyPhase.PUZZLE && guard++ < 60) {
            val hint = JourneyDirector.currentPuzzle(x, HeroId.ILSA)?.hint
            x = when (hint?.action) {
                PuzzleHintAction.MOVE -> JourneyDirector.puzzleMove(x, hint.move!!, id())
                PuzzleHintAction.FINISH -> JourneyDirector.puzzleFinish(x, giveUp = false, commandId = id())
                else -> JourneyDirector.puzzleFinish(x, giveUp = true, commandId = id())
            }
        }
        return x
    }

    /** One step of the current act after the option (loan: first; merchant: done; deck: confirm; fight: won; blessing: first). */
    fun step(a: AdventureState, puzzleSuccess: Boolean = true): AdventureState {
        val j = a.journey!!
        return when (j.phase) {
            JourneyPhase.PUZZLE -> finishPuzzle(a, puzzleSuccess)
            JourneyPhase.LOAN_PICK -> commit(a, JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code)
            JourneyPhase.MERCHANT -> commit(a, JourneyDirector.OPT_MERCHANT_DONE)
            JourneyPhase.DECK -> commit(a, JourneyDirector.OPT_DECK_CONFIRM)
            JourneyPhase.COMBAT -> win(a)
            JourneyPhase.PERK_PICK -> commit(a, JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first().code)
            JourneyPhase.POST_FIGHT_LOAN_PICK -> commit(a, JourneyDirector.POST_LOAN_PREFIX + j.pendingPostFightLoans.first().candidates.first().code)
            JourneyPhase.SCENE, JourneyPhase.FINISHED -> error("fase sem passo automático: ${j.phase}")
        }
    }

    /** Commits [optionId] and plays the rest of that act. */
    fun playAct(a: AdventureState, optionId: String, puzzleSuccess: Boolean = true): AdventureState {
        val act = a.journey!!.actIndex
        var x = commit(a, optionId)
        check(x.journey!!.choices.lastOrNull()?.optionId == optionId) { "opção recusada: $optionId" }
        while (x.journey!!.actIndex == act && x.journey!!.phase != JourneyPhase.FINISHED) x = step(x, puzzleSuccess)
        return x
    }

    /** Plays [path] (one option per act) from [start]; [puzzleSuccess] decides every Prova of the route. */
    fun play(start: AdventureState, path: List<String>, puzzleSuccess: Boolean = true): AdventureState =
        path.fold(start) { a, o -> playAct(a, o, puzzleSuccess) }
}
