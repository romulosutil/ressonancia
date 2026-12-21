package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EloPromotionRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HandAndMergeRules
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler

/**
 * 0.6.0 Etapa 8 (B8.2): the coordination layer of the `bridge-8-utilidade`, with the decisions of the bridge-7 that the studies of
 * 0.1.21–0.1.24 calibrated: receiving the Ponte, the free move, the Supremo (window and target), the promotion (early, public window and
 * targets), the reservation of the Ponte in transit, the send of the Ponte, the free discard, the signals and the [PromotionRequest].
 *
 * Ported from [br.com.ressonancia.core.bot.BotPlanner] by copy (B8.1: copy instead of extract, so the bridge-7 goldens cannot move), with
 * every card read through its type and compiled ops ([LegacyCardCompiler]), never through a card id (B8.7): a promotion card is one whose
 * ops have [EffectOp.Promote]. The thresholds of the bridge-7 (20%, the public fusion bound, 2 signals) come from [BotUtilityCatalogue].
 * Reads only the bot's own state, the public partner view and the announced intentions.
 */
internal object UtilityCoordination {

    fun ops(stack: HandStack, config: RulesetConfig): List<EffectOp> = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config)

    fun HandStack.isEligibleBridge(): Boolean =
        cardType == CardType.BRIDGE && rank != CardRank.GOLD && !inspired && !inTransit

    fun PartnerCardPublicView.isEligibleBridge(): Boolean =
        cardType == CardType.BRIDGE && rank != CardRank.GOLD && !inspired && !inTransit

    /** Vida ≤ [BotUtilityCatalogue.ULTIMATE_LOW_HP_PCT]% da Vida máx. (the bridge-7's `hp * 5 <= maxHp`). */
    fun lowHp(enemy: EnemyCombatState): Boolean =
        enemy.hp.toLong() * PERCENT <= enemy.maxHp.toLong() * BotUtilityCatalogue.ULTIMATE_LOW_HP_PCT

    fun bridgeSparkCanBenefit(own: HeroCombatState, partner: PartnerPublicState, config: RulesetConfig): Boolean =
        (own.ultimateState == UltimateState.INACTIVE && !own.usedUltimateThisTurn &&
            own.sparks < config.sparkMeterMax && own.sparksGainedThisTurn < config.sparkTurnCapPerHero) ||
            (partner.ultimateState == UltimateState.INACTIVE && partner.sparks < config.sparkMeterMax)

    // ------------------------------------------------------------------ opening: receive the Ponte and the free move

    data class Opening(
        val freeMove: PlannedAction?,
        val stateAfterFreeMove: CombatState,
        val preservedBridgeCardId: String?,
        val ownEdgeReady: Boolean
    )

    fun opening(
        simState: CombatState,
        botHeroId: HeroId,
        partner: PartnerPublicState,
        config: RulesetConfig,
        forbiddenFreeMoveIds: Set<String> = emptySet()
    ): Opening {
        val initialBotHero = simState.hero(botHeroId)
        val partnerPingedBridge = PingType.BRIDGE in partner.pings
        val ownBridge = initialBotHero.hand.firstOrNull { it.isEligibleBridge() }
        val partnerBridge = partner.handView.firstOrNull { it.isEligibleBridge() }
        val ownEdgeReady = initialBotHero.hand.firstOrNull()?.isEligibleBridge() == true
        val partnerEdgeReady = partnerBridge?.positionIndex == 0
        val receiveBridge = partnerPingedBridge && ownBridge != null && partnerBridge != null &&
            !partner.isFallen && bridgeSparkCanBenefit(initialBotHero, partner, config) &&
            when {
                partner.planConfirmed -> true
                ownEdgeReady && !partnerEdgeReady -> true
                partnerEdgeReady && !ownEdgeReady -> false
                else -> botHeroId != simState.initiative
            }
        val prepareForPartner = receiveBridge && botHeroId == HeroId.ILSA &&
            partner.ultimateState == UltimateState.INACTIVE && partner.sparks < config.sparkMeterMax
        val bridgeMoveFallback = ownBridge?.takeIf { receiveBridge && !ownEdgeReady }?.let { bridge ->
            val idx = initialBotHero.hand.indexOfFirst { it.primaryPhysicalId == bridge.primaryPhysicalId }
            val simulated = if (idx > 0) {
                initialBotHero.hand.toMutableList().also { it.removeAt(idx); it.add(0, bridge) }
            } else initialBotHero.hand
            val (stableAfter, _) = HandAndMergeRules.stabilizeMerges(
                heroId = botHeroId,
                hand = simulated,
                fromDrawOrUninspire = false,
                eventsOut = mutableListOf()
            )
            if (mergesAnyForbidden(initialBotHero.hand, stableAfter, forbiddenFreeMoveIds)) null
            else PlannedAction(ActionVerb.FREE_MOVE, bridge.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.ToStart))
        }
        val freeMove = if (initialBotHero.hasSootCurrentTurn) null else
            chooseBestMergeMove(simState, botHeroId, receiveBridge, prepareForPartner, forbiddenFreeMoveIds) ?: bridgeMoveFallback
        val after = if (freeMove != null) GameEngine.simulateOwnActionForBot(simState, botHeroId, FREE_MOVE_LABEL, freeMove, config) else simState
        val preserved = after.hero(botHeroId).hand.firstOrNull()?.takeIf {
            receiveBridge && it.isEligibleBridge() && bridgeSparkCanBenefit(after.hero(botHeroId), partner, config)
        }?.primaryPhysicalId
        return Opening(freeMove, after, preserved, ownEdgeReady)
    }

    /** P17: true se o movimento grátis fundiria alguma carta física citada no pedido de promoção do parceiro. */
    private fun mergesAnyForbidden(before: List<HandStack>, after: List<HandStack>, forbiddenIds: Set<String>): Boolean {
        if (forbiddenIds.isEmpty()) return false
        return forbiddenIds.any { id ->
            val beforeStack = before.firstOrNull { it.containsPhysicalId(id) } ?: return@any false
            val afterStack = after.firstOrNull { it.containsPhysicalId(id) }
            afterStack == null || afterStack.rank != beforeStack.rank || afterStack.members.size != beforeStack.members.size
        }
    }

    private data class MoveCandidate(
        val action: PlannedAction,
        val mergesCount: Int,
        val maxResultingRankStars: Int,
        val originIdx: Int,
        val destIdx: Int,
        val keepsBridgeAtEdge: Boolean
    )

    /** The bridge-7's free move: most fusions, then the highest resulting rank, then the origin and the destination (types only). */
    fun chooseBestMergeMove(
        state: CombatState,
        botHeroId: HeroId,
        preferBridgeAtEdge: Boolean,
        requireBridgeAtEdge: Boolean,
        forbiddenFreeMoveIds: Set<String> = emptySet()
    ): PlannedAction? {
        val hand = state.hero(botHeroId).hand
        if (hand.size <= 1) return null
        val candidates = mutableListOf<MoveCandidate>()
        fun consider(originIdx: Int, destIdx: Int, simulatedHand: List<HandStack>, target: MoveTarget, originStack: HandStack) {
            val events = mutableListOf<CombatDomainEvent>()
            val (stableHand, mergesCount) = HandAndMergeRules.stabilizeMerges(
                heroId = botHeroId, hand = simulatedHand, fromDrawOrUninspire = false, eventsOut = events
            )
            if (mergesCount <= 0) return
            if (mergesAnyForbidden(hand, stableHand, forbiddenFreeMoveIds)) return
            val maxStars = events.filterIsInstance<CombatDomainEvent.HandMerged>().maxOfOrNull { it.resultingRank.stars }
                ?: CardRank.BRONZE.stars
            candidates.add(
                MoveCandidate(
                    action = PlannedAction(ActionVerb.FREE_MOVE, originStack.primaryPhysicalId, ActionTarget.MoveDestination(target)),
                    mergesCount = mergesCount,
                    maxResultingRankStars = maxStars,
                    originIdx = originIdx,
                    destIdx = destIdx,
                    keepsBridgeAtEdge = stableHand.firstOrNull()?.isEligibleBridge() == true
                )
            )
        }
        for (originIdx in hand.indices) {
            val originStack = hand[originIdx]
            if (originStack.inTransit) continue
            if (originIdx != 0) {
                val simulatedHand = hand.toMutableList().also { it.removeAt(originIdx); it.add(0, originStack) }
                consider(originIdx, 0, simulatedHand, MoveTarget.ToStart, originStack)
            }
            val handWithoutOrigin = hand.toMutableList().also { it.removeAt(originIdx) }
            for (anchorIdx in handWithoutOrigin.indices) {
                val anchorStack = handWithoutOrigin[anchorIdx]
                val destIdx = anchorIdx + 1
                if (destIdx == originIdx) continue
                val simulatedHand = handWithoutOrigin.toMutableList().also { it.add(destIdx, originStack) }
                consider(originIdx, destIdx, simulatedHand, MoveTarget.AfterAnchor(anchorStack.primaryPhysicalId), originStack)
            }
        }
        val edgeCandidates = if (preferBridgeAtEdge) candidates.filter { it.keepsBridgeAtEdge } else emptyList()
        return (if (requireBridgeAtEdge) edgeCandidates else edgeCandidates.ifEmpty { candidates }).minWithOrNull(
            compareByDescending<MoveCandidate> { it.mergesCount }
                .thenByDescending { it.maxResultingRankStars }
                .thenBy { it.originIdx }
                .thenBy { it.destIdx }
        )?.action
    }

    // ------------------------------------------------------------------ per paid slot

    /**
     * The bridge-7's reservation of the Ponte in transit: once the partner shows an eligible Ponte, the own edge Ponte is marked in transit
     * on the copy (except in the bot's first window when it holds the Iniciativa). Creates no card and reads no secret.
     */
    fun reserveIncomingEdge(state: CombatState, botHeroId: HeroId, partner: PartnerPublicState, slotIdx: Int): CombatState {
        val incomingMergePossible = !partner.isFallen && partner.handView.any { it.isEligibleBridge() }
        if (!incomingMergePossible || (botHeroId == state.initiative && slotIdx == 0)) return state
        val hand = state.hero(botHeroId).hand
        if (hand.firstOrNull()?.isEligibleBridge() != true) return state
        return state.updateHero(botHeroId) { hero ->
            hero.copy(hand = hero.hand.mapIndexed { index, stack -> if (index == 0) stack.copy(inTransit = true) else stack })
        }
    }

    /** Supremo (bridge-7 priority 2): the partner is ready or pinged it, the window ends this turn, or the main enemy is low. */
    fun ultimate(state: CombatState, botHero: HeroCombatState, partner: PartnerPublicState): PlannedAction? {
        if (botHero.ultimateState != UltimateState.READY) return null
        val living = state.enemies.filter { it.isAlive }
        val mainEnemy = living.minWithOrNull(compareByDescending<EnemyCombatState> { it.hp }.thenBy { it.positionIndex }) ?: return null
        val go = partner.ultimateState == UltimateState.READY || PingType.ULTIMATE_READY in partner.pings ||
            botHero.ultimateTurnsRemaining <= LAST_WINDOW_TURNS || lowHp(mainEnemy)
        return if (go) PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(mainEnemy.instanceId)) else null
    }

    /** Early promotion (bridge-7 :342-351): Ilsa (or any promoter under R1), first window, own Supremo ready and about to be used alone. */
    fun earlyPromotion(
        state: CombatState, botHero: HeroCombatState, slotIdx: Int, partner: PartnerPublicState,
        ownInitialBridgeEdge: Boolean, initialPartnerHand: List<PartnerCardPublicView>, config: RulesetConfig
    ): PlannedAction? {
        val living = state.enemies.filter { it.isAlive }
        if ((!config.inspirationLimitPerHero && botHero.heroId != HeroId.ILSA) || slotIdx != 0 || botHero.ultimateState != UltimateState.READY) return null
        if (!(botHero.ultimateTurnsRemaining <= LAST_WINDOW_TURNS || living.maxByOrNull { it.hp }?.let { lowHp(it) } == true)) return null
        if (partner.ultimateState == UltimateState.READY || PingType.ULTIMATE_READY in partner.pings) return null
        if (GameEngine.inspirationSpentBy(state, botHero.heroId, config) || partner.isFallen) return null
        return promotion(state, botHero, slotIdx, partner, ownInitialBridgeEdge, initialPartnerHand, config)
    }

    /** Common promotion (bridge-7 :393-399), Ilsa only outside J.4 (under R1 any hero with a promotion card may promote). */
    fun commonPromotion(
        state: CombatState, botHero: HeroCombatState, slotIdx: Int, partner: PartnerPublicState,
        ownInitialBridgeEdge: Boolean, initialPartnerHand: List<PartnerCardPublicView>, config: RulesetConfig
    ): PlannedAction? {
        if ((!config.inspirationLimitPerHero && botHero.heroId != HeroId.ILSA) || GameEngine.inspirationSpentBy(state, botHero.heroId, config) || partner.isFallen) return null
        return promotion(state, botHero, slotIdx, partner, ownInitialBridgeEdge, initialPartnerHand, config)
    }

    private data class PromotionChoice(val index: Int, val stack: HandStack, val targets: List<String>, val givesPartnerBonus: Boolean)

    /**
     * The bridge-7's `chooseEloAction`, ported by ops: every card whose compiled ops have [EffectOp.Promote] (Elo Prata/Ouro, Ignição in
     * every rank). Targets with the "Ouro" ordering when the card promotes more than one, the "Prata" ordering otherwise. With two legal
     * promotion cards: the one that promotes more stars, then the one that also gives a bonus to the partner, then rank and position.
     */
    private fun promotion(
        state: CombatState, botHero: HeroCombatState, slotIdx: Int, partner: PartnerPublicState,
        ownInitialBridgeEdge: Boolean, initialPartnerHand: List<PartnerCardPublicView>, config: RulesetConfig
    ): PlannedAction? {
        val earlierPartnerWindows = slotIdx + if (state.initiative == botHero.heroId.partner()) 1 else 0
        val firstUltimateWindow = earlierPartnerWindows == 1 && partner.ultimateState == UltimateState.READY &&
            allowsFirstUltimateWindow(partner, botHero, state.enemies.filter { it.isAlive }.maxByOrNull { it.hp }, config.sparkMeterMax)
        val publicBridgeAvailable = partner.handView.any { it.isEligibleBridge() }
        val sendRisk = PingType.BRIDGE in partner.pings || (ownInitialBridgeEdge && publicBridgeAvailable)
        val avoidBridgeTargets = earlierPartnerWindows > 0 && sendRisk && !firstUltimateWindow
        val candidatesPublic = partner.handView.filter { !avoidBridgeTargets || it.cardType != CardType.BRIDGE }

        fun targetsFor(op: EffectOp.Promote): List<String> {
            val maxRank = EloPromotionRules.maxTargetRank(op.onlyBronzeTargets)
            val eligible = candidatesPublic.filter {
                !it.inTransit && EloPromotionRules.rankPromotable(op.onlyBronzeTargets, it.rank) &&
                    rankCompatibleInWindow(it, partner.handView, initialPartnerHand, maxRank, earlierPartnerWindows)
            }
            val compatibleFirst = compareBy<PartnerCardPublicView> { if (promotionRankRemainsCompatible(it, partner.handView, maxRank)) 0 else 1 }
                .thenBy { if (it.cardType == CardType.ATTACK) 0 else 1 }
            val ordered = if (op.maxTargets > 1) {
                eligible.sortedWith(compatibleFirst.thenBy { it.rank.stars }.thenBy { it.positionIndex })
            } else {
                eligible.sortedWith(compatibleFirst.thenByDescending { it.rank.stars }.thenBy { it.positionIndex })
            }
            return ordered.take(op.maxTargets).map { it.primaryPhysicalId }
        }

        val choices = botHero.hand.withIndex().mapNotNull { (idx, stack) ->
            if (stack.inTransit) return@mapNotNull null
            val ops = ops(stack, config)
            val op = ops.filterIsInstance<EffectOp.Promote>().firstOrNull() ?: return@mapNotNull null
            val targets = targetsFor(op).takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            PromotionChoice(idx, stack, targets, ops.any { it is EffectOp.PartnerNextAttackFixed })
        }
        val best = choices.minWithOrNull(
            compareByDescending<PromotionChoice> { it.targets.size }
                .thenByDescending { it.givesPartnerBonus }
                .thenByDescending { it.stack.rank.stars }
                .thenBy { it.index }
        ) ?: return null
        return PlannedAction(ActionVerb.PLAY, best.stack.primaryPhysicalId, ActionTarget.PromotionTargets(best.targets))
    }

    /**
     * Send of the Ponte (bridge-7 :483-511), evaluated on the state of the node: the partner shows an eligible Ponte at the edge and the
     * bot has an eligible Ponte. Returns the card to send, or null.
     */
    fun sendCard(
        state: CombatState, botHero: HeroCombatState, partner: PartnerPublicState, bridgeSentInPlan: Boolean,
        preservedBridgeCardId: String?, config: RulesetConfig
    ): String? {
        if (bridgeSentInPlan || partner.isFallen || preservedBridgeCardId != null) return null
        if (PingType.BRIDGE in partner.pings && !bridgeSparkCanBenefit(botHero, partner, config)) return null
        val partnerFirst = partner.handView.firstOrNull() ?: return null
        if (!partnerFirst.isEligibleBridge()) return null
        return botHero.hand.firstOrNull { it.isEligibleBridge() }?.primaryPhysicalId
    }

    // ------------------------------------------------------------------ after the paid slots

    /** The bridge-7's free discard: no card played or sent and a full hand → the lowest rank, then the earliest position. */
    fun freeDiscard(finalState: CombatState, botHeroId: HeroId, paid: List<PlannedAction>, preservedBridgeCardId: String?, config: RulesetConfig): String? {
        val anyCardPlayedOrSent = paid.any { it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE || it.verb == ActionVerb.ULTIMATE }
        val hand = finalState.hero(botHeroId).hand
        if (anyCardPlayedOrSent || hand.size < config.handTargetPositions) return null
        return hand.withIndex()
            .filter { (_, stack) -> !stack.inTransit && stack.primaryPhysicalId != preservedBridgeCardId }
            .minWithOrNull(compareBy<IndexedValue<HandStack>> { it.value.rank.stars }.thenBy { it.index })
            ?.value?.primaryPhysicalId
    }

    /** Role of a played card for the signals (B8.7), from its type and compiled ops only. */
    enum class PlayRole { ATTACK, DEFEND, NONE }

    fun offensive(op: EffectOp): Boolean =
        op is EffectOp.Damage || op is EffectOp.MultiHit || op is EffectOp.SplashOthers || op is EffectOp.MarkDelayedStrike || op is EffectOp.Shatter

    fun controls(ops: List<EffectOp>): Boolean = ops.any { it is EffectOp.Freeze || it is EffectOp.Stun }

    /** Guarda, redução, imunidade, reflexão ou Provocar (B8.7 (3)). */
    fun defensive(op: EffectOp): Boolean =
        op is EffectOp.GainGuard || op is EffectOp.Posture || op is EffectOp.Reflect || op is EffectOp.DebuffShield

    /**
     * B8.7 (Implementação 04/11): a card of type [CardType.GUARD] or [CardType.POSTURE] with a defensive op is Defender even when it also
     * deals damage (Brado Rubro, Geada Protetora): the type is public in the partner's hand, and "Vai causar dano" on a Guarda card would
     * mislead the human. Congelar (Freeze/Stun) is added apart in [pings] and keeps its precedence.
     */
    fun roleOf(cardType: CardType, ops: List<EffectOp>): PlayRole = when {
        (cardType == CardType.GUARD || cardType == CardType.POSTURE) && ops.any { defensive(it) } -> PlayRole.DEFEND
        cardType == CardType.BRIDGE || ops.any { offensive(it) } -> PlayRole.ATTACK
        ops.any { it is EffectOp.Promote || it is EffectOp.PartnerNextAttackFixed } -> PlayRole.NONE
        ops.any { defensive(it) } -> PlayRole.DEFEND
        else -> PlayRole.NONE
    }

    /**
     * Signals (B8.7), max [BotUtilityCatalogue.MAX_PINGS] in the bridge-7's order: Supremo, Congelar (the play puts Freeze or Stun on an
     * enemy), Ponte (a send), Defender, Atacar. [playedStacks] holds the stack of each PLAY at the moment it was played.
     */
    fun pings(initialBotHero: HeroCombatState, paid: List<PlannedAction>, playedStacks: List<HandStack?>, config: RulesetConfig): List<PingType> {
        val candidates = mutableSetOf<PingType>()
        if (paid.any { it.verb == ActionVerb.ULTIMATE } || initialBotHero.ultimateState == UltimateState.READY) candidates.add(PingType.ULTIMATE_READY)
        if (paid.any { it.verb == ActionVerb.BRIDGE }) candidates.add(PingType.BRIDGE)
        for ((idx, act) in paid.withIndex()) {
            if (act.verb != ActionVerb.PLAY) continue
            val stack = playedStacks.getOrNull(idx) ?: continue
            val ops = ops(stack, config)
            if (controls(ops) && act.target is ActionTarget.EnemyTarget) candidates.add(PingType.FREEZE)
            when (roleOf(stack.cardType, ops)) {
                PlayRole.ATTACK -> candidates.add(PingType.ATTACK)
                PlayRole.DEFEND -> candidates.add(PingType.DEFEND)
                PlayRole.NONE -> Unit
            }
        }
        return PING_PRIORITY.filter { it in candidates }.take(BotUtilityCatalogue.MAX_PINGS)
    }

    val PING_PRIORITY = listOf(PingType.ULTIMATE_READY, PingType.FREEZE, PingType.BRIDGE, PingType.DEFEND, PingType.ATTACK)

    /**
     * MOB-2 (bridge-10): the signals that [paid] KEEPS, with no cap and no order, read as [pings] reads a plan except for the Supremo: here
     * "Supremo pronto" means the plan uses it ("Vai usar o Supremo neste turno"), not only that it is ready. The same reading builds the
     * announcement and judges whether a plan keeps it, so a promise is always one the bot can tell apart. [playedStacks] holds the stack of
     * each PLAY at the moment it was played (null for the other slots, and missing entries count as null).
     */
    fun keptSignals(paid: List<PlannedAction>, playedStacks: List<HandStack?>, config: RulesetConfig): Set<PingType> {
        val kept = mutableSetOf<PingType>()
        for ((idx, act) in paid.withIndex()) {
            when (act.verb) {
                ActionVerb.ULTIMATE -> kept.add(PingType.ULTIMATE_READY)
                ActionVerb.BRIDGE -> kept.add(PingType.BRIDGE)
                ActionVerb.PLAY -> {
                    val stack = playedStacks.getOrNull(idx) ?: continue
                    val ops = ops(stack, config)
                    if (controls(ops) && act.target is ActionTarget.EnemyTarget) kept.add(PingType.FREEZE)
                    when (roleOf(stack.cardType, ops)) {
                        PlayRole.ATTACK -> kept.add(PingType.ATTACK)
                        PlayRole.DEFEND -> kept.add(PingType.DEFEND)
                        PlayRole.NONE -> Unit
                    }
                }
                else -> Unit
            }
        }
        return kept
    }

    /** The bridge-7's [PromotionRequest]: Ilsa's first promotion of the plan (or any promoter under R1) (ops with [EffectOp.Promote]). */
    fun promotionRequest(botHeroId: HeroId, paid: List<PlannedAction>, playedStacks: List<HandStack?>, config: RulesetConfig): PromotionRequest? {
        if (!config.inspirationLimitPerHero && botHeroId != HeroId.ILSA) return null
        for ((idx, act) in paid.withIndex()) {
            val target = act.target
            if (act.verb != ActionVerb.PLAY || target !is ActionTarget.PromotionTargets) continue
            val stack = playedStacks.getOrNull(idx) ?: continue
            if (ops(stack, config).any { it is EffectOp.Promote } && target.targetPhysicalCardIds.isNotEmpty()) {
                return PromotionRequest(actionSlotNumber = idx + 1, targetPhysicalCardIds = target.targetPhysicalCardIds)
            }
        }
        return null
    }

    // ------------------------------------------------------------------ public promotion assessment (copy, thresholds from the catalogue)

    private fun allowsFirstUltimateWindow(partner: PartnerPublicState, own: HeroCombatState, enemy: EnemyCombatState?, sparkMax: Int): Boolean {
        if (own.ultimateState != UltimateState.INACTIVE || own.sparks >= sparkMax) return true
        return own.usedUltimateThisTurn || partner.ultimateTurnsRemaining <= LAST_WINDOW_TURNS || enemy?.let { lowHp(it) } == true
    }

    private fun maximumFusionStars(target: PartnerCardPublicView, initial: List<PartnerCardPublicView>): Int {
        val possible = initial.filter { it.cardType == target.cardType && !it.inspired && it.rank != CardRank.GOLD }
        val index = possible.indexOfFirst { target.primaryPhysicalId in it.memberPhysicalIds }
        if (index < 0 || possible.size > BotUtilityCatalogue.PUBLIC_FUSION_SUBSET_LIMIT) return Int.MAX_VALUE
        var maximum = 0
        for (mask in 1 until (1 shl possible.size)) {
            if (mask and (1 shl index) == 0) continue
            val selected = possible.filterIndexed { i, _ -> mask and (1 shl i) != 0 }
            val adjacent = selected.any { a -> selected.any { b -> a != b && (a.positionIndex - b.positionIndex == 1 || b.positionIndex - a.positionIndex == 1) } }
            if (adjacent) continue
            maximum = maxOf(maximum, selected.sumOf { it.rank.stars })
        }
        return maximum
    }

    private fun promotionRankRemainsCompatible(target: PartnerCardPublicView, hand: List<PartnerCardPublicView>, maxRank: CardRank): Boolean {
        if (target.inspired) return true
        val possibleFusion = hand.filter { it.cardType == target.cardType && !it.inspired && it.rank != CardRank.GOLD }
        return hand.none { it.cardType == target.cardType && it.inTransit } &&
            possibleFusion.sumOf { it.rank.stars } <= maxRank.stars
    }

    private fun rankCompatibleInWindow(
        target: PartnerCardPublicView, hand: List<PartnerCardPublicView>, initialHand: List<PartnerCardPublicView>,
        maxRank: CardRank, earlierPartnerWindows: Int
    ): Boolean {
        if (promotionRankRemainsCompatible(target, hand, maxRank)) return true
        if (earlierPartnerWindows > 0 || hand.any { it.cardType == target.cardType && it.inTransit }) return false
        return maximumFusionStars(target, initialHand) <= maxRank.stars
    }

    const val FREE_MOVE_LABEL = "M"
    /** 100 of a percentage (structural, not a tuning number): [BotUtilityCatalogue.ULTIMATE_LOW_HP_PCT] is a whole percent. */
    private const val PERCENT = 100L
    /** "The window of the Supremo ends this turn": turns remaining ≤ 1 (a rule fact of the GDD, not a tuning number). */
    private const val LAST_WINDOW_TURNS = 1
}
