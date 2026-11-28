package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.FrozenBotPlannerV7
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File
import kotlinx.serialization.json.*

/** Fixed Rhen policy; selectors use public/own input, commands are used only by the evaluator. */
internal object FourPromotionEvaluation {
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
        fun row(phase:String,v:FourVariant,fixed:Boolean)=listOf(phase,v,fixed,adventures,wins,turns,valid,invalid,useful,failedElo,hpLost,resonance,ownInvalid,failures,lostValidOnSameTurn,lostValidIds).joinToString(",")
    }
    internal fun planner(s:CombatState,v:FourVariant):HeroTurnPlan {
        val base=FrozenBotPlannerV7.plan(s,HeroId.ILSA)
        val public=s.publicPartnerStateFor(HeroId.ILSA)
        if(v==FourVariant.BASELINE)return base
        val promoted=base.paidActions.any {it.target is ActionTarget.PromotionTargets}
        if((v.lateEmpty || v.ultimateExtra) && promoted)return base
        if(v.noMove && !FourPromotionPolicy.hasLatePair(base,public,s.initiative))return base
        return FourPromotionPlanner(v,public).plan(s,HeroId.ILSA,public)
    }
    private fun physicalCards(s:CombatState)=listOf(s.rhen,s.ilsa).flatMap {h ->
        h.hand.flatMap {it.members}+h.drawPile+h.discardPile+h.exilePile.map {it.physicalCard}}
    private fun resolve(s:CombatState,r:HeroTurnPlan,i:HeroTurnPlan)=GameEngine.resolveTurn(s,r,i,autoDiscardExcessForHeroes=HeroId.entries.toSet())
    fun run(folder:File,phase:String) {
        val variants=when(phase) {
            "screen" -> FourVariant.entries
            "refine" -> listOf(FourVariant.BASELINE,FourVariant.LATE_ATTACK_REPLACE,FourVariant.BOUNDED_PAIR_GUARD)
            "confirm" -> listOf(FourVariant.BASELINE,FourVariant.BOUNDED_PAIR_GUARD)
            else -> listOf(FourVariant.BASELINE,FourVariant.ONE_MOVE_APPEND)
        }
        val lostDetails=File(folder,"$phase-lost-valid.jsonl").apply {writeText("")}
        val invalidDetails=File(folder,"$phase-invalid.csv").apply {
            writeText("phase,variant,seed,route,camp,signal,battle,turn,targetId,type,reason,removal\n")}
        val phases=when(phase) {
            "screen", "refine" -> listOf("exploration" to ((1L..32L).toList()+20261019L),"reserved" to (1001L..1032L).toList())
            "holdout" -> listOf("holdout" to (4001L..4256L).toList())
            else -> listOf("exploration" to ((1L..32L).toList()+20261019L),"reserved" to (1001L..1032L).toList(),
                "priorHoldout" to (2001L..2064L).toList(),"priorConfirmation" to (3001L..3128L).toList())
        }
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
                                val r=FrozenBotPlannerV7.plan(s,HeroId.RHEN)
                                check(r.copy(botPolicyVersion=null)==BotPlanner.plan(s,HeroId.RHEN).copy(botPolicyVersion=null)) {"Rhen changed"}
                                val i=planner(p,v)
                                if(v==FourVariant.BASELINE) {
                                    check(i==FrozenBotPlannerV7.plan(p,HeroId.ILSA)){"Experimental baseline drift"};cases+=Case(p,r,i)
                                }
                                val result=resolve(p,r,i);m.record(result)
                                for(e in result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>()) {
                                    val earlier=result.events.take(result.events.indexOf(e))
                                    val send=earlier.filterIsInstance<CombatDomainEvent.BridgeTransferred>().any {e.targetPhysicalCardId in it.memberIds}
                                    val play=earlier.filterIsInstance<CombatDomainEvent.ActionExecuted>().any {
                                        it.heroId==HeroId.RHEN && it.verb==ActionVerb.PLAY && e.targetPhysicalCardId in it.cardMotion?.physicalCardIds.orEmpty()}
                                    invalidDetails.appendText(listOf(sample,v,seed,route,camp,signal,battle,s.turnNumber,e.targetPhysicalCardId,
                                        s.rhen.findStackByPhysicalId(e.targetPhysicalCardId)?.cardType,e.reason,
                                        if(send)"BRIDGE"else if(play)"PLAY"else"OTHER").joinToString(",")+"\n")
                                }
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
                    check(v!=FourVariant.BASELINE || m.ownInvalid==0){"Known own failures: ${m.row(sample,v,false)}"}
                    if(v==FourVariant.BASELINE && sample!="holdout") {
                        check(m.valid==when(sample){"reserved"->614;"exploration"->612;"priorHoldout"->1110;else->2352})
                        check(m.invalid==when(sample){"reserved"->4;"exploration"->8;"priorHoldout"->26;else->38})
                    }
                    check(v!=FourVariant.BASELINE || (m.failures==0 && m.wins==m.adventures))
                    out.appendLine(m.row(sample,v,false));out.flush();println(m.row(sample,v,false))
                }
                for(v in variants) {
                    val m=Stats()
                    for(c in cases) {
                        val base=resolve(c.s,c.r,c.i)
                        val result=resolve(c.s,c.r,planner(c.s,v));m.record(result)
                        val oldIds=base.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}.toSet()
                        val newIds=result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}.toSet()
                        if((oldIds-newIds).isNotEmpty())lostDetails.appendText(buildJsonObject {
                            put("phase",sample);put("variant",v.name);put("turn",c.s.turnNumber);put("initiative",c.s.initiative.name)
                            put("publicPartner",Json.encodeToJsonElement(PartnerPublicState.serializer(),c.s.publicPartnerStateFor(HeroId.ILSA)))
                            put("own",Json.encodeToJsonElement(HeroCombatState.serializer(),c.s.ilsa))
                            put("lost",JsonArray((oldIds-newIds).map {JsonPrimitive(it)}))
                            put("enemyHp",JsonArray(c.s.enemies.filter {it.isAlive}.map {JsonPrimitive("${it.hp}/${it.maxHp}")}))
                        }.toString()+"\n")
                        m.lostValidIds+=(base.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}.toSet()-
                            result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}.toSet()).size
                        m.lostValidOnSameTurn+=maxOf(0,base.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size-result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
                    }
                    // Preservation is a selection gate, not a reason to hide rejected experiments.
                    out.appendLine(m.row(sample,v,true));out.flush();println(m.row(sample,v,true))
                }
            }
        }
    }
}




