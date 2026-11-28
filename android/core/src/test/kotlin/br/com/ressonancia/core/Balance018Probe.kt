package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Paired deterministic bot experiment, never a human playtest. No policy or U-ready fixture changes. */
object Balance018Probe {
    @JvmStatic fun main(args: Array<String>) {
        val folder = File(args[0]).apply { mkdirs() }
        val baseline = RulesetConfig(rulesetVersion = "5.0-B.2", sparkMeterMax = 8,
            ultimateExpiredResetSparks = 4, resonanceFixedDamage = 30, rhenUltimateDamage = 40,
            ecoLoboBiteDamage = 6, ecoLoboComplementaryTargets = false, kaelMaxHp = 640, kaelPhase2ThresholdHp = 320)
        val variants = linkedMapOf(
            "baseline_b2" to baseline,
            "cadence_only" to baseline.copy(sparkMeterMax = 6, ultimateExpiredResetSparks = 3),
            "hp_only" to baseline.copy(kaelMaxHp = 540, kaelPhase2ThresholdHp = 270),
            "power_only" to baseline.copy(rhenUltimateDamage = 60, resonanceFixedDamage = 50),
            "wolves_only" to baseline.copy(ecoLoboBiteDamage = 8),
            "pack_only" to baseline.copy(ecoLoboComplementaryTargets = true),
            "combined_basic" to RulesetConfig(ecoLoboComplementaryTargets = false),
            "combined_b3" to RulesetConfig())
        val header = "variant,sample,seed,route,camp,policy,encounterOutcome,encounterTurns,encounterHpLossRhen,encounterHpLossIlsa,kaelOutcome,kaelTurns,kaelHpLossRhen,kaelHpLossIlsa,kaelDamageHp,kaelDamageGuard,kaelOverkill,rhenReady,ilsaReady,rhenUsed,ilsaUsed,resonance,fallen,bridgeSends,bridgeMerges,failedActions,rhenEndHp,ilsaEndHp"
        val out = File(folder, "balance018.csv")
        out.bufferedWriter().use { writer ->
            writer.appendLine(header)
            for ((name, config) in variants) {
                for ((sample, seeds) in listOf("exploration" to (1L..64L).toList() + 20261019L,
                    "holdout" to (1001L..1064L).toList())) {
                    for (seed in seeds) for (route in listOf("vila", "rastros"))
                        for (camp in listOf("descansar", "ponte")) for (policy in listOf("BOT", "BOT_PONTE")) {
                            var adv = AdventureEngine.createNewAdventure("probe018", "probe018", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
                            adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
                            val encounter = fight(adv.activeCombat!!, policy, config)
                            val prefix = listOf(name, sample, seed, route, camp, policy, encounter.state.phase, encounter.turns,
                                encounter.lossRhen, encounter.lossIlsa)
                            if (encounter.state.phase != CombatPhase.VICTORY) {
                                writer.appendLine((prefix + listOf("NOT_REACHED",0,0,0,0,0,0,"","","","",false,true,0,0,0,0,0)).joinToString(","))
                                continue
                            }
                            adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = encounter.state), "win", config)
                            adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
                            adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
                            val boss = fight(adv.activeCombat!!, policy, config)
                            val s = boss.state
                            writer.appendLine((prefix + listOf(s.phase, boss.turns, boss.lossRhen, boss.lossIlsa,
                                boss.damageHp, boss.damageGuard, boss.overkill, s.rhen.firstUltimateReadyTurn ?: "",
                                s.ilsa.firstUltimateReadyTurn ?: "", s.rhen.firstUltimateUsedTurn ?: "", s.ilsa.firstUltimateUsedTurn ?: "",
                                s.resonanceTriggeredThisCombat, s.rhen.isFallen || s.ilsa.isFallen, boss.bridgeSends,
                                boss.bridgeMerges, boss.failures, s.rhen.hp, s.ilsa.hp)).joinToString(","))
                        }
                    println("$name $sample completed")
                }
            }
        }
        println("Wrote $out")
    }

    private data class Fight(val state: CombatState, val turns: Int, val lossRhen: Int, val lossIlsa: Int,
        val damageHp: Int, val damageGuard: Int, val overkill: Int, val bridgeSends: Int, val bridgeMerges: Int, val failures: Int)

    private fun fight(initial: CombatState, policy: String, config: RulesetConfig): Fight {
        var state = initial
        var turns = 0
        val events = mutableListOf<CombatDomainEvent>()
        while (state.phase == CombatPhase.PLANNING && turns < 40) {
            val pings = if (policy == "BOT_PONTE") listOf(PingType.BRIDGE) else emptyList()
            val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN, pings = pings),
                planIlsa = HeroTurnPlan(HeroId.ILSA, pings = pings))
            val result = GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = config),
                BotPlanner.plan(public, HeroId.ILSA, config = config), "${initial.combatId}_${turns++}",
                autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
            events += result.events
            state = result.nextState
        }
        val heroDamage = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
        val enemyDamage = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
        val bridges = events.filterIsInstance<CombatDomainEvent.BridgeTransferred>()
        return Fight(state, turns, heroDamage.filter { it.targetHeroId == HeroId.RHEN }.sumOf { it.hpLost },
            heroDamage.filter { it.targetHeroId == HeroId.ILSA }.sumOf { it.hpLost },
            enemyDamage.sumOf { it.hpLost }, enemyDamage.sumOf { it.absorbedByGuard }, enemyDamage.sumOf { it.overkillDamage },
            bridges.size, bridges.count { it.mergedWithReceiverBridge }, events.filterIsInstance<CombatDomainEvent.ActionFailed>().size)
    }
}
