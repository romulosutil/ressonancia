package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class BotPublicPromotionTest {
    private fun stack(hero: HeroId, id: String, ability: CardAbilityId, rank: CardRank = CardRank.BRONZE): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(ability, type, rank, (1..rank.stars).map { PhysicalCard("${id}_$it", hero, ability, type) })
    }
    private fun fixture(rank: CardRank = CardRank.SILVER, initiative: HeroId = HeroId.RHEN): CombatState {
        val base = GameEngine.setupCombat("public-elo", "a1", 42L, listOf(EnemyKind.KAEL))
        return base.copy(initiative = initiative,
            rhen = base.rhen.copy(hand = listOf(stack(HeroId.RHEN, "bridge", CardAbilityId.PONTE_FLAMEJANTE)), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = listOf(stack(HeroId.ILSA, "elo", CardAbilityId.ELO_INSPIRACAO, rank),
                stack(HeroId.ILSA, "prison", CardAbilityId.PRISAO_CRISTAL)), drawPile = emptyList(), discardPile = emptyList()),
            enemies = base.enemies.map { it.copy(currentIntention = EnemyIntention("wait", "Espera")) },
            planRhen = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.BRIDGE), isConfirmed = true))
    }

    @Test fun riskyBridgePromotionPreservesEloAndUsesLegalDamageFallbackForBothRanks() {
        for (rank in listOf(CardRank.SILVER, CardRank.GOLD)) {
            val state = fixture(rank)
            val plan = BotPlanner.plan(state, HeroId.ILSA)
            assertEquals("prison_1", plan.paidActions.first().originPhysicalCardId)
            assertTrue(plan.paidActions.none { it.target is ActionTarget.PromotionTargets })
            assertNull(plan.promotionRequest)
            assertEquals(BotPlanner.POLICY_VERSION, plan.botPolicyVersion)
            val human = state.planRhen.copy(paidActions = listOf(PlannedAction(ActionVerb.BRIDGE, "bridge_1", ActionTarget.HeroTarget(HeroId.ILSA))))
            val result = GameEngine.resolveTurn(state, human, plan)
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
            assertEquals(rank.stars, result.nextState.ilsa.hand.single { it.abilityId == CardAbilityId.ELO_INSPIRACAO }.members.size)
        }
    }

    @Test fun unsignalledAndFirstInitiativeWindowsStillAllowBridgePromotion() {
        for (state in listOf(fixture().copy(planRhen = HeroTurnPlan(HeroId.RHEN)), fixture(initiative = HeroId.ILSA))) {
            val plan = BotPlanner.plan(state, HeroId.ILSA)
            assertEquals(ActionTarget.PromotionTargets(listOf("bridge_1")), plan.paidActions.first().target)
            assertEquals(listOf("bridge_1"), plan.promotionRequest!!.targetPhysicalCardIds)
        }
    }

    @Test fun expiringUltimateOnlyExemptsOneEarlierWindowAndDoesNotAuthorizeReadingItsCommand() {
        val base = fixture()
        val state = base.copy(rhen = base.rhen.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 1, sparks = 6))
        val plan = BotPlanner.plan(state, HeroId.ILSA)
        assertEquals(ActionTarget.PromotionTargets(listOf("bridge_1")), plan.paidActions.first().target)
        // Ilsa first uses U, leaving two Rhen windows before a possible second-slot Elo.
        val bothReady = state.copy(ilsa = state.ilsa.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = 6))
        val later = BotPlanner.plan(bothReady, HeroId.ILSA)
        assertEquals(ActionVerb.ULTIMATE, later.paidActions.first().verb)
        assertTrue(later.paidActions.none { it.target is ActionTarget.PromotionTargets })
    }

    @Test fun otherPromotionTargetsRemainAvailableAndBronzeBuffIsUnaffected() {
        val base = fixture(CardRank.GOLD)
        val withPosture = base.copy(rhen = base.rhen.copy(hand = base.rhen.hand + stack(HeroId.RHEN, "posture", CardAbilityId.POSTURA_LEAO)))
        assertEquals(ActionTarget.PromotionTargets(listOf("posture_1")), BotPlanner.plan(withPosture, HeroId.ILSA).paidActions.first().target)
        val bronze = fixture(CardRank.BRONZE).copy(rhen = base.rhen.copy(hand = listOf(stack(HeroId.RHEN, "attack", CardAbilityId.IMPACTO_ALVORECER))))
        assertEquals(ActionTarget.HeroTarget(HeroId.RHEN), BotPlanner.plan(bronze, HeroId.ILSA).paidActions.first().target)
    }

    @Test fun noAlternativePassesWithoutExilingOrDiscardingEloAndRoundTripsMetadata() {
        val base = fixture(CardRank.GOLD)
        val state = base.copy(ilsa = base.ilsa.copy(hand = base.ilsa.hand.take(1)))
        val plan = BotPlanner.plan(state, HeroId.ILSA)
        assertTrue(plan.paidActions.all { it.verb == ActionVerb.PASS })
        val restored = Json.decodeFromString<HeroTurnPlan>(Json.encodeToString(plan))
        assertEquals(plan, restored)
        val old = Json.decodeFromString<HeroTurnPlan>("{\"heroId\":\"ILSA\",\"isConfirmed\":true}")
        assertNull(old.botPolicyVersion)
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), restored)
        assertTrue(result.nextState.ilsa.exilePile.isEmpty())
        assertEquals(setOf("elo_1", "elo_2", "elo_3"), result.nextState.ilsa.hand.single().members.map { it.id }.toSet())
    }

    @Test fun plansIgnoreHiddenCommandsNamesDrawOrderAndFutureRngAndNeverMutateState() {
        val base = fixture()
        val state = base.copy(rhen = base.rhen.copy(hand = base.rhen.hand + stack(HeroId.RHEN, "hidden-name", CardAbilityId.IMPACTO_ALVORECER)))
        val public = state.publicPartnerStateFor(HeroId.ILSA)
        val before = Json.encodeToString(state)
        val expected = BotPlanner.plan(state, HeroId.ILSA, public)
        val hidden = state.copy(planRhen = state.planRhen.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, "secret"),
            paidActions = listOf(PlannedAction(ActionVerb.PLAY, "secret"))),
            rhen = state.rhen.copy(hand = state.rhen.hand.map { card ->
                if (card.cardType == CardType.ATTACK) card.copy(abilityId = CardAbilityId.INVESTIDA_RUBRA,
                    members = card.members.map { it.copy(abilityId = CardAbilityId.INVESTIDA_RUBRA) }) else card
            }, drawPile = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetCatalogue.defaultRuleset).reversed()),
            rng = state.rng.copy(currentState = 312L, stepCount = 500L))
        assertEquals(expected, BotPlanner.plan(hidden, HeroId.ILSA, public))
        assertEquals(expected, BotPlanner.plan(state, HeroId.ILSA, public))
        assertEquals(before, Json.encodeToString(state))
    }
}
