package br.com.ressonancia.core
import br.com.ressonancia.core.bot.FrozenPublicPromotionAssessmentV7

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HandAndMergeRules

internal class FourPromotionPlanner(private val variant:FourVariant,private val initialPartner:PartnerPublicState) {
    private val POLICY_VERSION = "bridge-7-elo-janela"

    /**
     * Builds a complete, legal HeroTurnPlan for [botHeroId] using only:
     * - [botHeroId]'s own state
     * - [publicPartnerState] (no access to human's secret plan, hidden names, draw pile order, or future RNG rolls)
     * - Announced enemy intentions
     * Uses the exact domain engine on a state copy to simulate its own sequential plan.
     */
    fun plan(
        state: CombatState,
        botHeroId: HeroId,
        publicPartnerState: PartnerPublicState = state.publicPartnerStateFor(botHeroId),
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): HeroTurnPlan {
        val initialBotHero = state.hero(botHeroId)
        if (initialBotHero.isFallen) {
            return HeroTurnPlan(heroId = botHeroId, isConfirmed = true, botPolicyVersion = POLICY_VERSION)
        }

        // Create a sanitized simulation state where partner's secret plan is blanked out
        var simState = state.copy(
            planRhen = HeroTurnPlan(HeroId.RHEN),
            planIlsa = HeroTurnPlan(HeroId.ILSA)
        )

        val partnerPingedBridge = PingType.BRIDGE in publicPartnerState.pings
        val ownBridge = initialBotHero.hand.firstOrNull { it.isEligibleBridge() }
        val partnerBridge = publicPartnerState.handView.firstOrNull {
            it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit
        }
        val ownEdgeReady = initialBotHero.hand.firstOrNull()?.isEligibleBridge() == true
        val partnerEdgeReady = partnerBridge?.positionIndex == 0
        // Prefer an existing receiving edge. If the situation is symmetric, the
        // initiative holder sends. A request without two eligible cards reserves nothing.
        val receiveBridge = partnerPingedBridge && ownBridge != null && partnerBridge != null &&
            !publicPartnerState.isFallen && bridgeSparkCanBenefit(initialBotHero, publicPartnerState, config) &&
            when {
                // In solo the human's signal is already committed before the bot
                // plans. It is still a proposal, never permission to read the plan.
                publicPartnerState.planConfirmed -> true
                ownEdgeReady && !partnerEdgeReady -> true
                partnerEdgeReady && !ownEdgeReady -> false
                else -> botHeroId != state.initiative
            }

        // Rhen needs action/Bridge fusions for U; Ilsa also has Calmaria. When
        // receiving for an uncharged Rhen, keep a usable edge rather than replacing
        // his shared Spark opportunity with an Ilsa-only merge.
        val prepareForRhen = receiveBridge && botHeroId == HeroId.ILSA &&
            publicPartnerState.ultimateState == UltimateState.INACTIVE && publicPartnerState.sparks < config.sparkMeterMax
        val chosenFreeMove = if (initialBotHero.hasSootCurrentTurn || (variant.noMove && botHeroId==HeroId.ILSA)) null else
            chooseBestMergeMove(simState, botHeroId, receiveBridge, prepareForRhen) ?: ownBridge?.takeIf {
                receiveBridge && !ownEdgeReady
            }?.let { PlannedAction(ActionVerb.FREE_MOVE, it.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.ToStart)) }
        if (chosenFreeMove != null) {
            simState = simulateOwnAction(simState, botHeroId, "M", chosenFreeMove, config)
        }
        val preservedBridgeCardId = simState.hero(botHeroId).hand.firstOrNull()?.takeIf {
            receiveBridge && it.isEligibleBridge() && bridgeSparkCanBenefit(simState.hero(botHeroId), publicPartnerState, config)
        }?.primaryPhysicalId

        // 2. Paid Actions (slots 0, 1, 2)
        val chosenPaidActions = mutableListOf<PlannedAction>()
        var frozeEnemiesIds = mutableSetOf<String>()
        var eloUsedInPlan = false
        var bridgeSentInPlan = false

