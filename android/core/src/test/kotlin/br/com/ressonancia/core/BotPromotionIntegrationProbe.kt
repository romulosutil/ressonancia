package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.bot.FrozenBotPlannerV4
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Old shipped policy, studied PASS fallback, and the fully integrated planner. No human evidence. */
object BotPromotionIntegrationProbe {
    private data class Metrics(var adventures: Int = 0, var wins: Int = 0, var turns: Int = 0,
        var valid: Int = 0, var invalid: Int = 0, var usefulSameTurn: Int = 0, var hpLost: Int = 0,
        var bridges: Int = 0, var resonanceBattles: Int = 0, var ownInvalid: Int = 0, var actionFailures: Int = 0) {
        fun record(result: TurnResolutionResult) {
            turns++
            val promoted = mutableListOf<String>()
            for (event in result.events) when (event) {
                is CombatDomainEvent.CardPromoted -> { valid++; promoted += event.targetPhysicalCardId }
                is CombatDomainEvent.PromotionInvalid -> invalid++
                is CombatDomainEvent.DamageDealtToHero -> hpLost += event.hpLost
                is CombatDomainEvent.BridgeTransferred -> bridges++
                is CombatDomainEvent.ActionFailed -> actionFailures++
                is CombatDomainEvent.ActionExecuted -> if (event.verb == ActionVerb.PLAY) {
                    val used = promoted.filter { it in event.cardMotion?.physicalCardIds.orEmpty() }
                    usefulSameTurn += used.size; promoted.removeAll(used.toSet())
                }
                else -> Unit
            }
        }
        fun row(phase: String, policy: String) = listOf(phase, policy, adventures, wins, turns, valid, invalid,
            usefulSameTurn, hpLost, bridges, resonanceBattles, ownInvalid, actionFailures).joinToString(",")
    }
    private fun physicalCards(state: CombatState) = listOf(state.rhen, state.ilsa).flatMap { hero ->
        hero.hand.flatMap { it.members } + hero.drawPile + hero.discardPile + hero.exilePile.map { it.physicalCard }
    }

    @JvmStatic fun main(args: Array<String>) {
        val folder = File(args[0]).apply { mkdirs() }
        File(folder, "integration.csv").bufferedWriter().use { output ->
            output.appendLine("phase,policy,adventures,wins,turns,valid,invalid,usefulSameTurn,hpLost,bridges,resonanceBattles,ownInvalid,actionFailures")
            for ((phase, seeds) in listOf("exploration" to ((1L..32L).toList() + 20261019L), "reserved" to (1001L..1032L).toList()))
                for (policy in listOf("v4", "studied-pass", "v5-integrated")) {
                    val metrics = Metrics()
                    val reasons = sortedMapOf<String, Int>()
                    for (seed in seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte"))
                        for (signal in listOf(false, true)) {
                            var adv = AdventureEngine.createNewAdventure("coord", "coord", seed, GameMode.SOLO_BOT, HeroId.RHEN)
                            adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route")
                            metrics.adventures++
                            for (battle in 0..1) {
                                var state = adv.activeCombat!!
                                val owners = physicalCards(state).associate { it.id to it.owner }
                                var safety = 0
                                while (state.phase == CombatPhase.PLANNING && safety++ < 40) {
                                    val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN, isConfirmed = true,
                                        pings = if (signal) listOf(PingType.BRIDGE) else emptyList()))
                                    val rhen = FrozenBotPlannerV4.plan(state, HeroId.RHEN)
                                    check(rhen == BotPlanner.plan(state, HeroId.RHEN).copy(botPolicyVersion = null)) { "Rhen policy changed" }
                                    val ilsa = when (policy) {
                                        "v4" -> FrozenBotPlannerV4.plan(public, HeroId.ILSA)
                                        "studied-pass" -> PromotionTargetStudy.plan(public, public.publicPartnerStateFor(HeroId.ILSA), PromotionTargetStudy.Variant.SIGNAL_U_WINDOW)
                                        else -> BotPlanner.plan(public, HeroId.ILSA)
                                    }
                                    val result = GameEngine.resolveTurn(public, rhen, ilsa, autoDiscardExcessForHeroes = HeroId.entries.toSet())
                                    metrics.record(result)
                                    for (event in result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>())
                                        reasons[event.reason.name] = (reasons[event.reason.name] ?: 0) + 1
                                    val own = GameEngine.resolveTurn(public, HeroTurnPlan(HeroId.RHEN), ilsa, autoDiscardExcessForHeroes = HeroId.entries.toSet())
                                    metrics.ownInvalid += own.events.count { it is CombatDomainEvent.PromotionInvalid ||
                                        (it is CombatDomainEvent.ActionFailed && it.heroId == HeroId.ILSA) }
                                    state = result.nextState
                                    val cards = physicalCards(state)
                                    check(cards.size == owners.size && cards.associate { it.id to it.owner } == owners) { "Physical IDs/owners changed" }
                                }
                                if (state.resonanceTriggeredThisCombat) metrics.resonanceBattles++
                                if (state.phase != CombatPhase.VICTORY) break
                                if (battle == 1) { metrics.wins++; break }
                                adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = state), "win")
                                adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp")
                                adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "boss")
                            }
                        }
                    if (policy == "v4") check(metrics.valid == 542 && metrics.invalid == if (phase == "exploration") 110 else 100) { "Frozen baseline drift" }
                    check(metrics.ownInvalid == 0) { "Predictable own failures: ${metrics.row(phase, policy)}" }
                    output.appendLine(metrics.row(phase, policy)); output.flush()
                    File(folder, "$phase-$policy-reasons.txt").writeText(reasons.entries.joinToString("\n") { "${it.key}=${it.value}" })
                    println(metrics.row(phase, policy))
                }
        }
    }
}
