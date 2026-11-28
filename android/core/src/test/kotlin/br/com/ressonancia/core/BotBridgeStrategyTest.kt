package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class BotBridgeStrategyTest {
    private val bridge = CardAbilityId.PONTE_FLAMEJANTE
    private val attack = CardAbilityId.CORTE_SOLAR
    private val posture = CardAbilityId.POSTURA_LEAO
    private val veil = CardAbilityId.VEU_ESPELHADO

    private fun hand(hero: HeroId, vararg abilities: CardAbilityId): List<HandStack> = abilities.mapIndexed { index, ability ->
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        HandStack(ability, type, CardRank.BRONZE, listOf(PhysicalCard("${hero}_${index}_$ability", hero, ability, type)))
    }

    private fun state(rhen: List<HandStack>, ilsa: List<HandStack>, initiative: HeroId = HeroId.ILSA): CombatState {
        val base = GameEngine.setupCombat("bridge", "a1", 42L, listOf(EnemyKind.KAEL))
        return base.copy(initiative = initiative,
            rhen = base.rhen.copy(hand = rhen, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = ilsa, drawPile = emptyList(), discardPile = emptyList()),
            enemies = listOf(base.enemies.single().copy(currentIntention = EnemyIntention("wait", "Espera"))),
            planRhen = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.BRIDGE)),
            planIlsa = HeroTurnPlan(HeroId.ILSA, pings = listOf(PingType.BRIDGE)))
    }

    @Test fun bothSignalsChooseOneSenderAndKeepPhysicalOwnershipAndTheSharedSpark() {
        for (initiative in HeroId.entries) {
            val start = state(hand(HeroId.RHEN, bridge), hand(HeroId.ILSA, bridge), initiative)
            val plans = HeroId.entries.associateWith { BotPlanner.plan(start, it) }
            assertEquals(1, plans.values.sumOf { plan -> plan.paidActions.count { it.verb == ActionVerb.BRIDGE } })
            assertTrue(plans.getValue(initiative).paidActions.any { it.verb == ActionVerb.BRIDGE })
            val receiver = initiative.partner()
            assertTrue(plans.getValue(receiver).paidActions.none { it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE })
            assertTrue("Receiving alone must not announce an outgoing send", PingType.BRIDGE !in plans.getValue(receiver).pings)
            val result = GameEngine.resolveTurn(start, plans.getValue(HeroId.RHEN), plans.getValue(HeroId.ILSA))
            assertEquals(1, result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().count { it.mergedWithReceiverBridge })
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
            val fusionSparks = result.events.filterIsInstance<CombatDomainEvent.SparkGained>().filter { it.sourcePt.startsWith("Fusão de Ponte") }
            assertEquals(setOf(HeroId.RHEN, HeroId.ILSA), fusionSparks.map { it.heroId }.toSet())
            val received = result.nextState.hero(receiver).hand.single { it.cardType == CardType.BRIDGE }
            assertEquals(setOf(HeroId.RHEN, HeroId.ILSA), received.members.map { it.owner }.toSet())
            assertEquals(2, received.members.size)
        }
    }

    @Test fun rhenCanFuseForHisOwnSparkAndReceiveBridgeInTheSameTurn() {
        val start = state(hand(HeroId.RHEN, bridge, attack, posture, attack), hand(HeroId.ILSA, bridge))
        val rhen = BotPlanner.plan(start, HeroId.RHEN)
        val ilsa = BotPlanner.plan(start, HeroId.ILSA)
        assertNotNull(rhen.freeMove)
        val rhenBridgeId = start.rhen.hand.first().primaryPhysicalId
        assertTrue(rhen.paidActions.none { it.originPhysicalCardId == rhenBridgeId })
        val result = GameEngine.resolveTurn(start, rhen, ilsa)
        val gains = result.events.filterIsInstance<CombatDomainEvent.SparkGained>().filter { it.heroId == HeroId.RHEN }
        assertEquals(2, gains.size)
        assertTrue(gains.any { it.sourcePt == "Fusão por movimento" })
        assertTrue(gains.any { it.sourcePt == "Fusão de Ponte recebida" })
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
    }

    @Test fun impossibleOrFalseSignalDoesNotReplaceRhensUsefulMoveOrReserveHisOnlyDamageCard() {
        val own = hand(HeroId.RHEN, attack, posture, attack, bridge)
        val partner = hand(HeroId.ILSA, veil)
        val withSignal = state(own, partner)
        val withoutSignal = withSignal.copy(planIlsa = HeroTurnPlan(HeroId.ILSA))
        assertEquals(BotPlanner.plan(withoutSignal, HeroId.RHEN), BotPlanner.plan(withSignal, HeroId.RHEN))
        val onlyBridge = state(hand(HeroId.RHEN, bridge), partner)
        assertTrue(BotPlanner.plan(onlyBridge, HeroId.RHEN).paidActions.any { it.verb == ActionVerb.PLAY })
    }

    @Test fun goldInspiredTransitAndFallenPartnerAreNotPromisesOfAnEligibleSend() {
        val partner = hand(HeroId.ILSA, bridge).single()
        for (invalid in listOf(partner.copy(rank = CardRank.GOLD), partner.copy(inspired = true), partner.copy(inTransit = true))) {
            val start = state(hand(HeroId.RHEN, bridge), listOf(invalid))
            val plan = BotPlanner.plan(start, HeroId.RHEN)
            assertTrue(plan.paidActions.any { it.verb == ActionVerb.PLAY })
            assertTrue(plan.paidActions.none { it.verb == ActionVerb.BRIDGE })
        }
        val base = state(hand(HeroId.RHEN, bridge), listOf(partner))
        val fallen = base.copy(ilsa = base.ilsa.copy(hp = 0))
        assertTrue(BotPlanner.plan(fallen, HeroId.RHEN).paidActions.any { it.verb == ActionVerb.PLAY })
    }

    @Test fun ilsaPreparesAReceivingEdgeForRhenWhenHeStillNeedsSparks() {
        val base = state(hand(HeroId.RHEN, bridge), hand(HeroId.ILSA, veil, bridge), HeroId.RHEN)
        val start = base.copy(planRhen = base.planRhen.copy(isConfirmed = true))
        val plan = BotPlanner.plan(start, HeroId.ILSA)
        assertEquals(start.ilsa.hand[1].primaryPhysicalId, plan.freeMove!!.originPhysicalCardId)
        assertEquals(ActionTarget.MoveDestination(MoveTarget.ToStart), plan.freeMove!!.target)
        assertTrue(plan.paidActions.none { it.originPhysicalCardId == start.ilsa.hand[1].primaryPhysicalId })
    }

    @Test fun readyUltimatesOutrankBridgeAndDoNotSpendActionsOnRefusedSparks() {
        val base = state(hand(HeroId.RHEN, bridge), hand(HeroId.ILSA, bridge))
        val start = base.copy(rhen = base.rhen.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = 6),
            ilsa = base.ilsa.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = 6))
        for (hero in HeroId.entries) {
            val plan = BotPlanner.plan(start, hero)
            assertEquals(ActionVerb.ULTIMATE, plan.paidActions.first().verb)
            assertTrue(plan.paidActions.none { it.verb == ActionVerb.BRIDGE || it.verb == ActionVerb.PAID_MOVE })
        }
    }

    @Test fun planIsDeterministicAndDoesNotUseSecretPlanFutureDeckOrRng() {
        val start = state(hand(HeroId.RHEN, bridge, attack, posture, attack), hand(HeroId.ILSA, bridge))
        val public = start.publicPartnerStateFor(HeroId.RHEN)
        val before = Json.encodeToString(start)
        val expected = BotPlanner.plan(start, HeroId.RHEN, public)
        val hiddenChanged = start.copy(planIlsa = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, "secret", ActionTarget.EnemyTarget("secret"))), isConfirmed = true),
            ilsa = start.ilsa.copy(drawPile = RulesetCatalogue.buildInitialDeckFor(HeroId.ILSA, RulesetCatalogue.defaultRuleset).reversed()),
            rng = start.rng.copy(currentState = 17L, stepCount = 500L))
        assertEquals(expected, BotPlanner.plan(hiddenChanged, HeroId.RHEN, public))
        assertEquals(expected, BotPlanner.plan(start, HeroId.RHEN, public))
        assertEquals(before, Json.encodeToString(start))
    }
}
