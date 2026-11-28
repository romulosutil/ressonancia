package br.com.ressonancia.core

import br.com.ressonancia.core.content.*
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class Balance018RulesTest {
    @Test fun b3CatalogueDefinesCandidateWithoutChangingOtherCadenceRules() {
        val c = RulesetConfig()
        assertEquals("5.0-B.3", c.rulesetVersion)
        assertEquals(540, c.kaelMaxHp)
        assertEquals(270, c.kaelPhase2ThresholdHp)
        assertEquals(35, c.ecoLoboMaxHp)
        assertEquals(8, c.ecoLoboBiteDamage)
        assertEquals(6, c.sparkMeterMax)
        assertEquals(2, c.sparkTurnCapPerHero)
        assertEquals(2, c.ultimateWindowTurns)
        assertEquals(3, c.ultimateExpiredResetSparks)
        assertEquals(60, RulesetCatalogue.ultimateDefinition(HeroId.RHEN, RulesetCatalogue.defaultRuleset).baseDamage)
        val ilsa = RulesetCatalogue.ultimateDefinition(HeroId.ILSA, RulesetCatalogue.defaultRuleset)
        assertEquals(30, ilsa.baseDamage)
        assertEquals(2, ilsa.bossChargeReduction)
        assertEquals(15, ilsa.allHeroesGuardGain)
        assertEquals(50, c.resonanceFixedDamage)
    }

    @Test fun ultimatePreviewAndExecutionUseTheSameConfigWithoutConsumingLiveRng() {
        val base = GameEngine.setupCombat("compare", "a", 95L, listOf(EnemyKind.KAEL))
        val state = base.copy(rhen = base.rhen.copy(ultimateState = UltimateState.READY, sparks = 6))
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE,
            target = ActionTarget.EnemyTarget(state.enemies.first().instanceId))))
        for (damage in listOf(40, 60)) {
            val config = RulesetConfig(rhenUltimateDamage = damage)
            val preview = GameEngine.preview(state, plan, config)
            assertEquals(damage, preview.actionPreviews.first().predictedDamage)
            val result = GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "d$damage", config = config)
            assertEquals(damage, result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single().hpLost)
            assertEquals(base.rng, state.rng)
        }
    }

    @Test fun bridgeAdviceUsesPublicEdgeAndKeepsGainConditional() {
        val state = bridgeState()
        val text = advice(state)
        assertTrue(text.contains("Se a borda permanecer elegível"))
        assertEquals("Fusão possível · +1 por herói, sujeito ao teto e U", PlanAssistanceRules.evaluateCardOptions(
            state, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), state.rhen.hand.first()).bridgeSummaryPt)
        assertTrue(text.contains("Rhen: +1 Centelha"))
        assertTrue(text.contains("Ilsa: +1 Centelha"))
        assertEquals(state.rng, bridgeState().rng)
        for (rank in listOf(CardRank.GOLD)) {
            assertTrue(advice(state.copy(ilsa = state.ilsa.copy(hand = listOf(state.ilsa.hand.first().copy(rank = rank)))))
                .contains("Transferência sem fusão"))
        }
        assertTrue(advice(state.copy(rhen = state.rhen.copy(hand = listOf(state.rhen.hand.first().copy(inspired = true)))))
            .contains("Transferência sem fusão"))
    }

    @Test fun bridgeAdviceReportsOwnCapReadyAndFullMeterWithoutReadingSecretPlan() {
        val base = bridgeState()
        assertTrue(advice(base.copy(rhen = base.rhen.copy(sparksGainedThisTurn = 2))).contains("teto de 2 Centelhas"))
        assertTrue(advice(base.copy(rhen = base.rhen.copy(ultimateState = UltimateState.READY))).contains("U pronto"))
        assertTrue(advice(base.copy(rhen = base.rhen.copy(sparks = 6))).contains("U libera no próximo turno"))
        val hidden = base.copy(planIlsa = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE,
            originPhysicalCardId = base.ilsa.hand.first().primaryPhysicalId)), isConfirmed = true))
        assertEquals(advice(base), advice(hidden))
    }

    @Test fun b3BridgeRetainsPhysicalOwnersAndResumesDeterministically() {
        val state = bridgeState()
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE,
            originPhysicalCardId = state.rhen.hand.first().primaryPhysicalId)))
        val restored = Json.decodeFromString<CombatState>(Json.encodeToString(state))
        val first = GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "once")
        val replay = GameEngine.resolveTurn(restored, plan, HeroTurnPlan(HeroId.ILSA), "once")
        assertEquals(first, replay)
        val physical = (first.nextState.rhen.hand + first.nextState.ilsa.hand).flatMap { it.members } +
            first.nextState.rhen.drawPile + first.nextState.ilsa.drawPile +
            first.nextState.rhen.discardPile + first.nextState.ilsa.discardPile
        assertEquals(2, physical.size)
        assertEquals(mapOf("r" to HeroId.RHEN, "i" to HeroId.ILSA), physical.associate { it.id to it.owner })
        assertEquals(1, first.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().size)
        val duplicate = GameEngine.resolveTurn(first.nextState, plan, HeroTurnPlan(HeroId.ILSA), "once")
        assertEquals(first.nextState, duplicate.nextState)
        assertTrue(duplicate.events.isEmpty())
    }

    @Test fun wolfRolesFollowWolfOrdinalAndDoNotConsumeExtraRandomness() {
        val kinds = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
        val pack = GameEngine.setupCombat("pack", "a", 72L, kinds)
        val baseline = GameEngine.setupCombat("pack", "a", 72L, kinds,
            config = RulesetCatalogue.defaultRuleset.copy(ecoLoboComplementaryTargets = false))
        assertFalse(pack.enemies[1].targetsLowestHp)
        assertTrue(pack.enemies[2].targetsLowestHp)
        assertEquals(HeroId.RHEN, pack.enemies[1].currentIntention.damageComponents.single().targetHeroId)
        assertEquals(HeroId.ILSA, pack.enemies[2].currentIntention.damageComponents.single().targetHeroId)
        assertEquals(IntentionTargetRule.LOWEST_HP, pack.enemies[2].currentIntention.targetRule)
        assertEquals(pack.rng, baseline.rng)
        assertEquals(pack.rhen.hand, baseline.rhen.hand)
        assertEquals(pack.ilsa.hand, baseline.ilsa.hand)
        val restored = Json.decodeFromString<CombatState>(Json.encodeToString(pack))
        assertTrue(restored.enemies[2].targetsLowestHp)
        val single = GameEngine.setupCombat("single", "a", 72L, listOf(EnemyKind.ECO_LOBO))
        assertFalse(single.enemies.single().targetsLowestHp)
    }

    @Test fun wolfAnnouncedTargetsRemainFrozenWhenHpOrderChanges() {
        val base = GameEngine.setupCombat("pack", "a", 72L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
            config = RulesetCatalogue.rulesetT1) // T.1 numbers below
        val state = base.copy(rhen = base.rhen.copy(hp = 20), ilsa = base.ilsa.copy(hp = 60))
        val events = mutableListOf<CombatDomainEvent>()
        val result = EnemyRules.resolveEnemyActions(state, events)
        assertEquals(12, result.rhen.hp)
        assertEquals(52, result.ilsa.hp)
        assertEquals(listOf(HeroId.RHEN, HeroId.ILSA), events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().map { it.targetHeroId })
    }

    @Test fun wolfPackStillRespectsProvokeAndFallenRedirection() {
        val base = GameEngine.setupCombat("pack", "a", 72L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
            config = RulesetCatalogue.rulesetT1) // T.1 numbers below
        for (state in listOf(base.copy(rhen = base.rhen.copy(hasProvoke = true)), base.copy(ilsa = base.ilsa.copy(hp = 0)))) {
            val events = mutableListOf<CombatDomainEvent>()
            val result = EnemyRules.resolveEnemyActions(state, events)
            assertEquals(64, result.rhen.hp)
            assertTrue(events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().all { it.targetHeroId == HeroId.RHEN })
        }
    }

    @Test fun movementAdviceNeverPromisesSparksAtFullMeterOrTurnCap() {
        val base = mergeState()
        for (hero in listOf(base.rhen.copy(sparks = 6), base.rhen.copy(sparksGainedThisTurn = 2),
            base.rhen.copy(usedUltimateThisTurn = true))) {
            val state = base.copy(rhen = hero)
            val options = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), hero.hand.last())
            assertTrue(options.moveDestinations.any { it.triggersMerge })
            assertTrue(options.moveDestinations.none { it.grantsSpark })
            val guidance = PlanAssistanceRules.computeNextStepGuidance(state, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), null)
            assertTrue(guidance.hasMergeOpportunityWithFreeMove)
            assertFalse(guidance.stepSubtitlePt.contains("+1 Centelha"))
            assertTrue(guidance.stepSubtitlePt.contains("Sem Centelha"))
        }
        val configured = PlanAssistanceRules.findMergeOpportunitiesInHand(base.copy(rhen = base.rhen.copy(sparks = 4)),
            HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), RulesetConfig(sparkMeterMax = 4))
        assertTrue(configured.isNotEmpty())
        assertTrue(configured.none { it.grantsSpark })
    }

    @Test fun plannedMoveAdviceAccountsForEarlierFusionGains() {
        val base = mergeState()
        val extra = listOf(
            HandStack(CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK, CardRank.BRONZE,
                listOf(PhysicalCard("d", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK))),
            HandStack(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE,
                listOf(PhysicalCard("e", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE))))
        val hero = base.rhen.copy(sparksGainedThisTurn = 1, hand = base.rhen.hand + extra)
        val plan = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE,
            hero.hand[2].primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(hero.hand.first().primaryPhysicalId))))
        val state = base.copy(rhen = hero)
        val options = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, plan, hero.hand[1])
        assertTrue(options.moveDestinations.any { it.triggersMerge })
        assertTrue(options.moveDestinations.none { it.grantsSpark })
        assertEquals(1, GameEngine.preview(state, plan).predictedSparksGainedOwnActions)
    }

    @Test fun ultimateValidationUsesConfiguredThresholdAndWaitsAfterFullMeter() {
        val base = mergeState()
        val action = PlannedAction(ActionVerb.ULTIMATE)
        fun validate(sparks: Int, config: RulesetConfig = RulesetConfig()) = GameEngine.validatePlannedAction(
            base.copy(rhen = base.rhen.copy(sparks = sparks)), HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), 0, action, config)
        assertEquals("Falta 1 Centelha.", validate(5).messagePt)
        assertTrue(validate(6).messagePt!!.contains("início do próximo turno"))
        assertEquals("Faltam 3 Centelhas.", validate(5, RulesetConfig(sparkMeterMax = 8)).messagePt)
    }

    private fun mergeState(): CombatState {
        val base = bridgeState()
        fun stack(id: String, ability: CardAbilityId, type: CardType) = HandStack(ability, type, CardRank.BRONZE,
            listOf(PhysicalCard(id, HeroId.RHEN, ability, type)))
        return base.copy(rhen = base.rhen.copy(hand = listOf(stack("a", CardAbilityId.CORTE_SOLAR, CardType.ATTACK),
            stack("b", CardAbilityId.POSTURA_LEAO, CardType.POSTURE), stack("c", CardAbilityId.CORTE_SOLAR, CardType.ATTACK))))
    }

    private fun advice(state: CombatState): String = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN,
        HeroTurnPlan(HeroId.RHEN), state.rhen.hand.first()).bridgeConsequencePt

    private fun bridgeState(): CombatState {
        val base = GameEngine.setupCombat("bridge_b3", "a", 12L, listOf(EnemyKind.KAEL))
        fun bridge(id: String, owner: HeroId) = HandStack(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE,
            CardRank.BRONZE, listOf(PhysicalCard(id, owner, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)))
        return base.copy(rhen = base.rhen.copy(hand = listOf(bridge("r", HeroId.RHEN)), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = listOf(bridge("i", HeroId.ILSA)), drawPile = emptyList(), discardPile = emptyList()))
    }
}
