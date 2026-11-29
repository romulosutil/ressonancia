package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import org.junit.Assert.*
import org.junit.Test

class CombatTouchDragTest {
    private fun card(id: String) = HandStack(
        CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE,
        listOf(PhysicalCard(id, HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK))
    )

    @Test fun `drag tracks pointer but outside and cancelled gesture yield no command`() {
        val start = CombatCardDrag("a", Rect(10f, 10f, 50f, 70f), Offset(20f, 20f))
        val moved = start.copy(displacement = Offset(45f, 12f))
        assertEquals(Offset(65f, 32f), moved.pointerPosition)
        val hand = listOf(card("a"), card("b"))
        assertEquals(
            CombatDropDestination.Outside,
            findCombatDropDestination(
                moved.pointerPosition, "a", hand,
                mapOf("hand" to Rect(0f, 100f, 200f, 180f)), emptyMap()
            )
        )
    }

    @Test fun `hand drop identifies physical anchor and slot target`() {
        val hand = listOf(card("a"), card("b"), card("c"))
        val targets = mapOf(
            "hand" to Rect(0f, 100f, 300f, 200f),
            "slot:1" to Rect(100f, 0f, 170f, 60f)
        )
        val cards = mapOf(
            "a" to Rect(10f, 110f, 70f, 190f),
            "b" to Rect(100f, 110f, 160f, 190f),
            "c" to Rect(200f, 110f, 260f, 190f)
        )
        assertEquals(
            CombatDropDestination.Hand(MoveTarget.AfterAnchor("b")),
            findCombatDropDestination(Offset(180f, 150f), "a", hand, targets, cards)
        )
        assertEquals(
            CombatDropDestination.Slot(1),
            findCombatDropDestination(Offset(120f, 30f), "a", hand, targets, cards)
        )
    }

