package br.com.ressonancia.prototype

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.CombatPresentation
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ManualFusionPlanningTest {
    @get:Rule val temp = TemporaryFolder()

    private fun stack(id: String, ability: CardAbilityId, rank: CardRank = CardRank.BRONZE, hero: HeroId = HeroId.RHEN): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(ability, type, rank, listOf(PhysicalCard(id, hero, ability, type)))
    }

    private fun customCombat(rhenHand: List<HandStack>): CombatState {
        val base = GameEngine.setupCombat("fusion-test", "a1", 20261019L, listOf(EnemyKind.ECO_LOBO))
        return base.copy(
            rhen = base.rhen.copy(hand = rhenHand),
            planRhen = HeroTurnPlan(HeroId.RHEN),
            planIlsa = HeroTurnPlan(HeroId.ILSA, isConfirmed = true),
            activePlannerInDuo = HeroId.RHEN,
            awaitingPassDeviceScreen = false
        )
    }

    private fun vmWithCombat(combat: CombatState): RessonanciaViewModel {
        val repo = SaveRepository(temp.newFolder())
        val vm = RessonanciaViewModel(repo)
        vm.startReferenceScenario("BASIC", GameMode.LOCAL_DUO, HeroId.RHEN)
        vm.unlockDuoCombatPassScreen()
        vm.confirmActiveHeroPlan() // Ilsa passes
        vm.unlockDuoCombatPassScreen()
        val snap = (repo.load() as br.com.ressonancia.prototype.persistence.SaveLoadOutcome.Loaded).snapshot
        val adv = snap.adventure.copy(activeCombat = combat.copy(awaitingPassDeviceScreen = false))
        repo.saveAtomic(snap.copy(adventure = adv))
        val restored = RessonanciaViewModel(repo)
        restored.unlockDuoCombatPassScreen()
        return restored
    }

    @Test fun paidMoveMergeFollowedByPlayKeepsPaidMoveAndPlaysMergedRank() {
        val rhenHand = listOf(
            stack("p1", CardAbilityId.PONTE_FLAMEJANTE),
            stack("a1", CardAbilityId.CORTE_SOLAR),
            stack("b1", CardAbilityId.POSTURA_LEAO),
            stack("a2", CardAbilityId.CORTE_SOLAR),
            stack("b2", CardAbilityId.INVESTIDA_RUBRA),
            stack("p2", CardAbilityId.PONTE_FLAMEJANTE)
        )
        val combat = customCombat(rhenHand)
        val initialRhenCardIds = (
            combat.rhen.hand.flatMap { it.members } +
                combat.rhen.drawPile +
                combat.rhen.discardPile +
                combat.rhen.exilePile.map { it.physicalCard }
            ).map { it.id }.toSet()
        val vm = vmWithCombat(combat)
        val enemyId = combat.enemies.first().instanceId

        // Slot 1: PAID_MOVE a2 after a1 -> merges [a1, a2] with primaryPhysicalId = a1 (Silver)
        val moveRes = vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(ActionVerb.PAID_MOVE, "a2", ActionTarget.MoveDestination(MoveTarget.AfterAnchor("a1")))
        )
        assertTrue(moveRes.isValid)

        val afterMove = vm.uiState.value.activeCombat!!
        val previewAfterMove = GameEngine.preview(afterMove, afterMove.planRhen)
        val mergedStack = previewAfterMove.simulatedHandAfterPlan.first { it.containsPhysicalId("a1") }
        assertEquals(CardRank.SILVER, mergedStack.rank)
        assertEquals(listOf("a1", "a2"), mergedStack.members.map { it.id })

        // Assistance evaluates the merged stack for the next open slot (Slot 2), not overwriting Slot 1.
        val eval = PlanAssistanceRules.evaluateCardOptions(
            afterMove,
            HeroId.RHEN,
            afterMove.planRhen,
            mergedStack,
            replacePaidMoveSlot = false
        )
        assertEquals(CardRank.SILVER, eval.rank)
        assertEquals(1, eval.nextOpenPaidSlotIndex)
        assertTrue(eval.canPlay)

        // Playing the merged stack (primaryPhysicalId = "a1") must go to Slot 2, preserving Slot 1's PAID_MOVE!
        val playRes = vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(ActionVerb.PLAY, mergedStack.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        )
        assertTrue(playRes.isValid)

        val paid = vm.uiState.value.activeCombat!!.planRhen.normalizedPaidActions()
        assertEquals(ActionVerb.PAID_MOVE, paid[0].verb)
        assertEquals("a2", paid[0].originPhysicalCardId)
        assertEquals(ActionVerb.PLAY, paid[1].verb)
        assertEquals("a1", paid[1].originPhysicalCardId)
        assertEquals(ActionVerb.PASS, paid[2].verb)

        // Confirm and resolve: verify Silver damage is dealt and all 12 physical cards of Rhen remain accounted for.
        vm.confirmActiveHeroPlan()
        val res = vm.uiState.value.activeTurnResolutionModal!!
        val damage = res.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single()
        val silverDmg = RulesetCatalogue.cardDefinition(CardAbilityId.CORTE_SOLAR, RulesetCatalogue.configFor(combat))
            .spec(CardRank.SILVER).baseDamage
        assertTrue(damage.rawDamage >= silverDmg)

        val rhen = res.nextState.rhen
        val allRhenCards = rhen.hand.flatMap { it.members } + rhen.drawPile + rhen.discardPile + rhen.exilePile.map { it.physicalCard }
        assertEquals(initialRhenCardIds.size, allRhenCards.size)
        assertEquals(initialRhenCardIds, allRhenCards.map { it.id }.toSet())
    }

    @Test fun freeMovePlusPaidMoveChainToGoldAndPlayAtSlot2PreservesAllCards() {
        val rhenHand = listOf(
            stack("p1", CardAbilityId.PONTE_FLAMEJANTE),
            stack("a1", CardAbilityId.CORTE_SOLAR),
            stack("b1", CardAbilityId.POSTURA_LEAO),
            stack("a2", CardAbilityId.CORTE_SOLAR),
            stack("b2", CardAbilityId.INVESTIDA_RUBRA),
            stack("a3", CardAbilityId.CORTE_SOLAR)
        )
        val combat = customCombat(rhenHand)
        val initialRhenCardIds = (
            combat.rhen.hand.flatMap { it.members } +
                combat.rhen.drawPile +
                combat.rhen.discardPile +
                combat.rhen.exilePile.map { it.physicalCard }
            ).map { it.id }.toSet()
        val vm = vmWithCombat(combat)
        val enemyId = combat.enemies.first().instanceId

        // M: move a2 after a1 -> Silver [a1, a2]
        assertTrue(vm.setFreeMoveAction(MoveTarget.AfterAnchor("a1"), "a2").isValid)
        // Slot 1: PAID_MOVE a3 after a1 -> Gold [a1, a2, a3]
        assertTrue(vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(ActionVerb.PAID_MOVE, "a3", ActionTarget.MoveDestination(MoveTarget.AfterAnchor("a1")))
        ).isValid)

        val stateMid = vm.uiState.value.activeCombat!!
        val goldStack = GameEngine.preview(stateMid, stateMid.planRhen).simulatedHandAfterPlan.first { it.containsPhysicalId("a1") }
        assertEquals(CardRank.GOLD, goldStack.rank)
        assertEquals(3, goldStack.members.size)

        // Slot 2: PLAY Gold stack (origin = a1)
        assertTrue(vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(ActionVerb.PLAY, "a1", ActionTarget.EnemyTarget(enemyId))
        ).isValid)

        val paid = vm.uiState.value.activeCombat!!.planRhen.normalizedPaidActions()
        assertEquals(ActionVerb.PAID_MOVE, paid[0].verb)
        assertEquals(ActionVerb.PLAY, paid[1].verb)
        assertEquals("a1", paid[1].originPhysicalCardId)

        // Removing any physical member of the merged stack removes its actions cleanly.
        vm.removeCardFromPlan("a2")
        val afterRemove = vm.uiState.value.activeCombat!!.planRhen
        assertNull(afterRemove.freeMove)
        assertTrue(afterRemove.normalizedPaidActions().all { it.verb == ActionVerb.PASS })
    }

    @Test fun playbackProjectionDoesNotMisplaceOrDropCardsAfterMoveMerge() {
        val rhenHand = listOf(
            stack("p1", CardAbilityId.PONTE_FLAMEJANTE),
            stack("a1", CardAbilityId.CORTE_SOLAR),
            stack("b1", CardAbilityId.POSTURA_LEAO),
            stack("a2", CardAbilityId.CORTE_SOLAR),
            stack("b2", CardAbilityId.INVESTIDA_RUBRA),
            stack("p2", CardAbilityId.PONTE_FLAMEJANTE)
        )
        val combat = customCombat(rhenHand)
        val planRhen = HeroTurnPlan(
            HeroId.RHEN,
            freeMove = PlannedAction(ActionVerb.FREE_MOVE, "a2", ActionTarget.MoveDestination(MoveTarget.AfterAnchor("a1")))
        )
        val result = GameEngine.resolveTurn(combat, planRhen, HeroTurnPlan(HeroId.ILSA))
        val frames = CombatPresentation.frames(result)
        val moveIdx = frames.indexOfFirst {
            (it.event as? CombatDomainEvent.ActionExecuted)?.verb == ActionVerb.FREE_MOVE
        }
        val mergeIdx = frames.indexOfFirst {
            (it.event as? CombatDomainEvent.HandMerged)?.heroId == HeroId.RHEN
        }
        assertTrue(moveIdx >= 0)
        assertTrue(mergeIdx > moveIdx)

        // Frame moveIdx: card a2 slid right after a1 before merge
        val projectedAfterMove = CombatPresentation.stateAt(result, frames, moveIdx, impacted = true).rhen.hand
        assertEquals(listOf("p1", "a1", "a2", "b1", "b2", "p2"), projectedAfterMove.map { it.primaryPhysicalId })

        // Frame mergeIdx: [a1, a2] merged into Silver without dropping any card
        val projectedAfterMerge = CombatPresentation.stateAt(result, frames, mergeIdx, impacted = true).rhen.hand
        val merged = projectedAfterMerge.firstOrNull { it.containsPhysicalId("a1") }
        assertNotNull(merged)
        assertEquals(CardRank.SILVER, merged!!.rank)
        assertEquals(listOf("a1", "a2"), merged.members.map { it.id })
        assertEquals(5, projectedAfterMerge.size)
        // Card count matches before draw: p1, [a1,a2], b1, b2, p2
        assertEquals(listOf("p1", "a1", "b1", "b2", "p2"), projectedAfterMerge.map { it.primaryPhysicalId })
    }
}
