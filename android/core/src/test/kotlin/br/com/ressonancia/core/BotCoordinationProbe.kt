package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Fixed paired sample for coordination, not a reconstruction of human commands or balance evidence. */
object BotCoordinationProbe {
    @JvmStatic fun main(args: Array<String>) {
        val out = File(args[0]).apply { parentFile.mkdirs() }
        val issues = sortedMapOf<String, Int>()
        val examples = linkedMapOf<String, String>()
        var adventures = 0
        var wins = 0
        var promotions = 0
        var turns = 0
        var bridges = 0
        var ownPlanFailures = 0
        for (seed in (1L..32L) + listOf(20261019L)) for (route in listOf("vila", "rastros"))
            for (camp in listOf("descansar", "ponte")) for (signal in listOf(false, true)) {
                var adv = AdventureEngine.createNewAdventure("coord", "coord", seed, GameMode.SOLO_BOT, HeroId.RHEN)
                adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route")
                adventures++
                for (battle in 0..1) {
                    var state = adv.activeCombat!!
                    var safety = 0
                    while (state.phase == CombatPhase.PLANNING && safety++ < 40) {
                        val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN,
                            pings = if (signal) listOf(PingType.BRIDGE) else emptyList(), isConfirmed = true))
                        val rhen = BotPlanner.plan(state, HeroId.RHEN)
                        val ilsa = BotPlanner.plan(public, HeroId.ILSA)
                        val result = GameEngine.resolveTurn(public, rhen, ilsa,
                            autoDiscardExcessForHeroes = HeroId.entries.toSet())
                        // Counterfactual with no partner commands: failures here
                        // are predictable from Ilsa's own actions/public hand.
                        val ownOnly = GameEngine.resolveTurn(public, HeroTurnPlan(HeroId.RHEN), ilsa,
                            autoDiscardExcessForHeroes = HeroId.entries.toSet())
                        ownPlanFailures += ownOnly.events.count { it is CombatDomainEvent.PromotionInvalid ||
                            (it is CombatDomainEvent.ActionFailed && it.heroId == HeroId.ILSA) }
                        turns++
                        for (event in result.events) when (event) {
                            is CombatDomainEvent.PromotionInvalid -> {
                                val key = "promotion:${event.reason}"
                                issues[key] = (issues[key] ?: 0) + 1
                                examples.putIfAbsent(key, "seed=$seed route=$route camp=$camp signal=$signal battle=$battle turn=${state.turnNumber}\n" +
                                    Json.encodeToString(state.copy(planRhen = rhen, planIlsa = ilsa)) + "\n" + Json.encodeToString(event))
                            }
                            is CombatDomainEvent.ActionFailed -> {
                                val key = "${event.heroId}:${event.reason}"
                                issues[key] = (issues[key] ?: 0) + 1
                            }
                            is CombatDomainEvent.CardPromoted -> promotions++
                            is CombatDomainEvent.BridgeTransferred -> bridges++
                            else -> Unit
                        }
                        state = result.nextState
                    }
                    if (state.phase != CombatPhase.VICTORY) break
                    if (battle == 1) { wins++; break }
                    adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = state), "win")
                    adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp")
                    adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "boss")
                }
            }
        out.writeText("policy=${BotPlanner.POLICY_VERSION}\nadventures=$adventures\nwins=$wins\nturns=$turns\nbridges=$bridges\nvalidPromotions=$promotions\nownPlanFailures=$ownPlanFailures\n" +
            issues.entries.joinToString("\n") { "${it.key}=${it.value}" } + "\n")
        File(out.parentFile, out.nameWithoutExtension + "-examples.txt").writeText(examples.values.joinToString("\n\n"))
        println(out.readText())
    }
}
