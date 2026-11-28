package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.*
import org.junit.Test

class BattleMotionTest {
    @Test fun automaticRefillMergesStayInHistoryWithoutDelayingTheNextTurn() {
        val start = br.com.ressonancia.core.replay.ReferenceScenarios.createVisualCombatScenario()
        val ids = listOf(start.rhen.hand[0].primaryPhysicalId, start.rhen.hand[2].primaryPhysicalId)
        val actionMerge = CombatDomainEvent.HandMerged(HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardRank.SILVER, ids, false)
        val drawMerge = actionMerge.copy(fromDrawOrUninspire = true)
        val events = listOf(actionMerge, drawMerge)
        val result = TurnResolutionResult("merge-rhythm", 1, start, events, emptyList(),
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset), presentationStartState = start)
        val frames = CombatPresentation.frames(result)
        assertTrue(frames[0].isFeatured)
        assertFalse(frames[1].isFeatured)
        assertEquals(events, frames.map { it.event })
        assertEquals(result.nextState, CombatPresentation.stateAt(result, frames, frames.size, true))
    }

    @Test fun movingInspirationOrPostureDoesNotClaimTheirPlayedEffect() {
        val start = br.com.ressonancia.core.replay.ReferenceScenarios.createVisualCombatScenario()
        for ((hero, ability) in listOf(HeroId.ILSA to CardAbilityId.ELO_INSPIRACAO, HeroId.RHEN to CardAbilityId.POSTURA_LEAO)) {
            val card = start.hero(hero).hand.first { it.abilityId == ability }
            val event = CombatDomainEvent.ActionExecuted(hero, "M", ActionVerb.FREE_MOVE,
                originPhysicalCardId = card.primaryPhysicalId, summaryPt = "Movimento", abilityId = ability, resolvedRank = card.rank)
            val result = TurnResolutionResult("move-$hero", 1, start, listOf(event), emptyList(),
                TurnPlaybackBuilder.buildCauseAndEffectTimeline(listOf(event), br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset), presentationStartState = start)
            assertEquals("Reorganiza a mão antes das ações.", CombatPresentation.frames(result).single().summaryPt)
        }
    }

    @Test fun absolutePointerCoordinatesKeepUpwardAndLateralGesturesIndependent() {
        val drag = CombatCardDrag("a", Rect(15f, 500f, 105f, 640f), Offset(28f, 530f))
        val moved = drag.follow(Offset(91f, 190f))
        assertEquals(Offset(63f, -340f), moved.displacement)
        assertEquals(Offset(91f, 190f), moved.pointerPosition)
        // Following absolute root positions does not accumulate rounding or rotation errors.
        assertEquals(Offset(28f, 530f), moved.follow(drag.pointerStart).pointerPosition)
    }

    @Test fun projectileAlwaysAdvancesAndArrivesExactlyWhenSoundAndDamageChange() {
        val from = Offset(55f, 800f)
        val to = Offset(220f, 140f)
        var lastY = from.y
        for (step in 0..100) {
            val point = battleFlightPoint(from, to, step / 100f, 18f)
            assertTrue("The attack must never move backwards", point.y <= lastY + .001f)
            lastY = point.y
        }
        assertEquals(from, battleFlightPoint(from, to, 0f))
        assertEquals(to, battleFlightPoint(from, to, BATTLE_IMPACT))
        assertEquals(to, battleFlightPoint(from, to, 1f))
        assertEquals(0f, battleImpactPulse(BATTLE_IMPACT - .001f), 0f)
        assertEquals(1f, battleImpactPulse(BATTLE_IMPACT), .0001f)
        assertEquals(0f, battleImpactPulse(1f), 0f)
    }

    @Test fun playedFaceSettlesForReadingWhileEffectStillArrivesAtCommittedImpact() {
        val hand = Offset(60f, 700f)
        val showcase = Offset(180f, 420f)
        val enemy = Offset(180f, 120f)
        assertEquals(hand, battleRevealPoint(hand, showcase, 0f))
        assertEquals(showcase, battleRevealPoint(hand, showcase, BATTLE_REVEAL_END))
        assertEquals(showcase, battleRevealPoint(hand, showcase, BATTLE_IMPACT))
        assertEquals(showcase, battleRevealPoint(hand, showcase, .90f))
        assertEquals(0f, battleEffectProgress(BATTLE_REVEAL_END, true), 0f)
        val travel = battleEffectProgress(BATTLE_IMPACT, true)
        assertEquals(enemy, battleFlightPoint(showcase, enemy, travel))
        assertEquals(.25f, battleEffectProgress(.25f, false), 0f)
    }

    @Test fun fusionSourcesRemainDistinctBeforeTheyMeetOnTheCommittedBeat() {
        val contact = Offset(180f, 120f)
        val leftCard = Offset(45f, 500f)
        val rightCard = Offset(240f, 410f)
        val leftSpread = Offset(-35f, 0f)
        val rightSpread = Offset(35f, 0f)
        assertEquals(leftCard, battleFusionPoint(leftCard, contact, leftSpread, 0f))
        assertEquals(rightCard, battleFusionPoint(rightCard, contact, rightSpread, 0f))
        assertEquals(contact + leftSpread, battleFusionPoint(leftCard, contact, leftSpread, FUSION_APPROACH_END))
        assertEquals(contact + rightSpread, battleFusionPoint(rightCard, contact, rightSpread, FUSION_APPROACH_END))
        assertEquals(contact, battleFusionPoint(leftCard, contact, leftSpread, BATTLE_IMPACT))
        assertEquals(contact, battleFusionPoint(rightCard, contact, rightSpread, BATTLE_IMPACT))
        assertEquals(RANK_CONTACT_SCALE, rankUpScale(BATTLE_IMPACT - .0001f, false), .001f)
        assertEquals(RANK_CONTACT_SCALE, rankUpScale(BATTLE_IMPACT, false), .001f)
        assertTrue(rankUpScale(.66f, false) > 1f)
        assertEquals(1f, rankUpScale(1f, false), .001f)
        assertEquals(1f, rankUpScale(BATTLE_IMPACT, true), .001f)
    }

    @Test fun handAnchorsUseEachFrameOrderAndNeverReuseRemovedCardBounds() {
        val lane = Rect(10f, 500f, 170f, 570f)
        val before = battleHandCardCenter(lane, 6, 4, 1f)
        val after = battleHandCardCenter(lane, 6, 0, 1f)
        assertEquals(Offset(126f, 531f), before)
        assertEquals(Offset(30f, 531f), after)
        assertTrue(after.x < before.x)
        // A seven-stack Bridge hand uses its own spacing and every card stays inside the lane.
        assertEquals(Offset(150f, 531f), battleHandCardCenter(lane, 7, 6, 1f))
        assertEquals(Offset(10f, 15.5f), battleHandCardCenter(Rect(0f, 0f, 20f, 70f), 6, 5, .5f))
    }

    @Test fun directHandDropPrefersFreeMovementButNeverCreatesAnUnavailableMove() {
        val state = GameEngine.setupCombat("gesture", "attempt", 20261021L, listOf(EnemyKind.KAEL))
        val plan = state.planRhen
        val (stack, options) = state.rhen.hand.map {
            it to PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, plan, it)
        }.first { it.second.canFreeMove && it.second.canPaidMove && it.second.moveDestinations.isNotEmpty() }
        val destination = CombatDropDestination.Hand(options.moveDestinations.first().moveTarget)
        val legal = legalCombatDragChoices(stack, options, destination, plan, HeroId.RHEN)
        val direct = directCombatDragChoices(legal, destination)
        assertEquals(1, direct.size)
        assertEquals(ActionVerb.FREE_MOVE, (direct.single().command as CombatDragCommand.Plan).action.verb)
        val paidOnly = legal.filter { (it.command as? CombatDragCommand.Plan)?.action?.verb == ActionVerb.PAID_MOVE }
        assertEquals(paidOnly, directCombatDragChoices(paidOnly, destination))
        assertTrue(directCombatDragChoices(emptyList(), destination).isEmpty())
    }

    @Test fun compactPlaybackSkipsAdministrationWithoutDroppingConfirmedStateOrRawSaveIndices() {
        val start = GameEngine.setupCombat("rhythm", "attempt", 20261021L, listOf(EnemyKind.KAEL))
        val card = start.rhen.hand.first { it.cardType == CardType.ATTACK }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId,
            ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val result = GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA))
        val frames = CombatPresentation.frames(result)
        val rawEvents = result.causeAndEffectSteps.map { it.confirmedEvent }
        assertEquals(rawEvents, frames.map { it.event })
        assertTrue(frames.any { !it.isFeatured })
        var cursor = 0
        val played = mutableListOf<BattleFrame>()
        while (true) {
            cursor = CombatPresentation.nextFeaturedIndex(frames, cursor)
            if (cursor == frames.size) break
            val frame = frames[cursor]
            played.add(frame)
            assertEquals(cursor, frame.index)
            assertEquals(frame, frames[CombatPresentation.nextFeaturedIndex(frames, cursor)])
            cursor++
        }
        assertTrue(played.any { it.event is CombatDomainEvent.DamageDealtToEnemy })
        assertFalse(played.any { (it.event as? CombatDomainEvent.ActionExecuted)?.verb == ActionVerb.PLAY })
        val hit = played.first { it.event is CombatDomainEvent.DamageDealtToEnemy }
        val damage = hit.event as CombatDomainEvent.DamageDealtToEnemy
        assertEquals(damage.remainingHp, CombatPresentation.stateAt(result, frames, hit.index, true).enemies.single().hp)
        assertEquals(result.nextState, CombatPresentation.stateAt(result, frames, frames.size, false))
        assertEquals(rawEvents, result.causeAndEffectSteps.map { it.confirmedEvent })
    }
}
