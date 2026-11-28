package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.FrozenBotPlannerV4 as BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Research-only retargeting before confirmation; never included in the APK. */
object PromotionTargetStudy {
    enum class Variant { BASELINE, LAST_LATE, SIGNAL_LAST, POSTURE_LATE, COMBINED,
        AVOID_SIGNAL_BRIDGE, SIGNAL_U_WINDOW, AVOID_LATE_BRIDGE, NO_LATE_ELO }

    /** The selector's entire input is public. It cannot receive a secret plan or card name. */
    internal fun targets(partner: PartnerPublicState, rank: CardRank, slot: Int,
                         initiative: HeroId, variant: Variant): List<String> {
        val late = initiative == HeroId.RHEN || slot > 0
        val earlierWindows = slot + if (initiative == HeroId.RHEN) 1 else 0
        val firstUltimateWindow = earlierWindows == 1 && partner.ultimateState == UltimateState.READY
        val eloSpec = RulesetCatalogue.cardDefinition(CardAbilityId.ELO_INSPIRACAO, RulesetCatalogue.defaultRuleset).spec(rank)
        if (variant == Variant.NO_LATE_ELO && late) return emptyList()
        val eligible = partner.handView.filter { target ->
            !target.inTransit && target.rank != CardRank.GOLD &&
                !(late && target.cardType == CardType.BRIDGE && (variant == Variant.AVOID_LATE_BRIDGE ||
                    (variant == Variant.AVOID_SIGNAL_BRIDGE && PingType.BRIDGE in partner.pings) ||
                    (variant == Variant.SIGNAL_U_WINDOW && PingType.BRIDGE in partner.pings && !firstUltimateWindow))) &&
                (rank == CardRank.GOLD || target.rank == CardRank.BRONZE) &&
                (target.inspired || (partner.handView.none { it.cardType == target.cardType && it.inTransit } &&
                    partner.handView.filter { it.cardType == target.cardType && !it.inspired && it.rank != CardRank.GOLD }
                        .sumOf { it.rank.stars } <= if (rank == CardRank.GOLD) CardRank.SILVER.stars else CardRank.BRONZE.stars))
        }
        fun typeScore(card: PartnerCardPublicView): Int {
            if (!late || variant in setOf(Variant.LAST_LATE, Variant.BASELINE, Variant.NO_LATE_ELO,
                    Variant.AVOID_SIGNAL_BRIDGE, Variant.SIGNAL_U_WINDOW, Variant.AVOID_LATE_BRIDGE))
                return if (card.cardType == CardType.ATTACK) 0 else 1
            val signalRisk = when (card.cardType) {
                CardType.BRIDGE -> PingType.BRIDGE in partner.pings
                CardType.ATTACK -> PingType.ATTACK in partner.pings
                CardType.POSTURE -> PingType.DEFEND in partner.pings
                else -> false
            }
            return when (variant) {
                Variant.SIGNAL_LAST -> (if (signalRisk) 4 else 0) + if (card.cardType == CardType.ATTACK) 0 else 1
                Variant.POSTURE_LATE -> when (card.cardType) { CardType.POSTURE -> 0; CardType.ATTACK -> 1; else -> 2 }
                Variant.COMBINED -> (if (signalRisk) 4 else 0) + when (card.cardType) {
                    CardType.POSTURE -> 0; CardType.ATTACK -> 1; else -> 2
                }
                else -> error("Unexpected variant")
            }
        }
        return eligible.sortedWith(compareBy<PartnerCardPublicView> { typeScore(it) }
            .thenBy { if (rank == CardRank.GOLD) it.rank.stars else 0 }
            .thenBy { if (late && variant in setOf(Variant.LAST_LATE, Variant.SIGNAL_LAST,
                    Variant.POSTURE_LATE, Variant.COMBINED)) -it.positionIndex else it.positionIndex })
            .take(eloSpec.promotionMaxTargets).map { it.primaryPhysicalId }
    }

    internal fun plan(state: CombatState, public: PartnerPublicState, variant: Variant): HeroTurnPlan {
        val original = BotPlanner.plan(state, HeroId.ILSA, public)
        if (variant == Variant.BASELINE) return original
        // Own-prefix simulation, exactly as in the planner. No partner command is executed here.
        var sim = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        original.freeMove?.let { sim = GameEngine.simulateOwnActionForBot(sim, HeroId.ILSA, "M", it, RulesetCatalogue.defaultRuleset) }
        var request: PromotionRequest? = null
        val actions = original.paidActions.mapIndexed { slot, originalAction ->
            val action = if (originalAction.target is ActionTarget.PromotionTargets) {
                val ownCard = sim.ilsa.findStackByPhysicalId(originalAction.originPhysicalCardId!!)!!
                val currentPublic = public.copy(handView = sim.publicPartnerStateFor(HeroId.ILSA).handView)
                val ids = targets(currentPublic, ownCard.rank, slot, state.initiative, variant)
                if (ids.isEmpty()) PlannedAction.pass() else {
                    request = PromotionRequest(slot + 1, ids)
                    originalAction.copy(target = ActionTarget.PromotionTargets(ids))
                }
            } else originalAction
            sim = GameEngine.simulateOwnActionForBot(sim, HeroId.ILSA, (slot + 1).toString(), action, RulesetCatalogue.defaultRuleset)
            action
        }
        return original.copy(paidActions = actions, promotionRequest = request)
    }

