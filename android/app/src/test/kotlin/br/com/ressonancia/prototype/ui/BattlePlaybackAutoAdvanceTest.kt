package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.*
import org.junit.Test

class BattlePlaybackAutoAdvanceTest {
    @Test fun autoAdvancesOnlyNormalTurnsWhenEnabled() {
        assertTrue(shouldAutoAdvancePlayback(CombatPhase.PLANNING, autoAdvanceNormalTurns = true))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.PLANNING, autoAdvanceNormalTurns = false))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.VICTORY, autoAdvanceNormalTurns = true))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.DEFEAT, autoAdvanceNormalTurns = true))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.AWAITING_EXCESS_DISCARD, autoAdvanceNormalTurns = true))
    }

    @Test fun resolvesLastVisibleFrameWhenAutoAdvanceFinishesWithoutBlankState() {
        val start = ReferenceScenarios.createVisualCombatScenario()
        val enemy = ActionTarget.EnemyTarget(start.enemies.single().instanceId)
        val attack = PlannedAction(
            ActionVerb.PLAY,
            start.rhen.hand.first { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }.primaryPhysicalId,
            enemy
        )
        val result = GameEngine.resolveTurn(
            start,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(attack)),
            HeroTurnPlan(HeroId.ILSA)
        )
        val frames = CombatPresentation.frames(result)
        val lastFeatured = frames.last { it.isFeatured }

        assertEquals(frames.first(), resolvePlaybackDisplayFrame(frames, frames.first(), autoAdvance = true))
        assertEquals(lastFeatured, resolvePlaybackDisplayFrame(frames, activeFrame = null, autoAdvance = true))
        assertNull(resolvePlaybackDisplayFrame(frames, activeFrame = null, autoAdvance = false))

        val nonFeaturedOnlyEvent = CombatDomainEvent.CardDrawn(HeroId.RHEN, "drawn_1", CardAbilityId.IMPACTO_ALVORECER, mergesTriggered = 0)
        val nonFeaturedResult = TurnResolutionResult(
            resultId = "non-featured",
            turnNumber = 1,
            nextState = start,
            events = listOf(nonFeaturedOnlyEvent),
            headlineSummariesPt = emptyList(),
            causeAndEffectSteps = TurnPlaybackBuilder.buildCauseAndEffectTimeline(
                listOf(nonFeaturedOnlyEvent),
                br.com.ressonancia.core.content.RulesetCatalogue.configFor(start)
            ),
            presentationStartState = start
        )
        val nonFeaturedFrames = CombatPresentation.frames(nonFeaturedResult)
        assertEquals(nonFeaturedFrames.last(), resolvePlaybackDisplayFrame(nonFeaturedFrames, null, autoAdvance = true))
    }

    @Test fun completesAutoAdvanceImmediatelyAfterLastFeaturedStep() {
        assertFalse(shouldCompleteAutoAdvanceAfterStep(nextIndex = 2, frameCount = 5, autoAdvance = true))
        assertTrue(shouldCompleteAutoAdvanceAfterStep(nextIndex = 5, frameCount = 5, autoAdvance = true))
        assertTrue(shouldCompleteAutoAdvanceAfterStep(nextIndex = 6, frameCount = 5, autoAdvance = true))
        assertFalse(shouldCompleteAutoAdvanceAfterStep(nextIndex = 5, frameCount = 5, autoAdvance = false))
    }

    @Test fun journeyTraversalKeepsReadableDurationAndArrivalHold() {
        assertTrue(JOURNEY_TRAVEL_MS >= 1000)
        assertTrue(JOURNEY_TRAVEL_ARRIVAL_HOLD_MS >= 400L)
    }
}