    @Test fun `drop choices come only from core legal movement options`() {
        val combat = GameEngine.setupCombat("drag", "a1", 20261020L, listOf(EnemyKind.ECO_LOBO))
        val hero = combat.rhen
        val plan = combat.planRhen
        val stack = hero.hand.firstOrNull { candidate ->
            PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, plan, candidate).moveDestinations.isNotEmpty()
        } ?: error("Fixture has no movable card")
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, plan, stack)
        val legal = options.moveDestinations.first().moveTarget
        val choices = legalCombatDragChoices(stack, options, CombatDropDestination.Hand(legal), plan, HeroId.RHEN)
        assertTrue(choices.isNotEmpty())
        assertEquals(options.canFreeMove, choices.any {
            (it.command as? CombatDragCommand.Plan)?.action?.verb == ActionVerb.FREE_MOVE
        })
        assertEquals(options.canPaidMove, choices.any {
            (it.command as? CombatDragCommand.Plan)?.action?.verb == ActionVerb.PAID_MOVE
        })
        assertTrue(legalCombatDragChoices(
            stack, options, CombatDropDestination.Hand(MoveTarget.AfterAnchor("missing")), plan, HeroId.RHEN
        ).isEmpty())
    }

    @Test fun `slot drop preserves physical source and exact paid slot`() {
        val combat = GameEngine.setupCombat("drag-slot", "a1", 20261020L, listOf(EnemyKind.ECO_LOBO))
        val hero = combat.rhen
        val plan = combat.planRhen
        val candidate = hero.hand.map { it to PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, plan, it) }
            .first { (_, options) -> options.canPaidMove && options.moveDestinations.isNotEmpty() }
        val (stack, options) = candidate
        val choices = legalCombatDragChoices(stack, options, CombatDropDestination.Slot(2), plan, HeroId.RHEN)
        val paidMoves = choices.mapNotNull { it.command as? CombatDragCommand.Plan }
            .filter { it.action.verb == ActionVerb.PAID_MOVE }
        assertTrue(paidMoves.isNotEmpty())
        assertTrue(paidMoves.all { it.slotIndex == 2 && it.action.originPhysicalCardId == stack.primaryPhysicalId })
        assertTrue(paidMoves.all { action ->
            options.moveDestinations.any { it.moveTarget == (action.action.target as? ActionTarget.MoveDestination)?.moveTarget }
        })
    }

    @Test fun `mixed owner discard presents one route per physical owner`() {
        val motion = CardMotion(
            physicalCardIds = listOf("rhen-card", "ilsa-card"),
            from = CardMotionEndpoint(CardMotionZone.ACTION_SLOT, HeroId.ILSA, slotLabel = "1"),
            to = CardMotionEndpoint(CardMotionZone.DISCARD_PILE),
            destinationOwnerByPhysicalCardId = mapOf(
                "rhen-card" to HeroId.RHEN,
                "ilsa-card" to HeroId.ILSA
            )
        )
        val branches = motion.presentationBranches()
        assertEquals(2, branches.size)
        assertEquals(mapOf("rhen-card" to HeroId.RHEN, "ilsa-card" to HeroId.ILSA),
            branches.associate { it.physicalCardIds.single() to it.to.heroId })
    }

    @Test fun `second action with two enemies keeps its action number while requesting target`() {
        val combat = GameEngine.setupCombat("two-wolves", "a1", 20261020L,
            listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val stack = combat.rhen.hand.first { it.cardType == CardType.ATTACK }
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, combat.planRhen, stack)
        val destination = CombatDropDestination.Slot(1)
        val choices = directCombatDragChoices(
            legalCombatDragChoices(stack, options, destination, combat.planRhen, HeroId.RHEN), destination)
        assertEquals(CombatDragCommand.ChooseTarget(1), choices.single().command)
        assertEquals(2, options.enemyTargetPreviews.size)
        assertTrue(combat.planRhen.normalizedPaidActions().all { it.verb == ActionVerb.PASS })
    }

    @Test fun `promotion reader retains explicitly selected second action`() {
        val original = GameEngine.setupCombat("elo-slot", "a1", 20261020L, listOf(EnemyKind.KAEL))
        val elo = HandStack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.SILVER,
            listOf(PhysicalCard("elo-slot-2", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)))
        val attack = card("promotion-target")
        val combat = original.updateHero(HeroId.ILSA) { it.copy(hand = listOf(elo)) }
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(attack)) }
        val options = PlanAssistanceRules.evaluateCardOptions(combat, HeroId.ILSA, combat.planIlsa, elo)
        val destination = CombatDropDestination.Slot(1)
        val choice = directCombatDragChoices(
            legalCombatDragChoices(elo, options, destination, combat.planIlsa, HeroId.ILSA), destination).single()
        assertEquals(CombatDragCommand.OpenDetails(1), choice.command)
    }
    @Test fun `overlapping enemies resolve to the sprite painted on top, whatever the map order`() {
        val combat = GameEngine.setupCombat("overlap", "a1", 20261020L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val front = combat.enemies[0].instanceId // even slot: front ground row, painted last
        val rear = combat.enemies[1].instanceId
        assertEquals(listOf(rear, front), enemyPaintOrder(combat.enemies))
        val hand = listOf(card("a"))
        val frontBox = Rect(0f, 0f, 142f, 100f)
        val rearBox = Rect(58f, 0f, 200f, 100f)
        val order = enemyPaintOrder(combat.enemies)
        // Pointer in the crossing strip, closer to the rear sprite's centre: paint order still wins.
        val pointer = Offset(120f, 50f)
        for (bounds in listOf(
            linkedMapOf("enemy:$front" to frontBox, "enemy:$rear" to rearBox),
            linkedMapOf("enemy:$rear" to rearBox, "enemy:$front" to frontBox)
        )) {
            assertEquals(CombatDropDestination.Enemy(front),
                findCombatDropDestination(pointer, "a", hand, bounds, emptyMap(), order))
        }
        // Outside the strip each enemy is still reachable.
        val bounds = mapOf("enemy:$front" to frontBox, "enemy:$rear" to rearBox)
        assertEquals(CombatDropDestination.Enemy(front), findCombatDropDestination(Offset(20f, 50f), "a", hand, bounds, emptyMap(), order))
        assertEquals(CombatDropDestination.Enemy(rear), findCombatDropDestination(Offset(190f, 50f), "a", hand, bounds, emptyMap(), order))
    }

    @Test fun `overlapping enemies without draw order fall back to the nearest centre`() {
        val hand = listOf(card("a"))
        val bounds = linkedMapOf("enemy:left" to Rect(0f, 0f, 142f, 100f), "enemy:right" to Rect(58f, 0f, 200f, 100f))
        assertEquals(CombatDropDestination.Enemy("left"), findCombatDropDestination(Offset(80f, 50f), "a", hand, bounds, emptyMap()))
        assertEquals(CombatDropDestination.Enemy("right"), findCombatDropDestination(Offset(120f, 50f), "a", hand, bounds, emptyMap()))
    }

    @Test fun `hit slop and magnetic arena snap capture single target while outside still cancels`() {
        val hand = listOf(card("a"))
        val enemyRect = Rect(120f, 60f, 220f, 200f)
        val arena = Rect(0f, 0f, 360f, 360f)
        val targets = mapOf("enemy:e1" to enemyRect, "hand" to Rect(0f, 400f, 360f, 560f))
        val valid = setOf<CombatDropDestination>(CombatDropDestination.Enemy("e1"))

        // Within hitSlopPx (e.g. 24px outside enemy box): snaps to e1.
        assertEquals(
            CombatDropDestination.Enemy("e1"),
            findCombatDropDestination(Offset(105f, 120f), "a", hand, targets, emptyMap(), hitSlopPx = 28f, validDestinations = valid)
        )
        // Anywhere inside the arena when there is a single valid combat target: magnetic capture.
        assertEquals(
            CombatDropDestination.Enemy("e1"),
            findCombatDropDestination(Offset(20f, 300f), "a", hand, targets, emptyMap(), hitSlopPx = 28f, arenaBounds = arena, validDestinations = valid)
        )
        // Outside arena and outside hand: still cancels cleanly.
        assertEquals(
            CombatDropDestination.Outside,
            findCombatDropDestination(Offset(-40f, 450f), "a", hand, targets, emptyMap(), hitSlopPx = 28f, arenaBounds = arena, validDestinations = valid)
        )
    }

    @Test fun `magnetic arena chooses nearest horizontal enemy lane when two targets exist`() {
        val hand = listOf(card("a"))
        val arena = Rect(0f, 0f, 360f, 360f)
        val targets = mapOf(
            "enemy:e1" to Rect(20f, 60f, 140f, 200f),
            "enemy:e2" to Rect(220f, 60f, 340f, 200f)
        )
        val valid = setOf<CombatDropDestination>(CombatDropDestination.Enemy("e1"), CombatDropDestination.Enemy("e2"))
        assertEquals(
            CombatDropDestination.Enemy("e1"),
            findCombatDropDestination(Offset(60f, 320f), "a", hand, targets, emptyMap(), arenaBounds = arena, validDestinations = valid)
        )
        assertEquals(
            CombatDropDestination.Enemy("e2"),
            findCombatDropDestination(Offset(290f, 320f), "a", hand, targets, emptyMap(), arenaBounds = arena, validDestinations = valid)
        )
    }
}
