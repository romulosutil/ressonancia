package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.puzzle.PuzzleHintAction
import kotlinx.serialization.json.Json

/**
 * Provedor de teste (B7.7): só existe em `src/test`. Responde o que [script] devolver para cada contexto (válido ou hostil) e conta as
 * chamadas, para provar que um segundo pedido da mesma decisão não chama o provedor. Usa o id [NarratorProviderId.AI], como faria o
 * provedor F; nenhum caminho de `main` cria esse id.
 */
internal class ScriptedNarratorProvider(
    override val id: NarratorProviderId = NarratorProviderId.AI,
    private val script: (NarratorContext) -> NarratorProposal
) : NarratorProvider {
    var calls = 0
        private set

    override fun propose(context: NarratorContext): NarratorProposal {
        calls++
        return script(context)
    }
}

/** Utilitários dos testes do Narrador (Etapa 7). */
internal object NarratorTestSupport {
    /** O JSON do save do app (SaveRepository: encodeDefaults = true, ignoreUnknownKeys = true). */
    val saveJson = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun roundTrip(a: AdventureState): AdventureState =
        saveJson.decodeFromString(AdventureState.serializer(), saveJson.encodeToString(AdventureState.serializer(), a))

    /** O save da dev.6 do mesmo estado: o mesmo JSON sem a chave das decisões (a dev.6 não conhece o campo). */
    fun asDev6Save(a: AdventureState): AdventureState {
        val tree = saveJson.parseToJsonElement(saveJson.encodeToString(AdventureState.serializer(), a)).let { it as kotlinx.serialization.json.JsonObject }
        val journey = tree["journey"] as kotlinx.serialization.json.JsonObject
        val stripped = kotlinx.serialization.json.JsonObject(tree + ("journey" to kotlinx.serialization.json.JsonObject(journey - "narratorDecisions")))
        return saveJson.decodeFromJsonElement(AdventureState.serializer(), stripped)
    }

    /** A proposta que o [OfflineNarrator] faria para a decisão [kind] do ato corrente de [a] (o teste lê a semente; o provedor não). */
    fun offlineProposal(a: AdventureState, kind: NarratorDecisionKind): NarratorProposal =
        OfflineNarrator.propose(NarratorTurn.contextFor(a, kind), a.seed)

    /**
     * Refaz a decisão [kind] do ato corrente de [a] com [provider]: tira o registro do ato e chama [NarratorTurn.decide] sobre o estado
     * (o caminho dos provedores de teste; o motor só chama o offline).
     */
    fun redecide(a: AdventureState, kind: NarratorDecisionKind, provider: NarratorProvider): AdventureState {
        val j = a.journey!!
        val id = NarratorTurn.decisionId(a.adventureId, j.actIndex, kind)
        val without = a.copy(journey = j.copy(narratorDecisions = j.narratorDecisions.filter { it.decisionId != id }))
        return NarratorTurn.decide(without, kind, provider)
    }

    fun record(a: AdventureState, kind: NarratorDecisionKind, actIndex: Int = a.journey!!.actIndex): NarratorDecisionRecord? =
        NarratorTurn.recorded(a, actIndex, kind)

    /** A luta autoral de [option] como o motor a lia antes da Etapa 7 (`engineKeysOf`): consequências mais os ramos da Prova jogada. */
    fun oldAuthoredCombat(option: JourneyOption, provas: Boolean): JourneyConsequence.Combat? {
        val prova = option.prova?.takeIf { provas }
        return (option.consequences + (prova?.let { it.onSuccess + it.onFailure + it.onRelic } ?: emptyList()))
            .filterIsInstance<JourneyConsequence.Combat>().firstOrNull()
    }

    /** A fórmula da semente da luta de antes da Etapa 7 (JourneyDirector.combatSeedFor, 0.3.0), copiada aqui de propósito. */
    fun oldCombatSeed(journeySeed: Long, actIndex: Int): Long = journeySeed xor (0x4A0E1F2DL + (actIndex + 1).toLong() * 0x9E3779B1L)

    fun newJourney(
        seed: Long,
        definition: JourneyDefinition = JourneyCatalogue.volteria,
        provas: Boolean = true,
        mode: GameMode = GameMode.SOLO_BOT,
        chronicle: Chronicle = Chronicle(),
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
        adventureId: String = "narr_$seed"
    ): AdventureState = AdventureEngine.createNewJourney(
        adventureId, "narrs_$seed", seed, mode, HeroId.RHEN, definition = definition, config = config, owned = CollectionCatalogue.initialUnlocked,
        decks = DeckSelection.default(), provasEnabled = provas, chronicle = chronicle
    )

    /**
     * Roteiro determinístico (como o JourneyScript): [path] dá a opção de cada ato; lutas vencidas por cirurgia de estado; Provas pela dica
     * do parceiro; empréstimo, bênção e prêmio da luta: o primeiro. Os ids de comando vêm de [n], então o mesmo roteiro retomado com o
     * mesmo [n] dá os mesmos comandos.
     */
    class Driver(private val path: List<String>, var n: Int = 0) {
        fun id(): String = "drv_${n++}"

        fun step(a: AdventureState): AdventureState {
            val j = a.journey!!
            return when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(a, path[j.actIndex], id())
                JourneyPhase.PUZZLE -> {
                    val hint = JourneyDirector.currentPuzzle(a, HeroId.ILSA)?.hint
                    when (hint?.action) {
                        PuzzleHintAction.MOVE -> JourneyDirector.puzzleMove(a, hint.move!!, id())
                        PuzzleHintAction.FINISH -> JourneyDirector.puzzleFinish(a, giveUp = false, commandId = id())
                        else -> JourneyDirector.puzzleFinish(a, giveUp = true, commandId = id())
                    }
                }
                JourneyPhase.LOAN_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code, id())
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(a, JourneyDirector.OPT_MERCHANT_DONE, id())
                JourneyPhase.DECK -> AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, id())
                JourneyPhase.COMBAT -> AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = a.activeCombat!!.copy(phase = CombatPhase.VICTORY)), id())
                JourneyPhase.PERK_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first().code, id())
                JourneyPhase.POST_FIGHT_LOAN_PICK ->
                    AdventureEngine.commitChoice(a, JourneyDirector.POST_LOAN_PREFIX + j.pendingPostFightLoans.first().candidates.first().code, id())
                JourneyPhase.FINISHED -> a
            }
        }

        /** Joga até o fim; [before] vê cada estado antes do passo (e pode trocá-lo, como um provedor de teste faz). */
        fun playToEnd(start: AdventureState, before: (AdventureState) -> AdventureState = { it }): AdventureState {
            var a = start
            var guard = 0
            while (a.journey!!.phase != JourneyPhase.FINISHED) {
                check(guard++ < 400) { "roteiro sem fim" }
                a = before(a)
                val next = step(a)
                check(next != a) { "passo sem progresso na fase ${a.journey!!.phase}" }
                a = next
            }
            return a
        }
    }

    /** Rota de Voltéria com Provas que passa por todas as fases (cena, prova, empréstimo, mercador, deck, luta, prêmio da luta, bênção). */
    val volteriaAllPhases = listOf("opt_v1_mercado", "opt_v2_circuito", "opt_v3_mercado", "opt_v4_executor", "opt_v5_aurora")

    /** Rota de Voltéria com as duas Provas (circuito e antenas). */
    val volteriaProvas = listOf("opt_v1_sinal", "opt_v2_circuito", "opt_v3_descansar", "opt_v4_antenas", "opt_v5_aurora")
}
