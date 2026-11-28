package br.com.ressonancia.core

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.bot.FrozenPublicPromotionAssessmentV7

internal enum class FourVariant(val pairGuard:Boolean=false,val inactiveOnly:Boolean=false,val single:Boolean=false,
    val lateAttack:Boolean=false,val lateEmpty:Boolean=false,val ultimateExtra:Boolean=false,val noMove:Boolean=false,
    val replace:Boolean=false,val bounded:Boolean=false,val oneMove:Boolean=false) {
    BASELINE,
    PAIRED_GUARD(pairGuard=true),
    PAIRED_INACTIVE(pairGuard=true,inactiveOnly=true),
    PAIRED_SINGLE(single=true),
    LATE_ATTACK(lateAttack=true),
    LATE_EMPTY(lateEmpty=true),
    U_WINDOW_EXTRA(ultimateExtra=true),
    NO_MOVE_PAIR(noMove=true),
    LATE_ATTACK_REPLACE(lateAttack=true,replace=true),
    BOUNDED_PAIR_GUARD(pairGuard=true,inactiveOnly=true,bounded=true),
    ONE_MOVE_APPEND(oneMove=true)
}

/** Only target IDs as opaque identities and the public hand/initiative/U state. */
internal object FourPromotionPolicy {
    /** Upper bound over every ordering reachable with at most one free stack move.
     * Initial adjacency excludes pairs which cannot share a hidden ability.
     * Fusion cannot remove an intervening different-ability pile, so any final
     * fused stack is a contiguous interval in one of these orderings. */
    fun maximumStarsAfterOneMove(target:PartnerCardPublicView,initial:List<PartnerCardPublicView>):Int {
        if(initial.none {target.primaryPhysicalId in it.memberPhysicalIds})return Int.MAX_VALUE
        val orders=mutableListOf(initial)
        for(origin in initial.indices) {
            val remaining=initial.toMutableList().also {it.removeAt(origin)}
            for(dest in 0..remaining.size)orders+=remaining.toMutableList().also {it.add(dest,initial[origin])}
        }
        var maximum=0
        for(order in orders)for(start in order.indices) {
            val interval=mutableListOf<PartnerCardPublicView>();var stars=0
            for(end in start until order.size) {
                val c=order[end]
                if(c.cardType!=target.cardType || c.inspired || c.rank==CardRank.GOLD)break
                if(interval.any {kotlin.math.abs(it.positionIndex-c.positionIndex)==1})break
                interval+=c;stars+=c.rank.stars
                if(interval.any {target.primaryPhysicalId in it.memberPhysicalIds})maximum=maxOf(maximum,stars)
            }
        }
        return if(maximum==0)Int.MAX_VALUE else maximum
    }
    fun isPair(ids:List<String>,partner:PartnerPublicState):Boolean = ids.size==2 && ids.all {id ->
        partner.handView.firstOrNull {id in it.memberPhysicalIds}?.let {
            it.cardType==CardType.BRIDGE && it.rank==CardRank.BRONZE && !it.inspired && !it.inTransit
        }==true
    }
    fun selectPair(v:FourVariant,ids:List<String>,partner:PartnerPublicState,earlierWindows:Int):List<String> {
        if(earlierWindows<=0 || !isPair(ids,partner))return ids
        if(v.inactiveOnly && partner.ultimateState!=UltimateState.INACTIVE)return ids
        if(v.bounded) {
            val attacks=partner.handView.filter {it.cardType==CardType.ATTACK}
            if(attacks.isEmpty() || attacks.any {FrozenPublicPromotionAssessmentV7.maximumFusionStars(it,partner.handView)>CardRank.SILVER.stars})return ids
        }
        return when {
            v.pairGuard -> emptyList()
            v.single -> ids.take(1)
            else -> ids
        }
    }
    fun hasLatePair(plan:HeroTurnPlan,partner:PartnerPublicState,initiative:HeroId):Boolean =
        plan.paidActions.withIndex().any {(slot,action) -> slot+(if(initiative==HeroId.RHEN)1 else 0)>0 &&
            (action.target as? ActionTarget.PromotionTargets)?.let {isPair(it.targetPhysicalCardIds,partner)}==true}
}