    private data class TurnCase(val state: CombatState, val rhen: HeroTurnPlan, val ilsa: HeroTurnPlan)
    private data class Metrics(val phase: String, val variant: Variant, val replay: Boolean = false,
        var adventures: Int = 0, var wins: Int = 0, var turns: Int = 0, var valid: Int = 0, var invalid: Int = 0,
        var eloActions: Int = 0, var usefulSameTurn: Int = 0, var bridges: Int = 0, var resonanceBattles: Int = 0,
        var ownInvalid: Int = 0, var actionFailures: Int = 0, var hpLost: Int = 0, var effectiveDamage: Int = 0,
        var rhenUltimateBattles: Int = 0, var ilsaUltimateBattles: Int = 0) {
        fun record(result: TurnResolutionResult) {
            turns++
            val promoted = mutableListOf<String>()
            for (event in result.events) when (event) {
                is CombatDomainEvent.CardPromoted -> { valid++; promoted += event.targetPhysicalCardId }
                is CombatDomainEvent.PromotionInvalid -> invalid++
                is CombatDomainEvent.BridgeTransferred -> bridges++
                is CombatDomainEvent.DamageDealtToHero -> hpLost += event.hpLost
                is CombatDomainEvent.DamageDealtToEnemy -> effectiveDamage += event.hpLost
                is CombatDomainEvent.ActionFailed -> actionFailures++
                is CombatDomainEvent.ActionExecuted -> {
                    if (event.abilityId == CardAbilityId.ELO_INSPIRACAO && event.verb == ActionVerb.PLAY) eloActions++
                    if (event.verb == ActionVerb.PLAY) {
                        val played = event.cardMotion?.physicalCardIds.orEmpty()
                        val used = promoted.filter { it in played }
                        usefulSameTurn += used.size
                        promoted.removeAll(used.toSet())
                    }
                }
                else -> Unit
            }
        }
        fun csv() = listOf(phase, variant, replay, adventures, wins, turns, valid, invalid, eloActions, usefulSameTurn,
            bridges, resonanceBattles, ownInvalid, actionFailures, hpLost, effectiveDamage, rhenUltimateBattles, ilsaUltimateBattles).joinToString(",")
    }