        for (slotIdx in 0..2) {
            // A partner may send without a ping, in any paid window. Once an
            // exposed Bridge could have merged with that send, do not spend it
            // later in this plan. This is a conservative reservation on a copy;
            // it creates no incoming card and reads no secret partner action.
            val incomingMergePossible = !publicPartnerState.isFallen && publicPartnerState.handView.any {
                it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit
            }
            if (incomingMergePossible && (botHeroId != state.initiative || slotIdx > 0)) {
                simState = simState.updateHero(botHeroId) { hero ->
                    hero.copy(hand = hero.hand.mapIndexed { index, stack ->
                        if (index == 0 && stack.isEligibleBridge()) stack.copy(inTransit = true) else stack
                    })
                }
            }
            // Our own transfers/promotions already changed this public hand.
            // Keep the partner's public signals, but do not reuse stale targets.
            val currentPublicPartner = publicPartnerState.copy(
                handView = simState.publicPartnerStateFor(botHeroId).handView
            )
            val currentBotHero = simState.hero(botHeroId)
            if (currentBotHero.isFallen || simState.enemies.none { it.isAlive }) {
                chosenPaidActions.add(PlannedAction.pass())
                continue
            }

            val nextAction = choosePaidActionForSlot(
                simState = simState,
                botHeroId = botHeroId,
                slotIdx = slotIdx,
                publicPartnerState = currentPublicPartner,
                initialPartnerHand = publicPartnerState.handView,
                ownInitialBridgeEdge = ownEdgeReady,
                preservedBridgeCardId = preservedBridgeCardId,
                frozeEnemiesIds = frozeEnemiesIds,
                eloUsedInPlan = eloUsedInPlan,
                bridgeSentInPlan = bridgeSentInPlan,
                config = config
            )

            chosenPaidActions.add(nextAction.action)
            if (nextAction.frozeEnemyId != null) {
                frozeEnemiesIds.add(nextAction.frozeEnemyId)
            }
            if (nextAction.usedElo) {
                eloUsedInPlan = true
            }
            if (nextAction.sentBridge) {
                bridgeSentInPlan = true
            }

            if (nextAction.action.verb != ActionVerb.PASS) {
                simState = simulateOwnAction(
                    state = simState,
                    heroId = botHeroId,
                    slotLabel = (slotIdx + 1).toString(),
                    action = nextAction.action,
                    config = config
                )
            }
        }

        // 3. Free discard if no card was played/sent and hand is full (>= 6)
        val anyCardPlayedOrSent = chosenPaidActions.any {
            it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE || it.verb == ActionVerb.ULTIMATE
        }
        val finalSimHand = simState.hero(botHeroId).hand
        val freeDiscardId: String? = if (!anyCardPlayedOrSent && finalSimHand.size >= config.handTargetPositions) {
            finalSimHand.withIndex()
                .filter { (_, stack) -> !stack.inTransit && stack.primaryPhysicalId != preservedBridgeCardId }
                .minWithOrNull(
                    compareBy<IndexedValue<HandStack>> { it.value.rank.stars }
                        .thenBy { it.index }
                )?.value?.primaryPhysicalId
        } else {
            null
        }

        // 4. Derive up to 2 Pings in priority order: Supremo, Congelar, Ponte, Defender, Atacar
        val derivedPings = derivePingsFromPlan(
            initialState = state,
            botHeroId = botHeroId,
            freeMove = chosenFreeMove,
            paidActions = chosenPaidActions,
            frozeEnemies = frozeEnemiesIds.isNotEmpty()
        )

        // 5. If Ilsa planned an Elo promotion (Silver/Gold), publish optional PromotionRequest
        val promotionRequest = buildPromotionRequestIfAny(state, botHeroId, chosenPaidActions)

