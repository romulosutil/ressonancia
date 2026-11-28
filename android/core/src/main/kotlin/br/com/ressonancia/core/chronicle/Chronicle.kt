package br.com.ressonancia.core.chronicle

import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.model.AdventureState
import kotlinx.serialization.Serializable

/**
 * A persistent fact of the timeline (eras-e-economia §4, B): one pivot with mutually exclusive outcomes, ex.
 * `ponte_brasas.caravana = SALVA | PERDIDA`. Declared by the content ([JourneyConsequence.SetPivot]); the labels are what the
 * Crônica screen shows. A pivot is written when its option is confirmed (before any fight of it is won), so a label describes the
 * choice the pair made, never the result of a fight ("A dupla enfrentou a Sentinela", not "Vencida").
 */
@Serializable
data class Pivot(
    val id: String,
    val outcomes: List<String>,
    val labelPt: String,
    val outcomeLabelsPt: Map<String, String>
)

/** One confirmed pivot outcome of a journey, ready to be written to the profile's [Chronicle] (idempotent by [writeKey]). */
data class PivotWrite(val adventureId: String, val pivotId: String, val outcomeId: String) {
    val writeKey: String get() = Chronicle.writeKey(adventureId, pivotId)
}

/**
 * The Crônica of the profile (eras-e-economia §4, B): the last confirmed outcome of each pivot. Lives in the profile, outside the adventure
 * save, like the collection; a journey freezes a copy of it when it starts ([snapshot] -> JourneyState.chronicleSnapshot) and never reads
 * the profile's one again. Pure and serializable; every operation returns a new value, always normalized (keys in ascending order), so the
 * serialized form is deterministic.
 *
 * - [outcomes]: pivotId -> outcomeId, the last confirmed one (another journey that picks differently rewrites it).
 * - [writes]: `{adventureId}:{pivotId}` already applied. A journey writes each pivot once: re-reading its choices (resume, retry, replay)
 *   never writes again, and an old journey resumed after [rewritten] does not bring its outcomes back.
 */
@Serializable
data class Chronicle(
    val outcomes: Map<String, String> = emptyMap(),
    val writes: Set<String> = emptySet()
) {
    /** True for a Crônica nobody wrote in (also after [rewritten], if no journey had written yet). */
    val isEmpty: Boolean get() = outcomes.isEmpty() && writes.isEmpty()

    /** Records [outcomeId] for [pivotId] as confirmed by journey [adventureId]. No-op when that journey already wrote that pivot. */
    fun record(adventureId: String, pivotId: String, outcomeId: String): Chronicle {
        val key = writeKey(adventureId, pivotId)
        if (key in writes) return this
        return Chronicle(sortedOutcomes(outcomes + (pivotId to outcomeId)), (writes + key).sorted().toSet())
    }

    /** [record] for each write, in order. */
    fun recordAll(writes: List<PivotWrite>): Chronicle =
        writes.fold(this) { c, w -> c.record(w.adventureId, w.pivotId, w.outcomeId) }

    /** What a journey freezes when it starts: the outcomes only (the idempotence bookkeeping is the profile's, not the journey's). */
    fun snapshot(): Chronicle = Chronicle(outcomes = sortedOutcomes(outcomes))

    /**
     * "Reescrever a Crônica": back to the start of the timeline (no outcome). [writes] is kept, so a journey that already wrote does not
     * write again when resumed. Diamantes, cards and redeemed keys live elsewhere and are untouched.
     */
    fun rewritten(): Chronicle = Chronicle(outcomes = emptyMap(), writes = writes.sorted().toSet())

    companion object {
        fun writeKey(adventureId: String, pivotId: String): String = "$adventureId:$pivotId"

        private fun sortedOutcomes(m: Map<String, String>): Map<String, String> = m.entries.sortedBy { it.key }.associate { it.key to it.value }
    }
}

