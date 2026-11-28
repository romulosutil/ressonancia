package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.FrozenBotPlannerV5
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Fixed Rhen policy; selectors use public/own input, commands are used only by the evaluator. */
object RemainingPromotionIntegrationProbe {
    private data class Case(val s: CombatState, val r: HeroTurnPlan, val i: HeroTurnPlan)
    private data class Stats(var adventures: Int=0,var wins: Int=0,var turns: Int=0,var valid: Int=0,var invalid: Int=0,
        var useful: Int=0,var failedElo: Int=0,var hpLost: Int=0,var resonance: Int=0,var ownInvalid: Int=0,var failures: Int=0,
        var lostValidOnSameTurn: Int=0,var lostValidIds:Int=0) {
        fun record(result: TurnResolutionResult) {
            turns++
            val promotions=mutableListOf<String>()
            val invalids=result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>()
            if(invalids.isNotEmpty()) failedElo++
            for(e in result.events) when(e) {
                is CombatDomainEvent.CardPromoted -> {valid++;promotions+=e.targetPhysicalCardId}
                is CombatDomainEvent.PromotionInvalid -> invalid++
                is CombatDomainEvent.DamageDealtToHero -> hpLost+=e.hpLost
                is CombatDomainEvent.ActionFailed -> failures++
                is CombatDomainEvent.ActionExecuted -> if(e.verb==ActionVerb.PLAY) {
                    val used=promotions.filter {it in e.cardMotion?.physicalCardIds.orEmpty()}; useful+=used.size; promotions.removeAll(used.toSet())
                }
                else -> Unit
            }
        }
        fun row(phase:String,v:RemainingPromotionVariant,fixed:Boolean)=listOf(phase,v,fixed,adventures,wins,turns,valid,invalid,useful,failedElo,hpLost,resonance,ownInvalid,failures,lostValidOnSameTurn,lostValidIds).joinToString(",")
    }
    private fun planner(s:CombatState,v:RemainingPromotionVariant):HeroTurnPlan {
        val edge=s.ilsa.hand.firstOrNull()
        val ownInitialBridge=edge?.cardType==CardType.BRIDGE && edge.rank!=CardRank.GOLD && !edge.inspired && !edge.inTransit
        val studied=RemainingPromotionPlanner(v,ownInitialBridge).plan(s,HeroId.ILSA)
        val integrated=if(v==RemainingPromotionVariant.BASELINE) FrozenBotPlannerV5.plan(s,HeroId.ILSA) else BotPlanner.plan(s,HeroId.ILSA)
        check(studied.copy(botPolicyVersion=null)==integrated.copy(botPolicyVersion=null)) { "Integration differs from frozen candidate" }
        return integrated
    }
    private fun physicalCards(s:CombatState)=listOf(s.rhen,s.ilsa).flatMap {h ->
        h.hand.flatMap {it.members}+h.drawPile+h.discardPile+h.exilePile.map {it.physicalCard}}
    private fun resolve(s:CombatState,r:HeroTurnPlan,i:HeroTurnPlan)=GameEngine.resolveTurn(s,r,i,autoDiscardExcessForHeroes=HeroId.entries.toSet())
    @JvmStatic fun main(args:Array<String>) {
        val folder=File(args[0]).apply {mkdirs()}
        val phase="integration"
        val variants=listOf(RemainingPromotionVariant.BASELINE,RemainingPromotionVariant.RECEIVE_AND_ELO)
        val phases=listOf("exploration" to ((1L..32L).toList()+20261019L),
            "reserved" to (1001L..1032L).toList(),"holdout" to (2001L..2064L).toList())
        File(folder,"$phase.csv").bufferedWriter().use {out ->
            out.appendLine("phase,variant,fixedReplay,adventures,wins,turns,valid,invalid,usefulSameTurn,failedEloActions,hpLost,resonanceBattles,ownInvalid,actionFailures,lostValidOnSameTurn,lostValidIds")
            for((sample,seeds) in phases) {
                val cases=mutableListOf<Case>()
                for(v in variants) {
                    val m=Stats()
                    for(seed in seeds) for(route in listOf("vila","rastros")) for(camp in listOf("descansar","ponte")) for(signal in listOf(false,true)) {
                        var adv=AdventureEngine.createNewAdventure("coord","coord",seed,GameMode.SOLO_BOT,HeroId.RHEN)
                        adv=AdventureEngine.commitChoice(adv,"opt_rota_$route","route");m.adventures++
                        for(battle in 0..1) {
                            var s=adv.activeCombat!!;var safety=0
                            while(s.phase==CombatPhase.PLANNING && safety++<40) {
                                val p=s.copy(planRhen=HeroTurnPlan(HeroId.RHEN,isConfirmed=true,pings=if(signal) listOf(PingType.BRIDGE) else emptyList()))
                                val r=FrozenBotPlannerV5.plan(s,HeroId.RHEN)
                                check(r.copy(botPolicyVersion=null)==BotPlanner.plan(s,HeroId.RHEN).copy(botPolicyVersion=null)) {"Rhen changed"}
                                val i=planner(p,v)
                                if(v==RemainingPromotionVariant.BASELINE) {
                                    check(i==FrozenBotPlannerV5.plan(p,HeroId.ILSA)){"Experimental baseline drift"};cases+=Case(p,r,i)
                                }
                                val result=resolve(p,r,i);m.record(result)
                                val own=resolve(p,HeroTurnPlan(HeroId.RHEN),i)
                                m.ownInvalid+=own.events.count {it is CombatDomainEvent.PromotionInvalid || (it is CombatDomainEvent.ActionFailed && it.heroId==HeroId.ILSA)}
                                val oldCards=physicalCards(s);val newCards=physicalCards(result.nextState)
                                check(oldCards.size==newCards.size && oldCards.associate {it.id to it.owner}==newCards.associate {it.id to it.owner}) {"IDs/owners changed"}
                                s=result.nextState
                            }
                            if(s.resonanceTriggeredThisCombat)m.resonance++
                            if(s.phase!=CombatPhase.VICTORY)break
                            if(battle==1){m.wins++;break}
                            adv=AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat=s),"win")
                            adv=AdventureEngine.commitChoice(adv,"opt_fogueira_$camp","camp")
                            adv=AdventureEngine.commitChoice(adv,"opt_iniciar_kael","boss")
                        }
                    }
                    check(m.ownInvalid==0){"Known own failures: ${m.row(sample,v,false)}"}
                    if(v==RemainingPromotionVariant.BASELINE && sample!="holdout") {
                        check(m.valid==if(sample=="reserved")534 else 544)
                        check(m.invalid==if(sample=="reserved")24 else 38)
                    }
                    check(m.failures==0 && m.wins==m.adventures)
                    out.appendLine(m.row(sample,v,false));out.flush();println(m.row(sample,v,false))
                }
                for(v in variants) {
                    val m=Stats()
                    for(c in cases) {
                        val base=resolve(c.s,c.r,c.i)
                        val result=resolve(c.s,c.r,planner(c.s,v));m.record(result)
                        m.lostValidIds+=(base.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}.toSet()-
                            result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}.toSet()).size
                        m.lostValidOnSameTurn+=maxOf(0,base.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size-result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
                    }
                    check(m.lostValidIds==0 && m.lostValidOnSameTurn==0)
                    out.appendLine(m.row(sample,v,true));out.flush();println(m.row(sample,v,true))
                }
            }
        }
    }
}

