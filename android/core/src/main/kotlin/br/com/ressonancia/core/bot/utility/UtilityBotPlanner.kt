package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.utility.UtilityConsiderations.Breakdown
import br.com.ressonancia.core.bot.utility.UtilityConsiderations.PlanMarks
import br.com.ressonancia.core.bot.utility.UtilityCoordination.isEligibleBridge
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.content.BreakCoordinationCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlayTargetKind
import br.com.ressonancia.core.rules.availableIn
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.usesInspirationLimit

/**
 * 0.6.0 Etapa 8: the policy `bridge-8-utilidade`. The coordination of the bridge-7 stays a rule ([UtilityCoordination], B8.2); the paid
 * actions that are left (which card, on which target, which defense, or passing) are chosen by the utility of the state simulated in the
 * engine until the end of the turn (B8.3–B8.6):
 *
 * - **Candidates** (B8.3): every playable card × every legal target ([CardPlayTargets], by ops), and passing; legal = accepted by
 *   [GameEngine.validatePlannedAction] and resolved without failure in the node's simulated state. No paid move; no promotion, Supremo or
 *   send outside the coordination. A card cited in the partner's public promotion request is not played or sent before that action (B8.14).
 * - **Simulation** (B8.4): each plan, with the rest of the turn passed, goes through [GameEngine.simulateOwnActionWithEventsForBot] and
 *   [GameEngine.simulateBotTurnEndUntilDetonation] (enemies and detonation, nothing after): the same code as the resolution.
 * - **Order of the plans** (B8.2): heroes Caídos at the reading point (fewer first), then coordination not placed (an owed send or a
 *   deferred promotion that never came), then slots by which the promotion was deferred, then the utility ([UtilityConsiderations]), then
 *   the stable key. The beam keeps [BotUtilityCatalogue.BEAM_WIDTH] plans per slot; [BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN] cuts.
 * - **Hysteresis** (B8.6): among the plans of the best class whose utility is within [BotUtilityCatalogue.HYSTERESIS_MARGIN] of the best,
 *   the stable key decides: more actions on the same enemy, then the lower position of that enemy, then the total order ([comparePlans]).
 *   The margin never enters a comparator. Between turns there is no hysteresis (the state keeps no previous target; B8.6(2)).
 *
 * [Variant.BRIDGE_9] (5.0-J.5, docs/quebra-em-dupla-5.0-J.5.md §7) is the same search with one more goal, read only from
 * [DuoBreakRules.progress] of each simulated state: with a charged blow announced and "Quebrar" among the partner's signals, the own hits
 * still missing for the bot's half ([BreakCoordinationCatalogue.ownShare]) enter the order right after falls and coordination; with only
 * "Atacar", they weigh in the utility. With neither signal, or outside that ruleset, there is no goal and the plan is the bridge-8's.
 *
 * No card id, no damage formula, no random source, clock or hash order; integers only. Same state, version and intentions → same plan.
 */
object UtilityBotPlanner {
    const val POLICY_VERSION = "bridge-8-utilidade"

    /**
     * The policies this search serves. [BRIDGE_8] is frozen: it never reads the Quebra em Dupla, whatever the ruleset.
     *
     * [BRIDGE_10] (Lote 2, MOB-2; T, behind a key, not the default: AUT-3) is the [BRIDGE_9] that speaks first. At the start of the turn,
     * before the human plans, it publishes up to [BotUtilityCatalogue.MAX_PINGS] signals ([announce]): the signals of the plan it would make
     * seeing no signal of the partner, read only from its own state, the partner's public view without plan and the announced intentions.
     * Then it plans as the bridge-9 does (seeing the human's signals), with one more layer in the class of a plan: the announced signals the
     * plan does not keep ([PlanSummary.announcementMissing]), right after falls and coordination. Its plan carries the announced signals.
     */
    enum class Variant(val policyVersion: String, internal val coordinatesBreak: Boolean, internal val announces: Boolean = false) {
        BRIDGE_8(POLICY_VERSION, coordinatesBreak = false),
        BRIDGE_9("bridge-9-quebra", coordinatesBreak = true),
        BRIDGE_10("bridge-10-anuncia", coordinatesBreak = true, announces = true)
    }

    /** One evaluated plan, for tests and the report: its actions (padded with passes), falls, class and utility with every consideration. */
    data class PlanSummary(
        val paidActions: List<PlannedAction>,
        val falls: Int,
        val coordinationMissing: Int,
        val promotionDelay: Int,
        val utility: Long,
        /** Value (0..1000) of each consideration, in [Consideration] order. */
        val values: List<Long>,
        /** [Variant.BRIDGE_9] with "Quebrar": hits still missing for the bot's half of the charged blow; 0 otherwise. */
        val breakShortfall: Int = 0,
        /** [Variant.BRIDGE_10]: announced signals this plan does not keep ([UtilityCoordination.keptSignals]); 0 in every other policy. */
        val announcementMissing: Int = 0
    ) {
        fun value(c: Consideration): Long = values[c.ordinal]
        /**
         * The value weighted by the catalogue ([BotUtilityCatalogue.weight]), the app's bot.
         *
         * 0.6.0 Etapa 9 (audit B7): this ALWAYS uses the catalogue weights, even when the plan came from
         * [planDetailedWithWeights] with a measurement variant ([UtilityWeights], e.g. (g) = (h) = 0). It is a diagnostic for tests and
         * reports only; [utility] is the number the planner actually ranked with. Inert in the app, which plans with the catalogue.
         */
        fun weighted(c: Consideration): Long = BotUtilityCatalogue.weight(c) * values[c.ordinal]
    }

    data class Result(
        val plan: HeroTurnPlan,
        val traces: List<BotDecisionTrace>,
        /** End-of-turn simulations made by this planning (B8.3 teto). */
        val simulations: Int,
        /** True when [BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN] cut the search. */
        val capped: Boolean,
        val chosen: PlanSummary?,
        /** Every plan evaluated (each one complete, the rest passed), in evaluation order. */
        val evaluated: List<PlanSummary>,
        /** R4-2: [Variant.BRIDGE_10] only, what the chosen plan does with the announcement; null in every other policy. */
        val announcement: AnnouncementOutcome? = null
    )

