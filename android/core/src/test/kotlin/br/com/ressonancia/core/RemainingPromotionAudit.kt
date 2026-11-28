package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.FrozenBotPlannerV5
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Post-selection diagnostics only; no feedback into either frozen candidate. */
internal object RemainingPromotionAudit {
    private fun candidate(s: CombatState): HeroTurnPlan {
        val e=s.ilsa.hand.firstOrNull()
        return RemainingPromotionPlanner(RemainingPromotionVariant.RECEIVE_AND_ELO,
            e?.cardType==CardType.BRIDGE && e.rank!=CardRank.GOLD && !e.inspired && !e.inTransit).plan(s,HeroId.ILSA)
    }
    private fun resolve(s:CombatState,r:HeroTurnPlan,i:HeroTurnPlan)=GameEngine.resolveTurn(s,r,i,
        autoDiscardExcessForHeroes=HeroId.entries.toSet())
    fun run(folder:File) {
        File(folder,"audit.csv").bufferedWriter().use { totals ->
            File(folder,"remaining-invalid.csv").bufferedWriter().use { details ->
                totals.appendLine("phase,baselineTurns,turnsWithReplacedValidIds,validIdsNotRepeated,turnsWithFewerValid,remainingInvalid")
                details.appendLine("phase,seed,route,camp,signal,battle,turn,targetId,type,reason,removal")
                for((phase,seeds) in listOf("exploration" to ((1L..32L).toList()+20261019L),
                    "reserved" to (1001L..1032L).toList(),"holdout" to (2001L..2064L).toList())) {
                    var turns=0;var replacedTurns=0;var replacedIds=0;var countLoss=0;var remaining=0
                    for(newTrajectory in listOf(false,true)) for(seed in seeds) for(route in listOf("vila","rastros"))
                        for(camp in listOf("descansar","ponte")) for(signal in listOf(false,true)) {
                        var adv=AdventureEngine.createNewAdventure("coord","coord",seed,GameMode.SOLO_BOT,HeroId.RHEN)
                        adv=AdventureEngine.commitChoice(adv,"opt_rota_$route","route")
                        for(battle in 0..1) {
                            var s=adv.activeCombat!!;var safety=0
                            while(s.phase==CombatPhase.PLANNING && safety++<40) {
                                val p=s.copy(planRhen=HeroTurnPlan(HeroId.RHEN,isConfirmed=true,
                                    pings=if(signal)listOf(PingType.BRIDGE)else emptyList()))
                                val r=FrozenBotPlannerV5.plan(s,HeroId.RHEN)
                                val result=resolve(p,r,candidate(p))
                                if(!newTrajectory) {
                                    val base=resolve(p,r,FrozenBotPlannerV5.plan(p,HeroId.ILSA))
                                    val old=base.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}
                                    val new=result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map {it.targetPhysicalCardId}
                                    val lost=(old.toSet()-new.toSet()).size
                                    turns++;replacedIds+=lost;if(lost>0)replacedTurns++
                                    if(new.size<old.size)countLoss++
                                    s=base.nextState
                                } else {
                                    for(e in result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>()) {
                                        remaining++
                                        val before=result.events.take(result.events.indexOf(e))
                                        val send=before.filterIsInstance<CombatDomainEvent.BridgeTransferred>().any {e.targetPhysicalCardId in it.memberIds}
                                        val play=before.filterIsInstance<CombatDomainEvent.ActionExecuted>().any {
                                            it.heroId==HeroId.RHEN && it.verb==ActionVerb.PLAY && e.targetPhysicalCardId in it.cardMotion?.physicalCardIds.orEmpty()}
                                        details.appendLine(listOf(phase,seed,route,camp,signal,battle,s.turnNumber,e.targetPhysicalCardId,
                                            s.rhen.findStackByPhysicalId(e.targetPhysicalCardId)?.cardType,e.reason,
                                            if(send)"BRIDGE" else if(play)"PLAY" else "OTHER").joinToString(","))
                                    }
                                    s=result.nextState
                                }
                            }
                            check(s.phase==CombatPhase.VICTORY)
                            if(battle==1)break
                            adv=AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat=s),"win")
                            adv=AdventureEngine.commitChoice(adv,"opt_fogueira_$camp","camp")
                            adv=AdventureEngine.commitChoice(adv,"opt_iniciar_kael","boss")
                        }
                    }
                    val row=listOf(phase,turns,replacedTurns,replacedIds,countLoss,remaining).joinToString(",")
                    totals.appendLine(row);totals.flush();details.flush();println(row)
                }
            }
        }
    }
}
