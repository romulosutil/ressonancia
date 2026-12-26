package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import org.junit.Assert.*
import org.junit.Test

class VisualPlanningAndNarrationTest {
    @Test fun mSlotRequestsPhysicalPlacementWithoutChoosingAnAnchorOrSpendingAnAction() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        val card = state.rhen.hand[2]
        val options = PlanAssistanceRules.evaluateCardOptions(state, HeroId.RHEN, state.planRhen, card)
        val drop = CombatDropDestination.Slot(-1)
        val choices = directCombatDragChoices(legalCombatDragChoices(card, options, drop, state.planRhen, HeroId.RHEN), drop)
        assertEquals(listOf(CombatDragChoice("Encaixe na mão", CombatDragCommand.PlaceMove(ActionVerb.FREE_MOVE))), choices)
        assertNull(state.planRhen.freeMove)
    }

    @Test fun insertionPreviewKeepsPhysicalMembersAndNeverMutatesTheHand() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        val hand = state.rhen.hand
        val origin = hand[2].primaryPhysicalId
        val target = MoveTarget.AfterAnchor(hand[0].primaryPhysicalId)
        val arranged = handArrangementForInsertion(hand, origin, target)
        assertEquals(1, arranged.indexOfFirst { it.containsPhysicalId(origin) })
        assertEquals(hand.flatMap { it.members }.toSet(), arranged.flatMap { it.members }.toSet())
        assertEquals(origin, hand[2].primaryPhysicalId)
        assertEquals(hand.size - 1, handInsertionIndex(hand, origin, MoveTarget.AfterAnchor("missing")))
    }

    @Test fun stagedMoveShowsFusedRankInOwnPlanWithoutCommittingDamageOrRng() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        val first = state.rhen.hand[0]
        val second = state.rhen.hand[2]
        val plan = state.planRhen.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, second.primaryPhysicalId,
            ActionTarget.MoveDestination(MoveTarget.AfterAnchor(first.primaryPhysicalId))))
        val projected = GameEngine.preview(state, plan).simulatedHandAfterPlan.first { it.containsPhysicalId(first.primaryPhysicalId) }
        assertEquals(CardRank.SILVER, projected.rank)
        assertEquals(setOf(first.primaryPhysicalId, second.primaryPhysicalId), projected.members.map { it.id }.toSet())
        assertEquals(CardRank.BRONZE, state.rhen.hand[0].rank)
        assertNull(state.planRhen.freeMove)
        assertEquals(RulesetCatalogue.defaultRuleset.kaelMaxHp, state.enemies.single().hp)
    }

    @Test fun moveWithoutAbilityMetadataRecoversItsRealArtworkFromPhysicalIdentity() {
        val start = ReferenceScenarios.createVisualCombatScenario()
        val stack = start.rhen.hand[2]
        val event = CombatDomainEvent.ActionExecuted(HeroId.RHEN, "M", ActionVerb.FREE_MOVE,
            originPhysicalCardId = stack.primaryPhysicalId, summaryPt = "Movimento confirmado")
        val result = TurnResolutionResult("art", 1, start, listOf(event), emptyList(),
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(listOf(event), RulesetCatalogue.defaultRuleset), presentationStartState = start)
        val frame = CombatPresentation.frames(result).single()
        assertEquals(stack.abilityId, frame.card!!.abilityId)
        assertEquals(stack.rank, frame.card.rank)
        assertFalse(frame.concealsHandCardFor(HeroId.RHEN))
        assertTrue(frame.concealsHandCardFor(HeroId.ILSA))
    }

    @Test fun guardRecordedBeforePlayUsesTheConfirmedVeilIllustration() {
        val start = ReferenceScenarios.createVisualCombatScenario()
        val veil = start.ilsa.hand.first { it.abilityId == CardAbilityId.VEU_ESPELHADO }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY, veil.primaryPhysicalId,
            ActionTarget.HeroTarget(HeroId.RHEN))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), plan))
        val guard = frames.first { it.event is CombatDomainEvent.GuardGainedByHero }
        assertEquals(CardAbilityId.VEU_ESPELHADO, guard.card?.abilityId)
        assertFalse(guard.concealsHandCardFor(HeroId.RHEN))
    }

    @Test fun narrationSelectsOnlyConfirmedRouteAndCampfireFacts() {
        val base = AdventureEngine.createNewAdventure("narr", "session", 42L, GameMode.SOLO_BOT)
        assertEquals("tavern", narrationClipId(base))
        assertEquals("camp_vila", narrationClipId(base.copy(currentNode = AdventureNodeId.FOGUEIRA, chosenRoute = RouteChoice.VILA)))
        assertEquals("camp_rastros", narrationClipId(base.copy(currentNode = AdventureNodeId.FOGUEIRA, chosenRoute = RouteChoice.RASTROS)))
        assertEquals("gate_bridge", narrationClipId(base.copy(currentNode = AdventureNodeId.PORTAO_DE_CINZAS, chosenCampfire = CampfireChoice.PREPARAR_PONTE)))
        assertEquals("gate_rest", narrationClipId(base.copy(currentNode = AdventureNodeId.PORTAO_DE_CINZAS, chosenCampfire = CampfireChoice.DESCANSAR)))
        assertEquals("end_rastros", narrationClipId(base.copy(currentNode = AdventureNodeId.ENCERRAMENTO, chosenRoute = RouteChoice.RASTROS)))
        assertNull(narrationClipId(base.copy(currentNode = AdventureNodeId.COMBATE_KAEL)))
    }

    @Test fun captionCuesAreMonotonicAndStayInsideEachPackagedClip() {
        // 7 classic clips + 10 Solvarra journey clips + 10 Voltéria clips (incl. v_bencao) + 2 prologues.
        assertEquals(29, NarrationAssets.clips.size)
        NarrationAssets.clips.values.forEach { clip ->
            var previousEnd = 0
            assertTrue(clip.lines.isNotEmpty())
            clip.lines.forEach { line ->
                assertTrue(line.startMs >= previousEnd)
                assertTrue(line.endMs > line.startMs)
                assertTrue(line.endMs <= clip.durationMs)
                assertEquals(line.text, clip.captionAt(line.startMs))
                previousEnd = line.endMs
            }
        }
    }
    @Test fun reducedMotionCaptionClockWalksEverySentenceWithoutVoice() {
        // The silent caption clock (reduced motion, voice off) steps through each cue start and then stops.
        NarrationAssets.clips.values.forEach { clip ->
            var at = 0
            val shown = mutableListOf(clip.captionAt(at))
            while (true) {
                val next = clip.nextCaptionStartAfter(at) ?: break
                assertTrue("The clock must move forward", next > at)
                at = next
                shown += clip.captionAt(at)
            }
            assertEquals("Every sentence is shown once, in order", clip.lines.map { it.text }, shown.distinct())
            assertEquals(null, clip.nextCaptionStartAfter(clip.lines.last().startMs))
        }
    }
}
