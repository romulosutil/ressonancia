package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.FrozenBotPlannerV7
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Diagnostics may inspect resolved commands; the candidate selectors never receive them. */
object FourPromotionStudy {
    @JvmStatic fun main(args: Array<String>) {
        val folder = File(args[0]).apply { mkdirs() }
        val phase = args.getOrElse(1) { "diagnosis" }

        if(phase != "diagnosis") { FourPromotionEvaluation.run(folder,phase); return }
        File(folder, "diagnosis.csv").bufferedWriter().use { out ->
            File(folder, "failure-states.jsonl").bufferedWriter().use { states ->
                out.appendLine("phase,seed,route,camp,signal,battle,turn,outcome,reason,targetId,type,rank,initiative,eloSlot,rhenU,rhenUWindows,ilsaU,enemyHpPct,ownEdge,ownEdgeAfterMove,removal,removalSlot,targets,validInTurn")
                for ((phase,seeds) in listOf("exploration" to ((1L..32L).toList()+20261019L),"reserved" to (1001L..1032L).toList(),"priorHoldout" to (2001L..2064L).toList(),"priorConfirmation" to (3001L..3128L).toList())) {
                    var valid = 0; var invalid = 0; var wins = 0
                    for(seed in seeds) for(route in listOf("vila","rastros")) for(camp in listOf("descansar","ponte")) for(signal in listOf(false,true)) {
                        var adv = AdventureEngine.createNewAdventure("coord","coord",seed,GameMode.SOLO_BOT,HeroId.RHEN)
                        adv = AdventureEngine.commitChoice(adv,"opt_rota_$route","route")
                        for(battle in 0..1) {
                            var s = adv.activeCombat!!; var safety = 0
                            while(s.phase == CombatPhase.PLANNING && safety++ < 40) {
                                val public = s.copy(planRhen = HeroTurnPlan(HeroId.RHEN,isConfirmed=true,pings=if(signal) listOf(PingType.BRIDGE) else emptyList()))
                                val rhen = FrozenBotPlannerV7.plan(s,HeroId.RHEN)
                                val ilsa = FrozenBotPlannerV7.plan(public,HeroId.ILSA)
                                val result = GameEngine.resolveTurn(public,rhen,ilsa,autoDiscardExcessForHeroes=HeroId.entries.toSet())
                                val elo = result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().firstOrNull {
                                    it.verb == ActionVerb.PLAY && it.abilityId == CardAbilityId.ELO_INSPIRACAO
                                }
                                val slot = elo?.slotLabel?.toIntOrNull() ?: 0
                                val ownMoved = ilsa.freeMove?.let { GameEngine.simulateOwnActionForBot(public,HeroId.ILSA,"M",it,br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset) } ?: public
                                val failed = result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>()
                                val promoted = result.events.filterIsInstance<CombatDomainEvent.CardPromoted>()
                                valid += promoted.size; invalid += failed.size
                                if(failed.isNotEmpty()) states.appendLine(kotlinx.serialization.json.buildJsonObject {
                                    put("sample",kotlinx.serialization.json.JsonPrimitive(phase))
                                    put("seed",kotlinx.serialization.json.JsonPrimitive(seed))
                                    put("turn",kotlinx.serialization.json.JsonPrimitive(s.turnNumber))
                                    put("initiative",kotlinx.serialization.json.JsonPrimitive(s.initiative.name))
                                    put("publicPartner",Json.encodeToJsonElement(PartnerPublicState.serializer(),public.publicPartnerStateFor(HeroId.ILSA)))
                                    put("ownHand",Json.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(HandStack.serializer()),s.ilsa.hand))
                                    put("ownSparks",kotlinx.serialization.json.JsonPrimitive(s.ilsa.sparks))
                                    put("events",Json.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(CombatDomainEvent.serializer()),result.events))
                                    put("ownUltimate",kotlinx.serialization.json.JsonPrimitive(s.ilsa.ultimateState.name))
                                    put("ownUltimateWindows",kotlinx.serialization.json.JsonPrimitive(s.ilsa.ultimateTurnsRemaining))
                                    put("enemies",Json.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(EnemyCombatState.serializer()),s.enemies))
                                    put("ownPlan",Json.encodeToJsonElement(HeroTurnPlan.serializer(),ilsa))
                                }.toString())
                                for(event in result.events) {
                                    val id = when(event) { is CombatDomainEvent.CardPromoted -> event.targetPhysicalCardId; is CombatDomainEvent.PromotionInvalid -> event.targetPhysicalCardId; else -> continue }
                                    val index = result.events.indexOf(event)
                                    val earlier = result.events.take(index)
                                    val sent = earlier.filterIsInstance<CombatDomainEvent.BridgeTransferred>().firstOrNull { it.fromHero == HeroId.RHEN && id in it.memberIds }
                                    val action = earlier.filterIsInstance<CombatDomainEvent.ActionExecuted>().firstOrNull { it.heroId == HeroId.RHEN &&
                                        ((it.verb == ActionVerb.PLAY && id in it.cardMotion?.physicalCardIds.orEmpty()) ||
                                            (sent != null && it.verb == ActionVerb.BRIDGE && it.originPhysicalCardId in sent.memberIds)) }
                                    val target = s.rhen.findStackByPhysicalId(id)
                                    out.appendLine(listOf(phase,seed,route,camp,signal,battle,s.turnNumber,
                                        if(event is CombatDomainEvent.CardPromoted) "valid" else "invalid",
                                        (event as? CombatDomainEvent.PromotionInvalid)?.reason ?: "",id,target?.cardType,target?.rank,
                                        s.initiative,slot,s.rhen.ultimateState,s.rhen.ultimateTurnsRemaining,s.ilsa.ultimateState,
                                        s.enemies.filter {it.isAlive}.maxOf {it.hp*100/it.maxHp},s.ilsa.hand.firstOrNull()?.cardType,
                                        ownMoved.ilsa.hand.firstOrNull()?.cardType,if(sent!=null) "BRIDGE" else action?.verb ?: "",action?.slotLabel ?: "",
                                        (ilsa.paidActions.getOrNull(slot-1)?.target as? ActionTarget.PromotionTargets)?.targetPhysicalCardIds?.size ?: 0,promoted.size).joinToString(","))
                                }
                                s = result.nextState
                            }
                            if(s.phase != CombatPhase.VICTORY) break
                            if(battle == 1) {wins++; break}
                            adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat=s),"win")
                            adv = AdventureEngine.commitChoice(adv,"opt_fogueira_$camp","camp")
                            adv = AdventureEngine.commitChoice(adv,"opt_iniciar_kael","boss")
                        }
                    }
                    println("$phase valid=$valid invalid=$invalid wins=$wins")
                    check(valid == when(phase){"exploration" -> 612; "reserved" -> 614; "priorHoldout" -> 1110; else -> 2352})
                    check(invalid == when(phase){"exploration" -> 8; "reserved" -> 4; "priorHoldout" -> 26; else -> 38})
                    out.flush(); states.flush()
                }
            }
        }
    }
}


