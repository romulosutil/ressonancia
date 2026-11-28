package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class BotCoordinationTest {
    private fun card(hero: HeroId, id: String, ability: CardAbilityId, rank: CardRank = CardRank.BRONZE,
                     inspired: Boolean = false): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(ability, type, rank, (1..rank.stars).map {
            PhysicalCard("${id}_$it", hero, ability, type)
        }, inspired = inspired)
    }

    private val bridge = CardAbilityId.PONTE_FLAMEJANTE
    private val attack = CardAbilityId.IMPACTO_ALVORECER
    private val elo = CardAbilityId.ELO_INSPIRACAO
    private val prison = CardAbilityId.PRISAO_CRISTAL

    private fun state(rhen: List<HandStack>, ilsa: List<HandStack>, initiative: HeroId): CombatState {
        val base = GameEngine.setupCombat("coord", "a1", 42L, listOf(EnemyKind.KAEL))
        return base.copy(initiative = initiative,
            rhen = base.rhen.copy(hand = rhen, drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = ilsa, drawPile = emptyList(), discardPile = emptyList()),
            enemies = base.enemies.map { it.copy(currentIntention = EnemyIntention("wait", "Espera")) })
    }

    @Test fun incomingUnsignalledBridgeNeverInvalidatesTheReceiversPlannedOrigin() {
        for (receiver in HeroId.entries) for (sendSlot in 0..2) {
            val sender = receiver.partner()
            val r = card(HeroId.RHEN, "r", bridge)
            val i = card(HeroId.ILSA, "i", bridge)
            val start = state(listOf(r), listOf(i), sender)
            val before = Json.encodeToString(start)
            val bot = BotPlanner.plan(start, receiver)
            val incoming = HeroTurnPlan(sender, paidActions = List(3) { slot ->
                if (slot == sendSlot) PlannedAction(ActionVerb.BRIDGE,
                    start.hero(sender).hand.single().primaryPhysicalId, ActionTarget.HeroTarget(receiver))
                else PlannedAction.pass()
            })
            val result = GameEngine.resolveTurn(start,
                if (receiver == HeroId.RHEN) bot else incoming,
                if (receiver == HeroId.ILSA) bot else incoming)
            assertTrue("$receiver slot $sendSlot", result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
            val received = result.nextState.hero(receiver).hand.single()
            assertEquals(setOf(HeroId.RHEN, HeroId.ILSA), received.members.map { it.owner }.toSet())
            assertEquals(setOf("r_1", "i_1"), received.members.map { it.id }.toSet())
            assertEquals(before, Json.encodeToString(start))
        }
    }

    @Test fun ownPlayExposesABridgeThatMustBeReservedBeforeTheNextPartnerWindow() {
        val start = state(listOf(card(HeroId.RHEN, "a", attack, CardRank.GOLD), card(HeroId.RHEN, "r", bridge)), listOf(
            card(HeroId.ILSA, "p", prison, CardRank.SILVER), card(HeroId.ILSA, "i", bridge)), HeroId.ILSA)
        val bot = BotPlanner.plan(start, HeroId.ILSA)
        assertEquals("p_1", bot.paidActions.first().originPhysicalCardId)
        val incoming = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.BRIDGE, "r_1", ActionTarget.HeroTarget(HeroId.ILSA))))
        val result = GameEngine.resolveTurn(start, incoming, bot)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().single().mergedWithReceiverBridge)
    }

    @Test fun noPossibleIncomingMergeStillAllowsBridgeDamage() {
        val base = state(listOf(card(HeroId.RHEN, "r", attack)), listOf(card(HeroId.ILSA, "i", bridge)), HeroId.RHEN)
        assertEquals(ActionVerb.PLAY, BotPlanner.plan(base, HeroId.ILSA).paidActions.first().verb)
        for (partner in listOf(card(HeroId.RHEN, "r", bridge, CardRank.GOLD),
            card(HeroId.RHEN, "r", bridge, inspired = true))) {
            val start = base.copy(rhen = base.rhen.copy(hand = listOf(partner)))
            assertTrue(BotPlanner.plan(start, HeroId.ILSA).paidActions.any { it.originPhysicalCardId == "i_1" })
        }
    }

    @Test fun promotionUsesTheFirstWindowBeforeControlConsumesThatWindow() {
        val base = state(listOf(card(HeroId.RHEN, "a", attack)), listOf(
            card(HeroId.ILSA, "e", elo, CardRank.SILVER), card(HeroId.ILSA, "p", prison, CardRank.SILVER)), HeroId.ILSA)
        // An announced attack gives the old bot a reason to freeze before promoting.
        val normal = GameEngine.setupCombat("intent", "a1", 42L, listOf(EnemyKind.KAEL))
        val start = base.copy(enemies = normal.enemies)
        val bot = BotPlanner.plan(start, HeroId.ILSA)
        assertEquals("e_1", bot.paidActions.first().originPhysicalCardId)
        val human = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, "a_1", ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val result = GameEngine.resolveTurn(start, human, bot)
        assertEquals(1, result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().any {
            it.originPhysicalCardId == "a_1" && it.resolvedRank == CardRank.SILVER
        })
    }

    @Test fun ownBridgeTransferCannotBecomeALaterEloTarget() {
            val base = state(listOf(card(HeroId.RHEN, "r", bridge)), listOf(
                card(HeroId.ILSA, "e1", elo), card(HeroId.ILSA, "i", bridge),
                card(HeroId.ILSA, "e2", elo)), HeroId.ILSA)
            val start = base.copy(ilsa = base.ilsa.copy(hasSootCurrentTurn = true))
            val bot = BotPlanner.plan(start, HeroId.ILSA)
            assertEquals(ActionVerb.BRIDGE, bot.paidActions.first().verb)
            val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), bot)
            assertEquals(1, result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().size)
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
            assertTrue(result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().isEmpty())
    }

    @Test fun publicFreeMoveFusionRiskUsesAStablePromotionTargetInsteadOfIncompatibleAttack() {
        val start = state(listOf(card(HeroId.RHEN, "a", attack),
            card(HeroId.RHEN, "s", CardAbilityId.POSTURA_LEAO), card(HeroId.RHEN, "b", attack)),
            listOf(card(HeroId.ILSA, "e", elo, CardRank.SILVER)), HeroId.ILSA)
        val bot = BotPlanner.plan(start, HeroId.ILSA)
        assertEquals(ActionTarget.PromotionTargets(listOf("s_1")), bot.paidActions.first().target)
        val human = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE, "b_1",
            ActionTarget.MoveDestination(MoveTarget.ToStart)))
        val result = GameEngine.resolveTurn(start, human, bot)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertEquals("s_1", result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().single().targetPhysicalCardId)
    }

    @Test fun ownSendCannotPromoteAnotherBridgeThatMayHaveJoinedTheReceivingEdge() {
        val base = state(listOf(card(HeroId.RHEN, "r1", bridge),
            card(HeroId.RHEN, "s", CardAbilityId.POSTURA_LEAO, CardRank.GOLD), card(HeroId.RHEN, "r2", bridge)),
            listOf(card(HeroId.ILSA, "e1", elo), card(HeroId.ILSA, "i", bridge, CardRank.SILVER),
                card(HeroId.ILSA, "e2", elo)), HeroId.RHEN)
        val start = base.copy(ilsa = base.ilsa.copy(hasSootCurrentTurn = true))
        val bot = BotPlanner.plan(start, HeroId.ILSA)
        assertEquals(ActionVerb.BRIDGE, bot.paidActions.first().verb)
        assertTrue(bot.paidActions.none { it.target is ActionTarget.PromotionTargets })
        val human = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE,
            "r2_1", ActionTarget.MoveDestination(MoveTarget.ToStart)))
        val result = GameEngine.resolveTurn(start, human, bot)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().single().mergedWithReceiverBridge)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
    }

    @Test fun goldEloSkipsAttackStacksThatCouldBecomeGoldBeforePromotion() {
        val start = state(listOf(card(HeroId.RHEN, "a", attack, CardRank.SILVER),
            card(HeroId.RHEN, "s", CardAbilityId.POSTURA_LEAO), card(HeroId.RHEN, "b", attack)),
            listOf(card(HeroId.ILSA, "e", elo, CardRank.GOLD)), HeroId.ILSA)
        val bot = BotPlanner.plan(start, HeroId.ILSA)
        assertEquals(ActionTarget.PromotionTargets(listOf("s_1")), bot.paidActions.first().target)
        val human = HeroTurnPlan(HeroId.RHEN, freeMove = PlannedAction(ActionVerb.FREE_MOVE, "b_1",
            ActionTarget.MoveDestination(MoveTarget.ToStart)))
        val result = GameEngine.resolveTurn(start, human, bot)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().isEmpty())
        assertEquals(setOf("e_1", "e_2", "e_3"), result.nextState.ilsa.exilePile.map { it.physicalCard.id }.toSet())
    }

    @Test fun secretPartnerPlayCanStillInvalidatePromotionWithoutRetargeting() {
        val start = state(listOf(card(HeroId.RHEN, "a", attack)),
            listOf(card(HeroId.ILSA, "e", elo, CardRank.SILVER)), HeroId.RHEN)
        val bot = BotPlanner.plan(start, HeroId.ILSA)
        val human = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, "a_1", ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val public = start.publicPartnerStateFor(HeroId.ILSA)
        val hidden = start.copy(planRhen = human.copy(isConfirmed = true),
            rhen = start.rhen.copy(drawPile = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetCatalogue.defaultRuleset).reversed()),
            rng = start.rng.copy(currentState = 123L, stepCount = 90L))
        assertEquals(bot, BotPlanner.plan(hidden, HeroId.ILSA, public))
        val result = GameEngine.resolveTurn(start, human, bot)
        assertEquals(ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND,
            result.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().single().reason)
        assertTrue(result.events.filterIsInstance<CombatDomainEvent.CardPromoted>().isEmpty())
    }
}
