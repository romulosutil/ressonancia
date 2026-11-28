package br.com.ressonancia.core.narrator

import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.PuzzleCatalogue

/**
 * The provider of this version (B7.4): it proposes exactly what the journey decided before the Narrador existed, so no rule, number or
 * seed changes. [NarratorDecisionKind.SCENE]: the act's scene and visible options in their order, the authored encounter of each option,
 * the era's Sobrecarga variant and, for each Prova played, [PuzzleCatalogue.pickLayoutId] over that Prova's own pool; no line, no fact.
 * [NarratorDecisionKind.PERK_OFFER]: [JourneyBalance.offerPerks].
 *
 * It is the only code that reads the journey's seed to pick layouts and blessings. The context never carries the seed (B7.4, B7.10), so it
 * is not a [NarratorProvider]: it is the engine's own fallback, and [NarratorTurn] passes it the seed directly in [propose].
 */
object OfflineNarrator {
    /** The provider id of its records. */
    val id: NarratorProviderId = NarratorProviderId.OFFLINE

    /** The proposal for [context] in the journey of seed [journeySeed]. Pure. */
    fun propose(context: NarratorContext, journeySeed: Long): NarratorProposal = when (context.kind) {
        NarratorDecisionKind.SCENE -> NarratorProposal(
            sceneId = context.act.sceneId,
            optionIds = context.options.map { it.optionId },
            encounters = context.authoredEncounters,
            modifierId = EraCatalogue.overloadVariantIdOf(context.eraId),
            provaLayouts = context.options.mapNotNull { o ->
                val pool = context.provaLayouts[o.optionId] ?: return@mapNotNull null
                o.optionId to PuzzleCatalogue.pickLayoutId(o.prova!!.kind, journeySeed, context.actIndex, pool)
            }.toMap()
        )
        NarratorDecisionKind.PERK_OFFER -> NarratorProposal(
            sceneId = context.act.sceneId,
            perkOffer = JourneyBalance.offerPerks(journeySeed, context.actIndex, context.takenPerks)
        )
    }
}
