package br.com.ressonancia.core

import br.com.ressonancia.core.model.*

/** Test-only strategies. Inputs are public partner fields and the bot's own planned state. */
internal enum class RemainingPromotionVariant(val last: Boolean = false, val posture: Boolean = false,
    val receiveHint: Boolean = false, val credibleU: Boolean = false, val earlyGold: Boolean = false,
    val eloBeforeLoneU: Boolean = false) {
    BASELINE,
    LAST_LATE(last = true),
    POSTURE_LATE(posture = true),
    RECEIVE_HINT(receiveHint = true),
    U_CREDIBLE(credibleU = true),
    EARLY_GOLD_BOUND(earlyGold = true),
    ELO_BEFORE_LONE_U(eloBeforeLoneU = true),
    RECEIVE_AND_ELO(receiveHint = true, eloBeforeLoneU = true)
}

internal object RemainingPromotionPolicy {
    private fun windows(initiative: HeroId, slot: Int) = slot + if (initiative == HeroId.RHEN) 1 else 0
    fun avoidBridge(v: RemainingPromotionVariant, partner: PartnerPublicState, initiative: HeroId, slot: Int,
                    ownReadyOrUsed: Boolean, ownInitialBridge: Boolean, enemyLowHp: Boolean): Boolean {
        val earlier = windows(initiative, slot)
        val credible = !v.credibleU || ownReadyOrUsed || partner.ultimateTurnsRemaining <= 1 || enemyLowHp
        val uWindow = earlier == 1 && partner.ultimateState == UltimateState.READY && credible
        val eligibleSend = partner.handView.any { it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit }
        val risk = PingType.BRIDGE in partner.pings || (v.receiveHint && ownInitialBridge && eligibleSend)
        return earlier > 0 && risk && !uWindow
    }
    fun typePriority(v: RemainingPromotionVariant, type: CardType, initiative: HeroId, slot: Int): Int =
        if (v.posture && windows(initiative, slot) > 0) when(type) {
            CardType.POSTURE -> 0; CardType.ATTACK -> 1; else -> 2
        } else if(type == CardType.ATTACK) 0 else 1
    fun position(v: RemainingPromotionVariant, index: Int, initiative: HeroId, slot: Int) =
        if(v.last && windows(initiative, slot) > 0) -index else index

    fun rankCompatible(v: RemainingPromotionVariant, target: PartnerCardPublicView, hand: List<PartnerCardPublicView>,
                       maxRank: CardRank, initiative: HeroId, slot: Int, original: Boolean): Boolean {
        if(original) return true
        if(!v.earlyGold || maxRank != CardRank.SILVER || windows(initiative,slot) != 0) return false
        val sameType = hand.filter {it.cardType == target.cardType}
        // Before any paid partner command there is at most one free move.
        // All matching stacks are isolated Bronze: that move can form only one
        // pair of this type, hence at most Silver, regardless of hidden names.
        return sameType.isNotEmpty() && sameType.all {it.rank == CardRank.BRONZE && !it.inTransit && !it.inspired} &&
            sameType.sortedBy {it.positionIndex}.zipWithNext().all {(a,b) -> b.positionIndex - a.positionIndex > 1}
    }
}
