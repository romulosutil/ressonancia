package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.*
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Paired exploratory bot simulation; both decks use the same current policy, never human evidence. */
object ImpactoComparisonProbe {
    private val failureReasons = sortedMapOf<String, Int>()
    @JvmStatic fun main(args: Array<String>) {
        val folder = File(args[0]).apply { mkdirs() }
        val variants = linkedMapOf("corte_b3" to RulesetConfig(), "impacto_t1" to RulesetCatalogue.defaultRuleset)
        File(folder,"comparison.csv").bufferedWriter().use { out ->
            out.appendLine("variant,sample,seed,route,camp,policy,encounterOutcome,encounterTurns,kaelOutcome,kaelTurns,rhenHpLoss,ilsaHpLoss,rhenDamageHp,ilsaDamageHp,rhenUsedU,ilsaUsedU,resonance,failedActions")
            for ((name,config) in variants) for ((sample,seeds) in listOf("exploration" to (1L..16L), "reserved" to (1001L..1016L)))
                for(seed in seeds) for(route in listOf("vila","rastros")) for(camp in listOf("descansar","ponte")) for(policy in listOf("BOT","BOT_PONTE")) {
                    var adv = AdventureEngine.createNewAdventure("impact-probe","impact-probe",seed,GameMode.SOLO_BOT,HeroId.RHEN,config)
                    adv = AdventureEngine.commitChoice(adv,"opt_rota_$route","route",config=config)
                    val enc = fight(adv.activeCombat!!,policy,config)
                    if(enc.state.phase != CombatPhase.VICTORY) {
                        out.appendLine(listOf(name,sample,seed,route,camp,policy,enc.state.phase,enc.turns,"NOT_REACHED",0,0,0,0,0,false,false,false,enc.failures).joinToString(","))
                        continue
                    }
                    adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat=enc.state),"win",config)
                    adv = AdventureEngine.commitChoice(adv,"opt_fogueira_$camp","camp",config=config)
                    adv = AdventureEngine.commitChoice(adv,"opt_iniciar_kael","boss",config=config)
                    val boss = fight(adv.activeCombat!!,policy,config)
                    val s = boss.state
                    out.appendLine(listOf(name,sample,seed,route,camp,policy,enc.state.phase,enc.turns,s.phase,boss.turns,
                        boss.lossRhen,boss.lossIlsa,boss.rhenDamage,boss.ilsaDamage,s.rhen.firstUltimateUsedTurn!=null,s.ilsa.firstUltimateUsedTurn!=null,
                        s.resonanceTriggeredThisCombat,enc.failures+boss.failures).joinToString(","))
                }
        }
        File(folder,"failure-reasons.txt").writeText(failureReasons.entries.joinToString("\n") { "${it.key}=${it.value}" })
        println("512 paired bot adventures written to $folder; policy=${BotPlanner.POLICY_VERSION}")
    }
    private data class Fight(val state:CombatState,val turns:Int,val lossRhen:Int,val lossIlsa:Int,val rhenDamage:Int,val ilsaDamage:Int,val failures:Int)
    private fun fight(initial:CombatState,policy:String,config:RulesetConfig):Fight {
        var s=initial
        var turns=0
        val events=mutableListOf<CombatDomainEvent>()
        while(s.phase==CombatPhase.PLANNING && turns<40) {
            val pings=if(policy=="BOT_PONTE") listOf(PingType.BRIDGE) else emptyList()
            val public=s.copy(planRhen=HeroTurnPlan(HeroId.RHEN,pings=pings),planIlsa=HeroTurnPlan(HeroId.ILSA,pings=pings))
            val result=GameEngine.resolveTurn(public,BotPlanner.plan(public,HeroId.RHEN,config=config),BotPlanner.plan(public,HeroId.ILSA,config=config),
                "${initial.combatId}_${turns++}",autoDiscardExcessForHeroes=setOf(HeroId.RHEN,HeroId.ILSA),config=config)
            result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().forEach { event ->
                val key = "${config.rulesetVersion}: ${event.reason.name}"
                failureReasons[key] = (failureReasons[key] ?: 0) + 1
            }
            events+=result.events
            s=result.nextState
        }
        val incoming=events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
        val damage=events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filterNot { it.isResonance }
        return Fight(s,turns,incoming.filter { it.targetHeroId==HeroId.RHEN }.sumOf { it.hpLost },incoming.filter { it.targetHeroId==HeroId.ILSA }.sumOf { it.hpLost },
            damage.filter { it.sourceHeroId==HeroId.RHEN }.sumOf { it.hpLost },damage.filter { it.sourceHeroId==HeroId.ILSA }.sumOf { it.hpLost },
            events.filterIsInstance<CombatDomainEvent.ActionFailed>().size)
    }
}