    fun plan(
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        variant: Variant = Variant.BRIDGE_8
    ): HeroTurnPlan {
        if (state.hero(botHeroId).isFallen) {
            return HeroTurnPlan(heroId = botHeroId, isConfirmed = true, botPolicyVersion = variant.policyVersion)
        }
        val root = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val announcement = announcementOf(state, botHeroId, config, UtilityWeights.CATALOGUE, variant)
        return Search(root, botHeroId, publicPartnerState, config, UtilityWeights.CATALOGUE, variant, announcement).runPlan()
    }

    /**
     * MOB-2 ([Variant.BRIDGE_10]): the signals the bot publishes at the start of the turn, before the human plans. They are the signals that
     * its plan would have seeing no signal and no request of the partner ([UtilityCoordination.keptSignals]: Supremo only when the plan uses
     * it, Congelar, Ponte, Defender, Atacar), in the order of [UtilityCoordination.PING_PRIORITY], among [PingType.availableIn] of [config],
     * at most [BotUtilityCatalogue.MAX_PINGS]. Reads only the bot's state, the partner's public view and the announced intentions: both
     * plans of [state] are ignored (the human's signals, request and secret actions come later). Pure and deterministic: the same
     * turn-start state gives the same list, so the app may show it first and [plan] with [Variant.BRIDGE_10] recomputes the same one.
     * Empty for a Caído bot.
     */
    fun announce(state: CombatState, botHeroId: HeroId, config: RulesetConfig = RulesetCatalogue.configFor(state)): List<PingType> =
        announceWithWeights(state, botHeroId, config, UtilityWeights.CATALOGUE)

    /** [announce] with the weights of a measurement variant (only `:core` tests; the app never passes them). */
    internal fun announceWithWeights(state: CombatState, botHeroId: HeroId, config: RulesetConfig, weights: UtilityWeights): List<PingType> {
        if (state.hero(botHeroId).isFallen) return emptyList()
        val root = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val search = Search(root, botHeroId, root.publicPartnerStateFor(botHeroId), config, weights, Variant.BRIDGE_10, emptyList())
        return search.announcementOf(search.runSearch())
    }

    private fun announcementOf(state: CombatState, botHeroId: HeroId, config: RulesetConfig, weights: UtilityWeights, variant: Variant): List<PingType> =
        if (variant.announces) announceWithWeights(state, botHeroId, config, weights) else emptyList()

    /**
     * [Variant.BRIDGE_10] planning that keeps a GIVEN [announcement] (for instance the signals the app stored on the bot's plan when it
     * showed them): the same as [planDetailed] with [Variant.BRIDGE_10], which recomputes the announcement from the state. Signals outside
     * [PingType.availableIn] of [config], repeated ones and those past [BotUtilityCatalogue.MAX_PINGS] are dropped.
     */
    fun planHonoring(
        state: CombatState,
        botHeroId: HeroId,
        announcement: List<PingType>,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): Result = planHonoringWithWeights(state, botHeroId, announcement, publicPartnerState, config, UtilityWeights.CATALOGUE)

    internal fun planHonoringWithWeights(
        state: CombatState,
        botHeroId: HeroId,
        announcement: List<PingType>,
        publicPartnerState: PartnerPublicState,
        config: RulesetConfig,
        weights: UtilityWeights
    ): Result {
        val variant = Variant.BRIDGE_10
        if (state.hero(botHeroId).isFallen) {
            return Result(
                HeroTurnPlan(heroId = botHeroId, isConfirmed = true, botPolicyVersion = variant.policyVersion), emptyList(), 0, false, null, emptyList(),
                AnnouncementOutcome.NONE
            )
        }
        val allowed = PingType.availableIn(config)
        val clean = announcement.distinct().filter { it in allowed }.take(BotUtilityCatalogue.MAX_PINGS)
        val root = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        return Search(root, botHeroId, publicPartnerState, config, weights, variant, clean).run()
    }

    fun planDetailed(
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        variant: Variant = Variant.BRIDGE_8
    ): Result = planDetailedWithWeights(state, botHeroId, publicPartnerState, config, UtilityWeights.CATALOGUE, variant)

    /**
     * 0.6.0 Etapa 9 (B9.10, regra de ouro 2): [planDetailed] with the weights and hysteresis margin of [weights] instead of the catalogue.
     * `internal` (invisible to `:app`): only the measurement in the `:core` tests calls it, for the "(g) = (h) = 0" variant of P19.
     * [BotPolicies][br.com.ressonancia.core.bot.BotPolicies] never does; with [UtilityWeights.CATALOGUE] it is exactly [planDetailed].
     */
    internal fun planDetailedWithWeights(
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState,
        config: RulesetConfig,
        weights: UtilityWeights,
        variant: Variant = Variant.BRIDGE_8
    ): Result {
        if (state.hero(botHeroId).isFallen) {
            return Result(
                HeroTurnPlan(heroId = botHeroId, isConfirmed = true, botPolicyVersion = variant.policyVersion), emptyList(), 0, false, null, emptyList(),
                if (variant.announces) AnnouncementOutcome.NONE else null
            )
        }
        // The partner's secret plan is blanked on the copy; the public view keeps its signals and promotion request.
        val root = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val announcement = announcementOf(state, botHeroId, config, weights, variant)
        return Search(root, botHeroId, publicPartnerState, config, weights, variant, announcement).run()
    }

