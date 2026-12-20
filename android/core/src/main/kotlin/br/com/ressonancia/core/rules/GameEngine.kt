package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RhenImpetoMode
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.EffectInterpreter
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.EnemyTargetSpec
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import br.com.ressonancia.core.rules.effects.isWholeEffectOnPartner
import br.com.ressonancia.core.rules.effects.usesInspirationLimit

object GameEngine {

    /** GDD §6.6: a promotion request ([PromotionRequest]) names 1 or 2 of Rhen's cards; [validatePlan] refuses any other count. */
    const val PROMOTION_REQUEST_MAX_TARGETS = 2

    /**
     * R1 (0.7.0, 5.0-J.4): função única que responde se [heroId] já resolveu uma Inspiração neste turno.
     * Fora do J.4 (`inspirationLimitPerHero = false`) lê [CombatState.eloResolvedThisTurn] (1 por dupla);
     * no J.4 lê `[heroId] in [CombatState.inspirationResolvedBy]` (1 por herói). Motor, UI e bot leem apenas daqui (B2).
     */
    fun inspirationSpentBy(state: CombatState, heroId: HeroId, config: RulesetConfig): Boolean =
        if (config.inspirationLimitPerHero) heroId in state.inspirationResolvedBy
        else state.eloResolvedThisTurn

    /**
     * Creates a new CombatState, shuffles both heroes' 12-card decks with the persisted RNG,
     * draws up to 6 positions for each standing hero (resolving draw merges with 0 Sparks),
     * and reveals Turn 1 intentions for all enemies.
     */
    /**
     * Ponte da dupla (D): both decks carry one and the same Ponte (same ability in both, by [CardType.BRIDGE]). The public rule
     * "two BRIDGE cards merge" (assistance, bot) relies on it, so a fight with two different Pontes is refused.
     */
    fun requireSharedBridge(rhenDeck: List<PhysicalCard>, ilsaDeck: List<PhysicalCard>) {
        val rhenBridges = rhenDeck.filter { it.cardType == CardType.BRIDGE }.map { it.abilityId }.distinct()
        val ilsaBridges = ilsaDeck.filter { it.cardType == CardType.BRIDGE }.map { it.abilityId }.distinct()
        require(rhenBridges.size == 1 && ilsaBridges.size == 1 && rhenBridges == ilsaBridges) {
            "A dupla deve compartilhar a mesma e única carta da Ponte (Rhen: $rhenBridges, Ilsa: $ilsaBridges)."
        }
    }

    /**
     * Name of the Ponte the pair plays in this fight (the single BRIDGE ability of both decks, see [requireSharedBridge]), read from the
     * heroes' piles in a fixed order. A real fight always holds its 6 Ponte cards; a state without any (built by hand) names the
     * ruleset's default Ponte ([RulesetCatalogue.defaultBridgeAbility]).
     */
    fun bridgeNameInPlay(state: CombatState, config: RulesetConfig): String {
        for (heroId in listOf(HeroId.RHEN, HeroId.ILSA)) {
            val hero = state.hero(heroId)
            val bridge = hero.hand.firstOrNull { it.cardType == CardType.BRIDGE }?.abilityId
                ?: (hero.drawPile + hero.discardPile + hero.exilePile.map { it.physicalCard })
                    .firstOrNull { it.cardType == CardType.BRIDGE }?.abilityId
            if (bridge != null) return RulesetCatalogue.cardDefinition(bridge, config).namePt
        }
        return RulesetCatalogue.cardDefinition(RulesetCatalogue.defaultBridgeAbility, config).namePt
    }

