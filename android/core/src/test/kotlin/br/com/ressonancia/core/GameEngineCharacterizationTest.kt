package br.com.ressonancia.core

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HandAndMergeRules
import br.com.ressonancia.core.rules.PlanAssistanceRules
import org.junit.Assert.*
import org.junit.Test

/** Fixed fixtures for the public engine contract while its internals are extracted. */
class GameEngineCharacterizationTest {
    private fun rhenCard(id: String, ability: CardAbilityId, type: CardType) =
        PhysicalCard(id, HeroId.RHEN, ability, type)

    @Test
    fun attackPreviewAndResolutionKeepExactStateEventOrderCardIdAndRng() {
        val card = rhenCard("rhen_corte_fixed", CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val stack = HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(card))
        val setup = GameEngine.setupCombat("fixed_attack", "attempt_1", 71021L, listOf(EnemyKind.ECO_LOBO))
        val enemy = setup.enemies.single().copy(hp = 16, guard = 5, scorchStacks = 1, hasShatter = true)
        val state = setup.copy(enemies = listOf(enemy))
            .updateHero(HeroId.RHEN) {
                it.copy(
                    hand = listOf(stack), drawPile = emptyList(), discardPile = emptyList(),
                    careerSparksGained = 4, nextAttackBonusFixed = 3, weakenAmount = 2
                )
            }
            .updateHero(HeroId.ILSA) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()) }
        val action = PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(enemy.instanceId))
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(action, PlannedAction.pass(), PlannedAction.pass()))
        val ilsaPlan = HeroTurnPlan(HeroId.ILSA)

        val snapshotBeforePreview = state.copy()
        val directHit = GameEngine.previewCardHitAgainstEnemy(state, HeroId.RHEN, stack, enemy)!!
        val planPreview = GameEngine.preview(state, rhenPlan)
        assertEquals(23, directHit.rawDamage) // floor((10 + 3) * 1.80)
        assertEquals(21, directHit.receivedDamage) // weaken 2
        assertEquals(5, directHit.absorbedByGuard)
        assertEquals(16, directHit.hpLost)
        assertEquals(
            listOf("Base 10", "Elo +3", "Brasa +20%", "Chamuscar +10%", "Estilhaçar +50%"),
            directHit.breakdownPt
        )
        assertEquals(21, planPreview.actionPreviews.first().predictedDamage)
        assertEquals(setup.rng, state.rng)
        assertEquals(snapshotBeforePreview, state)

        val result = GameEngine.resolveTurn(state, rhenPlan, ilsaPlan, "fixed_attack_result")
        val expectedState = state.copy(
            phase = CombatPhase.VICTORY,
            rhen = state.rhen.copy(
                hand = emptyList(), discardPile = listOf(card), nextAttackBonusFixed = 0
            ),
            enemies = listOf(enemy.copy(hp = 0, guard = 0, hasShatter = false)),
            planRhen = rhenPlan.copy(isConfirmed = true),
            planIlsa = ilsaPlan.copy(isConfirmed = true),
            lastTurnResultId = "fixed_attack_result",
            confirmedCommandIds = setOf("fixed_attack_result")
        )
        assertEquals(expectedState, result.nextState)
        assertEquals(state.rng, result.nextState.rng)
        assertEquals(
            listOf(
                CombatDomainEvent.ActionExecuted::class,
                CombatDomainEvent.DamageDealtToEnemy::class,
                CombatDomainEvent.EnemyDefeated::class,
                CombatDomainEvent.CombatEnded::class,
                CombatDomainEvent.PlayedStackDiscarded::class
            ),
            result.events.map { it::class }
        )
        val actionEvent = result.events[0] as CombatDomainEvent.ActionExecuted
        val damageEvent = result.events[1] as CombatDomainEvent.DamageDealtToEnemy
        assertEquals(card.id, actionEvent.originPhysicalCardId)
        assertEquals(
            CardMotion(listOf(card.id),
                CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 0),
                CardMotionEndpoint(CardMotionZone.ACTION_SLOT, HeroId.RHEN, slotLabel = "1")),
            actionEvent.cardMotion
        )
        assertEquals(actionEvent.cardMotion, result.causeAndEffectSteps.first().cardMotion)
        val playedDiscard = result.events.last() as CombatDomainEvent.PlayedStackDiscarded
        assertEquals(listOf(card.id), playedDiscard.cardMotion.physicalCardIds)
        assertEquals(CardMotionEndpoint(CardMotionZone.ACTION_SLOT, HeroId.RHEN, slotLabel = "1"), playedDiscard.cardMotion.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.DISCARD_PILE, HeroId.RHEN), playedDiscard.cardMotion.to)
        assertEquals(mapOf(card.id to HeroId.RHEN), playedDiscard.cardMotion.destinationOwnerByPhysicalCardId)
        val discardStep = result.causeAndEffectSteps.first { it.cardMotion == playedDiscard.cardMotion }
        assertTrue(result.causeAndEffectSteps.first().stepIndex < discardStep.stepIndex)
        assertTrue(discardStep.stepIndex < result.causeAndEffectSteps.first { it.causeTitlePt.startsWith("Vitória") }.stepIndex)
        assertEquals(21, damageEvent.receivedDamage)
        assertEquals(16, damageEvent.hpLost)
        assertEquals(listOf(card.id), result.causeAndEffectSteps.first().physicalCardIds)
        assertEquals(HeroId.RHEN, result.nextState.rhen.discardPile.single().owner)
    }

    @Test
    fun weakenedUltimatePreviewMatchesConfirmedDamageWithoutChangingRng() {
        val setup = GameEngine.setupCombat("fixed_ultimate", "attempt_1", 81024L, listOf(EnemyKind.KAEL))
        val enemy = setup.enemies.single().copy(guard = 0, scorchStacks = 1)
        val state = setup.copy(enemies = listOf(enemy))
            .updateHero(HeroId.RHEN) {
                it.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2, sparks = 6, weakenAmount = 6)
            }
        val action = PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(enemy.instanceId))
        val rhenPlan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(action, PlannedAction.pass(), PlannedAction.pass()))
        val snapshotBeforePreview = state.copy()
        val preview = GameEngine.preview(state, rhenPlan)
        assertEquals(snapshotBeforePreview, state)
        val result = GameEngine.resolveTurn(state, rhenPlan, HeroTurnPlan(HeroId.ILSA), "fixed_ultimate_result")
        val hit = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first {
            it.sourceHeroId == HeroId.RHEN
        }

        assertEquals(60, hit.receivedDamage) // floor(60 * 1.10) - weaken 6
        assertEquals(hit.receivedDamage, preview.actionPreviews.first().predictedDamage)
        assertEquals(state.rng, setup.rng)
        val ultimateStep = result.causeAndEffectSteps.first { it.slotLabel == "1" && it.actorHeroId == HeroId.RHEN }
        assertEquals(CardMovementAnimationKind.NONE, ultimateStep.cardMovementKind)
        assertTrue(ultimateStep.physicalCardIds.isEmpty())
    }

    @Test
    fun bridgeMayBeSentFromAnyOwnHandPositionAndKeepsPhysicalIdentityAfterMovingToEdge() {
        val attackCard = rhenCard("rhen_corte_edge", CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val bridgeCard = rhenCard("rhen_ponte_edge", CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val attack = HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(attackCard))
        val bridge = HandStack(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.BRONZE, listOf(bridgeCard))
        val state = GameEngine.setupCombat("bridge_edge", "attempt_1", 92031L, listOf(EnemyKind.ECO_LOBO))
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(attack, bridge)) }
        val send = PlannedAction(ActionVerb.BRIDGE, bridgeCard.id, ActionTarget.HeroTarget(HeroId.ILSA))
        val initialPlan = HeroTurnPlan(HeroId.RHEN)

        // GDD §6.5 specifies the receiver's first position, not a required sender position.
        assertTrue(PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, initialPlan, bridge).canSendBridge)
        assertTrue(GameEngine.validatePlannedAction(state, HeroId.RHEN, initialPlan, 0, send).isValid)

        val movedPlan = initialPlan.copy(
            freeMove = PlannedAction(
                ActionVerb.FREE_MOVE,
                bridgeCard.id,
                ActionTarget.MoveDestination(MoveTarget.ToStart)
            )
        )
        val movedPreview = GameEngine.preview(state, movedPlan)
        assertEquals(bridgeCard.id, movedPreview.simulatedHandAfterPlan.first().primaryPhysicalId)
        assertTrue(PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, movedPlan, bridge).canSendBridge)
        assertTrue(GameEngine.validatePlannedAction(state, HeroId.RHEN, movedPlan, 0, send).isValid)
    }

    @Test
    fun confirmedMoveAndFreeDiscardExposeOriginalAndFinalHandIndices() {
        val postureCard = rhenCard("posture_fixed", CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
        val attackCard = rhenCard("attack_fixed", CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val posture = HandStack(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, listOf(postureCard))
        val attack = HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(attackCard))
        val state = GameEngine.setupCombat("motion_fixed", "attempt_1", 101L, listOf(EnemyKind.KAEL))
            .updateHero(HeroId.RHEN) {
                it.copy(hand = listOf(posture, attack), drawPile = emptyList(), discardPile = emptyList())
            }
            .updateHero(HeroId.ILSA) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()) }
        val rhenPlan = HeroTurnPlan(
            HeroId.RHEN,
            freeMove = PlannedAction(ActionVerb.FREE_MOVE, attackCard.id, ActionTarget.MoveDestination(MoveTarget.ToStart)),
            freeDiscardPhysicalCardId = postureCard.id
        )
        val result = GameEngine.resolveTurn(state, rhenPlan, HeroTurnPlan(HeroId.ILSA), "motion_fixed_result")
        val move = result.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().first { it.verb == ActionVerb.FREE_MOVE }
        val discard = result.events.filterIsInstance<CombatDomainEvent.CardDiscarded>().single()
        assertEquals(
            CardMotion(listOf(attackCard.id),
                CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 1),
                CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 0)),
            move.cardMotion
        )
        assertEquals(
            CardMotion(listOf(postureCard.id),
                CardMotionEndpoint(CardMotionZone.HAND, HeroId.RHEN, handIndex = 1),
                CardMotionEndpoint(CardMotionZone.DISCARD_PILE, HeroId.RHEN),
                mapOf(postureCard.id to HeroId.RHEN)),
            discard.cardMotion
        )
        assertTrue(result.events.indexOf(move) < result.events.indexOf(discard))
        assertEquals(move.cardMotion, result.causeAndEffectSteps.first { it.cardMotion == move.cardMotion }.cardMotion)
        assertEquals(discard.cardMotion, result.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.DISCARD }.cardMotion)
    }

    @Test
    fun mixedOwnerDiscardAndExileRetainPerPhysicalCardDestinations() {
        val rhenBridge = rhenCard("rhen_bridge_mixed", CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val ilsaBridge = PhysicalCard("ilsa_bridge_mixed", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mixed = HandStack(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.SILVER, listOf(rhenBridge, ilsaBridge))
        val state = GameEngine.setupCombat("mixed_motion", "attempt_1", 222L, listOf(EnemyKind.KAEL))
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(mixed), drawPile = emptyList(), discardPile = emptyList()) }
            .updateHero(HeroId.ILSA) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()) }
        val result = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, freeDiscardPhysicalCardId = rhenBridge.id),
            HeroTurnPlan(HeroId.ILSA),
            "mixed_motion_result"
        )
        val discard = result.events.filterIsInstance<CombatDomainEvent.CardDiscarded>().single()
        assertNull(discard.cardMotion!!.to.heroId)
        assertEquals(mapOf(rhenBridge.id to HeroId.RHEN, ilsaBridge.id to HeroId.ILSA), discard.cardMotion!!.destinationOwnerByPhysicalCardId)
        assertTrue(result.nextState.rhen.hand.any { it.containsPhysicalId(rhenBridge.id) } ||
            result.nextState.rhen.drawPile.any { it.id == rhenBridge.id } ||
            result.nextState.rhen.discardPile.any { it.id == rhenBridge.id })
        assertTrue(result.nextState.ilsa.hand.any { it.containsPhysicalId(ilsaBridge.id) } ||
            result.nextState.ilsa.drawPile.any { it.id == ilsaBridge.id } ||
            result.nextState.ilsa.discardPile.any { it.id == ilsaBridge.id })

        val exileEvents = mutableListOf<CombatDomainEvent>()
        val exiled = HandAndMergeRules.exileStack(state, mixed, 1, exileEvents, HeroId.RHEN, "1")
        val exile = exileEvents.single() as CombatDomainEvent.StackExiled
        assertNull(exile.cardMotion!!.to.heroId)
        assertEquals(mapOf(rhenBridge.id to HeroId.RHEN, ilsaBridge.id to HeroId.ILSA), exile.cardMotion!!.destinationOwnerByPhysicalCardId)
        assertTrue(exiled.rhen.exilePile.any { it.physicalCard.id == rhenBridge.id })
        assertTrue(exiled.ilsa.exilePile.any { it.physicalCard.id == ilsaBridge.id })

        val target = state.enemies.single().instanceId
        val played = GameEngine.resolveTurn(
            state,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, rhenBridge.id, ActionTarget.EnemyTarget(target)),
                PlannedAction.pass(), PlannedAction.pass()
            )),
            HeroTurnPlan(HeroId.ILSA),
            "mixed_play_result"
        )
        val playedDiscard = played.events.filterIsInstance<CombatDomainEvent.PlayedStackDiscarded>().single()
        assertNull(playedDiscard.cardMotion.to.heroId)
        assertEquals(mapOf(rhenBridge.id to HeroId.RHEN, ilsaBridge.id to HeroId.ILSA), playedDiscard.cardMotion.destinationOwnerByPhysicalCardId)
        val playedStep = played.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.PLAY && it.actorHeroId == HeroId.RHEN }
        val playedDiscardStep = played.causeAndEffectSteps.first { it.cardMotion == playedDiscard.cardMotion }
        assertTrue(playedStep.stepIndex < playedDiscardStep.stepIndex)
    }

    @Test
    fun secondEloFailureDiscardsPhysicalCardDirectlyFromHand() {
        fun ilsaCard(id: String, ability: CardAbilityId, type: CardType) =
            PhysicalCard(id, HeroId.ILSA, ability, type)
        val first = ilsaCard("elo_first", CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val separator = ilsaCard("veil_middle", CardAbilityId.VEU_ESPELHADO, CardType.GUARD)
        val second = ilsaCard("elo_second", CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val right = ilsaCard("veil_right", CardAbilityId.VEU_ESPELHADO, CardType.GUARD)
        fun stack(card: PhysicalCard) = HandStack(card.abilityId, card.cardType, CardRank.BRONZE, listOf(card))
        val state = GameEngine.setupCombat("double_elo_motion", "attempt_1", 333L, listOf(EnemyKind.KAEL))
            .updateHero(HeroId.ILSA) {
                it.copy(hand = listOf(stack(first), stack(separator), stack(second), stack(right)), drawPile = emptyList(), discardPile = emptyList())
            }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, first.id, ActionTarget.HeroTarget(HeroId.RHEN)),
            PlannedAction(ActionVerb.PLAY, second.id, ActionTarget.HeroTarget(HeroId.RHEN)),
            PlannedAction.pass()
        ))
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), plan, "double_elo_result")
        val failed = result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().single { it.reason == ActionFailureReason.ELO_LIMIT_EXCEEDED }
        val discarded = result.events.filterIsInstance<CombatDomainEvent.PlayedStackDiscarded>().single { second.id in it.memberIds }
        assertEquals("2", failed.slotLabel)
        assertEquals(listOf(second.id), discarded.cardMotion.physicalCardIds)
        assertEquals(CardMotionEndpoint(CardMotionZone.HAND, HeroId.ILSA, handIndex = 1), discarded.cardMotion.from)
        assertEquals(CardMotionEndpoint(CardMotionZone.DISCARD_PILE, HeroId.ILSA), discarded.cardMotion.to)
        assertEquals(mapOf(second.id to HeroId.ILSA), discarded.cardMotion.destinationOwnerByPhysicalCardId)
        assertTrue(result.events.indexOf(failed) < result.events.indexOf(discarded))
        val gapMerge = result.events.filterIsInstance<CombatDomainEvent.HandMerged>().first { separator.id in it.memberIds && right.id in it.memberIds }
        assertTrue(result.events.indexOf(gapMerge) < result.events.indexOf(failed))
        val failureStep = result.causeAndEffectSteps.first { it.slotLabel == "2" && it.causeTitlePt.contains("Ação não concluída") }
        val discardStep = result.causeAndEffectSteps.first { it.cardMotion == discarded.cardMotion }
        val mergeStep = result.causeAndEffectSteps.first { it.cardMovementKind == CardMovementAnimationKind.MERGE && separator.id in it.physicalCardIds }
        assertTrue(failureStep.stepIndex < discardStep.stepIndex)
        assertTrue(discardStep.stepIndex < mergeStep.stepIndex)
    }
}