    @JvmStatic fun main(args: Array<String>) {
        val folder = File(args[0]).apply { mkdirs() }
        val phase = args.getOrElse(1) { "exploration" }
        val seeds = if (phase.startsWith("exploration")) (1L..32L).toList() + 20261019L else (1001L..1032L).toList()
        val variants = when (phase) {
            "exploration" -> listOf(Variant.BASELINE, Variant.LAST_LATE, Variant.SIGNAL_LAST,
                Variant.POSTURE_LATE, Variant.COMBINED, Variant.NO_LATE_ELO)
            "exploration-targeted" -> listOf(Variant.BASELINE, Variant.AVOID_SIGNAL_BRIDGE, Variant.AVOID_LATE_BRIDGE)
            "exploration-ultimate" -> listOf(Variant.BASELINE, Variant.SIGNAL_U_WINDOW)
            else -> listOf(Variant.BASELINE, Variant.AVOID_SIGNAL_BRIDGE, Variant.SIGNAL_U_WINDOW, Variant.AVOID_LATE_BRIDGE)
        }
        val cases = mutableListOf<TurnCase>()
        val header = "phase,variant,fixedReplay,adventures,wins,turns,valid,invalid,eloActions,usefulSameTurn,bridges,resonanceBattles,ownInvalid,actionFailures,hpLost,effectiveDamage,rhenUltimateBattles,ilsaUltimateBattles"
        val diagnosis = File(folder, "$phase-failures.csv").bufferedWriter()
        diagnosis.appendLine("seed,route,camp,signal,battle,turn,initiative,eloSlot,priorRhenWindows,type,rank,removal,removalSlot")
        val promotions = File(folder, "$phase-promotions.csv").bufferedWriter()
        promotions.appendLine("seed,route,camp,signal,battle,turn,initiative,eloSlot,outcome,type,rank")
        File(folder, "$phase.csv").bufferedWriter().use { output ->
            output.appendLine(header)
            for (variant in variants) {
                val metrics = Metrics(phase, variant)
                for (seed in seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte"))
                    for (signal in listOf(false, true)) {
                        var adv = AdventureEngine.createNewAdventure("coord", "coord", seed, GameMode.SOLO_BOT, HeroId.RHEN)
                        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route")
                        metrics.adventures++
                        for (battle in 0..1) {
                            var state = adv.activeCombat!!
                            var safety = 0
                            while (state.phase == CombatPhase.PLANNING && safety++ < 40) {
                                val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN,
                                    pings = if (signal) listOf(PingType.BRIDGE) else emptyList(), isConfirmed = true))
                                val rhen = BotPlanner.plan(state, HeroId.RHEN)
                                val ilsa = plan(public, public.publicPartnerStateFor(HeroId.ILSA), variant)
                                val result = resolve(public, rhen, ilsa)
                                metrics.record(result)
                                val own = resolve(public, HeroTurnPlan(HeroId.RHEN), ilsa)
                                metrics.ownInvalid += own.events.count { it is CombatDomainEvent.PromotionInvalid ||
                                    (it is CombatDomainEvent.ActionFailed && it.heroId == HeroId.ILSA) }
                                if (variant == Variant.BASELINE) {
                                    cases += TurnCase(public, rhen, ilsa)
                                    val eloAction = result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
                                        .firstOrNull { it.abilityId == CardAbilityId.ELO_INSPIRACAO && it.verb == ActionVerb.PLAY }
                                    for (event in result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>()) {
                                        val target = public.rhen.findStackByPhysicalId(event.targetPhysicalCardId)
                                        val removedBy = result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().firstOrNull {
                                            it.heroId == HeroId.RHEN && it.verb in setOf(ActionVerb.PLAY, ActionVerb.BRIDGE) &&
                                                event.targetPhysicalCardId in it.cardMotion?.physicalCardIds.orEmpty()
                                        }
                                        val eloSlot = eloAction?.slotLabel?.toInt() ?: 0
                                        val bridgeRemoval = result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>()
                                            .firstOrNull { it.fromHero == HeroId.RHEN && event.targetPhysicalCardId in it.memberIds }
                                        val bridgeAction = bridgeRemoval?.let { transfer -> result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
                                            .firstOrNull { it.heroId == HeroId.RHEN && it.verb == ActionVerb.BRIDGE && it.originPhysicalCardId in transfer.memberIds } }
                                        diagnosis.appendLine(listOf(seed, route, camp, signal, battle, state.turnNumber, state.initiative,
                                            eloSlot, if (state.initiative == HeroId.RHEN) eloSlot else eloSlot - 1,
                                            target?.cardType, target?.rank, if (bridgeRemoval != null) "BRIDGE" else removedBy?.verb,
                                            bridgeAction?.slotLabel ?: removedBy?.slotLabel).joinToString(","))
                                    }
                                    for (event in result.events) {
                                        val id = when (event) {
                                            is CombatDomainEvent.CardPromoted -> event.targetPhysicalCardId
                                            is CombatDomainEvent.PromotionInvalid -> event.targetPhysicalCardId
                                            else -> continue
                                        }
                                        val target = public.rhen.findStackByPhysicalId(id)
                                        promotions.appendLine(listOf(seed, route, camp, signal, battle, state.turnNumber,
                                            state.initiative, eloAction?.slotLabel, if (event is CombatDomainEvent.CardPromoted) "valid" else "invalid",
                                            target?.cardType, target?.rank).joinToString(","))
                                    }
                                }
                                state = result.nextState
                            }
                            if (state.resonanceTriggeredThisCombat) metrics.resonanceBattles++
                            if (state.rhen.firstUltimateUsedTurn != null) metrics.rhenUltimateBattles++
                            if (state.ilsa.firstUltimateUsedTurn != null) metrics.ilsaUltimateBattles++
                            if (state.phase != CombatPhase.VICTORY) break
                            if (battle == 1) { metrics.wins++; break }
                            adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = state), "win")
                            adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp")
                            adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "boss")
                        }
                    }
                output.appendLine(metrics.csv()); output.flush()
                println(metrics.csv())
                if (phase.startsWith("exploration") && variant == Variant.BASELINE) {
                    check(metrics.invalid == 110 && metrics.valid == 542 && metrics.wins == 264) { "Baseline drift: ${metrics.csv()}" }
                }
            }
            diagnosis.close()
            promotions.close()
            // Identical states and identical Rhen commands isolate target quality from trajectory changes.
            for (variant in variants) {
                val metrics = Metrics(phase, variant, replay = true)
                for (case in cases) {
                    val ilsa = if (variant == Variant.BASELINE) case.ilsa else plan(case.state,
                        case.state.publicPartnerStateFor(HeroId.ILSA), variant)
                    metrics.record(resolve(case.state, case.rhen, ilsa))
                }
                output.appendLine(metrics.csv()); output.flush()
                println(metrics.csv())
            }
        }
    }

    private fun resolve(state: CombatState, rhen: HeroTurnPlan, ilsa: HeroTurnPlan) =
        GameEngine.resolveTurn(state, rhen, ilsa, autoDiscardExcessForHeroes = HeroId.entries.toSet())
}