/** The pivots of each era, in a fixed order (the Crônica screen lists them so). Ids and outcomes are the ones the content declares. */
object ChronicleCatalogue {
    const val VILA_DESTINO = "vila.destino"
    const val VILA_PROTEGIDA = "PROTEGIDA"
    const val VILA_RASTROS = "RASTROS"

    const val CARAVANA = "ponte_brasas.caravana"
    const val CARAVANA_SALVA = "SALVA"
    const val CARAVANA_PERDIDA = "PERDIDA"

    const val SENTINELA = "ruinas_sentinela.sentinela"
    const val SENTINELA_VENCIDA = "VENCIDA"
    const val SENTINELA_CONTORNADA = "CONTORNADA"
    const val SENTINELA_SELADA = "SELADA"

    /** The Presente (B): the first world's three pivots, in the order of the acts. */
    val presentePivots: List<Pivot> = listOf(
        Pivot(
            VILA_DESTINO, listOf(VILA_PROTEGIDA, VILA_RASTROS), "A vila da Taverna do Elo",
            mapOf(VILA_PROTEGIDA to "A dupla foi defender a vila", VILA_RASTROS to "Deixada para seguir os rastros de Kael")
        ),
        Pivot(
            CARAVANA, listOf(CARAVANA_SALVA, CARAVANA_PERDIDA), "A caravana da Estrada das Brasas",
            mapOf(CARAVANA_SALVA to "A dupla escoltou a caravana", CARAVANA_PERDIDA to "Deixada para trás no caminho do pântano")
        ),
        Pivot(
            SENTINELA, listOf(SENTINELA_VENCIDA, SENTINELA_CONTORNADA, SENTINELA_SELADA), "A Sentinela Ancestral",
            mapOf(
                SENTINELA_VENCIDA to "A dupla enfrentou a Sentinela",
                SENTINELA_CONTORNADA to "Contornada pelas ravinas",
                SENTINELA_SELADA to "Adormecida sob os selos alinhados"
            )
        )
    )

    private val byId: Map<String, Pivot> = presentePivots.associateBy { it.id }

    fun pivot(id: String): Pivot? = byId[id]
}

/** Pure derivations of the Crônica from a journey (nothing here changes a state). */
object ChronicleRules {
    /**
     * The pivots journey [adventure] has confirmed so far, in the order of its choices: for each recorded choice (the record only exists
     * after the option was confirmed), the [JourneyConsequence.SetPivot]s of the consequences that option had in this journey: the 0.3.0
     * list, or, for a Prova, the branch of its recorded outcome (a Prova still in progress confirms nothing yet). Empty for anything that
     * is not a journey. A journey given up halfway keeps what it already confirmed. The app writes the result with [Chronicle.recordAll]
     * (idempotent); remote journeys never call it. The option is looked up in the act as the journey played it ([EchoRules.effectiveAct]),
     * so an option an echo created resolves like the others (an echo itself never writes a pivot).
     */
    fun confirmedPivots(adventure: AdventureState): List<PivotWrite> {
        val j = adventure.journey ?: return emptyList()
        val definition = JourneyCatalogue.definitionOrNull(j.definitionId) ?: return emptyList()
        val out = mutableListOf<PivotWrite>()
        for (choice in j.choices) {
            if (choice.actIndex !in definition.acts.indices) continue
            val option = EchoRules.effectiveAct(definition, choice.actIndex, j.chronicleSnapshot).options
                .firstOrNull { it.optionId == choice.optionId } ?: continue
            val prova = option.prova?.takeIf { j.provasEnabled }
            val consequences = if (prova == null) option.consequences else {
                val outcome = j.provaResults.lastOrNull { it.actIndex == choice.actIndex }?.outcome
                    ?: j.puzzle?.takeIf { it.actIndex == choice.actIndex }?.outcome
                    ?: continue
                prova.consequencesFor(outcome)
            }
            for (c in consequences) if (c is JourneyConsequence.SetPivot) out += PivotWrite(adventure.adventureId, c.pivotId, c.outcomeId)
        }
        return out
    }
}