        return HeroTurnPlan(
            heroId = botHeroId,
            freeMove = chosenFreeMove,
            paidActions = chosenPaidActions,
            freeDiscardPhysicalCardId = freeDiscardId,
            pings = derivedPings,
            promotionRequest = promotionRequest,
            isConfirmed = true,
            botPolicyVersion = POLICY_VERSION
        )
    }

    private fun bridgeSparkCanBenefit(own: HeroCombatState, partner: PartnerPublicState, config: RulesetConfig): Boolean =
        (own.ultimateState == UltimateState.INACTIVE && !own.usedUltimateThisTurn &&
            own.sparks < config.sparkMeterMax && own.sparksGainedThisTurn < config.sparkTurnCapPerHero) ||
            (partner.ultimateState == UltimateState.INACTIVE && partner.sparks < config.sparkMeterMax)

    private fun HandStack.isEligibleBridge(): Boolean =
        cardType == CardType.BRIDGE && rank != CardRank.GOLD && !inspired && !inTransit

    private data class MoveCandidate(
        val action: PlannedAction,
        val mergesCount: Int,
        val maxResultingRankStars: Int,
        val originIdx: Int,
        val destIdx: Int,
        val keepsBridgeAtEdge: Boolean
    )

    private fun chooseBestMergeMove(state: CombatState, botHeroId: HeroId,
                                    preferBridgeAtEdge: Boolean = false, requireBridgeAtEdge: Boolean = false): PlannedAction? {
        val hand = state.hero(botHeroId).hand
        if (hand.size <= 1) return null
        val candidates = mutableListOf<MoveCandidate>()

        for (originIdx in hand.indices) {
            val originStack = hand[originIdx]
            if (originStack.inTransit) continue

            // Destination 0 (ToStart)
            if (originIdx != 0) {
                val simulatedHand = hand.toMutableList().also {
                    it.removeAt(originIdx)
                    it.add(0, originStack)
                }
                val dummyEvents = mutableListOf<CombatDomainEvent>()
                val (stableHand, mergesCount) = HandAndMergeRules.stabilizeMerges(
                    heroId = botHeroId,
                    hand = simulatedHand,
                    fromDrawOrUninspire = false,
                    eventsOut = dummyEvents
                )
                if (mergesCount > 0) {
                    val maxStars = dummyEvents.filterIsInstance<CombatDomainEvent.HandMerged>()
                        .maxOfOrNull { it.resultingRank.stars } ?: 1
                    candidates.add(
                        MoveCandidate(
                            action = PlannedAction(
                                verb = ActionVerb.FREE_MOVE,
                                originPhysicalCardId = originStack.primaryPhysicalId,
                                target = ActionTarget.MoveDestination(MoveTarget.ToStart)
                            ),
                            mergesCount = mergesCount,
                            maxResultingRankStars = maxStars,
                            originIdx = originIdx,
                            destIdx = 0,
                            keepsBridgeAtEdge = stableHand.firstOrNull()?.isEligibleBridge() == true
                        )
                    )
                }
            }

            // Destinations after each possible anchor
            val handWithoutOrigin = hand.toMutableList().also { it.removeAt(originIdx) }
            for (anchorIdx in handWithoutOrigin.indices) {
                val anchorStack = handWithoutOrigin[anchorIdx]
                val destIdx = anchorIdx + 1
                if (destIdx == originIdx) continue
                val simulatedHand = handWithoutOrigin.toMutableList().also {
                    it.add(destIdx, originStack)
                }
                val dummyEvents = mutableListOf<CombatDomainEvent>()
                val (stableHand, mergesCount) = HandAndMergeRules.stabilizeMerges(
                    heroId = botHeroId,
                    hand = simulatedHand,
                    fromDrawOrUninspire = false,
                    eventsOut = dummyEvents
                )
                if (mergesCount > 0) {
                    val maxStars = dummyEvents.filterIsInstance<CombatDomainEvent.HandMerged>()
                        .maxOfOrNull { it.resultingRank.stars } ?: 1
                    candidates.add(
                        MoveCandidate(
                            action = PlannedAction(
                                verb = ActionVerb.FREE_MOVE,
                                originPhysicalCardId = originStack.primaryPhysicalId,
                                target = ActionTarget.MoveDestination(
                                    MoveTarget.AfterAnchor(anchorStack.primaryPhysicalId)
                                )
                            ),
                            mergesCount = mergesCount,
                            maxResultingRankStars = maxStars,
                            originIdx = originIdx,
                            destIdx = destIdx,
                            keepsBridgeAtEdge = stableHand.firstOrNull()?.isEligibleBridge() == true
                        )
                    )
                }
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

    private data class ChosenSlotDecision(
        val action: PlannedAction,
        val frozeEnemyId: String? = null,
        val usedElo: Boolean = false,
        val sentBridge: Boolean = false
    )

    private fun choosePaidActionForSlot(
        simState: CombatState,
        botHeroId: HeroId,
        slotIdx: Int,
        publicPartnerState: PartnerPublicState,
        initialPartnerHand: List<PartnerCardPublicView>,
        ownInitialBridgeEdge: Boolean,
        preservedBridgeCardId: String?,
        frozeEnemiesIds: Set<String>,
        eloUsedInPlan: Boolean,
        bridgeSentInPlan: Boolean,
        config: RulesetConfig
    ): ChosenSlotDecision {
        val botHero = simState.hero(botHeroId)
        val livingEnemies = simState.enemies.filter { it.isAlive }
        if (livingEnemies.isEmpty()) return ChosenSlotDecision(PlannedAction.pass())

        // Promote before a lone U we would already use. Publicly coordinated U
        // keeps priority; no partner command is inspected or predicted as fact.
        if (botHeroId == HeroId.ILSA && slotIdx == 0 && botHero.ultimateState == UltimateState.READY &&
            (botHero.ultimateTurnsRemaining <= 1 || livingEnemies.maxByOrNull { it.hp }?.let { it.hp * 5 <= it.maxHp } == true) &&
            publicPartnerState.ultimateState != UltimateState.READY &&
            PingType.ULTIMATE_READY !in publicPartnerState.pings && !eloUsedInPlan &&
            !simState.eloResolvedThisTurn && !publicPartnerState.isFallen) {
            val earlyElo = chooseEloAction(simState, botHero, slotIdx, publicPartnerState, ownInitialBridgeEdge, initialPartnerHand, config)
            if (earlyElo?.target is ActionTarget.PromotionTargets) {
                return ChosenSlotDecision(action = earlyElo, usedElo = true)
            }
        }

        // Priority 2: Use Ultimate (U) if ready and:
        // - partner has U ready, OR
        // - partner pinged U ready, OR
        // - U window expires this turn (ultimateTurnsRemaining <= 1), OR
        // - main enemy is at <= 20% HP
        if (botHero.ultimateState == UltimateState.READY) {
            val mainEnemy = livingEnemies.minWith(
                compareByDescending<EnemyCombatState> { it.hp }
                    .thenBy { it.positionIndex }
            )
            val partnerReady = publicPartnerState.ultimateState == UltimateState.READY
            val partnerPingedU = PingType.ULTIMATE_READY in publicPartnerState.pings
            val expiresThisTurn = botHero.ultimateTurnsRemaining <= 1
            val mainEnemyLowHp = mainEnemy.hp * 5 <= mainEnemy.maxHp

            if (partnerReady || partnerPingedU || expiresThisTurn || mainEnemyLowHp) {
                return ChosenSlotDecision(
                    action = PlannedAction(
                        verb = ActionVerb.ULTIMATE,
                        originPhysicalCardId = null,
                        target = ActionTarget.EnemyTarget(mainEnemy.instanceId)
                    )
                )
            }
        }

        // Priority 3: Avoid knockdown (Evitar queda)
        val antiKnockdownAction = chooseDefenseAgainstKnockdown(
            simState = simState,
            botHeroId = botHeroId,
            preservedBridgeCardId = preservedBridgeCardId,
            config = config
        )
        if (antiKnockdownAction != null) {
            return ChosenSlotDecision(action = antiKnockdownAction)
        }

        // Promotions depend on a physical card still being in Rhen's hand.
        // Use the earliest available window, before optional control/damage.
        // Survival and coordinated ultimates keep their precedence here.
        val eloDecision = if (botHeroId == HeroId.ILSA && !eloUsedInPlan &&
            !simState.eloResolvedThisTurn && !publicPartnerState.isFallen) {
            chooseEloAction(simState, botHero, slotIdx, publicPartnerState, ownInitialBridgeEdge, initialPartnerHand, config)
        } else null
        if (eloDecision?.target is ActionTarget.PromotionTargets) {
            return ChosenSlotDecision(action = eloDecision, usedElo = true)
        }

        // Priority 4: Use Prisão de Cristal Silver/Gold on enemy with offensive intention and no Resistance/pending control
        val prisaoCandidate = botHero.hand.withIndex()
            .filter { (_, stack) ->
                stack.abilityId == CardAbilityId.PRISAO_CRISTAL &&
                    stack.rank.stars >= CardRank.SILVER.stars &&
                    !stack.inTransit
            }
            .maxWithOrNull(
                compareBy<IndexedValue<HandStack>> { it.value.rank.stars }
                    .thenByDescending { -it.index }
            )

        if (prisaoCandidate != null) {
            val freezeTarget = livingEnemies
                .filter { enemy ->
                    enemy.currentIntention.damageComponents.isNotEmpty() &&
                        !enemy.isControlledThisTurn &&
                        !enemy.currentIntention.isCancelled &&
                        enemy.instanceId !in frozeEnemiesIds &&
                        enemy.resistanceUntilEndOfTurn < simState.turnNumber
                }
                .minWithOrNull(
                    compareByDescending<EnemyCombatState> { enemy ->
                        enemy.currentIntention.damageComponents.sumOf { it.basePlusFuriaDamage }
                    }
                        .thenBy { it.hp }
                        .thenBy { it.positionIndex }
                )

            if (freezeTarget != null) {
                return ChosenSlotDecision(
                    action = PlannedAction(
                        verb = ActionVerb.PLAY,
                        originPhysicalCardId = prisaoCandidate.value.primaryPhysicalId,
                        target = ActionTarget.EnemyTarget(freezeTarget.instanceId)
                    ),
                    frozeEnemyId = freezeTarget.instanceId
                )
            }
        }

        // Priority 5: Ilsa - at most 1 Elo de Inspiração per turn
        if (eloDecision != null) {
            return ChosenSlotDecision(action = eloDecision, usedElo = true)
        }

        // A signal requests coordination, not a guaranteed incoming card. Do not let
        // two signalled bots both reserve their edge and refuse to send.
        if (!bridgeSentInPlan && !publicPartnerState.isFallen && preservedBridgeCardId == null &&
            (PingType.BRIDGE !in publicPartnerState.pings || bridgeSparkCanBenefit(botHero, publicPartnerState, config))
        ) {
            val partnerFirstCard = publicPartnerState.handView.firstOrNull()
            val partnerHasEligibleBridgeAtEdge = partnerFirstCard != null &&
                partnerFirstCard.cardType == CardType.BRIDGE &&
                partnerFirstCard.rank != CardRank.GOLD &&
                !partnerFirstCard.inspired &&
                !partnerFirstCard.inTransit

            if (partnerHasEligibleBridgeAtEdge) {
                val ownEligibleBridge = botHero.hand.firstOrNull { stack ->
                    stack.abilityId == CardAbilityId.PONTE_FLAMEJANTE &&
                        stack.rank != CardRank.GOLD &&
                        !stack.inspired &&
                        !stack.inTransit
                }
                if (ownEligibleBridge != null) {
                    return ChosenSlotDecision(
                        action = PlannedAction(
                            verb = ActionVerb.BRIDGE,
                            originPhysicalCardId = ownEligibleBridge.primaryPhysicalId,
                            target = ActionTarget.HeroTarget(botHeroId.partner())
                        ),
                        sentBridge = true
                    )
                }
            }
        }

        // Priority 7: Play damage card with highest predicted own damage on enemy with lowest HP;
        // tie-break by highest rank and smallest hand position
        val lowestHpEnemy = livingEnemies.minWith(
            compareBy<EnemyCombatState> { it.hp }
                .thenBy { it.positionIndex }
        )

        data class DamageCandidate(
            val stack: HandStack,
            val handIndex: Int,
            val predictedDamage: Int
        )

        val damageCandidates = botHero.hand.withIndex()
            .filter { (_, stack) ->
                !stack.inTransit && stack.primaryPhysicalId != preservedBridgeCardId
            }
            .mapNotNull { (idx, stack) ->
                val hit = GameEngine.previewCardHitAgainstEnemy(
                    state = simState,
                    heroId = botHeroId,
                    stack = stack,
                    enemy = lowestHpEnemy,
                    config = config
                ) ?: return@mapNotNull null
                DamageCandidate(
                    stack = stack,
                    handIndex = idx,
                    predictedDamage = hit.receivedDamage
                )
            }

        val bestDamage = damageCandidates.minWithOrNull(
            compareByDescending<DamageCandidate> { it.predictedDamage }
                .thenByDescending { it.stack.rank.stars }
                .thenBy { it.handIndex }
        )

        if (bestDamage != null) {
            return ChosenSlotDecision(
                action = PlannedAction(
                    verb = ActionVerb.PLAY,
                    originPhysicalCardId = bestDamage.stack.primaryPhysicalId,
                    target = ActionTarget.EnemyTarget(lowestHpEnemy.instanceId)
                )
            )
        }

        // Priority 8: If no damage card, use defense that prevents the most positive HP loss in current intentions,
        // without repeating an effect with zero gain; otherwise Pass.
        val fallbackDefense = chooseDefenseForPositiveHpLossReduction(
            simState = simState,
            botHeroId = botHeroId,
            preservedBridgeCardId = preservedBridgeCardId,
            config = config
        )
        if (fallbackDefense != null) {
            return ChosenSlotDecision(action = fallbackDefense)
        }

        return ChosenSlotDecision(PlannedAction.pass())
    }

    private data class DefenseSimulationOutcome(
        val rhenFalls: Boolean,
        val ilsaFalls: Boolean,
        val totalHpLost: Int
    )

    private fun evaluateEnemyIntentionsHpLoss(
        simState: CombatState,
        config: RulesetConfig
    ): DefenseSimulationOutcome {
        val events = mutableListOf<CombatDomainEvent>()
        val rhenWasStanding = !simState.rhen.isFallen
        val ilsaWasStanding = !simState.ilsa.isFallen
        val afterEnemies = EnemyRules.resolveEnemyActions(simState.copy(), events, config)
        val totalHpLost = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
            .sumOf { it.hpLost }
        return DefenseSimulationOutcome(
            rhenFalls = rhenWasStanding && afterEnemies.rhen.isFallen,
            ilsaFalls = ilsaWasStanding && afterEnemies.ilsa.isFallen,
            totalHpLost = totalHpLost
        )
    }

    private fun enumerateLegalDefenseActions(
        simState: CombatState,
        botHeroId: HeroId,
        preservedBridgeCardId: String?
    ): List<Pair<Int, PlannedAction>> {
        val botHero = simState.hero(botHeroId)
        val result = mutableListOf<Pair<Int, PlannedAction>>()
        for ((idx, stack) in botHero.hand.withIndex()) {
            if (stack.inTransit || stack.primaryPhysicalId == preservedBridgeCardId) continue
            when (stack.abilityId) {
                CardAbilityId.POSTURA_LEAO -> {
                    result.add(
                        idx to PlannedAction(
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = stack.primaryPhysicalId,
                            target = ActionTarget.HeroTarget(botHeroId)
                        )
                    )
                }
                CardAbilityId.VEU_ESPELHADO -> {
                    if (stack.rank == CardRank.GOLD) {
                        result.add(
                            idx to PlannedAction(
                                verb = ActionVerb.PLAY,
                                originPhysicalCardId = stack.primaryPhysicalId,
                                target = ActionTarget.HeroTarget(botHeroId)
                            )
                        )
                    } else {
                        for (targetHero in listOf(HeroId.RHEN, HeroId.ILSA)) {
                            if (!simState.hero(targetHero).isFallen) {
                                result.add(
                                    idx to PlannedAction(
                                        verb = ActionVerb.PLAY,
                                        originPhysicalCardId = stack.primaryPhysicalId,
                                        target = ActionTarget.HeroTarget(targetHero)
                                    )
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
        return result
    }

    private fun chooseDefenseAgainstKnockdown(
        simState: CombatState,
        botHeroId: HeroId,
        preservedBridgeCardId: String?,
        config: RulesetConfig
    ): PlannedAction? {
        val baseline = evaluateEnemyIntentionsHpLoss(simState, config)
        if (!baseline.rhenFalls && !baseline.ilsaFalls) {
            return null // No knockdown risk in current simulation
        }

        val candidates = enumerateLegalDefenseActions(simState, botHeroId, preservedBridgeCardId)
        data class EvaluatedDefense(
            val handIdx: Int,
            val action: PlannedAction,
            val hpLossReduced: Int
        )

        val evaluated = candidates.mapNotNull { (handIdx, action) ->
            val afterDefState = simulateOwnAction(simState, botHeroId, "def", action, config)
            val outcome = evaluateEnemyIntentionsHpLoss(afterDefState, config)
            val reduction = baseline.totalHpLost - outcome.totalHpLost
            if (reduction > 0) {
                EvaluatedDefense(handIdx, action, reduction)
            } else {
                null
            }
        }

        return evaluated.minWithOrNull(
            compareByDescending<EvaluatedDefense> { it.hpLossReduced }
                .thenBy { it.handIdx }
        )?.action
    }

    private fun chooseDefenseForPositiveHpLossReduction(
        simState: CombatState,
        botHeroId: HeroId,
        preservedBridgeCardId: String?,
        config: RulesetConfig
    ): PlannedAction? {
        val baseline = evaluateEnemyIntentionsHpLoss(simState, config)
        if (baseline.totalHpLost <= 0) return null

        val candidates = enumerateLegalDefenseActions(simState, botHeroId, preservedBridgeCardId)
        data class EvaluatedDefense(
            val handIdx: Int,
            val action: PlannedAction,
            val hpLossReduced: Int
        )

        val evaluated = candidates.mapNotNull { (handIdx, action) ->
            val afterDefState = simulateOwnAction(simState, botHeroId, "def", action, config)
            val outcome = evaluateEnemyIntentionsHpLoss(afterDefState, config)
            val reduction = baseline.totalHpLost - outcome.totalHpLost
            if (reduction > 0) {
                EvaluatedDefense(handIdx, action, reduction)
            } else {
                null
            }
        }

        return evaluated.minWithOrNull(
            compareByDescending<EvaluatedDefense> { it.hpLossReduced }
                .thenBy { it.handIdx }
        )?.action
    }

    private fun chooseEloAction(
        simState: CombatState,
        botHero: HeroCombatState,
        slotIdx: Int,
        publicPartnerState: PartnerPublicState,
        ownInitialBridgeEdge: Boolean,
        initialPartnerHand: List<PartnerCardPublicView>,
        config: RulesetConfig
    ): PlannedAction? {
        // Public intent is uncertain. Protect a Bridge after Rhen already had a
        // paid window when he signals a send or our initial receiving edge and
        // his public eligible Bridge allow an unsignalled send. This only
        // filters promotion targets; it does not create an incoming card.
        // The first ready-U window also considers our public Spark capacity,
        // coordination, expiry and enemy health; never inspect his chosen action.
        val earlierRhenWindows = slotIdx + if (simState.initiative == HeroId.RHEN) 1 else 0
        val firstUltimateWindow = earlierRhenWindows == 1 && publicPartnerState.ultimateState == UltimateState.READY &&
            FrozenPublicPromotionAssessmentV7.allowsFirstUltimateWindow(publicPartnerState, botHero,
                simState.enemies.filter { it.isAlive }.maxByOrNull { it.hp }, config.sparkMeterMax)
        val publicBridgeAvailable = publicPartnerState.handView.any {
            it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit
        }
        val sendRisk = PingType.BRIDGE in publicPartnerState.pings || (ownInitialBridgeEdge && publicBridgeAvailable)
        val avoidBridgeTargets = earlierRhenWindows > 0 && sendRisk && !firstUltimateWindow
        val publicPromotionCandidates = publicPartnerState.handView.filter {
            !avoidBridgeTargets || it.cardType != CardType.BRIDGE
        }
        val eloCandidates = botHero.hand.withIndex()
            .filter { (_, stack) -> stack.abilityId == CardAbilityId.ELO_INSPIRACAO && !stack.inTransit }
            .sortedWith(
                compareByDescending<IndexedValue<HandStack>> { it.value.rank.stars }
                    .thenBy { it.index }
            )

        for ((_, eloStack) in eloCandidates) {
            when (eloStack.rank) {
                CardRank.GOLD -> {
                    val eligibleTargets = publicPromotionCandidates
                        .filter { !it.inTransit && it.rank != CardRank.GOLD &&
                            rankCompatibleInWindow(it, publicPartnerState.handView, initialPartnerHand, CardRank.SILVER, earlierRhenWindows) }
                        .sortedWith(
                            compareBy<PartnerCardPublicView> { targetPriority(it,publicPartnerState.handView,initialPartnerHand,CardRank.SILVER,earlierRhenWindows) }
                                .thenBy { if (it.cardType == CardType.ATTACK) 0 else 1 }
                                .thenBy { it.rank.stars }
                                .thenBy { it.positionIndex }
                        )
                        .take(2)
                        .map { it.primaryPhysicalId }

                    val selectedTargets = FourPromotionPolicy.selectPair(variant,eligibleTargets,publicPartnerState,earlierRhenWindows)
                    if (selectedTargets.isNotEmpty()) {
                        return PlannedAction(
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = eloStack.primaryPhysicalId,
                            target = ActionTarget.PromotionTargets(selectedTargets)
                        )
                    }
                }

                CardRank.SILVER -> {
                    val bronzeTarget = publicPromotionCandidates
                        .filter { !it.inTransit && it.rank == CardRank.BRONZE &&
                            rankCompatibleInWindow(it, publicPartnerState.handView, initialPartnerHand, CardRank.BRONZE, earlierRhenWindows) }
                        .sortedWith(
                            compareBy<PartnerCardPublicView> { targetPriority(it,publicPartnerState.handView,initialPartnerHand,CardRank.BRONZE,earlierRhenWindows) }
                                .thenBy { if (it.cardType == CardType.ATTACK) 0 else 1 }
                                .thenBy { it.positionIndex }
                        )
                        .firstOrNull()

                    if (bronzeTarget != null) {
                        return PlannedAction(
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = eloStack.primaryPhysicalId,
                            target = ActionTarget.PromotionTargets(listOf(bronzeTarget.primaryPhysicalId))
                        )
                    }
                }

                CardRank.BRONZE -> {
                    val rhenHasAttackInHand = publicPartnerState.handView.any {
                        !it.inTransit && it.cardType == CardType.ATTACK
                    }
                    // Does Rhen still have at least 1 paid action window from this marker onward?
                    // If Initiative is Ilsa, Rhen acts after Ilsa in slotIdx (so slots 0, 1, 2 all have Rhen window).
                    // If Initiative is Rhen, Rhen already acted in slotIdx, so Rhen only has a future window if slotIdx < 2.
                    val rhenHasFuturePaidWindow = if (simState.initiative == HeroId.ILSA) {
                        slotIdx <= 2
                    } else {
                        slotIdx < 2
                    }
                    if (rhenHasAttackInHand && rhenHasFuturePaidWindow) {
                        return PlannedAction(
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = eloStack.primaryPhysicalId,
                            target = ActionTarget.HeroTarget(HeroId.RHEN)
                        )
                    }
                }
            }
        }
        return null
    }

    /**
     * Public types may hide different abilities. Treat matching types as a
     * possible free-move fusion, never inspect hidden names to choose a target.
     * Inspired stacks cannot merge. IDs remain valid through a merge, but the
     * new rank must still be promotable (Bronze for Silver Elo, <= Silver for Gold).
     */
    private fun promotionRankRemainsCompatible(
        target: PartnerCardPublicView, hand: List<PartnerCardPublicView>, maxRank: CardRank
    ): Boolean {
        if (target.inspired) return true
        val possibleFusion = hand.filter {
            it.cardType == target.cardType && !it.inspired && it.rank != CardRank.GOLD
        }
        // A previous own send may meet a target after Rhen's secret free move,
        // or after he spends its separator. Even if our simulation made the
        // receiving edge Gold, that target could have joined it before the send.
        return hand.none { it.cardType == target.cardType && it.inTransit } &&
            possibleFusion.sumOf { it.rank.stars } <= maxRank.stars
    }

    private fun rankCompatibleInWindow(
        target: PartnerCardPublicView,
        hand: List<PartnerCardPublicView>,
        initialHand: List<PartnerCardPublicView>,
        maxRank: CardRank,
        earlierPartnerWindows: Int
    ): Boolean {
        if (promotionRankRemainsCompatible(target, hand, maxRank)) return true
        if(hand.any {it.cardType==target.cardType && it.inTransit})return false
        val oldEligible=hand.filter {!it.inTransit && it.rank!=CardRank.GOLD && promotionRankRemainsCompatible(it,hand,CardRank.SILVER)}
        val onlyPair=oldEligible.size>=2 && oldEligible.all {it.cardType==CardType.BRIDGE && !it.inspired}
        val extraWindow = (variant.lateAttack && onlyPair && target.cardType==CardType.ATTACK) || variant.lateEmpty ||
            (variant.ultimateExtra && earlierPartnerWindows==1 && initialPartner.ultimateState==UltimateState.READY && initialPartner.ultimateTurnsRemaining<=1)
        if(earlierPartnerWindows>0 && !extraWindow)return false
        val bound=if(variant.oneMove)FourPromotionPolicy.maximumStarsAfterOneMove(target,initialHand)
            else FrozenPublicPromotionAssessmentV7.maximumFusionStars(target, initialHand)
        return bound <= maxRank.stars
    }

    private fun targetPriority(target:PartnerCardPublicView,hand:List<PartnerCardPublicView>,initial:List<PartnerCardPublicView>,rank:CardRank,earlier:Int):Int {
        if((variant.replace && earlier>0) || promotionRankRemainsCompatible(target,hand,rank))return 0
        if(!variant.oneMove || FrozenPublicPromotionAssessmentV7.maximumFusionStars(target,initial)<=rank.stars)return 1
        return 2
    }

    private fun simulateOwnAction(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        action: PlannedAction,
        config: RulesetConfig
    ): CombatState = GameEngine.simulateOwnActionForBot(state, heroId, slotLabel, action, config)

    private fun derivePingsFromPlan(
        initialState: CombatState,
        botHeroId: HeroId,
        freeMove: PlannedAction?,
        paidActions: List<PlannedAction>,
        frozeEnemies: Boolean
    ): List<PingType> {
        val candidates = mutableSetOf<PingType>()
        val botHero = initialState.hero(botHeroId)

        if (paidActions.any { it.verb == ActionVerb.ULTIMATE } || botHero.ultimateState == UltimateState.READY) {
            candidates.add(PingType.ULTIMATE_READY)
        }
        if (frozeEnemies) {
            candidates.add(PingType.FREEZE)
        }
        if (paidActions.any { it.verb == ActionVerb.BRIDGE }) {
            candidates.add(PingType.BRIDGE)
        }

        for (act in paidActions) {
            if (act.verb == ActionVerb.PLAY) {
                val stack = act.originPhysicalCardId?.let { id ->
                    botHero.findStackByPhysicalId(id)
                }
                if (stack != null) {
                    when (stack.abilityId) {
                        CardAbilityId.POSTURA_LEAO, CardAbilityId.VEU_ESPELHADO -> candidates.add(PingType.DEFEND)
                        CardAbilityId.IMPACTO_ALVORECER,
                        CardAbilityId.CORTE_SOLAR,
                        CardAbilityId.INVESTIDA_RUBRA,
                        CardAbilityId.PRISAO_CRISTAL,
                        CardAbilityId.PONTE_FLAMEJANTE -> candidates.add(PingType.ATTACK)
                        CardAbilityId.ELO_INSPIRACAO -> Unit
                        // 0.3.0 journey cards never appear in the decks this frozen planner plays (T.1/T.2 only).
                        CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.BRADO_RUBRO, CardAbilityId.LANCA_DE_CRISTAL,
                        CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA,
                        CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA,
                        // 0.6.0 Etapa 5: técnicas de Voltéria (J.2 only), mapped only to compile (B5.16).
                        CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.QUEDA_DA_BIGORNA,
                        CardAbilityId.MARTELO_DO_COLOSSO, CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO,
                        CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA,
                        CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO, CardAbilityId.ALVORADA_DUPLA,
                        CardAbilityId.SENTENCA_EM_CONTAGEM,
                        CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.MURALHA_RUBRA, CardAbilityId.CLAMOR_DA_FORJA,
                        CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.GATILHO_CONTINUO,
                        CardAbilityId.ONDA_DO_SOL_NASCENTE, CardAbilityId.DESPERTAR_RUBRO, CardAbilityId.FORTALEZA_DA_TERRA,
                        CardAbilityId.CRUZ_DO_AMANHECER, CardAbilityId.GUARDA_LARGA, CardAbilityId.CORTE_DO_OGRO,
                        CardAbilityId.LAMINA_DE_FERRO_NEGRO, CardAbilityId.VONTADE_DO_REI,
                        CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.SENTENCA_DA_AURORA, CardAbilityId.RELICARIO_DE_CRISTAL,
                        CardAbilityId.DRAGAO_DO_CREPUSCULO, CardAbilityId.GUARDIAO_RUBI, CardAbilityId.PACTO_ANTIGO,
                        CardAbilityId.TRANSMUTACAO_DE_BATALHA, CardAbilityId.MURALHA_ALQUIMICA, CardAbilityId.TROCA_EQUIVALENTE -> Unit
                    }
                }
            }
        }

        val priorityOrder = listOf(
            PingType.ULTIMATE_READY,
            PingType.FREEZE,
            PingType.BRIDGE,
            PingType.DEFEND,
            PingType.ATTACK
        )
        return priorityOrder.filter { it in candidates }.take(2)
    }

    private fun buildPromotionRequestIfAny(
        initialState: CombatState,
        botHeroId: HeroId,
        paidActions: List<PlannedAction>
    ): PromotionRequest? {
        if (botHeroId != HeroId.ILSA) return null
        val botHero = initialState.hero(botHeroId)
        for ((idx, act) in paidActions.withIndex()) {
            if (act.verb == ActionVerb.PLAY && act.target is ActionTarget.PromotionTargets) {
                val originId = act.originPhysicalCardId ?: continue
                val stack = botHero.findStackByPhysicalId(originId)
                if (stack?.abilityId == CardAbilityId.ELO_INSPIRACAO && act.target.targetPhysicalCardIds.isNotEmpty()) {
                    return PromotionRequest(
                        actionSlotNumber = idx + 1,
                        targetPhysicalCardIds = act.target.targetPhysicalCardIds
                    )
                }
            }
        }
        return null
    }
}