    fun setupCombat(
        combatId: String,
        attemptId: String,
        seed: Long,
        enemiesToSpawn: List<EnemyKind>,
        rhenStartHp: Int? = null,
        ilsaStartHp: Int? = null,
        bridgeBonusDamageFixed: Int = 0,
        isReferenceScenario: Boolean = false,
        scenarioName: String? = null,
        bossOpeningCharge: Int = 0,
        heroOpeningSparks: Int = 0,
        config: RulesetConfig = RulesetCatalogue.defaultRuleset,
        /** Journey decks (0.3.0): 3 chosen abilities per hero + 3 Pontes. null = the fixed deck of [config] (T.1/T.2 byte-identical). */
        deck: DeckSelection? = null
    ): CombatState {
        var rng = DeterministicRng.create(seed)
        val rawRhenDeck = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, config, deck)
        val rawIlsaDeck = RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, config, deck)

        requireSharedBridge(rawRhenDeck, rawIlsaDeck)

        val (shuffledRhenDeck, rngAfterRhen) = DeterministicRng.shuffle(rng, rawRhenDeck)
        rng = rngAfterRhen
        val (shuffledIlsaDeck, rngAfterIlsa) = DeterministicRng.shuffle(rng, rawIlsaDeck)
        rng = rngAfterIlsa

        val rhenHp = (rhenStartHp ?: config.rhenMaxHp).coerceIn(0, config.rhenMaxHp)
        val ilsaHp = (ilsaStartHp ?: config.ilsaMaxHp).coerceIn(0, config.ilsaMaxHp)

        val rhenInitial = HeroCombatState(
            heroId = HeroId.RHEN,
            maxHp = config.rhenMaxHp,
            hp = rhenHp,
            drawPile = shuffledRhenDeck,
            sparks = if (rhenHp > 0) heroOpeningSparks.coerceIn(0, config.sparkMeterMax) else 0
        )
        val ilsaInitial = HeroCombatState(
            heroId = HeroId.ILSA,
            maxHp = config.ilsaMaxHp,
            hp = ilsaHp,
            drawPile = shuffledIlsaDeck,
            sparks = if (ilsaHp > 0) heroOpeningSparks.coerceIn(0, config.sparkMeterMax) else 0
        )

        val dummyIntention = EnemyIntention(intentionId = "init", titlePt = "")
        var wolfOrdinal = 0
        val initialEnemies = enemiesToSpawn.mapIndexed { index, kind ->
            // A skin of Voltéria (B4.4) spawns with its profile's Vida and pack role; its instance id keeps its own code.
            val profile = EnemySkinCatalogue.profileOf(kind)
            val maxHp = when (profile) {
                EnemyKind.ECO_LOBO -> config.ecoLoboMaxHp
                EnemyKind.SENTINELA_LASCA -> config.sentinelaMaxHp
                EnemyKind.KAEL -> config.kaelMaxHp
                EnemyKind.SENTINELA_ANCESTRAL -> config.ancestralMaxHp
                EnemyKind.LOBO_ALFA -> requireNotNull(config.duoBreak) { "Lobo Alfa fora do 5.0-J.5" }.alphaMaxHp
                else -> error("Inimigo sem perfil calibrado: $kind")
            }
            val isSecondWolf = profile == EnemyKind.ECO_LOBO && (wolfOrdinal % 2 == 1)
            val wolfTargetsLowest = isSecondWolf && config.ecoLoboComplementaryTargets
            // The Lobo Alfa (5.0-J.5) is a wolf of the pack: the Eco-Lobos take their roles after it.
            if (profile == EnemyKind.ECO_LOBO || profile == EnemyKind.LOBO_ALFA) wolfOrdinal++
            EnemyCombatState(
                instanceId = "${kind.code}_${index + 1}",
                kind = kind,
                maxHp = maxHp,
                hp = maxHp,
                positionIndex = index,
                currentIntention = dummyIntention,
                targetsLowestHp = wolfTargetsLowest,
                // Pack offset (T.3): the odd-ordinal wolf starts its cycle further along (0 = lockstep, the T.1/T.2 behaviour).
                cycleStep = if (isSecondWolf) config.ecoLoboSecondWolfCycleOffset else 0,
                // Kael's opening Carga (T.3), clamped to the 0..3 range; other enemies never carry Carga.
                charge = if (kind.isBossOrElite) bossOpeningCharge.coerceIn(0, 3) else 0
            )
        }

        val initialInitiative = config.initialInitiative
        val firstActivePlanner = if (ilsaInitial.isFallen) HeroId.RHEN else initialInitiative

        var state = CombatState(
            rulesetVersion = config.rulesetVersion,
            contentVersion = config.contentVersion,
            combatId = combatId,
            attemptId = attemptId,
            isReferenceScenario = isReferenceScenario,
            scenarioName = scenarioName,
            rng = rng,
            turnNumber = 1,
            phase = CombatPhase.PLANNING,
            initiative = initialInitiative,
            rhen = rhenInitial,
            ilsa = ilsaInitial,
            enemies = initialEnemies,
            planRhen = HeroTurnPlan(HeroId.RHEN, isConfirmed = rhenInitial.isFallen),
            planIlsa = HeroTurnPlan(HeroId.ILSA, isConfirmed = ilsaInitial.isFallen),
            activePlannerInDuo = firstActivePlanner,
            bridgeBonusDamageFixed = bridgeBonusDamageFixed,
            // OP-1 (B5.3): only a fight whose starting decks carry a Sincronia card records who hit whom.
            syncTracking = (rawRhenDeck + rawIlsaDeck).map { it.abilityId }.distinct().any { ability ->
                RulesetCatalogue.cardDefinition(ability, config).ranks.values.any { it.syncBonusFixed > 0 }
            }
        )

        val setupEvents = mutableListOf<CombatDomainEvent>()
        // Setup draw: Initiative first (Ilsa), then partner (Rhen)
        state = HandAndMergeRules.drawToTargetPositions(state, initialInitiative, setupEvents, config)
        state = HandAndMergeRules.drawToTargetPositions(state, initialInitiative.partner(), setupEvents, config)

        // Reveal Turn 1 intentions after setup
        var currentRng = state.rng
        val revealedEnemies = state.enemies.map { enemy ->
            val (updatedEnemy, nextRng) = EnemyRules.revealNextIntention(
                enemy = enemy,
                rhen = state.rhen,
                ilsa = state.ilsa,
                initiative = state.initiative,
                turnNumber = 1,
                rng = currentRng,
                config = config
            )
            currentRng = nextRng
            updatedEnemy
        }

        val revealed = state.copy(
            rng = currentRng,
            enemies = revealedEnemies,
            // Sobrecarga: Rede 0 in a fight with the era rule (turn 1 never overloads); null otherwise, so the state is unchanged.
            gridMeter = OverloadRules.initialMeter(config)
        )
        return DuoBreakRules.announce(state.enemies, revealed, config)
    }

    /**
     * Validates whether a planned action is legal to add/update in the hero's own plan during planning.
     */
    fun validatePlannedAction(
        state: CombatState,
        heroId: HeroId,
        currentPlan: HeroTurnPlan,
        slotIndex: Int?, // null for freeMove, 0..2 for paidActions
        candidateAction: PlannedAction,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): ValidationResult {
        // Policy (offline, remote and preview alike): a slot that was legal when chosen and only fails at
        // resolution because of the hero's own other actions (e.g. an M fusing the planned Elo) stays
        // accepted; the engine resolves it with failure and cost, and assistance/preview warn beforehand.
        val hero = state.hero(heroId)
        if (hero.isFallen) {
            return ValidationResult(false, ActionFailureReason.HERO_FALLEN, ActionFailureReason.HERO_FALLEN.explanationPt)
        }
        if (candidateAction.verb == ActionVerb.PASS) {
            return ValidationResult(true)
        }

        if (slotIndex == null) {
            if (candidateAction.verb != ActionVerb.FREE_MOVE) {
                return ValidationResult(false, null, "O espaço M aceita apenas movimento grátis.")
            }
            if (hero.hasSootCurrentTurn) {
                return ValidationResult(
                    false,
                    ActionFailureReason.FREE_MOVE_UNAVAILABLE_SOOT,
                    ActionFailureReason.FREE_MOVE_UNAVAILABLE_SOOT.explanationPt
                )
            }
        }

        when (candidateAction.verb) {
            ActionVerb.FREE_MOVE, ActionVerb.PAID_MOVE -> {
                val originId = candidateAction.originPhysicalCardId
                    ?: return ValidationResult(false, ActionFailureReason.ORIGIN_NOT_IN_HAND, "Selecione uma carta para mover.")
                val stack = hero.findStackByPhysicalId(originId)
                    ?: return ValidationResult(false, ActionFailureReason.ORIGIN_NOT_IN_HAND, ActionFailureReason.ORIGIN_NOT_IN_HAND.explanationPt)
                if (stack.inTransit) {
                    return ValidationResult(false, ActionFailureReason.ORIGIN_IN_TRANSIT, ActionFailureReason.ORIGIN_IN_TRANSIT.explanationPt)
                }
                // M resolves before every paid action, so only a paid move after the card left can fail.
                if (slotIndex != null && isScheduledToLeaveHand(hero, currentPlan, originId, exceptSlot = slotIndex, onlyBeforeSlot = slotIndex)) {
                    return scheduledElsewhere()
                }
                return ValidationResult(true)
            }

            ActionVerb.BRIDGE -> {
                val originId = candidateAction.originPhysicalCardId
                    ?: return ValidationResult(false, ActionFailureReason.ORIGIN_NOT_IN_HAND, "Selecione uma carta de Ponte.")
                val stack = hero.findStackByPhysicalId(originId)
                    ?: return ValidationResult(false, ActionFailureReason.ORIGIN_NOT_IN_HAND, ActionFailureReason.ORIGIN_NOT_IN_HAND.explanationPt)
                if (stack.inTransit) {
                    return ValidationResult(false, ActionFailureReason.ORIGIN_IN_TRANSIT, ActionFailureReason.ORIGIN_IN_TRANSIT.explanationPt)
                }
                if (stack.cardType != CardType.BRIDGE) {
                    return ValidationResult(false, ActionFailureReason.NOT_A_BRIDGE_CARD, ActionFailureReason.NOT_A_BRIDGE_CARD.explanationPt)
                }
                // GDD §10: a Fallen hero takes no actions and keeps the hand; sent cards would be stranded.
                if (state.hero(heroId.partner()).isFallen) {
                    return ValidationResult(false, ActionFailureReason.PARTNER_FALLEN_BRIDGE,
                        "${heroId.partner().displayName} está Caído: a Ponte não pode ser enviada.")
                }
                if (isScheduledToLeaveHand(hero, currentPlan, originId, exceptSlot = slotIndex)) {
                    return scheduledElsewhere()
                }
                return ValidationResult(true)
            }

            ActionVerb.ULTIMATE -> {
                if (hero.ultimateState != UltimateState.READY) {
                    val reason = if (hero.sparks >= config.sparkMeterMax) {
                        "Medidor completo: o Supremo libera no início do próximo turno."
                    } else {
                        val missing = (config.sparkMeterMax - hero.sparks).coerceAtLeast(0)
                        if (missing == 1) "Falta 1 Centelha." else "Faltam $missing Centelhas."
                    }
                    return ValidationResult(false, ActionFailureReason.ULTIMATE_NOT_READY, reason)
                }
                val otherUltimatePlanned = currentPlan.normalizedPaidActions().withIndex().any { (idx, act) ->
                    idx != slotIndex && act.verb == ActionVerb.ULTIMATE
                }
                if (otherUltimatePlanned) {
                    return ValidationResult(false, ActionFailureReason.ULTIMATE_NOT_READY, "O Supremo já foi incluído em outra ação deste turno.")
                }
                return ValidationResult(true)
            }

            ActionVerb.PLAY -> {
                // Check against simulated hand up to before slotIndex so merged/promoted cards in own plan work seamlessly
                val simBeforeSlot = simulateOwnPlanUpTo(state, currentPlan, stopBeforePaidSlot = slotIndex ?: 0, config = config)
                return validatePreSimulatedPlayAction(
                    rootState = state,
                    simulatedBeforeSlot = simBeforeSlot,
                    heroId = heroId,
                    priorPaidActions = currentPlan.normalizedPaidActions(),
                    slotIndex = slotIndex ?: 0,
                    candidateAction = candidateAction,
                    config = config
                )
            }

            ActionVerb.PASS -> return ValidationResult(true)
        }
    }

    /**
     * Validates a candidate [ActionVerb.PLAY] action using an already-simulated prefix state [simulatedBeforeSlot],
     * avoiding redundant [simulateOwnPlanUpTo] replays during bot search while keeping exact parity with
     * [validatePlannedAction].
     */
    internal fun validatePreSimulatedPlayAction(
        rootState: CombatState,
        simulatedBeforeSlot: CombatState,
        heroId: HeroId,
        priorPaidActions: List<PlannedAction>,
        slotIndex: Int,
        candidateAction: PlannedAction,
        config: RulesetConfig = RulesetCatalogue.configFor(rootState),
        precompiledOps: List<EffectOp>? = null,
        priorInspirationPlanned: Boolean? = null
    ): ValidationResult {
        val hero = rootState.hero(heroId)
        if (hero.isFallen) {
            return ValidationResult(false, ActionFailureReason.HERO_FALLEN, ActionFailureReason.HERO_FALLEN.explanationPt)
        }
        val originId = candidateAction.originPhysicalCardId
            ?: return ValidationResult(false, ActionFailureReason.ORIGIN_NOT_IN_HAND, "Selecione uma carta para jogar.")
        val simHero = simulatedBeforeSlot.hero(heroId)
        val stack = simHero.findStackByPhysicalId(originId) ?: hero.findStackByPhysicalId(originId)
            ?: return ValidationResult(false, ActionFailureReason.ORIGIN_NOT_IN_HAND, ActionFailureReason.ORIGIN_NOT_IN_HAND.explanationPt)
        if (stack.inTransit) {
            return ValidationResult(false, ActionFailureReason.ORIGIN_IN_TRANSIT, ActionFailureReason.ORIGIN_IN_TRANSIT.explanationPt)
        }
        if (isScheduledToLeaveHand(hero, priorPaidActions, originId, exceptSlot = slotIndex)) {
            return scheduledElsewhere()
        }
        val stackOps = precompiledOps ?: LegacyCardCompiler.compile(stack.abilityId, stack.rank, config)
        val chosenHeroStandingReq = stackOps.filterIsInstance<EffectOp.RequireHeroStanding>()
            .firstOrNull { it.target == HeroTargetSpec.CHOSEN_HERO }
        if (chosenHeroStandingReq != null) {
            val target = EffectInterpreter.resolveHeroTargets(HeroTargetSpec.CHOSEN_HERO, heroId, candidateAction.target, rootState).single()
            if (rootState.hero(target).isFallen) {
                return ValidationResult(false, ActionFailureReason.TARGET_HERO_FALLEN, "${target.displayName} está Caído e não pode receber o Véu.")
            }
        }
        val partnerStandingReq = stackOps.filterIsInstance<EffectOp.RequireHeroStanding>()
            .firstOrNull { it.target == HeroTargetSpec.PARTNER }
        if (partnerStandingReq != null) {
            val partnerId = heroId.partner()
            if (rootState.hero(partnerId).isFallen) {
                val cardDef = RulesetCatalogue.cardDefinition(stack.abilityId, config)
                return ValidationResult(false, ActionFailureReason.TARGET_HERO_FALLEN, "${partnerId.displayName} está Caído e não pode receber ${cardDef.namePt}.")
            }
        }
        val promoteOp = stackOps.filterIsInstance<EffectOp.Promote>().firstOrNull()
        if (promoteOp != null) {
            val partnerId = heroId.partner()
            val targets = (candidateAction.target as? ActionTarget.PromotionTargets)?.targetPhysicalCardIds.orEmpty()
            fun targetsFitRank(rank: CardRank): Boolean {
                val pOp = LegacyCardCompiler.compile(stack.abilityId, rank, config)
                    .filterIsInstance<EffectOp.Promote>().firstOrNull()
                    ?: return true
                // Resolution reads only the first maxTargets ids (same as the engine).
                val anyEligible = targets.take(pOp.maxTargets).any { id ->
                    rootState.hero(partnerId).findStackByPhysicalId(id)?.let {
                        !it.inTransit && EloPromotionRules.rankPromotable(pOp.onlyBronzeTargets, it.rank)
                    } == true
                }
                return targets.isNotEmpty() && targets.distinct().size == targets.size && anyEligible
            }
            // Rank at the slot or at the start of the turn: an own fusion in between is a consequence.
            val ranks = listOfNotNull(stack.rank, hero.findStackByPhysicalId(originId)?.rank)
            if (ranks.none(::targetsFitRank)) {
                val max = promoteOp.maxTargets
                return ValidationResult(false, ActionFailureReason.PROMOTION_TARGET_RANK_INCOMPATIBLE,
                    "Escolha até $max carta(s) elegível(is) de ${partnerId.displayName} para o Elo.")
            }
        }
        if (stackOps.usesInspirationLimit()) {
            val otherInspirationPlanned = priorInspirationPlanned ?: priorPaidActions.withIndex().any { (idx, act) ->
                if (idx == slotIndex || act.verb != ActionVerb.PLAY) return@any false
                val otherOrigin = act.originPhysicalCardId ?: return@any false
                val otherStack = hero.findStackByPhysicalId(otherOrigin) ?: simHero.findStackByPhysicalId(otherOrigin)
                otherStack != null && LegacyCardCompiler.compile(otherStack.abilityId, otherStack.rank, config).usesInspirationLimit()
            }
            if (otherInspirationPlanned) {
                val reason = inspirationLimitReason(stackOps)
                // A card whose whole effect is on the partner (the Elo) names itself; any other Inspiration names the shared limit.
                val reasonText = if (stackOps.isWholeEffectOnPartner()) {
                    "Apenas 1 ${RulesetCatalogue.cardDefinition(stack.abilityId, config).namePt} pode resolver por turno. 1 ação foi gasta."
                } else {
                    "Limite de 1 Inspiração por turno já atingido no plano."
                }
                return ValidationResult(false, reason, reasonText)
            }
        }
        return ValidationResult(true)
    }

    /** Failure of the 1-Inspiration-per-turn limit: the Elo keeps its historical reason, any other Inspiration the shared one. */
    private fun inspirationLimitReason(ops: List<EffectOp>): ActionFailureReason =
        if (ops.isWholeEffectOnPartner()) ActionFailureReason.ELO_LIMIT_EXCEEDED else ActionFailureReason.INSPIRATION_LIMIT_EXCEEDED

    private fun scheduledElsewhere() = ValidationResult(
        false, ActionFailureReason.ORIGIN_ALREADY_SCHEDULED, ActionFailureReason.ORIGIN_ALREADY_SCHEDULED.explanationPt
    )

    /** True when another paid slot already plays/sends the stack holding [originId] (same physical stack). */
    private fun isScheduledToLeaveHand(
        hero: HeroCombatState, plan: HeroTurnPlan, originId: String, exceptSlot: Int?, onlyBeforeSlot: Int? = null
    ): Boolean = isScheduledToLeaveHand(hero, plan.normalizedPaidActions(), originId, exceptSlot, onlyBeforeSlot)

    private fun isScheduledToLeaveHand(
        hero: HeroCombatState, paidActions: List<PlannedAction>, originId: String, exceptSlot: Int?, onlyBeforeSlot: Int? = null
    ): Boolean {
        val originStack = hero.findStackByPhysicalId(originId)
        return paidActions.withIndex().any { (idx, act) ->
            val other = act.originPhysicalCardId
            idx != exceptSlot && (onlyBeforeSlot == null || idx < onlyBeforeSlot) &&
                (act.verb == ActionVerb.PLAY || act.verb == ActionVerb.BRIDGE) && other != null &&
                (other == originId || originStack?.containsPhysicalId(other) == true)
        }
    }

    /**
     * Validates a whole own plan with the same rules used while planning (UI, bot callers, remote server).
     * Returns the first problem, with the slot in the message. Never reads the partner's secret plan.
     */
    fun validatePlan(
        state: CombatState,
        plan: HeroTurnPlan,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): ValidationResult {
        fun fail(reason: ActionFailureReason?, msg: String) = ValidationResult(false, reason, msg)
        val heroId = plan.heroId
        val hero = state.hero(heroId)
        if (plan.paidActions.size > config.paidActionsPerTurn) return fail(null, "Plano com ações demais.")
        // GDD: up to two pings per hero. Both UIs (offline and remote) cap it at two since 0.2.3, but clients
        // from before that cap can still reach a server of this protocol and stored plans may hold more, so the
        // engine and the server only refuse duplicates (A1-05 left open on purpose; see I1 report).
        if (plan.pings.size > PingType.entries.size || plan.pings.distinct().size != plan.pings.size ||
            !PingType.availableIn(config).containsAll(plan.pings)) return fail(null, "Sinais inválidos.")
        val free = plan.freeMove
        if (free != null && free.verb != ActionVerb.FREE_MOVE && free.verb != ActionVerb.PASS) return fail(null, "Movimento grátis inválido.")
        val paid = plan.normalizedPaidActions()
        if (paid.any { it.verb == ActionVerb.FREE_MOVE }) return fail(null, "Movimento grátis em ação paga.")
        if (hero.isFallen) {
            val acts = paid.any { it.verb != ActionVerb.PASS } || free?.verb == ActionVerb.FREE_MOVE
            return if (acts) fail(ActionFailureReason.HERO_FALLEN, ActionFailureReason.HERO_FALLEN.explanationPt) else ValidationResult(true)
        }
        if (free != null && free.verb == ActionVerb.FREE_MOVE) {
            val v = validatePlannedAction(state, heroId, plan, null, free, config)
            if (!v.isValid) return v.copy(messagePt = "M: ${v.messagePt ?: "movimento inválido."}")
        }
        for ((idx, action) in paid.withIndex()) {
            val v = validatePlannedAction(state, heroId, plan, idx, action, config)
            if (!v.isValid) return v.copy(messagePt = "Ação ${idx + 1}: ${v.messagePt ?: "inválida."}")
            when (val target = action.target) {
                is ActionTarget.EnemyTarget -> if ((action.verb == ActionVerb.PLAY || action.verb == ActionVerb.ULTIMATE) &&
                    state.enemies.none { it.instanceId == target.enemyInstanceId && it.isAlive }
                ) return fail(null, "Ação ${idx + 1}: inimigo inválido.")
                is ActionTarget.PromotionTargets -> if (target.targetPhysicalCardIds.isEmpty() ||
                    target.targetPhysicalCardIds.distinct().size != target.targetPhysicalCardIds.size ||
                    target.targetPhysicalCardIds.any { state.hero(heroId.partner()).findStackByPhysicalId(it) == null }
                ) return fail(ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND, "Ação ${idx + 1}: alvos de Elo inválidos.")
                else -> Unit
            }
        }
        plan.freeDiscardPhysicalCardId?.let { id ->
            val stack = hero.findStackByPhysicalId(id)
            if (stack == null || stack.inTransit) return fail(null, "Descarte livre inválido.")
        }
        plan.promotionRequest?.let { request ->
            if (heroId != HeroId.ILSA || request.actionSlotNumber !in 1..config.paidActionsPerTurn ||
                request.targetPhysicalCardIds.size !in 1..PROMOTION_REQUEST_MAX_TARGETS ||
                request.targetPhysicalCardIds.any { state.rhen.findStackByPhysicalId(it) == null }
            ) return fail(null, "Pedido de Elo inválido.")
        }
        return ValidationResult(true)
    }

    /** Own plan simulated up to (excluding) [paidSlotIndex], M included. Same effects as preview/resolution. */
    fun stateBeforePaidSlot(
        state: CombatState,
        ownPlan: HeroTurnPlan,
        paidSlotIndex: Int,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): CombatState = simulateOwnPlanUpTo(state, ownPlan, paidSlotIndex, config)

    /**
     * Generates a preview of the hero's own plan using the exact engine rules on a copy of the state,
     * without accessing the partner's secret plan and without modifying the real RNG.
     */
    fun preview(
        state: CombatState,
        ownPlan: HeroTurnPlan,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): PlanPreview {
        val heroId = ownPlan.heroId
        val initialSparks = state.hero(heroId).sparks
        val details = mutableListOf<ActionPreviewDetail>()

        val simState = walkOwnPlan(state, ownPlan, config) { slotLabel, paidIndex, action, before, stepEvents ->
            if (paidIndex < 0) {
                details.add(freeMovePreviewDetail(stepEvents, config))
            } else {
                details.add(paidActionPreviewDetail(state, before, ownPlan, slotLabel, paidIndex, action, stepEvents, config))
            }
        }

        val finalHero = simState.hero(heroId)
        val sparksDelta = maxOf(0, finalHero.sparks - initialSparks)
        return PlanPreview(
            heroId = heroId,
            simulatedHandAfterPlan = finalHero.hand,
            predictedSparksGainedOwnActions = sparksDelta,
            actionPreviews = details
        )
    }

    /**
     * L1-2 (rodada 2): what the hero's own plan does to each enemy before the enemies act, and the damage the engine announces against
     * each hero after it, from the same walk of the plan as [preview] (same executor, preview mode, the partner passing and never read).
     * Not serialized: a reading for the screen, like the numbers of [preview]. Reads no RNG and leaves [state] untouched.
     */
    fun planOutcome(
        state: CombatState,
        ownPlan: HeroTurnPlan,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): PlanOutcome = PlanOutcomeRules.between(state, walkOwnPlan(state, ownPlan, config), ownPlan.heroId)

    /**
     * The one walk of a hero's own plan on a copy of [state] (free move M, then the paid actions 1..[paidSlotsToRun]) with the action
     * executor in preview mode, shared by [preview], [stateBeforePaidSlot] and [planOutcome]. [onStep] gets each step after it ran: its
     * slot label, its paid index (-1 for M), the action, the state before it and the events it emitted. A PASS runs too (the executor
     * returns the state untouched). Returns the state after the last step.
     */
    private inline fun walkOwnPlan(
        state: CombatState,
        ownPlan: HeroTurnPlan,
        config: RulesetConfig,
        paidSlotsToRun: Int = Int.MAX_VALUE,
        onStep: (slotLabel: String, paidIndex: Int, action: PlannedAction, before: CombatState, stepEvents: List<CombatDomainEvent>) -> Unit = { _, _, _, _, _ -> }
    ): CombatState {
        var simState = state.copy()
        val freeMove = ownPlan.freeMove
        if (freeMove != null && freeMove.verb == ActionVerb.FREE_MOVE) {
            val stepEvents = mutableListOf<CombatDomainEvent>()
            val before = simState
            simState = executeSingleAction(before, ownPlan.heroId, "M", freeMove, stepEvents, config, isPreviewSimulation = true)
            onStep("M", -1, freeMove, before, stepEvents)
        }
        val paid = ownPlan.normalizedPaidActions()
        for (idx in 0 until minOf(paidSlotsToRun, paid.size)) {
            val slotLabel = (idx + 1).toString()
            val stepEvents = mutableListOf<CombatDomainEvent>()
            val before = simState
            simState = executeSingleAction(before, ownPlan.heroId, slotLabel, paid[idx], stepEvents, config, isPreviewSimulation = true)
            onStep(slotLabel, idx, paid[idx], before, stepEvents)
        }
        return simState
    }

    /** The preview line of the free move M, from the events it emitted. */
    private fun freeMovePreviewDetail(stepEvents: List<CombatDomainEvent>, config: RulesetConfig): ActionPreviewDetail {
        val failed = stepEvents.filterIsInstance<CombatDomainEvent.ActionFailed>().firstOrNull()
        val merges = stepEvents.filterIsInstance<CombatDomainEvent.HandMerged>()
        val summary = if (failed != null) {
            failed.reason.explanationPt
        } else if (merges.isNotEmpty()) {
            val mergeNames = merges.joinToString { m ->
                "${RulesetCatalogue.cardDefinition(m.abilityId, config).namePt} → ${m.resultingRank.displayName}"
            }
            "Movimento grátis: fusão ($mergeNames)"
        } else {
            "Movimento grátis reposicionou a carta."
        }
        return ActionPreviewDetail(
            slotLabel = "M",
            verb = ActionVerb.FREE_MOVE,
            summaryPt = summary,
            isValidInPreview = failed == null
        )
    }

    /** The preview line of paid action [idx] of [ownPlan], [simState] being the state before it ran and [stepEvents] what it emitted. */
    private fun paidActionPreviewDetail(
        state: CombatState,
        simState: CombatState,
        ownPlan: HeroTurnPlan,
        slotLabel: String,
        idx: Int,
        action: PlannedAction,
        stepEvents: List<CombatDomainEvent>,
        config: RulesetConfig
    ): ActionPreviewDetail {
        val heroId = ownPlan.heroId
        if (action.verb == ActionVerb.PASS) {
            return ActionPreviewDetail(
                slotLabel = slotLabel,
                verb = ActionVerb.PASS,
                summaryPt = "Ação $slotLabel livre (Passar)"
            )
        }

        // Damage preview read on the state before the action (pure functions of that immutable state)
        val prePreview = computeSingleActionDamagePreview(simState, heroId, action, config)
        // Public-only risks (partner pings, Rhen's public hand); never the partner's secret plan.
        val publicRisks = PlanAssistanceRules.publicRiskWarnings(state, simState, heroId, ownPlan, idx, action, config)
        val failed = stepEvents.filterIsInstance<CombatDomainEvent.ActionFailed>().firstOrNull()
        val executed = stepEvents.filterIsInstance<CombatDomainEvent.ActionExecuted>().firstOrNull()
        val warnings = mutableListOf<String>()
        if (action.verb == ActionVerb.PLAY) {
            val promoInvalid = stepEvents.filterIsInstance<CombatDomainEvent.PromotionInvalid>()
            for (inv in promoInvalid) {
                warnings.add(inv.reason.explanationPt)
            }
        }
        warnings.addAll(publicRisks)

        return ActionPreviewDetail(
            slotLabel = slotLabel,
            verb = action.verb,
            summaryPt = failed?.reason?.explanationPt ?: executed?.summaryPt ?: prePreview.summaryPt,
            predictedDamage = if (failed == null) prePreview.predictedDamage else null,
            modifierBreakdownPt = prePreview.breakdownPt,
            warningsPt = warnings,
            isValidInPreview = failed == null,
            resolvedRank = if (failed == null) executed?.resolvedRank else null
        )
    }

    private data class DamagePreviewInfo(
        val summaryPt: String,
        val predictedDamage: Int?,
        val breakdownPt: List<String>
    )

    private fun computeSingleActionDamagePreview(
        state: CombatState,
        heroId: HeroId,
        action: PlannedAction,
        config: RulesetConfig
    ): DamagePreviewInfo {
        val hero = state.hero(heroId)
        return when (action.verb) {
            ActionVerb.ULTIMATE -> {
                val ultDef = RulesetCatalogue.ultimateDefinition(heroId, config)
                val targetEnemyId = (action.target as? ActionTarget.EnemyTarget)?.enemyInstanceId
                val targetEnemy = DamageAndEffectsRules.resolveLivingEnemyTarget(state.enemies, targetEnemyId)
                if (targetEnemy == null) {
                    DamagePreviewInfo("${ultDef.namePt} (Sem alvo vivo)", null, emptyList())
                } else {
                    val hit = DamageAndEffectsRules.computeHeroHitAgainstEnemy(
                        state = state,
                        sourceHeroId = heroId,
                        enemy = targetEnemy,
                        baseDamage = ultDef.baseDamage,
                        isAttackCard = false,
                        isBridgeCard = false,
                        removesGuardBeforeHit = ultDef.removesGuardBeforeHit,
                        config = config
                    )
                    DamagePreviewInfo(
                        summaryPt = "${ultDef.namePt}: Dano previsto ${hit.receivedDamage}",
                        predictedDamage = hit.receivedDamage,
                        breakdownPt = hit.breakdownPt.drop(1)
                    )
                }
            }

            ActionVerb.PLAY -> {
                val originId = action.originPhysicalCardId
                    ?: return DamagePreviewInfo("Jogar carta", null, emptyList())
                val stack = hero.findStackByPhysicalId(originId)
                    ?: return DamagePreviewInfo("Carta fora da mão", null, emptyList())
                val cardDef = RulesetCatalogue.cardDefinition(stack.abilityId, config)
                val ops = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config)
                val primaryDamageOp = ops.filterIsInstance<EffectOp.Damage>().firstOrNull()
                val multiHitOp = ops.filterIsInstance<EffectOp.MultiHit>().firstOrNull()
                if ((primaryDamageOp == null || primaryDamageOp.amount <= 0) && (multiHitOp == null || multiHitOp.perHit <= 0)) {
                    // OP-3: a card whose only hit is a golpe adiado says "N no fim do turno" (no immediate damage is predicted).
                    val delayedTarget = DamageAndEffectsRules.resolveLivingEnemyTarget(state.enemies, (action.target as? ActionTarget.EnemyTarget)?.enemyInstanceId)
                    val delayed = delayedTarget?.let { previewDelayedStrikeAgainstEnemy(state, heroId, stack, it, config) }
                    if (delayed != null) {
                        return DamagePreviewInfo(
                            "${cardDef.namePt} (${stack.rank.displayName}): ${delayed.receivedDamage} no fim do turno",
                            null,
                            delayed.breakdownPt
                        )
                    }
                    return DamagePreviewInfo("${cardDef.namePt} (${stack.rank.displayName})", null, emptyList())
                }

                val targetEnemyId = (action.target as? ActionTarget.EnemyTarget)?.enemyInstanceId
                val targetEnemy = DamageAndEffectsRules.resolveLivingEnemyTarget(state.enemies, targetEnemyId)
                    ?: return DamagePreviewInfo("${cardDef.namePt} (Sem alvo vivo)", null, emptyList())

                val hit = previewCardHitAgainstEnemy(state, heroId, stack, targetEnemy, config)
                    ?: return DamagePreviewInfo("${cardDef.namePt} (Sem dano)", null, emptyList())
                val splashOp = ops.filterIsInstance<EffectOp.SplashOthers>().firstOrNull()
                val summary = if (multiHitOp != null) {
                    "${cardDef.namePt} (${stack.rank.displayName}): ${multiHitOp.hits}×${multiHitOp.perHit} · Dano previsto ${hit.receivedDamage}"
                } else {
                    "${cardDef.namePt} (${stack.rank.displayName}): Dano previsto ${hit.receivedDamage}"
                }
                DamagePreviewInfo(
                    summaryPt = summary,
                    predictedDamage = hit.receivedDamage,
                    breakdownPt = hit.breakdownPt + when {
                        splashOp != null && splashOp.amount > 0 ->
                            state.enemies.filter { it.isAlive && it.instanceId != targetEnemy.instanceId }.map { other ->
                                val wave = previewCardHitAgainstEnemy(state, heroId, stack, other, config, isSecondaryTarget = true)!!
                                "Onda em ${other.kind.displayName}: ${wave.receivedDamage} (${wave.absorbedByGuard} na Guarda, ${wave.hpLost} na Vida)"
                            }
                        primaryDamageOp?.target == EnemyTargetSpec.ALL_ENEMIES && config.fixedBonusMainTargetOnly ->
                            state.enemies.filter { it.isAlive && it.instanceId != targetEnemy.instanceId }.map { other ->
                                val sec = previewCardHitAgainstEnemy(state, heroId, stack, other, config, isSecondaryTarget = true)!!
                                "Em ${other.kind.displayName}: ${sec.receivedDamage} (${sec.absorbedByGuard} na Guarda, ${sec.hpLost} na Vida)"
                            }
                        else -> emptyList()
                    }
                )
            }

            ActionVerb.BRIDGE -> {
                val originId = action.originPhysicalCardId
                val bridgeStack = originId?.let { hero.findStackByPhysicalId(it) }
                val bridgeName = if (bridgeStack != null) RulesetCatalogue.cardDefinition(bridgeStack.abilityId, config).namePt else bridgeNameInPlay(state, config)
                DamagePreviewInfo("Enviar $bridgeName à dupla", null, emptyList())
            }
            ActionVerb.PAID_MOVE -> DamagePreviewInfo("Mover pago (1 ação)", null, emptyList())
            ActionVerb.FREE_MOVE -> DamagePreviewInfo("Mover grátis", null, emptyList())
            ActionVerb.PASS -> DamagePreviewInfo("Passar", null, emptyList())
        }
    }

    /**
     * Helper to preview card damage for a specific stack in hand against a specific enemy.
     */
    fun previewCardHitAgainstEnemy(
        state: CombatState,
        heroId: HeroId,
        stack: HandStack,
        enemy: EnemyCombatState,
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        isSecondaryTarget: Boolean = false,
        /**
         * OP-1 Sincronia: true = assume the partner already hit [enemy] this turn (the "em sincronia" value of the preview). false = the
         * real state, which is what the resolution reads (during planning nobody has hit yet). The bot never assumes it (B5.3).
         */
        assumeSync: Boolean = false
    ): ComputedHit? {
        val ops = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config)
        val syncAmount = ops.filterIsInstance<EffectOp.SyncBonusFixed>().firstOrNull()?.amount ?: 0
        fun activeSync(): Int =
            if (syncAmount > 0 && (assumeSync || DamageAndEffectsRules.partnerHitThisTurn(state, heroId, enemy.instanceId))) syncAmount else 0

        val multiHitOp = if (isSecondaryTarget) null else ops.filterIsInstance<EffectOp.MultiHit>().firstOrNull()
        if (multiHitOp != null && multiHitOp.perHit > 0) {
            val (usedHits, hit) = DamageAndEffectsRules.computeMultiHitForTarget(
                state = state,
                sourceHeroId = heroId,
                enemy = enemy,
                maxHits = multiHitOp.hits,
                perHit = multiHitOp.perHit,
                removesGuardBeforeHit = multiHitOp.removesGuardBeforeHit,
                isAttackCard = stack.cardType == CardType.ATTACK,
                isBridgeCard = stack.cardType == CardType.BRIDGE,
                config = config,
                syncBonusFixed = activeSync(),
                skipFixedBonuses = false
            )
            val hitsLabel = if (usedHits == multiHitOp.hits) {
                "${multiHitOp.hits}×${multiHitOp.perHit}"
            } else {
                "${multiHitOp.hits}×${multiHitOp.perHit} (ficam $usedHits)"
            }
            return hit.copy(breakdownPt = listOf(hitsLabel) + hit.breakdownPt)
        }

        val primaryDamageOp = ops.filterIsInstance<EffectOp.Damage>().firstOrNull()
        val (damage, removesGuard) = if (isSecondaryTarget) {
            if (primaryDamageOp?.target == EnemyTargetSpec.ALL_ENEMIES) {
                primaryDamageOp.amount to primaryDamageOp.removesGuardBeforeHit
            } else {
                (ops.filterIsInstance<EffectOp.SplashOthers>().firstOrNull()?.amount ?: 0) to false
            }
        } else {
            (primaryDamageOp?.amount ?: 0) to (primaryDamageOp?.removesGuardBeforeHit ?: false)
        }
        if (damage <= 0) return null
        val skipFixed = isSecondaryTarget && config.fixedBonusMainTargetOnly
        return DamageAndEffectsRules.computeHeroHitAgainstEnemy(
            state = state,
            sourceHeroId = heroId,
            enemy = enemy,
            baseDamage = damage,
            isAttackCard = stack.cardType == CardType.ATTACK,
            isBridgeCard = stack.cardType == CardType.BRIDGE,
            removesGuardBeforeHit = removesGuard,
            config = config,
            syncBonusFixed = if (skipFixed || (isSecondaryTarget && primaryDamageOp?.target != EnemyTargetSpec.ALL_ENEMIES)) 0 else {
                // Same rule as the resolution: the card's Sincronia counts on a target the partner already hit this turn.
                activeSync()
            },
            skipFixedBonuses = skipFixed
        )
    }

    /**
     * OP-3 (B5.4): the golpe adiado of [stack] on [enemy] as it would detonate if nothing changed before the end of the turn (the actor's
     * bonuses frozen from [state], the target's read from [state]); null for a card without one. Same function as the detonation.
     */
    fun previewDelayedStrikeAgainstEnemy(
        state: CombatState,
        heroId: HeroId,
        stack: HandStack,
        enemy: EnemyCombatState,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): ComputedHit? {
        val op = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config).filterIsInstance<EffectOp.MarkDelayedStrike>().firstOrNull()
            ?: return null
        if (op.amount <= 0) return null
        return DelayedStrikeRules.previewAgainst(state, heroId, stack.cardType, op.amount, enemy, config)
    }

    private fun simulateOwnPlanUpTo(
        state: CombatState,
        ownPlan: HeroTurnPlan,
        stopBeforePaidSlot: Int,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): CombatState = walkOwnPlan(state, ownPlan, config, paidSlotsToRun = stopBeforePaidSlot)

    /**
     * Resolves a full turn interleaving Initiative and Partner actions per GDD §7.1.
     */
    fun resolveTurn(
        state: CombatState,
        planRhen: HeroTurnPlan,
        planIlsa: HeroTurnPlan,
        resultId: String = "turn_${state.combatId}_${state.attemptId}_${state.turnNumber}",
        autoDiscardExcessForHeroes: Set<HeroId> = emptySet(),
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): TurnResolutionResult {
        if (state.lastTurnResultId == resultId || resultId in state.confirmedCommandIds) {
            return TurnResolutionResult(
                resultId = resultId,
                turnNumber = state.turnNumber,
                nextState = state,
                events = emptyList(),
                headlineSummariesPt = listOf("Turno já confirmado anteriormente.")
            )
        }

        val events = mutableListOf<CombatDomainEvent>()
        var currentState = resolveHeroActions(state, planRhen, planIlsa, events, config)

        // Step 6: Living enemies act left to right
        if (currentState.phase == CombatPhase.PLANNING) {
            currentState = EnemyRules.resolveEnemyActions(currentState, events, config)
        }

        // E1 (Ímpeto): remember whether Rhen damaged an enemy with a card or Supremo this turn, for the next turn's opening.
        // Kept in the state (not re-read from events) because the turn can be split by the excess-discard confirmation.
        if (config.rhenImpetoMode != RhenImpetoMode.OFF) {
            currentState = currentState.copy(rhenDealtDamageThisTurn = events.any {
                it is CombatDomainEvent.DamageDealtToEnemy && it.sourceHeroId == HeroId.RHEN && !it.isResonance && !it.isReaction
            })
        }

        // Step 7: End of Turn & Start of Next Turn (unless combat ended in Victory/Defeat)
        if (currentState.phase == CombatPhase.PLANNING) {
            currentState = processEndOfTurnBeforeExcessCheck(
                state = currentState,
                planRhen = planRhen,
                planIlsa = planIlsa,
                autoDiscardExcessForHeroes = autoDiscardExcessForHeroes,
                eventsOut = events,
                config = config
            )
            if (currentState.phase == CombatPhase.PLANNING) {
                currentState = completeTurnTransitionToNextTurn(
                    state = currentState,
                    eventsOut = events,
                    config = config
                )
            }
        }

        currentState = currentState.copy(
            lastTurnResultId = resultId,
            confirmedCommandIds = currentState.confirmedCommandIds + resultId
        )

        val headlines = buildHeadlineSummaries(events, config)
        return TurnResolutionResult(
            resultId = resultId,
            turnNumber = state.turnNumber,
            nextState = currentState,
            events = events,
            headlineSummariesPt = headlines,
            causeAndEffectSteps = TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, config),
            contributionSummary = TurnPlaybackBuilder.buildContributionSummary(events),
            presentationStartState = state.copy(planRhen = planRhen, planIlsa = planIlsa)
        )
    }

    /**
     * The hero phase of [resolveTurn] (GDD §7.1 steps 4a and 4b): the plans confirmed in the state, then the free moves M, then the
     * paid actions 1/1, 2/2, 3/3, Initiative first. Stops at the end of the combat. Extracted from [resolveTurn] without any change
     * (L1-2, rodada 2), so the parity test of [planOutcome] reads the resolution's own hero phase, before the enemies act.
     */
    internal fun resolveHeroActions(
        state: CombatState,
        planRhen: HeroTurnPlan,
        planIlsa: HeroTurnPlan,
        events: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state.copy(
            planRhen = planRhen.copy(isConfirmed = true),
            planIlsa = planIlsa.copy(isConfirmed = true),
            eloResolvedThisTurn = false,
            inspirationResolvedBy = emptySet(),
            ultimatesResolvedThisTurn = 0,
            anyHeroLostHpThisTurn = false
        )
        val firstHero = currentState.initiative
        val secondHero = firstHero.partner()

        // Step 4a: Resolve Free Move M of Initiative, then M of Partner
        for (heroId in listOf(firstHero, secondHero)) {
            if (currentState.phase != CombatPhase.PLANNING) break
            val plan = currentState.planFor(heroId)
            val freeMove = plan.freeMove
            if (freeMove != null && freeMove.verb == ActionVerb.FREE_MOVE) {
                currentState = executeSingleAction(
                    state = currentState,
                    heroId = heroId,
                    slotLabel = "M",
                    action = freeMove,
                    eventsOut = events,
                    config = config,
                    isPreviewSimulation = false
                )
            }
        }

        // Step 4b: Resolve Paid Actions 1/1, 2/2, 3/3 (Initiative first, then Partner)
        for (slotIdx in 0..2) {
            val slotLabel = (slotIdx + 1).toString()
            for (heroId in listOf(firstHero, secondHero)) {
                if (currentState.phase != CombatPhase.PLANNING) break
                val plan = currentState.planFor(heroId)
                val paidAction = plan.normalizedPaidActions()[slotIdx]
                currentState = executeSingleAction(
                    state = currentState,
                    heroId = heroId,
                    slotLabel = slotLabel,
                    action = paidAction,
                    eventsOut = events,
                    config = config,
                    isPreviewSimulation = false
                )
            }
        }
        return currentState
    }

    /**
     * Resolves mandatory excess discard (> 6 positions at end of turn) when chosen by player.
     */
    fun resolveMandatoryExcessDiscard(
        state: CombatState,
        heroId: HeroId,
        physicalCardIdToDiscard: String,
        commandId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): TurnResolutionResult {
        if (commandId in state.confirmedCommandIds || state.phase != CombatPhase.AWAITING_EXCESS_DISCARD) {
            return TurnResolutionResult(
                resultId = commandId,
                turnNumber = state.turnNumber,
                nextState = state,
                events = emptyList(),
                headlineSummariesPt = emptyList()
            )
        }
        // Only the pending hero discards, and only a card in that hand; a refused call records no command.
        val pendingHero = state.pendingExcessDiscardHero
            ?: heroId.takeIf { state.hero(it).hand.size > config.handTargetPositions } // defensive: older states
        if (heroId != pendingHero || state.hero(heroId).findStackByPhysicalId(physicalCardIdToDiscard) == null) {
            return TurnResolutionResult(
                resultId = commandId,
                turnNumber = state.turnNumber,
                nextState = state,
                events = emptyList(),
                headlineSummariesPt = listOf(
                    "Descarte recusado: escolha uma carta da mão de ${pendingHero?.displayName ?: "quem excedeu"}."
                )
            )
        }

        val events = mutableListOf<CombatDomainEvent>()
        var currentState = discardStackFromHandEndOfTurn(
            state = state,
            heroId = heroId,
            physicalCardId = physicalCardIdToDiscard,
            eventsOut = events,
            isExcessDiscard = true
        )

        val nextExcessHero = listOf(currentState.initiative, currentState.initiative.partner())
            .firstOrNull { currentState.hero(it).hand.size > config.handTargetPositions }

        if (nextExcessHero != null) {
            currentState = currentState.copy(
                pendingExcessDiscardHero = nextExcessHero,
                confirmedCommandIds = currentState.confirmedCommandIds + commandId
            )
        } else {
            currentState = currentState.copy(
                phase = CombatPhase.PLANNING,
                pendingExcessDiscardHero = null
            )
            currentState = completeTurnTransitionToNextTurn(currentState, events, config)
            currentState = currentState.copy(
                lastTurnResultId = commandId,
                confirmedCommandIds = currentState.confirmedCommandIds + commandId
            )
        }

        return TurnResolutionResult(
            resultId = commandId,
            turnNumber = state.turnNumber,
            nextState = currentState,
            events = events,
            headlineSummariesPt = buildHeadlineSummaries(events, config),
            causeAndEffectSteps = TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, config),
            contributionSummary = TurnPlaybackBuilder.buildContributionSummary(events),
            presentationStartState = state
        )
    }

    /** Bot simulation uses exactly the same effects as preview and confirmed play on an immutable copy. */
    internal fun simulateOwnActionForBot(
        state: CombatState, heroId: HeroId, slotLabel: String,
        action: PlannedAction, config: RulesetConfig
    ): CombatState = executeSingleAction(state, heroId, slotLabel, action, mutableListOf(), config, isPreviewSimulation = true)

    /**
     * 0.6.0 Etapa 8 (B8.4): [simulateOwnActionForBot] that also returns the domain events of the step (excess damage, counter-attack,
     * reflection and failures exist only there). Same executor, same preview mode, on an immutable copy.
     */
    internal fun simulateOwnActionWithEventsForBot(
        state: CombatState, heroId: HeroId, slotLabel: String,
        action: PlannedAction, config: RulesetConfig
    ): BotSimulationStep {
        val events = mutableListOf<CombatDomainEvent>()
        val next = executeSingleAction(state, heroId, slotLabel, action, events, config, isPreviewSimulation = true)
        return BotSimulationStep(next, events)
    }

    /**
     * 0.6.0 Etapa 8 (B8.4, regra de ouro 2): the end of a bot's simulated turn up to the utility's reading point, with the code of the
     * resolution ([resolveTurn] steps 6 and 7.0): the living enemies act on their announced intentions ([EnemyRules.resolveEnemyActions],
     * which reads no RNG) and then the golpes adiados detonate ([DelayedStrikeRules.detonateAll]). It stops there: no expiry of Postura and
     * bonuses, no discard, no +1 Carga, no Rede, never [completeTurnTransitionToNextTurn] (the next reveal reads the RNG and the draw pile),
     * so the copy's [CombatState.rng] comes back unchanged. A phase other than PLANNING (victory or defeat) stops it, as in the resolution.
     */
    internal fun simulateBotTurnEndUntilDetonation(state: CombatState, config: RulesetConfig): BotSimulationStep {
        val events = mutableListOf<CombatDomainEvent>()
        var current = state
        if (current.phase == CombatPhase.PLANNING) current = EnemyRules.resolveEnemyActions(current, events, config)
        if (current.phase == CombatPhase.PLANNING) current = DelayedStrikeRules.detonateAll(current, events, config)
        return BotSimulationStep(current, events)
    }

    private fun executeSingleAction(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        action: PlannedAction,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig,
        isPreviewSimulation: Boolean
    ): CombatState {
        var currentState = state
        val hero = currentState.hero(heroId)

        if (hero.isFallen) {
            if (action.verb != ActionVerb.PASS) {
                eventsOut.add(
                    CombatDomainEvent.ActionFailed(
                        heroId = heroId,
                        slotLabel = slotLabel,
                        verb = action.verb,
                        originPhysicalCardId = action.originPhysicalCardId,
                        reason = ActionFailureReason.HERO_FALLEN,
                        costSpent = false
                    )
                )
            }
            return currentState
        }

        if (action.verb == ActionVerb.PASS) {
            return currentState
        }

        if (currentState.enemies.none { it.isAlive }) {
            currentState = currentState.copy(phase = CombatPhase.VICTORY)
            return currentState
        }

        val afterAction = when (action.verb) {
            ActionVerb.FREE_MOVE, ActionVerb.PAID_MOVE -> executeMoveAction(currentState, heroId, slotLabel, action, eventsOut, config)

            ActionVerb.BRIDGE -> executeBridgeAction(currentState, heroId, slotLabel, action, eventsOut, config, isPreviewSimulation)

            ActionVerb.ULTIMATE -> executeUltimateAction(currentState, heroId, slotLabel, action, eventsOut, config)

            ActionVerb.PLAY -> executePlayAction(currentState, heroId, slotLabel, action, eventsOut, config)

            ActionVerb.PASS -> currentState
        }
        // Quebra em Dupla (5.0-J.5): counted and settled once the action ended. Any other ruleset gets the state back untouched.
        return DuoBreakRules.settleAction(afterAction, heroId, eventsOut, config)
    }

    private fun executeMoveAction(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        action: PlannedAction,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state
        val hero = currentState.hero(heroId)
        val isFree = action.verb == ActionVerb.FREE_MOVE
        if (isFree && hero.hasSootCurrentTurn) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = action.originPhysicalCardId,
                    reason = ActionFailureReason.FREE_MOVE_UNAVAILABLE_SOOT,
                    costSpent = false
                )
            )
            return currentState
        }

        val originId = action.originPhysicalCardId
        if (originId == null) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = null,
                    reason = ActionFailureReason.ORIGIN_NOT_IN_HAND,
                    costSpent = !isFree
                )
            )
            return currentState
        }

        val originIdx = hero.findStackIndexByPhysicalId(originId)
        if (originIdx == -1) {
            val inPartnerHand = currentState.hero(heroId.partner()).findStackByPhysicalId(originId) != null
            val reason = if (inPartnerHand) {
                ActionFailureReason.ORIGIN_IN_PARTNER_HAND
            } else {
                ActionFailureReason.ORIGIN_NOT_IN_HAND
            }
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = originId,
                    reason = reason,
                    costSpent = !isFree
                )
            )
            return currentState
        }

        val originStack = hero.hand[originIdx]
        if (originStack.inTransit) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = originId,
                    reason = ActionFailureReason.ORIGIN_IN_TRANSIT,
                    costSpent = !isFree
                )
            )
            return currentState
        }

        val moveDest = (action.target as? ActionTarget.MoveDestination)?.moveTarget ?: MoveTarget.ToStart
        val handMutable = hero.hand.toMutableList()

        when (moveDest) {
            is MoveTarget.ToStart -> {
                handMutable.removeAt(originIdx)
                handMutable.add(0, originStack)
            }

            is MoveTarget.AfterAnchor -> {
                if (originStack.containsPhysicalId(moveDest.anchorPhysicalCardId)) {
                    // Origin and anchor in the same stack: no change in position, cost/use consumed
                    eventsOut.add(
                        CombatDomainEvent.ActionExecuted(
                            heroId = heroId,
                            slotLabel = slotLabel,
                            verb = action.verb,
                            originPhysicalCardId = originId,
                            abilityId = originStack.abilityId,
                            resolvedRank = originStack.rank,
                            summaryPt = ActionFailureReason.SAME_ORIGIN_AND_ANCHOR.explanationPt
                        )
                    )
                    return currentState
                }
                handMutable.removeAt(originIdx)
                val anchorIdx = handMutable.indexOfFirst { it.containsPhysicalId(moveDest.anchorPhysicalCardId) }
                if (anchorIdx != -1) {
                    handMutable.add(anchorIdx + 1, originStack)
                } else {
                    // Anchor missing -> move to the end of the hand (§6.4)
                    handMutable.add(originStack)
                }
            }
        }

        val insertedIndex = handMutable.indexOfFirst { it.containsPhysicalId(originId) }
        val (stabilizedHand, mergesCount) = HandAndMergeRules.stabilizeMerges(
            heroId = heroId,
            hand = handMutable,
            fromDrawOrUninspire = false,
            eventsOut = eventsOut
        )
        currentState = currentState.updateHero(heroId) { it.copy(hand = stabilizedHand) }

        val cardName = RulesetCatalogue.cardDefinition(originStack.abilityId, config).namePt
        eventsOut.add(
            CombatDomainEvent.ActionExecuted(
                heroId = heroId,
                slotLabel = slotLabel,
                verb = action.verb,
                originPhysicalCardId = originId,
                abilityId = originStack.abilityId,
                resolvedRank = originStack.rank,
                summaryPt = "${heroId.displayName} moveu $cardName" +
                    if (mergesCount > 0) " ($mergesCount fusão/fusões)." else ".",
                cardMotion = CardMotion(
                    physicalCardIds = originStack.members.map { it.id },
                    from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = originIdx),
                    to = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = insertedIndex)
                ),
                precedingHandMergesCount = mergesCount
            )
        )

        // Even if a move causes multiple cascading merges, grant at most 1 Spark to the owner of the hand (§6.2)
        if (mergesCount > 0) {
            currentState = HandAndMergeRules.grantSparkIfEligible(
                state = currentState,
                heroId = heroId,
                sourcePt = "Fusão por movimento",
                eventsOut = eventsOut,
                config = config
            )
        }
        return currentState
    }

    private fun executeBridgeAction(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        action: PlannedAction,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig,
        isPreviewSimulation: Boolean
    ): CombatState {
        var currentState = state
        val hero = currentState.hero(heroId)
        val originId = action.originPhysicalCardId
        if (originId == null) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = null,
                    reason = ActionFailureReason.ORIGIN_NOT_IN_HAND,
                    costSpent = true
                )
            )
            return currentState
        }

        val originIdx = hero.findStackIndexByPhysicalId(originId)
        if (originIdx == -1) {
            val inPartnerHand = currentState.hero(heroId.partner()).findStackByPhysicalId(originId) != null
            val reason = if (inPartnerHand) {
                ActionFailureReason.ORIGIN_IN_PARTNER_HAND
            } else {
                ActionFailureReason.ORIGIN_NOT_IN_HAND
            }
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = originId,
                    reason = reason,
                    costSpent = true
                )
            )
            return currentState
        }

        val originStack = hero.hand[originIdx]
        if (originStack.inTransit) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = originId,
                    reason = ActionFailureReason.ORIGIN_IN_TRANSIT,
                    costSpent = true
                )
            )
            return currentState
        }
        if (originStack.cardType != CardType.BRIDGE) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = originId,
                    reason = ActionFailureReason.NOT_A_BRIDGE_CARD,
                    costSpent = true
                )
            )
            return currentState
        }

        val partnerId = heroId.partner()
        // Plans confirmed before this rule (old saves) may still target a Fallen partner:
        // fail without moving the stack, so no physical card is stranded or lost.
        if (currentState.hero(partnerId).isFallen) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = action.verb,
                    originPhysicalCardId = originId,
                    reason = ActionFailureReason.PARTNER_FALLEN_BRIDGE,
                    costSpent = true
                )
            )
            return currentState
        }
        val senderRemainingHand = hero.hand.toMutableList().also { it.removeAt(originIdx) }
        val (stabilizedSenderHand, senderMergesCount) = HandAndMergeRules.stabilizeMerges(
            heroId = heroId,
            hand = senderRemainingHand,
            fromDrawOrUninspire = false,
            eventsOut = eventsOut
        )
        currentState = currentState.updateHero(heroId) { it.copy(hand = stabilizedSenderHand) }

        val transitStack = originStack.copy(inTransit = true)
        val receiver = currentState.hero(partnerId)
        val receiverInitialHand = listOf(transitStack) + receiver.hand
        val (stabilizedReceiverHand, receiverMergesCount) = HandAndMergeRules.stabilizeMerges(
            heroId = partnerId,
            hand = receiverInitialHand,
            fromDrawOrUninspire = false,
            eventsOut = eventsOut
        )
        currentState = currentState.updateHero(partnerId) { it.copy(hand = stabilizedReceiverHand) }

        val resultingBridgeStack = stabilizedReceiverHand.first {
            it.containsPhysicalId(transitStack.primaryPhysicalId)
        }
        // Journey perk "Ponte Protetora": the receiver of a Ponte gets Guarda (same in the sender's preview simulation and in the resolution).
        val bridgeGuard = currentState.modifiers?.bridgeReceivedGuard ?: 0
        if (bridgeGuard > 0) {
            currentState = HeroGuardRules.grantGuard(currentState, partnerId, bridgeGuard, "Ponte Protetora", eventsOut, config)
            if (currentState.modifiers?.announcePerks == true) eventsOut.add(
                CombatDomainEvent.PerkTriggered(
                    perkId = JourneyPerkId.DUPLA_PONTE_PROTETORA,
                    heroId = partnerId,
                    perkNamePt = JourneyBalance.perk(JourneyPerkId.DUPLA_PONTE_PROTETORA).namePt,
                    detailPt = "+$bridgeGuard de Guarda para ${partnerId.displayName}"
                )
            )
        }
        val mergedWithReceiverBridge = resultingBridgeStack.members.size > transitStack.members.size

        eventsOut.add(
            CombatDomainEvent.BridgeTransferred(
                fromHero = heroId,
                toHero = partnerId,
                memberIds = resultingBridgeStack.members.map { it.id },
                mergedWithReceiverBridge = mergedWithReceiverBridge,
                resultingRank = resultingBridgeStack.rank,
                receiverMergesCount = receiverMergesCount,
                senderMergesCount = senderMergesCount,
                cardMotion = CardMotion(
                    physicalCardIds = originStack.members.map { it.id },
                    from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = originIdx),
                    to = CardMotionEndpoint(
                        CardMotionZone.HAND,
                        partnerId,
                        handIndex = 0
                    )
                )
            )
        )
        val bridgeDef = RulesetCatalogue.cardDefinition(originStack.abilityId, config)
        eventsOut.add(
            CombatDomainEvent.ActionExecuted(
                heroId = heroId,
                slotLabel = slotLabel,
                verb = ActionVerb.BRIDGE,
                originPhysicalCardId = originId,
                abilityId = originStack.abilityId,
                resolvedRank = resultingBridgeStack.rank,
                summaryPt = if (mergedWithReceiverBridge) {
                    "${heroId.displayName} enviou ${bridgeDef.namePt} para ${partnerId.displayName}, fundindo em ${resultingBridgeStack.rank.displayName}."
                } else {
                    "${heroId.displayName} enviou ${bridgeDef.namePt} (${originStack.rank.displayName}) para ${partnerId.displayName}."
                }
            )
        )

        // Spark rules for Bridge (§6.5):
        // - If sent stack merges with receiver's Bridge: both sender and receiver gain 1 Spark each (subject to individual turn cap). Cascades grant no extra sparks.
        // - If no Bridge merge occurred: incidental merges in receiver's hand grant at most 1 Spark to receiver, and 0 to sender.
        if (mergedWithReceiverBridge) {
            currentState = HandAndMergeRules.grantSparkIfEligible(
                state = currentState,
                heroId = heroId,
                sourcePt = "Fusão de Ponte enviada",
                eventsOut = eventsOut,
                config = config
            )
            if (!isPreviewSimulation) {
                currentState = HandAndMergeRules.grantSparkIfEligible(
                    state = currentState,
                    heroId = partnerId,
                    sourcePt = "Fusão de Ponte recebida",
                    eventsOut = eventsOut,
                    config = config
                )
            }
        } else if (receiverMergesCount > 0 && !isPreviewSimulation) {
            currentState = HandAndMergeRules.grantSparkIfEligible(
                state = currentState,
                heroId = partnerId,
                sourcePt = "Fusão na mão receptora",
                eventsOut = eventsOut,
                config = config
            )
        }

        return currentState
    }

    private fun executeUltimateAction(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        action: PlannedAction,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state
        val hero = currentState.hero(heroId)
        if (hero.ultimateState != UltimateState.READY) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = ActionVerb.ULTIMATE,
                    originPhysicalCardId = null,
                    reason = ActionFailureReason.ULTIMATE_NOT_READY,
                    costSpent = true
                )
            )
            return currentState
        }

        val ultDef = RulesetCatalogue.ultimateDefinition(heroId, config)
        // Consume Ultimate & block new Spark gains for the rest of this turn (§7.2)
        currentState = currentState.updateHero(heroId) {
            it.copy(
                ultimateState = UltimateState.INACTIVE,
                ultimateTurnsRemaining = 0,
                sparks = 0,
                usedUltimateThisTurn = true,
                firstUltimateUsedTurn = it.firstUltimateUsedTurn ?: currentState.turnNumber
            )
        }.copy(ultimatesResolvedThisTurn = currentState.ultimatesResolvedThisTurn + 1)

        val requestedEnemyId = (action.target as? ActionTarget.EnemyTarget)?.enemyInstanceId
        val mainTarget = DamageAndEffectsRules.resolveLivingEnemyTarget(currentState.enemies, requestedEnemyId)
        val mainTargetOriginalId = mainTarget?.instanceId

        eventsOut.add(
            CombatDomainEvent.ActionExecuted(
                heroId = heroId,
                slotLabel = slotLabel,
                verb = ActionVerb.ULTIMATE,
                originPhysicalCardId = null,
                abilityId = null,
                resolvedRank = null,
                summaryPt = "${heroId.displayName} usou o Supremo ${ultDef.namePt}!"
            )
        )

        if (ultDef.hitsAllEnemies) {
            // Ilsa: Reescrever Destino (ilsaUltimate*: damage to all enemies, Charge reduction on surviving boss/elites, Guard to both standing heroes)
            val enemyIds = currentState.enemies.filter { it.isAlive }.map { it.instanceId }
            for (eId in enemyIds) {
                if (currentState.phase != CombatPhase.PLANNING) break
                currentState = DamageAndEffectsRules.applyDamageToEnemy(
                    state = currentState,
                    sourceHeroId = heroId,
                    sourceLabelPt = ultDef.namePt,
                    targetEnemyId = eId,
                    baseDamage = ultDef.baseDamage,
                    isAttackCard = false,
                    isBridgeCard = false,
                    removesGuardBeforeHit = ultDef.removesGuardBeforeHit,
                    isFixedReactionOrResonance = false,
                    isReaction = false,
                    isResonance = false,
                    eventsOut = eventsOut,
                    config = config,
                    countsForSync = true
                )
            }

            // Reduce Charge by 2 on surviving boss/elites & record specialMitigationPoints if Special was announced (§9.2). The same function
            // serves the OP-4 of a card (Gaiola de Prismas).
            if (currentState.phase == CombatPhase.PLANNING && ultDef.bossChargeReduction > 0) {
                val updatedEnemies = currentState.enemies.map { enemy ->
                    DamageAndEffectsRules.reduceBossCharge(enemy, ultDef.bossChargeReduction, ultDef.namePt, eventsOut, config)
                }
                currentState = currentState.copy(enemies = updatedEnemies)
            }

            // +15 Guard to each standing hero
            if (ultDef.allHeroesGuardGain > 0) {
                for (hId in listOf(HeroId.RHEN, HeroId.ILSA)) {
                    val hState = currentState.hero(hId)
                    if (!hState.isFallen) {
                        currentState = HeroGuardRules.grantGuard(currentState, hId, ultDef.allHeroesGuardGain, ultDef.namePt, eventsOut, config)
                    }
                }
            }
        } else if (mainTarget != null) {
            // Rhen: Sol Absoluto (Remove Guard BEFORE catalogue damage)
            currentState = DamageAndEffectsRules.applyDamageToEnemy(
                state = currentState,
                sourceHeroId = heroId,
                sourceLabelPt = ultDef.namePt,
                targetEnemyId = mainTarget.instanceId,
                baseDamage = ultDef.baseDamage,
                isAttackCard = false,
                isBridgeCard = false,
                removesGuardBeforeHit = ultDef.removesGuardBeforeHit,
                isFixedReactionOrResonance = false,
                isReaction = false,
                isResonance = false,
                eventsOut = eventsOut,
                config = config,
                countsForSync = true
            )
        }

        // Step 5: As soon as the second Ultimate of the turn resolves, apply Double Resonance if combat continues (§7.1 step 5, §7.2)
        if (currentState.ultimatesResolvedThisTurn == 2 && currentState.phase == CombatPhase.PLANNING) {
            val resonanceTarget = DamageAndEffectsRules.resolveLivingEnemyTarget(
                enemies = currentState.enemies,
                requestedEnemyId = mainTargetOriginalId ?: requestedEnemyId
            )
            if (resonanceTarget != null) {
                currentState = currentState.copy(resonanceTriggeredThisCombat = true)
                currentState = DamageAndEffectsRules.applyDamageToEnemy(
                    state = currentState,
                    sourceHeroId = null,
                    sourceLabelPt = "Ressonância Dupla",
                    targetEnemyId = resonanceTarget.instanceId,
                    baseDamage = config.resonanceFixedDamage,
                    isAttackCard = false,
                    isBridgeCard = false,
                    removesGuardBeforeHit = false,
                    isFixedReactionOrResonance = true,
                    isReaction = false,
                    isResonance = true,
                    eventsOut = eventsOut,
                    config = config
                )

                var stunned = false
                val targetStillAlive = currentState.enemies.any {
                    it.instanceId == resonanceTarget.instanceId && it.isAlive
                }
                if (targetStillAlive && currentState.phase == CombatPhase.PLANNING) {
                    val (afterStunState, applied) = DamageAndEffectsRules.applyControlToEnemy(
                        state = currentState,
                        targetEnemyId = resonanceTarget.instanceId,
                        ignoreResistance = true,
                        controlLabelPt = "Atordoar (Ressonância)",
                        eventsOut = eventsOut,
                        config = config
                    )
                    currentState = afterStunState
                    stunned = applied
                }

                eventsOut.add(
                    CombatDomainEvent.DoubleResonanceTriggered(
                        targetEnemyId = resonanceTarget.instanceId,
                        targetNamePt = resonanceTarget.kind.displayName,
                        fixedDamage = config.resonanceFixedDamage,
                        stunned = stunned
                    )
                )
            }
        }

        return currentState
    }

    private fun executePlayAction(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        action: PlannedAction,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state
        val hero = currentState.hero(heroId)
        val originId = action.originPhysicalCardId
        if (originId == null) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = ActionVerb.PLAY,
                    originPhysicalCardId = null,
                    reason = ActionFailureReason.ORIGIN_NOT_IN_HAND,
                    costSpent = true
                )
            )
            return currentState
        }

        val originIdx = hero.findStackIndexByPhysicalId(originId)
        if (originIdx == -1) {
            val inPartnerHand = currentState.hero(heroId.partner()).findStackByPhysicalId(originId) != null
            val reason = if (inPartnerHand) {
                ActionFailureReason.ORIGIN_IN_PARTNER_HAND
            } else {
                ActionFailureReason.ORIGIN_NOT_IN_HAND
            }
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = ActionVerb.PLAY,
                    originPhysicalCardId = originId,
                    reason = reason,
                    costSpent = true
                )
            )
            return currentState
        }

        val playedStack = hero.hand[originIdx]
        if (playedStack.inTransit) {
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = ActionVerb.PLAY,
                    originPhysicalCardId = originId,
                    reason = ActionFailureReason.ORIGIN_IN_TRANSIT,
                    costSpent = true
                )
            )
            return currentState
        }

        // Remove stack from hand
        val handWithoutPlayed = hero.hand.toMutableList().also { it.removeAt(originIdx) }
        currentState = currentState.updateHero(heroId) { it.copy(hand = handWithoutPlayed) }

        val cardDef = RulesetCatalogue.cardDefinition(playedStack.abilityId, config)
        val compiledOps = LegacyCardCompiler.compile(cardDef, playedStack.rank, config)

        // Check 1 Elo/Inspiration per turn limit (§5; 1 per hero in J.4 R1)
        if (compiledOps.usesInspirationLimit() && inspirationSpentBy(currentState, heroId, config)) {
            currentState = HandAndMergeRules.returnStackToOwnersDiscard(currentState, playedStack)
            val outcomeEventsStart = eventsOut.size
            val (stabilized, merges) = HandAndMergeRules.stabilizeMerges(
                heroId = heroId,
                hand = currentState.hero(heroId).hand,
                fromDrawOrUninspire = false,
                eventsOut = eventsOut
            )
            currentState = currentState.updateHero(heroId) { it.copy(hand = stabilized) }
            if (merges > 0) {
                currentState = HandAndMergeRules.grantSparkIfEligible(
                    state = currentState,
                    heroId = heroId,
                    sourcePt = "Fusão ao sair carta",
                    eventsOut = eventsOut,
                    config = config
                )
            }
            val precedingOutcomeEventsCount = eventsOut.size - outcomeEventsStart
            eventsOut.add(
                CombatDomainEvent.ActionFailed(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    verb = ActionVerb.PLAY,
                    originPhysicalCardId = originId,
                    reason = inspirationLimitReason(compiledOps),
                    costSpent = true,
                    precedingOutcomeEventsCount = precedingOutcomeEventsCount
                )
            )
            eventsOut.add(
                CombatDomainEvent.PlayedStackDiscarded(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    abilityId = playedStack.abilityId,
                    memberIds = playedStack.members.map { it.id },
                    cardMotion = CardMotion(
                        physicalCardIds = playedStack.members.map { it.id },
                        from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = originIdx),
                        to = CardMotionEndpoint(
                            CardMotionZone.DISCARD_PILE,
                            heroId = playedStack.members.map { it.owner }.distinct().singleOrNull()
                        ),
                        destinationOwnerByPhysicalCardId = playedStack.members.associate { it.id to it.owner }
                    ),
                    precedingOutcomeEventsCount = precedingOutcomeEventsCount
                )
            )
            return currentState
        }

        currentState = resolveCardPlayEffect(
            state = currentState,
            heroId = heroId,
            slotLabel = slotLabel,
            originId = originId,
            originHandIndex = originIdx,
            playedStack = playedStack,
            cardDef = cardDef,
            ops = compiledOps,
            target = action.target,
            eventsOut = eventsOut,
            config = config
        )

        // Move played stack to exile (Elo Gold) or back to owners' discard piles as Bronze
        currentState = if (compiledOps.any { it is EffectOp.ExileStackOnPlay }) {
            HandAndMergeRules.exileStack(
                currentState, playedStack, currentState.turnNumber, eventsOut,
                sourceHeroId = heroId, sourceSlotLabel = slotLabel
            )
        } else {
            val discarded = HandAndMergeRules.returnStackToOwnersDiscard(currentState, playedStack)
            eventsOut.add(
                CombatDomainEvent.PlayedStackDiscarded(
                    heroId = heroId,
                    slotLabel = slotLabel,
                    abilityId = playedStack.abilityId,
                    memberIds = playedStack.members.map { it.id },
                    cardMotion = CardMotion(
                        physicalCardIds = playedStack.members.map { it.id },
                        from = CardMotionEndpoint(CardMotionZone.ACTION_SLOT, heroId, slotLabel = slotLabel),
                        to = CardMotionEndpoint(
                            CardMotionZone.DISCARD_PILE,
                            heroId = playedStack.members.map { it.owner }.distinct().singleOrNull()
                        ),
                        destinationOwnerByPhysicalCardId = playedStack.members.associate { it.id to it.owner }
                    )
                )
            )
            discarded
        }

        // Check gap-closing merges in the acting hero's hand after the played card left (§6.2)
        val (stabilizedHand, gapMerges) = HandAndMergeRules.stabilizeMerges(
            heroId = heroId,
            hand = currentState.hero(heroId).hand,
            fromDrawOrUninspire = false,
            eventsOut = eventsOut
        )
        currentState = currentState.updateHero(heroId) { it.copy(hand = stabilizedHand) }
        if (gapMerges > 0) {
            currentState = HandAndMergeRules.grantSparkIfEligible(
                state = currentState,
                heroId = heroId,
                sourcePt = "Fusão ao fechar espaço na mão",
                eventsOut = eventsOut,
                config = config
            )
        }

        return currentState
    }

    /** Resolves the already compiled [ops] of [playedStack] (the caller compiled them from [cardDef] at its rank). */
    internal fun resolveCardPlayEffect(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        originId: String,
        originHandIndex: Int,
        playedStack: HandStack,
        cardDef: CardDefinition,
        ops: List<EffectOp>,
        target: ActionTarget,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        val playMotion = CardMotion(
            physicalCardIds = playedStack.members.map { it.id },
            from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = originHandIndex),
            to = CardMotionEndpoint(CardMotionZone.ACTION_SLOT, heroId, slotLabel = slotLabel)
        )
        return EffectInterpreter.interpret(
            state = state,
            heroId = heroId,
            cardType = playedStack.cardType,
            slotLabel = slotLabel,
            originId = originId,
            target = target,
            cardNamePt = cardDef.namePt,
            rank = playedStack.rank,
            playMotion = playMotion,
            abilityId = playedStack.abilityId,
            ops = ops,
            eventsOut = eventsOut,
            config = config
        )
    }

    private fun processEndOfTurnBeforeExcessCheck(
        state: CombatState,
        planRhen: HeroTurnPlan,
        planIlsa: HeroTurnPlan,
        autoDiscardExcessForHeroes: Set<HeroId>,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state

        // 0. OP-3 (B5.4): the golpes adiados detonate first, in the order they were applied: after the enemies acted and before Postura,
        // bonuses and Chamuscar expire and before any discard, so the excess-discard pause never splits them from the turn that resolved
        // them, and always before the +1 Carga, the Rede and the reveal of the next turn. A fight without marks is untouched.
        currentState = DelayedStrikeRules.detonateAll(currentState, eventsOut, config)
        if (currentState.phase != CombatPhase.PLANNING) return currentState

        // 1. Expire end-of-turn hero effects & transition Soot (Fuligem) to next turn
        for (hId in listOf(HeroId.RHEN, HeroId.ILSA)) {
            currentState = currentState.updateHero(hId) { h ->
                h.copy(
                    hasProvoke = false,
                    postureDamageReductionPct = 0,
                    postureCounterAttack = 0,
                    postureDebuffImmunity = false,
                    nextAttackBonusFixed = 0,
                    hasSootCurrentTurn = h.hasSootNextTurn,
                    hasSootNextTurn = false
                )
            }
        }
        // P-2 (B5.6): the Fornalha's bonus also ends with the turn (empty outside a fight with such a card: the state stays the same).
        if (currentState.selfNextAttackBonusFixed.isNotEmpty()) currentState = currentState.copy(selfNextAttackBonusFixed = emptyMap())

        // 2. Decrement enemy Scorch duration
        val updatedEnemies = currentState.enemies.map { enemy ->
            if (!enemy.isAlive) {
                enemy
            } else {
                val nextScorchTurns = maxOf(0, enemy.scorchTurnsRemaining - 1)
                val nextScorchStacks = if (nextScorchTurns == 0) 0 else enemy.scorchStacks
                enemy.copy(
                    scorchTurnsRemaining = nextScorchTurns,
                    scorchStacks = nextScorchStacks,
                    isControlledThisTurn = false
                )
            }
        }
        currentState = currentState.copy(enemies = updatedEnemies)

        // 3. Free discard at end of turn (§6.3, §7.1 step 7) — grants 0 Sparks
        for (hId in listOf(currentState.initiative, currentState.initiative.partner())) {
            val plan = when (hId) { HeroId.RHEN -> planRhen; HeroId.ILSA -> planIlsa }
            val discardId = plan.freeDiscardPhysicalCardId
            if (discardId != null && !currentState.hero(hId).isFallen) {
                val stack = currentState.hero(hId).findStackByPhysicalId(discardId)
                // Cannot free-discard a card that is still inTransit before inTransit is cleared
                if (stack != null && !stack.inTransit) {
                    currentState = discardStackFromHandEndOfTurn(currentState, hId, discardId, eventsOut)
                }
            }
        }

        // 4. Clear Em trânsito on all stacks in both hands
        for (hId in listOf(HeroId.RHEN, HeroId.ILSA)) {
            currentState = currentState.updateHero(hId) { h ->
                h.copy(hand = h.hand.map { it.copy(inTransit = false) })
            }
        }

        // 5. Auto-discard excess (> 6) for Bot heroes (or when autoDiscardExcessForHeroes contains the hero)
        for (hId in listOf(currentState.initiative, currentState.initiative.partner())) {
            if (hId in autoDiscardExcessForHeroes) {
                while (currentState.hero(hId).hand.size > config.handTargetPositions) {
                    val stackToDiscard = chooseBotExcessDiscardStack(currentState.hero(hId).hand)
                    currentState = discardStackFromHandEndOfTurn(
                        state = currentState,
                        heroId = hId,
                        physicalCardId = stackToDiscard.primaryPhysicalId,
                        eventsOut = eventsOut,
                        isExcessDiscard = true
                    )
                }
            }
        }

        // 6. Check if any hero still has > 6 positions (human mandatory choice per §6.5)
        val pendingHero = listOf(currentState.initiative, currentState.initiative.partner())
            .firstOrNull { currentState.hero(it).hand.size > config.handTargetPositions }

        if (pendingHero != null) {
            currentState = currentState.copy(
                phase = CombatPhase.AWAITING_EXCESS_DISCARD,
                pendingExcessDiscardHero = pendingHero
            )
        }

        return currentState
    }

    /**
     * Bot policy for excess discard above 6 at end of turn (§11):
     * "Para excesso acima de seis no fim, descartar primeiro menor rank e depois posição mais à direita"
     */
    fun chooseBotExcessDiscardStack(hand: List<HandStack>): HandStack {
        return hand.withIndex()
            .minWithOrNull(
                compareBy<IndexedValue<HandStack>> { it.value.rank.stars }
                    .thenByDescending { it.index }
            )!!.value
    }

    private fun discardStackFromHandEndOfTurn(
        state: CombatState,
        heroId: HeroId,
        physicalCardId: String,
        eventsOut: MutableList<CombatDomainEvent>,
        isExcessDiscard: Boolean = false
    ): CombatState {
        var currentState = state
        val hero = currentState.hero(heroId)
        val idx = hero.findStackIndexByPhysicalId(physicalCardId)
        if (idx == -1) return currentState
        val stack = hero.hand[idx]
        val remaining = hero.hand.toMutableList().also { it.removeAt(idx) }
        currentState = currentState.updateHero(heroId) { it.copy(hand = remaining) }
        currentState = HandAndMergeRules.returnStackToOwnersDiscard(currentState, stack)
        eventsOut.add(
            CombatDomainEvent.CardDiscarded(
                heroId = heroId,
                physicalCardId = stack.primaryPhysicalId,
                abilityId = stack.abilityId,
                rankBeforeDiscard = stack.rank,
                memberIds = stack.members.map { it.id },
                isExcessDiscard = isExcessDiscard,
                cardMotion = CardMotion(
                    physicalCardIds = stack.members.map { it.id },
                    from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = idx),
                    to = CardMotionEndpoint(
                        CardMotionZone.DISCARD_PILE,
                        heroId = stack.members.map { it.owner }.distinct().singleOrNull()
                    ),
                    destinationOwnerByPhysicalCardId = stack.members.associate { it.id to it.owner }
                )
            )
        )

        val (stabilized, _) = HandAndMergeRules.stabilizeMerges(
            heroId = heroId,
            hand = currentState.hero(heroId).hand,
            fromDrawOrUninspire = true, // 0 Sparks for end-of-turn discard merges
            eventsOut = eventsOut
        )
        return currentState.updateHero(heroId) { it.copy(hand = stabilized) }
    }

    private fun completeTurnTransitionToNextTurn(
        state: CombatState,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state

        // 1. Handle Ultimate expiration at end of turn (§7.1 step 7, §7.2)
        for (hId in listOf(HeroId.RHEN, HeroId.ILSA)) {
            val h = currentState.hero(hId)
            if (h.ultimateState == UltimateState.READY) {
                val remainingWindow = h.ultimateTurnsRemaining - 1
                if (remainingWindow <= 0) {
                    currentState = currentState.updateHero(hId) {
                        it.copy(
                            ultimateState = UltimateState.INACTIVE,
                            ultimateTurnsRemaining = 0,
                            sparks = config.ultimateExpiredResetSparks,
                            ultimateExpiredCount = it.ultimateExpiredCount + 1
                        )
                    }
                } else {
                    currentState = currentState.updateHero(hId) {
                        it.copy(ultimateTurnsRemaining = remainingWindow)
                    }
                }
            }
        }

        // 2. Alternate Initiative and advance turn counter
        val nextInitiative = currentState.initiative.partner()
        val nextTurnNumber = currentState.turnNumber + 1
        val lostHpPreviousTurn = currentState.anyHeroLostHpThisTurn
        val rhenDamagedPreviousTurn = currentState.rhenDealtDamageThisTurn

        currentState = currentState.copy(
            rhenDealtDamageThisTurn = false,
            turnNumber = nextTurnNumber,
            initiative = nextInitiative,
            anyHeroLostHpLastTurn = lostHpPreviousTurn,
            anyHeroLostHpThisTurn = false,
            eloResolvedThisTurn = false,
            inspirationResolvedBy = emptySet(),
            ultimatesResolvedThisTurn = 0
        )

        // 3a. Sobrecarga (era rule only): the Rede moves BEFORE the +1 Carga and the reveal, so the next intentions already know whether
        //     the next turn overloads (cartas-mundos §2.2 and §4.4, B4.5). No rule: the state is returned unchanged.
        currentState = OverloadRules.advanceMeter(currentState, eventsOut, config)
        val nextTurnIsOverload = currentState.overloadThisTurn

        // 3. Apply +1 Charge to living bosses/elites & reveal next intention (§7.1 step 7, §9.2)
        currentState = EnemyRules.chargeAndRevealForNewTurn(currentState, nextTurnIsOverload, eventsOut, config)

        // 4. Start of Next Turn (§7.1 step 1):
        eventsOut.add(CombatDomainEvent.TurnStarted(nextTurnNumber, nextInitiative))
        OverloadRules.announceStart(currentState, eventsOut, config)

        // 4a. Expire Guard, Veil reflection, Veil debuff protection;
        //     Light up U ONLY for those who already reached the threshold at the end of the previous turn;
        //     Reset sparksGainedThisTurn and usedUltimateThisTurn.
        for (hId in listOf(HeroId.RHEN, HeroId.ILSA)) {
            currentState = currentState.updateHero(hId) { h ->
                val lightsUpU = !h.isFallen &&
                    h.ultimateState == UltimateState.INACTIVE &&
                    h.sparks >= config.sparkMeterMax
                h.copy(
                    guard = 0,
                    veilReflection = 0,
                    veilDebuffProtection = false,
                    sparksGainedThisTurn = 0,
                    usedUltimateThisTurn = false,
                    ultimateState = if (lightsUpU) UltimateState.READY else h.ultimateState,
                    ultimateTurnsRemaining = if (lightsUpU) config.ultimateWindowTurns else h.ultimateTurnsRemaining,
                    firstUltimateReadyTurn = if (lightsUpU && h.firstUltimateReadyTurn == null) {
                        nextTurnNumber
                    } else {
                        h.firstUltimateReadyTurn
                    }
                )
            }
        }

        // 4b. Apply Calmaria (Ilsa's passive, §5, §7.1 step 1, §7.2):
        //     Applied AFTER checking U threshold so it can only light up U on the NEXT turn!
        //     Does not activate on Turn 1.
        if (nextTurnNumber >= 2 && !lostHpPreviousTurn && !currentState.ilsa.isFallen) {
            val sparksBefore = currentState.ilsa.sparks
            val refusedBefore = currentState.ilsa.sparksRefusedByCapThisCombat
            repeat(config.ilsaCalmariaSparks) {
                currentState = HandAndMergeRules.grantSparkIfEligible(
                    state = currentState,
                    heroId = HeroId.ILSA,
                    sourcePt = "Calmaria",
                    eventsOut = eventsOut,
                    config = config
                )
            }
            val granted = currentState.ilsa.sparks > sparksBefore
            val refusedByCap = currentState.ilsa.sparksRefusedByCapThisCombat > refusedBefore
            eventsOut.add(
                CombatDomainEvent.CalmariaTriggered(
                    heroId = HeroId.ILSA,
                    sparkGranted = granted,
                    refusedByCap = refusedByCap
                )
            )
        }

        // 4b'. E1 Ímpeto (Rhen's passive in rulesets with rhenImpetoMode != OFF), after the U check like Calmaria so it can only
        //      light up U on the NEXT turn. +1 Centelha if Rhen dealt damage last turn (Ressonância/reactions excluded). It goes
        //      through the ordinary gain rules, so it counts in the 2-per-turn cap and in careerSparksGained (Brasa Crescente);
        //      Rhen Caído, a ready Supremo or a full meter get nothing and no refusal event (same silence as the PT3 experiment).
        //      EVERY_OTHER_TURN: not in the turn right after a turn in which it was granted.
        if (config.rhenImpetoMode != RhenImpetoMode.OFF && rhenDamagedPreviousTurn) {
            val rhen = currentState.rhen
            val coolingDown = config.rhenImpetoMode == RhenImpetoMode.EVERY_OTHER_TURN &&
                currentState.rhenImpetoLastGrantTurn == nextTurnNumber - 1
            if (!coolingDown && !rhen.isFallen && rhen.ultimateState == UltimateState.INACTIVE && rhen.sparks < config.sparkMeterMax) {
                currentState = HandAndMergeRules.grantSparkIfEligible(
                    state = currentState,
                    heroId = HeroId.RHEN,
                    sourcePt = "Ímpeto",
                    eventsOut = eventsOut,
                    config = config
                )
                if (currentState.rhen.sparks > rhen.sparks) {
                    currentState = currentState.copy(rhenImpetoLastGrantTurn = nextTurnNumber)
                }
            }
        }

        // 4c. Remove Inspirada and resolve its merges without Spark gain (§6.6, §7.1 step 1)
        for (hId in listOf(nextInitiative, nextInitiative.partner())) {
            val h = currentState.hero(hId)
            if (h.hand.any { it.inspired }) {
                val uninspired = h.hand.map { it.copy(inspired = false) }
                val (stabilized, mergesCount) = HandAndMergeRules.stabilizeMerges(
                    heroId = hId,
                    hand = uninspired,
                    fromDrawOrUninspire = true,
                    eventsOut = eventsOut
                )
                currentState = currentState.updateHero(hId) { it.copy(hand = stabilized) }
                eventsOut.add(CombatDomainEvent.InspiredExpiredAndMerged(hId, mergesCount))
            }
        }

        // 4d. Draw cards up to 6 positions for standing heroes
        for (hId in listOf(nextInitiative, nextInitiative.partner())) {
            currentState = HandAndMergeRules.drawToTargetPositions(currentState, hId, eventsOut, config)
        }

        // 4e. Reset turn plans for the new turn
        val rhenFallen = currentState.rhen.isFallen
        val ilsaFallen = currentState.ilsa.isFallen
        val activeDuoPlanner = if (!currentState.hero(nextInitiative).isFallen) {
            nextInitiative
        } else {
            nextInitiative.partner()
        }

        return currentState.copy(
            planRhen = HeroTurnPlan(HeroId.RHEN, isConfirmed = rhenFallen),
            planIlsa = HeroTurnPlan(HeroId.ILSA, isConfirmed = ilsaFallen),
            activePlannerInDuo = activeDuoPlanner,
            awaitingPassDeviceScreen = false
        )
    }

    private fun buildHeadlineSummaries(events: List<CombatDomainEvent>, config: RulesetConfig): List<String> {
        val lines = mutableListOf<String>()
        for (ev in events) {
            when (ev) {
                is CombatDomainEvent.ActionExecuted -> lines.add(ev.summaryPt)
                is CombatDomainEvent.ActionFailed -> lines.add("${ev.heroId.displayName} (${ev.slotLabel}): ${ev.reason.explanationPt}")
                is CombatDomainEvent.PromotionInvalid -> lines.add("Promoção inválida: ${ev.reason.explanationPt}")
                is CombatDomainEvent.DamageDealtToEnemy -> {
                    val detail = buildString {
                        append("${ev.sourceLabelPt} causou ${ev.receivedDamage} a ${ev.targetNamePt}")
                        if (ev.absorbedByGuard > 0) append(" (${ev.absorbedByGuard} na Guarda, ${ev.hpLost} na Vida)")
                        if (ev.overkillDamage > 0) append(" · ${ev.overkillDamage} de excesso")
                    }
                    lines.add(detail)
                }
                is CombatDomainEvent.DoubleResonanceTriggered -> {
                    lines.add("Ressonância Dupla! ${ev.fixedDamage} fixos em ${ev.targetNamePt}" +
                        if (ev.stunned) " e intenção cancelada por Atordoar!" else ".")
                }
                is CombatDomainEvent.DamageDealtToHero -> {
                    val detail = buildString {
                        append("${ev.sourceNamePt} atingiu ${ev.targetHeroId.displayName} em ${ev.receivedDamage}")
                        if (ev.absorbedByGuard > 0) append(" (${ev.absorbedByGuard} absorvido na Guarda, ${ev.hpLost} na Vida)")
                        if (ev.overkillDamage > 0) append(" · ${ev.overkillDamage} de excesso")
                    }
                    lines.add(detail)
                }
                is CombatDomainEvent.ControlBlockedByResistance -> {
                    lines.add("${ev.enemyNamePt} resistiu ao controle (Resistência ativa).")
                }
                is CombatDomainEvent.CalmariaTriggered -> {
                    if (ev.sparkGranted) lines.add("Calmaria concedeu +${config.ilsaCalmariaSparks} Centelha a Ilsa.")
                }
                is CombatDomainEvent.PerkTriggered -> lines.add("Bênção ${ev.perkNamePt} (${ev.heroId.displayName}): ${ev.detailPt}.")
                // Sobrecarga (only fights with the era rule emit these).
                is CombatDomainEvent.GridMeterRose -> lines.add(
                    "A Rede subiu para ${ev.newValue}." + if (ev.newValue >= ev.threshold) " O próximo turno começa em Sobrecarga." else ""
                )
                is CombatDomainEvent.OverloadStarted -> lines.add(
                    "Sobrecarga! A primeira carta de Ataque de cada herói causa +${ev.attackBonusPct}% neste turno, e a Guarda que os heróis ganham perde 1/${ev.guardLossDivisor}."
                )
                is CombatDomainEvent.GuardReducedByOverload -> lines.add(
                    "Sobrecarga: ${ev.heroId.displayName} recebeu ${ev.gainAfter} de Guarda em vez de ${ev.gainBefore} (${ev.sourcePt})."
                )
                is CombatDomainEvent.GridMeterReset -> lines.add("A Rede voltou a ${ev.newValue}.")
                // OP-3 golpe adiado (only cards of J.2 emit these).
                is CombatDomainEvent.DelayedStrikeMarked -> lines.add(
                    "${ev.ownerHeroId.displayName} marcou ${ev.targetNamePt} com ${ev.sourceLabelPt}: ${ev.baseDamage} no fim do turno" +
                        if (ev.appliesShatter) ", e depois Estilhaçar." else "."
                )
                is CombatDomainEvent.DelayedStrikeDetonated -> lines.add("${ev.sourceLabelPt} se cumpriu em ${ev.targetNamePt}.")
                // Quebra em Dupla (only the 5.0-J.5 emits it).
                is CombatDomainEvent.PackDispersed -> lines.add("Sem o Lobo Alfa, a matilha se dispersa.")
                is CombatDomainEvent.EnemyBlowBroken -> lines.add(
                    "A dupla quebrou ${ev.intentionTitlePt} de ${ev.enemyNamePt}" + when {
                        ev.isSpecial && !ev.wasAlreadyCancelled -> ": o golpe perde força."
                        ev.dispersedEnemyIds.isNotEmpty() -> ": a matilha se dispersa."
                        else -> "."
                    }
                )
                is CombatDomainEvent.CombatEnded -> {
                    lines.add(if (ev.victory) "Vitória da dupla!" else "A dupla caiu em combate.")
                }
                else -> Unit
            }
        }
        return lines
    }
}

/** 0.6.0 Etapa 8 (B8.4): one simulated step of a bot plan on a copy: the resulting state and the domain events it produced. */
internal data class BotSimulationStep(val state: CombatState, val events: List<CombatDomainEvent>)
