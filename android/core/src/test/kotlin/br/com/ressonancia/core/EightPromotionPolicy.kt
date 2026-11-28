package br.com.ressonancia.core

import br.com.ressonancia.core.model.*

internal enum class EightVariant(val fusion:Boolean=false,val append:Boolean=false,val credibleU:Boolean=false,
    val coordinatedOnly:Boolean=false,val allBridges:Boolean=false,val sparkU:Boolean=false,val earlyOnly:Boolean=false) {
    BASELINE,
    CREDIBLE_U(credibleU=true),
    COORDINATED_U_ONLY(coordinatedOnly=true),
    FUSION_BOUND(fusion=true),
    FUSION_APPEND(fusion=true,append=true),
    FUSION_U(fusion=true,credibleU=true),
    APPEND_U(fusion=true,append=true,credibleU=true),
    ALL_BRIDGES(allBridges=true),
    SPARK_U(credibleU=true,sparkU=true),
    EARLY_APPEND(fusion=true,append=true,earlyOnly=true),
    SPARK_EARLY(credibleU=true,sparkU=true,fusion=true,append=true,earlyOnly=true)
}

/** Public evidence only. No assignment of actual hidden names is received or inferred from IDs. */
internal object EightPromotionPolicy {
    fun allowUltimateWindow(v:EightVariant,partner:PartnerPublicState,own:HeroCombatState,enemy:EnemyCombatState?,sparkMax:Int):Boolean {
        val coordinated=own.ultimateState==UltimateState.READY || own.usedUltimateThisTurn
        return when {
            v.sparkU && (own.ultimateState!=UltimateState.INACTIVE || own.sparks>=sparkMax) -> true
            v.coordinatedOnly -> coordinated
            v.credibleU -> coordinated || partner.ultimateTurnsRemaining<=1 || enemy?.let {it.hp*5<=it.maxHp}==true
            else -> true
        }
    }
    /**
     * A stable public hand cannot contain adjacent, uninspired, non-Gold stacks
     * with the same ability. Any future fused stack therefore selects a subset
     * without such an adjacent pair. Maximize its total stars with the target
     * included, using only initial public positions/ranks/types. This upper bound
     * permits any later ordering, not just a predicted secret free move.
     */
    fun maximumFusionStars(target:PartnerCardPublicView,initial:List<PartnerCardPublicView>):Int {
        val possible=initial.filter {it.cardType==target.cardType && !it.inspired && it.rank!=CardRank.GOLD}
        val index=possible.indexOfFirst {target.primaryPhysicalId in it.memberPhysicalIds}
        if(index<0 || possible.size>12)return Int.MAX_VALUE
        var maximum=0
        for(mask in 1 until (1 shl possible.size)) {
            if(mask and (1 shl index)==0)continue
            val selected=possible.filterIndexed {i,_ -> mask and (1 shl i)!=0}
            if(selected.any {a -> selected.any {b -> a!=b && kotlin.math.abs(a.positionIndex-b.positionIndex)==1}})continue
            maximum=maxOf(maximum,selected.sumOf {it.rank.stars})
        }
        return maximum
    }
}
