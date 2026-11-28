package br.com.ressonancia.core.bot

import br.com.ressonancia.core.model.*

/** Public partner data and the bot's own state only; never receives secret commands. */
internal object FrozenPublicPromotionAssessmentV7 {
    fun allowsFirstUltimateWindow(
        partner: PartnerPublicState, own: HeroCombatState, enemy: EnemyCombatState?, sparkMax: Int
    ): Boolean {
        if (own.ultimateState != UltimateState.INACTIVE || own.sparks >= sparkMax) return true
        return own.usedUltimateThisTurn || partner.ultimateTurnsRemaining <= 1 || enemy?.let { it.hp * 5 <= it.maxHp } == true
    }

    /**
     * In a stable initial public hand, adjacent uninspired non-Gold stacks cannot
     * share an ability, or they would already have merged. Maximize the stars of
     * a subset including the target without such a pair. This bounds future rank
     * for any ordering, without identifying abilities or reading ID spellings.
     * The caller uses this bound only before the partner's first paid window.
     */
    fun maximumFusionStars(target: PartnerCardPublicView, initial: List<PartnerCardPublicView>): Int {
        val possible = initial.filter { it.cardType == target.cardType && !it.inspired && it.rank != CardRank.GOLD }
        val index = possible.indexOfFirst { target.primaryPhysicalId in it.memberPhysicalIds }
        if (index < 0 || possible.size > 12) return Int.MAX_VALUE
        var maximum = 0
        for (mask in 1 until (1 shl possible.size)) {
            if (mask and (1 shl index) == 0) continue
            val selected = possible.filterIndexed { i, _ -> mask and (1 shl i) != 0 }
            if (selected.any { a -> selected.any { b -> a != b && kotlin.math.abs(a.positionIndex - b.positionIndex) == 1 } }) continue
            maximum = maxOf(maximum, selected.sumOf { it.rank.stars })
        }
        return maximum
    }
}

