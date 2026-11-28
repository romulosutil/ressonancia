package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.model.CardRank

/**
 * Which of Rhen's cards an Elo de Inspiração may promote, read from the "only Bronze targets" flag of the Elo: the rank spec of the
 * ruleset (promotionOnlyBronzeTargets) or the compiled [br.com.ressonancia.core.rules.effects.EffectOp.Promote] (onlyBronzeTargets,
 * copied from that spec). The ONE rule the engine (validation and resolution), the plan preview and the bot use, so a ruleset that
 * changes what the Elo Prata promotes (T.3-cand2: any card below Ouro) cannot make them disagree. The spec overloads delegate to the
 * flag ones. Whether the target is in transit, in hand or Rhen is Fallen is checked by the caller.
 */
object EloPromotionRules {
    /** True when an Elo whose flag is [onlyBronzeTargets] can promote a hand stack whose rank is [targetRank]. */
    fun rankPromotable(onlyBronzeTargets: Boolean, targetRank: CardRank): Boolean =
        targetRank != CardRank.GOLD && (!onlyBronzeTargets || targetRank == CardRank.BRONZE)

    /** True when an Elo of [spec] can promote a hand stack whose rank is [targetRank]. */
    fun rankPromotable(spec: CardRankSpec, targetRank: CardRank): Boolean =
        rankPromotable(spec.promotionOnlyBronzeTargets, targetRank)

    /**
     * Highest rank a target may still have when the Elo resolves. A target that could fuse above it first (Bronze-only Elo: past
     * Bronze; any other Elo: into Ouro) makes the promotion fail; the bot and the preview warning use this bound.
     */
    fun maxTargetRank(onlyBronzeTargets: Boolean): CardRank =
        if (onlyBronzeTargets) CardRank.BRONZE else CardRank.SILVER

    /** [maxTargetRank] of an Elo of [spec]. */
    fun maxTargetRank(spec: CardRankSpec): CardRank = maxTargetRank(spec.promotionOnlyBronzeTargets)
}