    /**
     * Test hook (regra de ouro 3): the total and stable order of plans ([Search.comparePlans]) that a planning of [state] for [botHeroId]
     * uses to break ties. Exposed only to prove it total and antisymmetric.
     */
    internal fun planOrder(
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): Comparator<List<PlannedAction>> {
        val search = Search(state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA)), botHeroId, publicPartnerState, config, UtilityWeights.CATALOGUE, Variant.BRIDGE_8, emptyList())
        return Comparator { a, b -> search.comparePlans(a, b) }
    }

    // ------------------------------------------------------------------ search

    private class Node(
        val parent: Node?,
        val actions: List<PlannedAction>,
        val sources: List<String>,
        /** The stack of each PLAY/BRIDGE at the moment it left the hand (signals, request, trace); null for the others. */
        val playedStacks: List<HandStack?>,
        val state: CombatState,
        val events: List<CombatDomainEvent>,
        val bridgeSent: Boolean,
        val sendOwed: String?,
        val promotionOwedSince: Int?,
        val promotionDelay: Int,
        val marks: PlanMarks,
        val breakdown: Breakdown,
        val inspirationPlanned: Boolean,
        val edgeBridgeReserved: Boolean,
        /** "Quebrar": own hits still missing for the bot's half ([BreakGoal]); 0 without that goal. */
        val breakShortfall: Int,
        /** "Atacar": weighted value of the own hits on the charged enemy ([BreakGoal]); 0 without that goal. */
        val breakBonus: Long,
        /** [Variant.BRIDGE_10]: announced signals not kept by [actions]; 0 without an announcement. */
        val announcementMissing: Int = 0
    ) {
        val coordinationMissing: Int get() = (if (sendOwed != null) 1 else 0) + (if (promotionOwedSince != null) 1 else 0)
        val utility: Long get() = breakdown.utility + breakBonus
        val depth: Int get() = actions.size
    }

    /** What [Variant.BRIDGE_9] wants on the charged [enemyId]: [share] own hits, owed when [called] ("Quebrar"), only weighed otherwise. */
    private class BreakGoal(val enemyId: String, val share: Int, val called: Boolean)

    private class Search(
        val root: CombatState,
        val bot: HeroId,
        val partner: PartnerPublicState,
        val config: RulesetConfig,
        /** Etapa 9 (B9.10): weights and hysteresis margin of this planning; the catalogue everywhere but in the measurement. */
        val weights: UtilityWeights,
        val variant: Variant,
        /** [Variant.BRIDGE_10]: the signals published at the start of the turn; empty in every other policy (and while announcing). */
        val announcement: List<PingType>
    ) {
        val breakGoal: BreakGoal? = if (variant.coordinatesBreak) findBreakGoal() else null
        val paid = config.paidActionsPerTurn
        val lastSlot = paid - 1
        val ctx = UtilityConsiderations.Context(root, bot, config, weights, partner)
        val forbiddenBefore: Pair<Set<String>, Int>? = promotionRequestFilter()
        val opening = UtilityCoordination.opening(root, bot, partner, config, forbiddenBefore?.first ?: emptySet())
        val rootHand: List<HandStack> = opening.stateAfterFreeMove.hero(bot).hand
        var simulations = 0
        var capped = false
        val evaluated = mutableListOf<Node>()

        fun run(): Result = buildResult(runSearch())

        fun runPlan(): HeroTurnPlan = buildPlan(runSearch())

        /** MOB-2: the signals of [chosen] (see [UtilityBotPlanner.announce]). */
        fun announcementOf(chosen: Node): List<PingType> {
            val kept = UtilityCoordination.keptSignals(chosen.actions, chosen.playedStacks, config)
            val allowed = PingType.availableIn(config)
            return UtilityCoordination.PING_PRIORITY.filter { it in kept && it in allowed }.take(BotUtilityCatalogue.MAX_PINGS)
        }

        /** Announced signals that [actions] do not keep. Always 0 without an announcement (bridge-8 and bridge-9 untouched). */
        private fun missingOf(actions: List<PlannedAction>, playedStacks: List<HandStack?>): Int {
            if (announcement.isEmpty()) return 0
            val kept = UtilityCoordination.keptSignals(actions, playedStacks, config)
            return announcement.count { it !in kept }
        }

        fun runSearch(): Node {
            val rootEnd = GameEngine.simulateBotTurnEndUntilDetonation(opening.stateAfterFreeMove, config)
            simulations++
            val rootNode = Node(
                parent = null, actions = emptyList(), sources = emptyList(), playedStacks = emptyList(),
                state = opening.stateAfterFreeMove, events = emptyList(), bridgeSent = false, sendOwed = null,
                promotionOwedSince = null, promotionDelay = 0, marks = PlanMarks(),
                breakdown = UtilityConsiderations.evaluate(ctx, rootEnd.state, rootEnd.events, PlanMarks(), opening.stateAfterFreeMove),
                inspirationPlanned = false,
                edgeBridgeReserved = false,
                breakShortfall = breakShortfall(opening.stateAfterFreeMove),
                breakBonus = breakBonus(opening.stateAfterFreeMove),
                announcementMissing = missingOf(emptyList(), emptyList())
            )
            evaluated += rootNode
            var beam = listOf(rootNode)
            var leaves = listOf(rootNode)
            for (slot in 0 until paid) {
                val children = mutableListOf<Node>()
                for (node in beam) children += expand(node, slot)
                if (children.isEmpty()) break
                leaves = children
                if (capped || slot == lastSlot) break
                beam = pruneBeam(children)
            }
            // Without the teto the plan is a full one (the fixed coordination of later slots is never dropped); with it, any evaluated plan.
            val pool = if (capped || leaves.any { it.depth < paid }) evaluated else leaves
            return selectWithHysteresis(pool)
        }

        private fun pruneBeam(children: List<Node>): List<Node> {
            val sorted = children.sortedWith(rankComparator)
            val width = BotUtilityCatalogue.BEAM_WIDTH
            val kept = ArrayList<Node>(width)
            val seen = ArrayList<BeamKey>(width)
            for (child in sorted) {
                val key = beamEquivalenceKey(child)
                if (key !in seen) {
                    seen.add(key)
                    kept.add(child)
                    if (kept.size == width) break
                }
            }
            return kept
        }

        // ---- 5.0-J.5: the charged blow. The rule itself (who is charged, what counts) is only [DuoBreakRules]'.
        private fun findBreakGoal(): BreakGoal? {
            if (config.duoBreak == null) return null
            val called = PingType.BREAK in partner.pings
            if (!called && PingType.ATTACK !in partner.pings) return null
            val enemy = DuoBreakRules.chargedEnemy(root) ?: return null
            val progress = DuoBreakRules.progress(root, enemy.instanceId) ?: return null
            if (progress.broken || !progress.available) return null
            return BreakGoal(enemy.instanceId, BreakCoordinationCatalogue.ownShare(progress.threshold), called)
        }

        /** Own hits of [goal] already made in [state], up to its share; the whole share when the blow no longer stands (enemy dead or broken). */
        private fun hitsTowards(goal: BreakGoal, state: CombatState): Int {
            val progress = DuoBreakRules.progress(state, goal.enemyId) ?: return goal.share
            return if (progress.broken) goal.share else minOf(progress.byHero.getValue(bot), goal.share)
        }

        private fun breakShortfall(state: CombatState): Int {
            val goal = breakGoal ?: return 0
            return if (goal.called) goal.share - hitsTowards(goal, state) else 0
        }

        private fun breakBonus(state: CombatState): Long {
            val goal = breakGoal ?: return 0L
            return if (goal.called) 0L else BreakCoordinationCatalogue.BREAK_WEIGHT * BotUtilityCatalogue.SCALE * hitsTowards(goal, state) / goal.share
        }

        // ---- B8.14: the cards of the partner's public promotion request and its action number, or null (no request, invalid, Caído).
        fun promotionRequestFilter(): Pair<Set<String>, Int>? {
            val request = partner.promotionRequest ?: return null
            if (partner.isFallen || (!config.inspirationLimitPerHero && partner.heroId != HeroId.ILSA)) return null
            if (request.actionSlotNumber !in 1..paid) return null
            if (request.targetPhysicalCardIds.isEmpty() || request.targetPhysicalCardIds.size > GameEngine.PROMOTION_REQUEST_MAX_TARGETS) return null
            val hand = root.hero(bot).hand
            if (request.targetPhysicalCardIds.any { id -> hand.none { it.containsPhysicalId(id) } }) return null
            return request.targetPhysicalCardIds.toSet() to request.actionSlotNumber
        }

        /** True when [stack] is cited in the request and the bot's [slot] resolves before the partner's requested action. */
        fun forbidden(stack: HandStack, slot: Int): Boolean {
            val (ids, actionNumber) = forbiddenBefore ?: return false
            if (stack.members.none { it.id in ids }) return false
            val ownNumber = slot + 1
            return if (root.initiative == partner.heroId) ownNumber < actionNumber else ownNumber <= actionNumber
        }

        fun expand(node: Node, slot: Int): List<Node> {
            val st = UtilityCoordination.reserveIncomingEdge(node.state, bot, partner, slot)
            val hero = st.hero(bot)
            val partnerNow = partner.copy(handView = st.publicPartnerStateFor(bot).handView)
            if (hero.isFallen || st.enemies.none { it.isAlive } || st.phase != CombatPhase.PLANNING) {
                return listOf(passChild(node, st, node.promotionOwedSince, node.sendOwed, BotDecisionTrace.CHOSEN_BY_COORDINATION))
            }
            // Fixed coordination (B8.2): the early promotion and the Supremo keep their slot, as in the bridge-7.
            val fixed = UtilityCoordination.earlyPromotion(st, hero, slot, partnerNow, opening.ownEdgeReady, partner.handView, config)
                ?: UtilityCoordination.ultimate(st, hero, partnerNow)
            if (fixed != null) {
                val child = coordinationChild(node, st, slot, fixed, promotionPlaced = fixed.target is ActionTarget.PromotionTargets)
                return listOf(child ?: passChild(node, st, node.promotionOwedSince, node.sendOwed, BotDecisionTrace.CHOSEN_BY_COORDINATION))
            }
            val children = mutableListOf<Node>()
            // The common promotion takes its slot unless a plan with it elsewhere has fewer Caídos (it then waits; never by utility).
            val promotion = UtilityCoordination.commonPromotion(st, hero, slot, partnerNow, opening.ownEdgeReady, partner.handView, config)
            var owedSince = node.promotionOwedSince
            if (promotion != null) {
                coordinationChild(node, st, slot, promotion, promotionPlaced = true)?.let { children += it }
                owedSince = node.promotionOwedSince ?: slot
            }
            // The send of the Ponte: decided by the rule on the node's state; mandatory once decided; its slot chosen by the search.
            val owedSend = node.sendOwed ?: UtilityCoordination.sendCard(st, hero, partnerNow, node.bridgeSent, opening.preservedBridgeCardId, config)
            if (owedSend != null) {
                val stack = hero.findStackByPhysicalId(owedSend)
                if (stack != null && stack.isEligibleBridge() && !forbidden(stack, slot)) {
                    val send = PlannedAction(ActionVerb.BRIDGE, owedSend, ActionTarget.HeroTarget(bot.partner()))
                    coordinationChild(node, st, slot, send, promotionPlaced = false, owedSinceIfKept = owedSince)?.let { children += it }
                }
            }
            if (capped) return children
            for (candidate in utilityCandidates(st, hero, slot)) {
                val child = utilityChild(node, st, slot, candidate, owedSince, owedSend) ?: continue
                children += child
                if (capped) break
            }
            children += passChild(node, st, owedSince, owedSend, BotDecisionTrace.CHOSEN_BY_UTILITY)
            return children
        }

        private class PlayCandidate(
            val action: PlannedAction,
            val stack: HandStack,
            val ops: List<EffectOp>
        )

        /** Every PLAY the bot could make in [slot]: by type and ops, each legal target, never a promotion (B8.2) nor a paid move. */
        private fun utilityCandidates(st: CombatState, hero: HeroCombatState, slot: Int): List<PlayCandidate> {
            val living = st.enemies.filter { it.isAlive }.sortedBy { it.positionIndex }
            val out = mutableListOf<PlayCandidate>()
            for (stack in hero.hand) {
                if (stack.inTransit || stack.primaryPhysicalId == opening.preservedBridgeCardId || forbidden(stack, slot)) continue
                val ops = UtilityCoordination.ops(stack, config)
                val targets: List<ActionTarget> = when (CardPlayTargets.kindOf(ops)) {
                    PlayTargetKind.PROMOTION -> emptyList()
                    PlayTargetKind.CHOSEN_ENEMY -> living.map { ActionTarget.EnemyTarget(it.instanceId) }
                    PlayTargetKind.ALL_ENEMIES -> listOfNotNull(living.firstOrNull()?.let { ActionTarget.EnemyTarget(it.instanceId) })
                    PlayTargetKind.CHOSEN_HERO -> HeroId.entries.filter { !st.hero(it).isFallen }.map { ActionTarget.HeroTarget(it) }
                    PlayTargetKind.PARTNER -> listOf(ActionTarget.HeroTarget(bot.partner()))
                    PlayTargetKind.SELF -> listOf(ActionTarget.HeroTarget(bot))
                }
                for (target in targets) out += PlayCandidate(PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, target), stack, ops)
            }
            return out
        }

        fun planSoFar(node: Node): HeroTurnPlan {
            val actions = node.actions.toMutableList()
            while (actions.size < paid) actions += PlannedAction.pass()
            return HeroTurnPlan(heroId = bot, freeMove = opening.freeMove, paidActions = actions)
        }

        fun passChild(node: Node, st: CombatState, owedSince: Int?, owedSend: String?, source: String): Node = Node(
            parent = node, actions = node.actions + PlannedAction.pass(), sources = node.sources + source,
            playedStacks = node.playedStacks + null, state = st, events = node.events, bridgeSent = node.bridgeSent,
            sendOwed = owedSend, promotionOwedSince = owedSince, promotionDelay = node.promotionDelay, marks = node.marks,
            breakdown = node.breakdown,
            inspirationPlanned = node.inspirationPlanned,
            edgeBridgeReserved = node.edgeBridgeReserved || st !== node.state,
            breakShortfall = node.breakShortfall, breakBonus = node.breakBonus,
            announcementMissing = node.announcementMissing
        ).also { evaluated += it }

        /** A coordination action: placed as the bridge-7 places it (no extra validation, so the coordination stays the calibrated one). */
        fun coordinationChild(
            node: Node, st: CombatState, slot: Int, action: PlannedAction, promotionPlaced: Boolean, owedSinceIfKept: Int? = node.promotionOwedSince
        ): Node? {
            val isSend = action.verb == ActionVerb.BRIDGE
            val delay = if (promotionPlaced) node.promotionDelay + (slot - (node.promotionOwedSince ?: slot)) else node.promotionDelay
            return simulateChild(
                node, st, slot, action, BotDecisionTrace.CHOSEN_BY_COORDINATION,
                owedSince = if (promotionPlaced) null else owedSinceIfKept,
                owedSend = if (isSend) null else node.sendOwed,
                bridgeSent = node.bridgeSent || isSend,
                promotionDelay = delay,
                requireLegal = false
            )
        }

        private fun utilityChild(node: Node, st: CombatState, slot: Int, candidate: PlayCandidate, owedSince: Int?, owedSend: String?): Node? {
            val valid = if (node.edgeBridgeReserved && candidate.stack.cardType == CardType.BRIDGE) {
                GameEngine.validatePlannedAction(root, bot, planSoFar(node), slot, candidate.action, config)
            } else {
                GameEngine.validatePreSimulatedPlayAction(
                    rootState = root,
                    simulatedBeforeSlot = node.state,
                    heroId = bot,
                    priorPaidActions = node.actions,
                    slotIndex = slot,
                    candidateAction = candidate.action,
                    config = config,
                    precompiledOps = candidate.ops,
                    priorInspirationPlanned = node.inspirationPlanned
                )
            }
            if (!valid.isValid) return null
            return simulateChild(
                node, st, slot, candidate.action, BotDecisionTrace.CHOSEN_BY_UTILITY,
                owedSince = owedSince, owedSend = owedSend, bridgeSent = node.bridgeSent, promotionDelay = node.promotionDelay,
                requireLegal = true,
                precompiledOps = candidate.ops
            )
        }

        fun simulateChild(
            node: Node, st: CombatState, slot: Int, action: PlannedAction, source: String,
            owedSince: Int?, owedSend: String?, bridgeSent: Boolean, promotionDelay: Int, requireLegal: Boolean,
            precompiledOps: List<EffectOp>? = null
        ): Node? {
            if (simulations >= BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN) { capped = true; return null }
            val stackBefore = action.originPhysicalCardId?.let { st.hero(bot).findStackByPhysicalId(it) }
            val step = GameEngine.simulateOwnActionWithEventsForBot(st, bot, (slot + 1).toString(), action, config)
            if (requireLegal && step.events.any { it is CombatDomainEvent.ActionFailed && it.heroId == bot }) return null
            val marks = marksAfter(node, st, step.state, slot, action, stackBefore)
            val end = GameEngine.simulateBotTurnEndUntilDetonation(step.state, config)
            simulations++
            val events = node.events + step.events
            val childInspirationPlanned = node.inspirationPlanned || (
                action.verb == ActionVerb.PLAY && action.originPhysicalCardId?.let { originId ->
                    val originStack = root.hero(bot).findStackByPhysicalId(originId) ?: stackBefore
                    if (originStack == null) {
                        false
                    } else {
                        val ops = if (precompiledOps != null && stackBefore != null && originStack.rank == stackBefore.rank) {
                            precompiledOps
                        } else {
                            UtilityCoordination.ops(originStack, config)
                        }
                        ops.usesInspirationLimit()
                    }
                } == true
            )
            val child = Node(
                parent = node, actions = node.actions + action, sources = node.sources + source,
                playedStacks = node.playedStacks + stackBefore, state = step.state, events = events, bridgeSent = bridgeSent,
                sendOwed = owedSend, promotionOwedSince = owedSince, promotionDelay = promotionDelay, marks = marks,
                breakdown = UtilityConsiderations.evaluate(ctx, end.state, events + end.events, marks, step.state),
                inspirationPlanned = childInspirationPlanned,
                edgeBridgeReserved = node.edgeBridgeReserved || st !== node.state,
                breakShortfall = breakShortfall(step.state),
                breakBonus = breakBonus(step.state),
                announcementMissing = missingOf(node.actions + action, node.playedStacks + stackBefore)
            )
            evaluated += child
            return child
        }

        private data class HandStackKey(
            val primaryPhysicalId: String,
            val rank: CardRank,
            val inspired: Boolean,
            val inTransit: Boolean,
            val memberCount: Int
        )

        private data class HeroKey(
            val hp: Int,
            val guard: Int,
            val sparks: Int,
            val sparksGainedThisTurn: Int,
            val ultimateState: UltimateState,
            val usedUltimateThisTurn: Boolean,
            val hasProvoke: Boolean,
            val postureDamageReductionPct: Int,
            val postureCounterAttack: Int,
            val postureDebuffImmunity: Boolean,
            val veilReflection: Int,
            val veilDebuffProtection: Boolean,
            val nextAttackBonusFixed: Int,
            val weakenAmount: Int,
            val hand: List<HandStackKey>
        )

        private data class EnemyKey(
            val instanceId: String,
            val hp: Int,
            val guard: Int,
            val hasShatter: Boolean,
            val scorchStacks: Int,
            val scorchTurnsRemaining: Int,
            val charge: Int,
            val isControlledThisTurn: Boolean,
            val delayedStrikesCount: Int
        )

        /** P15: assinatura de equivalência para deduplicar permutações comutativas no feixe sem ler dados ocultos do parceiro. */
        private data class BeamKey(
            val sortedActions: List<PlannedAction>,
            val bridgeSent: Boolean,
            val sendOwed: String?,
            val promotionOwedSince: Int?,
            val promotionDelay: Int,
            val marks: PlanMarks,
            val falls: Int,
            val breakShortfall: Int,
            val announcementMissing: Int,
            val utility: Long,
            val eloResolvedThisTurn: Boolean,
            val inspirationResolvedBy: Set<HeroId>,
            val ultimatesResolvedThisTurn: Int,
            val resonanceTriggeredThisCombat: Boolean,
            val overloadAttackBonusSpentBy: List<HeroId>,
            val selfNextAttackBonusFixed: Map<HeroId, Int>,
            val rhen: HeroKey,
            val ilsa: HeroKey,
            val enemies: List<EnemyKey>
        )

        private val actionComparator: Comparator<PlannedAction> = Comparator { x, y -> compareActions(x, y) }

        private fun heroKey(h: HeroCombatState): HeroKey = HeroKey(
            hp = h.hp,
            guard = h.guard,
            sparks = h.sparks,
            sparksGainedThisTurn = h.sparksGainedThisTurn,
            ultimateState = h.ultimateState,
            usedUltimateThisTurn = h.usedUltimateThisTurn,
            hasProvoke = h.hasProvoke,
            postureDamageReductionPct = h.postureDamageReductionPct,
            postureCounterAttack = h.postureCounterAttack,
            postureDebuffImmunity = h.postureDebuffImmunity,
            veilReflection = h.veilReflection,
            veilDebuffProtection = h.veilDebuffProtection,
            nextAttackBonusFixed = h.nextAttackBonusFixed,
            weakenAmount = h.weakenAmount,
            hand = h.hand.map { HandStackKey(it.primaryPhysicalId, it.rank, it.inspired, it.inTransit, it.members.size) }
        )

        private fun beamEquivalenceKey(node: Node): BeamKey {
            val st = node.state
            val sortedActions = if (node.actions.size <= 1) node.actions else node.actions.sortedWith(actionComparator)
            return BeamKey(
                sortedActions = sortedActions,
                bridgeSent = node.bridgeSent,
                sendOwed = node.sendOwed,
                promotionOwedSince = node.promotionOwedSince,
                promotionDelay = node.promotionDelay,
                marks = node.marks,
                falls = node.breakdown.falls,
                breakShortfall = node.breakShortfall,
                announcementMissing = node.announcementMissing,
                utility = node.utility,
                eloResolvedThisTurn = st.eloResolvedThisTurn,
                inspirationResolvedBy = st.inspirationResolvedBy,
                ultimatesResolvedThisTurn = st.ultimatesResolvedThisTurn,
                resonanceTriggeredThisCombat = st.resonanceTriggeredThisCombat,
                overloadAttackBonusSpentBy = st.overloadAttackBonusSpentBy,
                selfNextAttackBonusFixed = st.selfNextAttackBonusFixed,
                rhen = heroKey(st.rhen),
                ilsa = heroKey(st.ilsa),
                enemies = st.enemies.map {
                    EnemyKey(
                        instanceId = it.instanceId,
                        hp = it.hp,
                        guard = it.guard,
                        hasShatter = it.hasShatter,
                        scorchStacks = it.scorchStacks,
                        scorchTurnsRemaining = it.scorchTurnsRemaining,
                        charge = it.charge,
                        isControlledThisTurn = it.isControlledThisTurn,
                        delayedStrikesCount = it.delayedStrikes.size
                    )
                }
            )
        }

        /** (e'), (g) and (h): the parts of the utility that need the slot of the action (B8.4, B8.5). */
        fun marksAfter(node: Node, before: CombatState, after: CombatState, slot: Int, action: PlannedAction, stack: HandStack?): PlanMarks {
            var marks = node.marks
            val partnerId = bot.partner()
            // (e') a bonus on the partner counts only if he stands, shows an Attack (not in transit) and still acts after this slot.
            val bonusRise = after.hero(partnerId).nextAttackBonusFixed - before.hero(partnerId).nextAttackBonusFixed
            if (bonusRise > 0 && !partner.isFallen && partnerActsAfter(before, slot) &&
                before.publicPartnerStateFor(bot).handView.any { !it.inTransit && it.cardType == CardType.ATTACK }
            ) {
                marks = marks.copy(usefulPartnerBonus = marks.usefulPartnerBonus + bonusRise)
            }
            val target = action.target
            if (action.verb == ActionVerb.PLAY && target is ActionTarget.EnemyTarget) {
                // (g) focus: an earlier action of this plan already aimed at this enemy.
                if (node.actions.any { (it.target as? ActionTarget.EnemyTarget)?.enemyInstanceId == target.enemyInstanceId }) {
                    marks = marks.copy(focusRepeats = marks.focusRepeats + 1)
                }
                // (h) Sincronia esperada (B8.4): one living enemy, partner standing with an Attack signal or a ready Supremo, tracking on.
                if (stack != null) marks = marks.copy(syncDamageMilli = marks.syncDamageMilli + expectedSync(before, slot, stack, target))
            }
            return marks
        }

        fun partnerActsAfter(state: CombatState, slot: Int): Boolean =
            if (state.initiative == bot) slot <= lastSlot else slot < lastSlot

        fun expectedSync(before: CombatState, slot: Int, stack: HandStack, target: ActionTarget.EnemyTarget): Long {
            if (!before.syncTracking || partner.isFallen) return 0L
            if (PingType.ATTACK !in partner.pings && partner.ultimateState != UltimateState.READY) return 0L
            val living = before.enemies.filter { it.isAlive }
            val enemy = living.singleOrNull() ?: return 0L
            if (enemy.instanceId != target.enemyInstanceId) return 0L
            if (UtilityCoordination.ops(stack, config).none { it is EffectOp.SyncBonusFixed }) return 0L
            val with = GameEngine.previewCardHitAgainstEnemy(before, bot, stack, enemy, config, assumeSync = true)?.receivedDamage ?: 0
            val without = GameEngine.previewCardHitAgainstEnemy(before, bot, stack, enemy, config, assumeSync = false)?.receivedDamage ?: 0
            val windows = if (before.initiative == partner.heroId) slot + 1 else slot
            return (with - without).coerceAtLeast(0).toLong() * windows * BotUtilityCatalogue.SCALE / paid
        }

        // ---- ordering

        val rankComparator: Comparator<Node> = Comparator { a, b ->
            var c = a.breakdown.falls.compareTo(b.breakdown.falls)
            if (c != 0) return@Comparator c
            c = a.coordinationMissing.compareTo(b.coordinationMissing)
            if (c != 0) return@Comparator c
            c = a.announcementMissing.compareTo(b.announcementMissing)
            if (c != 0) return@Comparator c
            c = a.breakShortfall.compareTo(b.breakShortfall)
            if (c != 0) return@Comparator c
            c = a.promotionDelay.compareTo(b.promotionDelay)
            if (c != 0) return@Comparator c
            c = b.utility.compareTo(a.utility)
            if (c != 0) return@Comparator c
            comparePaddedPlans(a.actions, b.actions)
        }

        fun padded(n: Node): List<PlannedAction> = n.actions + List(paid - n.actions.size) { PASS_ACTION }

        /**
         * The class of a plan (B8.2): falls, then coordination not placed, then the announced signals not kept (always 0 outside the
         * bridge-10), then the called break not covered (always 0 in the bridge-8), then promotion delay; the utility only orders inside it.
         * MOB-2: a promise comes before the break the human called after reading it, never before a fall.
         */
        val selectionClass: Comparator<Node> =
            compareBy<Node> { it.breakdown.falls }.thenBy { it.coordinationMissing }.thenBy { it.announcementMissing }
                .thenBy { it.breakShortfall }.thenBy { it.promotionDelay }

        fun selectWithHysteresis(pool: List<Node>): Node {
            val best = pool.minWith(selectionClass)
            val inClass = pool.filter { selectionClass.compare(it, best) == 0 }
            val top = inClass.maxOf { it.utility }
            val nearTie = inClass.filter { top - it.utility <= weights.hysteresisMargin }
            return nearTie.minWith(
                compareByDescending<Node> { focusCount(it.actions) }
                    .thenBy { focusPosition(it.actions) }
                    .thenComparator { a, b -> comparePaddedPlans(a.actions, b.actions) }
            )
        }

        fun comparePaddedPlans(a: List<PlannedAction>, b: List<PlannedAction>): Int {
            var countA = 0
            for (i in a.indices) if (a[i].verb != ActionVerb.PASS) countA++
            var countB = 0
            for (i in b.indices) if (b[i].verb != ActionVerb.PASS) countB++
            val count = countA.compareTo(countB)
            if (count != 0) return count
            for (i in 0 until paid) {
                val ax = if (i < a.size) a[i] else PASS_ACTION
                val bx = if (i < b.size) b[i] else PASS_ACTION
                val c = compareActions(ax, bx)
                if (c != 0) return c
            }
            return 0
        }

        /** Most actions of the plan on one same enemy. */
        fun focusCount(actions: List<PlannedAction>): Int {
            val targets = enemyTargets(actions)
            return targets.maxOfOrNull { t -> targets.count { it == t } } ?: 0
        }

        /** Position of the enemy with the most actions (lowest position on a tie); after every enemy when none. */
        fun focusPosition(actions: List<PlannedAction>): Int {
            val targets = enemyTargets(actions)
            val most = focusCount(actions)
            return root.enemies.filter { e -> targets.count { it == e.instanceId } == most && most > 0 }
                .minOfOrNull { it.positionIndex } ?: root.enemies.size
        }

        fun enemyTargets(actions: List<PlannedAction>): List<String> =
            actions.mapNotNull { a -> (a.target as? ActionTarget.EnemyTarget)?.enemyInstanceId?.takeIf { a.verb == ActionVerb.PLAY } }

        /**
         * Total and stable order of two plans (rule 3): fewer actions first (an action that adds nothing inside the margin is not made),
         * then slot by slot: verb ([VERB_ORDER]: a send first, so a tie sends at the earliest slot), the card's position in the hand after the
         * free move, its physical id, the kind of target and the target (enemy position, hero, promotion ids).
         */
        fun comparePlans(a: List<PlannedAction>, b: List<PlannedAction>): Int {
            val count = a.count { it.verb != ActionVerb.PASS }.compareTo(b.count { it.verb != ActionVerb.PASS })
            if (count != 0) return count
            for (i in 0 until minOf(a.size, b.size)) {
                val c = compareActions(a[i], b[i])
                if (c != 0) return c
            }
            return a.size.compareTo(b.size)
        }

        fun compareActions(x: PlannedAction, y: PlannedAction): Int {
            var c = VERB_ORDER.indexOf(x.verb).compareTo(VERB_ORDER.indexOf(y.verb))
            if (c != 0) return c
            c = handIndex(x.originPhysicalCardId).compareTo(handIndex(y.originPhysicalCardId))
            if (c != 0) return c
            c = (x.originPhysicalCardId ?: "").compareTo(y.originPhysicalCardId ?: "")
            if (c != 0) return c
            c = targetKind(x.target).compareTo(targetKind(y.target))
            if (c != 0) return c
            c = targetIndex(x.target).compareTo(targetIndex(y.target))
            if (c != 0) return c
            return targetText(x.target).compareTo(targetText(y.target))
        }

        fun handIndex(id: String?): Int = if (id == null) rootHand.size else rootHand.indexOfFirst { it.containsPhysicalId(id) }.let { if (it < 0) rootHand.size else it }

        /** Kind of target in the total order: enemy, hero, promotion, move, none. */
        fun targetKind(t: ActionTarget): Int = when (t) {
            is ActionTarget.EnemyTarget -> TARGET_ENEMY
            is ActionTarget.HeroTarget -> TARGET_HERO
            is ActionTarget.PromotionTargets -> TARGET_PROMOTION
            is ActionTarget.MoveDestination -> TARGET_MOVE
            ActionTarget.None -> TARGET_NONE
        }

        fun targetIndex(t: ActionTarget): Int = when (t) {
            is ActionTarget.EnemyTarget -> root.enemies.firstOrNull { it.instanceId == t.enemyInstanceId }?.positionIndex ?: root.enemies.size
            is ActionTarget.HeroTarget -> t.heroId.ordinal
            else -> 0
        }

        fun targetText(t: ActionTarget): String = when (t) {
            is ActionTarget.EnemyTarget -> t.enemyInstanceId
            is ActionTarget.PromotionTargets -> t.targetPhysicalCardIds.joinToString(",")
            is ActionTarget.MoveDestination -> t.moveTarget.toString()
            else -> ""
        }

        // ---- result

        fun summary(n: Node): PlanSummary = PlanSummary(
            paidActions = padded(n), falls = n.breakdown.falls, coordinationMissing = n.coordinationMissing,
            promotionDelay = n.promotionDelay, utility = n.utility, values = n.breakdown.values.toList(),
            breakShortfall = n.breakShortfall, announcementMissing = n.announcementMissing
        )

        fun buildPlan(chosen: Node): HeroTurnPlan {
            val paidActions = padded(chosen)
            val playedStacks = chosen.playedStacks + List(paid - chosen.playedStacks.size) { null }
            val initialBot = root.hero(bot)
            return HeroTurnPlan(
                heroId = bot,
                freeMove = opening.freeMove,
                paidActions = paidActions,
                freeDiscardPhysicalCardId = UtilityCoordination.freeDiscard(chosen.state, bot, paidActions, opening.preservedBridgeCardId, config),
                // MOB-2: the bridge-10 keeps on its plan the signals it published at the start of the turn (what the human saw).
                pings = if (variant.announces) announcement else UtilityCoordination.pings(initialBot, paidActions, playedStacks, config),
                promotionRequest = UtilityCoordination.promotionRequest(bot, paidActions, playedStacks, config),
                isConfirmed = true,
                botPolicyVersion = variant.policyVersion
            )
        }

        fun buildResult(chosen: Node): Result {
            val path = generateSequence(chosen) { it.parent }.toList().reversed() // root first
            val plan = buildPlan(chosen)
            // B8.12 (Implementação 04/11): the margin compares with the best plan of the chosen plan's class that does not make the action
            // in any slot (a reordering of the same actions is not an alternative); no PASS line. Explanation only: nothing here feeds back.
            val sameClass = evaluated.filter { selectionClass.compare(it, chosen) == 0 }
            val traces = (1 until path.size).filter { path[it].actions[it - 1].verb != ActionVerb.PASS }.map { i ->
                val node = path[i]
                val prev = path[i - 1]
                val slot = i - 1
                val action = node.actions[slot]
                val shares = (Consideration.entries.map { c -> ConsiderationShare(c.code, node.breakdown.weighted(c) - prev.breakdown.weighted(c)) } +
                    ConsiderationShare(BotDecisionTrace.BREAK_SHARE, node.breakBonus - prev.breakBonus))
                    .filter { it.value != 0L }
                    .sortedWith(compareByDescending<ConsiderationShare> { if (it.value < 0) -it.value else it.value })
                    .take(BotUtilityCatalogue.TRACE_TOP_CONSIDERATIONS)
                val second = sameClass.filter { alt -> alt.actions.none { sameAction(it, action) } }.minWithOrNull(rankComparator)
                BotDecisionTrace(
                    turnNumber = root.turnNumber,
                    heroId = bot,
                    slot = slot + 1,
                    chosenBy = node.sources[slot],
                    verb = action.verb,
                    originPhysicalCardId = action.originPhysicalCardId,
                    targetLabel = targetLabel(action.target),
                    utility = chosen.utility,
                    topConsiderations = shares,
                    marginOverSecond = second?.let { chosen.utility - it.utility },
                    policyVersion = variant.policyVersion,
                    prefixUtility = node.utility
                )
            }
            return Result(plan, traces, simulations, capped, summary(chosen), evaluated.map { summary(it) }, announcementOutcome(chosen))
        }

        /** R4-2: [Variant.BRIDGE_10] only (null otherwise), the announced signals the chosen plan keeps and the ones it breaks. */
        fun announcementOutcome(chosen: Node): AnnouncementOutcome? {
            if (!variant.announces) return null
            val kept = UtilityCoordination.keptSignals(chosen.actions, chosen.playedStacks, config)
            return AnnouncementOutcome(announcement, announcement.filter { it in kept }, announcement.filter { it !in kept })
        }

        /** The same action for the trace's margin: verb, physical card and target (the slot does not matter). */
        fun sameAction(a: PlannedAction, b: PlannedAction): Boolean =
            a.verb == b.verb && a.originPhysicalCardId == b.originPhysicalCardId && a.target == b.target

        fun targetLabel(t: ActionTarget): String? = when (t) {
            is ActionTarget.EnemyTarget -> root.enemies.firstOrNull { it.instanceId == t.enemyInstanceId }
                ?.let { "${it.kind.displayName} (${it.instanceId})" } ?: t.enemyInstanceId
            is ActionTarget.HeroTarget -> t.heroId.displayName
            is ActionTarget.PromotionTargets -> "promover " + t.targetPhysicalCardIds.joinToString(", ")
            else -> null
        }
    }

    private val PASS_ACTION = PlannedAction.pass()
    /** Order of the verbs in the total order: a send first (earliest send on a tie), passing last. */
    private val VERB_ORDER = listOf(ActionVerb.BRIDGE, ActionVerb.ULTIMATE, ActionVerb.PLAY, ActionVerb.PAID_MOVE, ActionVerb.FREE_MOVE, ActionVerb.PASS)
    /** Ranks of the kind of target in the total order ([Search.targetKind]): structural codes of a tie-break, not tuning numbers. */
    private const val TARGET_ENEMY = 0
    private const val TARGET_HERO = 1
    private const val TARGET_PROMOTION = 2
    private const val TARGET_MOVE = 3
    private const val TARGET_NONE = 4
}
