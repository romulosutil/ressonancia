package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class CombatDragPerformanceTest {

    @Test
    fun `moving dragged pointer across 20 coordinates in same drop region causes zero sibling recompositions`() {
        val combat = GameEngine.setupCombat(
            combatId = "recomp-test",
            attemptId = "a1",
            seed = 20261020L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
        )
        val activeHeroId = HeroId.RHEN
        val partnerHeroId = activeHeroId.partner()
        val rules = RulesetCatalogue.configFor(combat)
        val currentPlan = combat.planFor(activeHeroId)
        val planningHand = GameEngine.preview(combat, currentPlan).simulatedHandAfterPlan
        val attackStack = planningHand.first { it.cardType == CardType.ATTACK }
        val enemy1Id = combat.enemies[0].instanceId
        val enemy2Id = combat.enemies[1].instanceId
        val enemyOrder = enemyPaintOrder(combat.enemies)

        val dragSession = CombatDragSessionState().apply {
            targetBounds["enemy:$enemy1Id"] = Rect(20f, 40f, 160f, 220f)
            targetBounds["enemy:$enemy2Id"] = Rect(200f, 40f, 340f, 220f)
            targetBounds["arena"] = Rect(0f, 0f, 360f, 360f)
            targetBounds["hand"] = Rect(0f, 420f, 360f, 580f)
            cardBounds[attackStack.primaryPhysicalId] = Rect(30f, 430f, 120f, 565f)
        }

        val evaluationCache = CombatCardEvaluationCache { stack ->
            PlanAssistanceRules.evaluateCardOptions(
                combat, activeHeroId, currentPlan, stack, replacePaidMoveSlot = false
            )
        }

        // Start drag inside enemy 1 drop zone.
        val sourceBounds = dragSession.cardBounds.getValue(attackStack.primaryPhysicalId)
        Snapshot.withMutableSnapshot {
            dragSession.startDrag(attackStack.primaryPhysicalId, sourceBounds, Offset(60f, 100f))
        }
        val draggedOptions = evaluationCache.get(attackStack)
        val validDragDestinations = buildSet<CombatDropDestination> {
            for (enemy in combat.enemies) {
                if (!enemy.isAlive) continue
                val dest = CombatDropDestination.Enemy(enemy.instanceId)
                if (legalCombatDragChoices(attackStack, draggedOptions, dest, currentPlan, activeHeroId, rules).isNotEmpty()) {
                    add(dest)
                }
            }
        }
        val hoveredDropState = derivedStateOf {
            dragSession.cardDrag?.let { drag ->
                dragSession.resolveDropDestination(
                    drag = drag,
                    planningHand = planningHand,
                    enemyPaintOrder = enemyOrder,
                    hitSlopPx = 26f,
                    validDragDestinations = validDragDestinations
                )
            }
        }
        val hoverValidState = derivedStateOf {
            hoveredDropState.value?.let { drop ->
                legalCombatDragChoices(attackStack, draggedOptions, drop, currentPlan, activeHeroId, rules).isNotEmpty()
            } == true
        }
        val selectableEnemyIds = draggedOptions.enemyTargetPreviews.mapNotNull { preview ->
            val target = CombatDropDestination.Enemy(preview.enemyId)
            preview.enemyId.takeIf {
                legalCombatDragChoices(attackStack, draggedOptions, target, currentPlan, activeHeroId, rules).isNotEmpty()
            }
        }.toSet()
        val selectableHeroIds = listOf(activeHeroId, partnerHeroId).filter { hero ->
            legalCombatDragChoices(
                attackStack,
                draggedOptions,
                if (hero == activeHeroId) CombatDropDestination.Self else CombatDropDestination.Partner,
                currentPlan,
                activeHeroId,
                rules
            ).isNotEmpty()
        }.toSet()

        assertEquals(CombatDropDestination.Enemy(enemy1Id), hoveredDropState.value)
        assertTrue(hoverValidState.value)

        val headerInvalidations = AtomicInteger(0)
        val gridInvalidations = AtomicInteger(0)
        val battlefieldInvalidations = AtomicInteger(0)
        val planQueueInvalidations = AtomicInteger(0)
        val handInvalidations = AtomicInteger(0)
        val bottomBarInvalidations = AtomicInteger(0)
        val overlayCompositionInvalidations = AtomicInteger(0)
        val deferredDrawInvalidations = AtomicInteger(0)

        val observer = SnapshotStateObserver { command -> command() }
        val onDeferredDrawInvalidated: (String) -> Unit = { deferredDrawInvalidations.incrementAndGet() }
        observer.start()
        try {
            fun observeAllScopes() {
                observer.observeReads("TopCombatHeaderBar", { headerInvalidations.incrementAndGet() }) {
                    // Reads combat/plan only, no drag pointer state.
                    combat.turnNumber
                }
                observer.observeReads("GridMeterStrip", { gridInvalidations.incrementAndGet() }) {
                    combat.turnNumber
                }
                observer.observeReads("BattlefieldStage", { battlefieldInvalidations.incrementAndGet() }) {
                    // Reads only discrete derived drag signals and memoized highlight sets.
                    (hoveredDropState.value as? CombatDropDestination.Enemy)?.instanceId
                    hoverValidState.value
                    selectableEnemyIds
                    selectableHeroIds
                }
                observer.observeReads("CompactPlanQueue", { planQueueInvalidations.incrementAndGet() }) {
                    currentPlan
                }
                observer.observeReads("OverlappingSixCardFanHand", { handInvalidations.incrementAndGet() }) {
                    dragSession.draggedPhysicalId
                    hoveredDropState.value
                    hoverValidState.value
                }
                observer.observeReads("BottomCombatActionBar", { bottomBarInvalidations.incrementAndGet() }) {
                    currentPlan
                }
                observer.observeReads("CombatDragOverlay-Composition", { overlayCompositionInvalidations.incrementAndGet() }) {
                    dragSession.visualDragPhysicalId
                    dragSession.visualDragSourceBounds
                    dragSession.isDragging
                    dragSession.inArenaDuringDrag
                    hoveredDropState.value
                    hoverValidState.value
                }
                observer.observeReads("CombatDragOverlay-DeferredDraw", onDeferredDrawInvalidated) {
                    dragSession.cardDrag?.pointerPosition
                }
            }

            observeAllScopes()

            // Move pointer across 20 coordinates within enemy 1's drop region.
            for (step in 1..20) {
                val nextPointer = Offset(40f + step * 5f, 60f + step * 6f)
                Snapshot.withMutableSnapshot {
                    dragSession.updateDrag(attackStack.primaryPhysicalId, nextPointer, timeMs = step * 16L)
                }
                // Re-observe deferred draw scope as Compose draw phase would after invalidation.
                observer.observeReads("CombatDragOverlay-DeferredDraw", onDeferredDrawInvalidated) {
                    dragSession.cardDrag?.pointerPosition
                }
            }

            assertEquals("TopCombatHeaderBar should have 0 recompositions", 0, headerInvalidations.get())
            assertEquals("GridMeterStrip should have 0 recompositions", 0, gridInvalidations.get())
            assertEquals("BattlefieldStage should have 0 recompositions", 0, battlefieldInvalidations.get())
            assertEquals("CompactPlanQueue should have 0 recompositions", 0, planQueueInvalidations.get())
            assertEquals("OverlappingSixCardFanHand should have 0 recompositions", 0, handInvalidations.get())
            assertEquals("BottomCombatActionBar should have 0 recompositions", 0, bottomBarInvalidations.get())
            assertEquals("CombatDragOverlay composition should have 0 recompositions", 0, overlayCompositionInvalidations.get())
            assertEquals("Deferred draw/layout phase should invalidate on every pointer move", 20, deferredDrawInvalidations.get())

            // Crossing into enemy 2 updates hoveredDrop and notifies BattlefieldStage / Hand immediately.
            Snapshot.withMutableSnapshot {
                dragSession.updateDrag(attackStack.primaryPhysicalId, Offset(260f, 120f), timeMs = 400L)
            }
            assertEquals(CombatDropDestination.Enemy(enemy2Id), hoveredDropState.value)
            assertEquals("BattlefieldStage should update when crossing drop regions", 1, battlefieldInvalidations.get())
            assertEquals("Hand should update when crossing drop regions", 1, handInvalidations.get())
            assertEquals("Header still has 0 recompositions when crossing drop regions", 0, headerInvalidations.get())
        } finally {
            observer.stop()
        }
    }

    @Test
    fun `full drag gesture with 30 move events invokes evaluateCardOptions at most once for dragged card`() {
        val combat = GameEngine.setupCombat(
            combatId = "eval-count-test",
            attemptId = "a1",
            seed = 20261020L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
        )
        val activeHeroId = HeroId.RHEN
        val partnerHeroId = activeHeroId.partner()
        val rules = RulesetCatalogue.configFor(combat)
        val currentPlan = combat.planFor(activeHeroId)
        val planningHand = GameEngine.preview(combat, currentPlan).simulatedHandAfterPlan
        val draggedStack = planningHand.first { it.cardType == CardType.ATTACK }
        val enemyOrder = enemyPaintOrder(combat.enemies)
        val enemy1Id = combat.enemies[0].instanceId
        val enemy2Id = combat.enemies[1].instanceId

        val evaluationCalls = AtomicInteger(0)
        val evaluationCache = CombatCardEvaluationCache { stack ->
            evaluationCalls.incrementAndGet()
            PlanAssistanceRules.evaluateCardOptions(
                combat, activeHeroId, currentPlan, stack, replacePaidMoveSlot = false
            )
        }

        val dragSession = CombatDragSessionState().apply {
            targetBounds["enemy:$enemy1Id"] = Rect(20f, 40f, 160f, 220f)
            targetBounds["enemy:$enemy2Id"] = Rect(200f, 40f, 340f, 220f)
            targetBounds["arena"] = Rect(0f, 0f, 360f, 360f)
            targetBounds["hand"] = Rect(0f, 420f, 360f, 580f)
            cardBounds[draggedStack.primaryPhysicalId] = Rect(30f, 430f, 120f, 565f)
        }

        // 1. Start drag: compute draggedOptions, selectableEnemyIds, selectableHeroIds, validDragDestinations.
        dragSession.startDrag(
            draggedStack.primaryPhysicalId,
            dragSession.cardBounds.getValue(draggedStack.primaryPhysicalId),
            Offset(70f, 480f)
        )
        val draggedOptions = evaluationCache.get(draggedStack)
        val validDestinations = buildSet<CombatDropDestination> {
            for (enemy in combat.enemies) {
                val dest = CombatDropDestination.Enemy(enemy.instanceId)
                if (legalCombatDragChoices(draggedStack, draggedOptions, dest, currentPlan, activeHeroId, rules).isNotEmpty()) {
                    add(dest)
                }
            }
        }
        // Simulate selectableEnemyIds / selectableHeroIds / QuickCardSelection lookups reusing the cache.
        val highlightedOptions = evaluationCache.get(draggedStack)
        assertEquals(draggedOptions, highlightedOptions)
        assertTrue(
            listOf(activeHeroId, partnerHeroId).map { hero ->
                legalCombatDragChoices(
                    draggedStack,
                    highlightedOptions,
                    if (hero == activeHeroId) CombatDropDestination.Self else CombatDropDestination.Partner,
                    currentPlan,
                    activeHeroId,
                    rules
                )
            }.size == 2
        )

        // 2. 30 move events across hand, arena, and enemies.
        for (i in 1..30) {
            val pointer = Offset(40f + i * 8f, 460f - i * 12f)
            dragSession.updateDrag(draggedStack.primaryPhysicalId, pointer, timeMs = i * 16L)
            val drag = dragSession.cardDrag!!
            val drop = dragSession.resolveDropDestination(drag, planningHand, enemyOrder, 26f, validDestinations)
            val opts = evaluationCache.get(draggedStack)
            legalCombatDragChoices(draggedStack, opts, drop, currentPlan, activeHeroId, rules)
        }

        // 3. Drop on enemy 1 (onDragEnd).
        dragSession.updateDrag(draggedStack.primaryPhysicalId, Offset(90f, 120f), timeMs = 500L)
        val finalDrag = dragSession.cardDrag!!
        val finalDrop = dragSession.resolveDropDestination(finalDrag, planningHand, enemyOrder, 26f, validDestinations)
        val dropOptions = evaluationCache.get(draggedStack)
        val choices = directCombatDragChoices(
            legalCombatDragChoices(draggedStack, dropOptions, finalDrop, currentPlan, activeHeroId, rules),
            finalDrop,
            dropOptions
        )
        dragSession.finishDrag(finalDrag, finalDrag.sourceBounds.topLeft, accepted = choices.size == 1)

        assertEquals(CombatDropDestination.Enemy(enemy1Id), finalDrop)
        assertEquals(1, choices.size)
        assertEquals("PlanAssistanceRules.evaluateCardOptions should be called at most once", 1, evaluationCalls.get())
    }

    @Test
    fun `release animation stepping releaseMotion from 0f to 1f does not recompose sibling sections`() = runBlocking {
        val dragSession = CombatDragSessionState()
        val sourceBounds = Rect(30f, 430f, 120f, 565f)

        Snapshot.withMutableSnapshot {
            dragSession.startDrag("card-1", sourceBounds, Offset(70f, 480f))
        }
        val finishedDrag = dragSession.cardDrag!!
        Snapshot.withMutableSnapshot {
            dragSession.finishDrag(finishedDrag, Offset(180f, 200f), accepted = true)
        }

        val siblingHeaderInvalidations = AtomicInteger(0)
        val siblingBattlefieldInvalidations = AtomicInteger(0)
        val siblingPlanQueueInvalidations = AtomicInteger(0)
        val siblingBottomBarInvalidations = AtomicInteger(0)
        val overlayCompositionInvalidations = AtomicInteger(0)
        val deferredReleaseLayerInvalidations = AtomicInteger(0)

        val observer = SnapshotStateObserver { command -> command() }
        observer.start()
        try {
            observer.observeReads("TopCombatHeaderBar", { siblingHeaderInvalidations.incrementAndGet() }) {
                dragSession.draggedPhysicalId
            }
            observer.observeReads("BattlefieldStage", { siblingBattlefieldInvalidations.incrementAndGet() }) {
                dragSession.draggedPhysicalId
            }
            observer.observeReads("CompactPlanQueue", { siblingPlanQueueInvalidations.incrementAndGet() }) {
                dragSession.draggedPhysicalId
            }
            observer.observeReads("BottomCombatActionBar", { siblingBottomBarInvalidations.incrementAndGet() }) {
                dragSession.draggedPhysicalId
            }
            observer.observeReads("CombatDragOverlay-Composition", { overlayCompositionInvalidations.incrementAndGet() }) {
                dragSession.visualDragPhysicalId
                dragSession.visualDragSourceBounds
                dragSession.isDragging
                dragSession.releaseAccepted
            }
            observer.observeReads("CombatDragOverlay-ReleaseLayer", { deferredReleaseLayerInvalidations.incrementAndGet() }) {
                dragSession.releaseMotion.value
            }

            // Animate releaseMotion from 0f to 1f across 15 frames.
            for (frame in 0..15) {
                val progress = frame / 15f
                Snapshot.withMutableSnapshot {
                    dragSession.releaseMotion.snapTo(progress)
                }
                assertEquals(progress, dragSession.releaseMotion.value, 0.0001f)
                observer.observeReads("CombatDragOverlay-ReleaseLayer", { deferredReleaseLayerInvalidations.incrementAndGet() }) {
                    dragSession.releaseMotion.value
                }
            }

            assertEquals("Header should not recompose during release animation", 0, siblingHeaderInvalidations.get())
            assertEquals("Battlefield should not recompose during release animation", 0, siblingBattlefieldInvalidations.get())
            assertEquals("PlanQueue should not recompose during release animation", 0, siblingPlanQueueInvalidations.get())
            assertEquals("BottomBar should not recompose during release animation", 0, siblingBottomBarInvalidations.get())
            assertEquals("Overlay composition / FanCardItem should not recompose during release frames", 0, overlayCompositionInvalidations.get())
            assertTrue("Deferred layout/graphicsLayer should observe release frames", deferredReleaseLayerInvalidations.get() >= 15)
        } finally {
            observer.stop()
        }
    }

    @Test
    fun `remote combat evaluations resolve from server payload without invoking local engine and clear resets drag session`() {
        val combat = GameEngine.setupCombat(
            combatId = "remote-cache-test",
            attemptId = "a1",
            seed = 20261020L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO)
        )
        val stack = combat.rhen.hand.first()
        val serverEvaluation: CardActionEvaluation = PlanAssistanceRules.evaluateCardOptions(
            combat, HeroId.RHEN, combat.planRhen, stack, replacePaidMoveSlot = false
        )
        val remoteEvaluations = listOf(serverEvaluation)
        val localCalls = AtomicInteger(0)

        val remoteCache = CombatCardEvaluationCache { candidate ->
            remoteEvaluations.firstOrNull { candidate.containsPhysicalId(it.physicalCardId) }
                ?: run {
                    localCalls.incrementAndGet()
                    PlanAssistanceRules.evaluateCardOptions(combat, HeroId.RHEN, combat.planRhen, candidate)
                }
        }

        val resolved1 = remoteCache.get(stack)
        val resolved2 = remoteCache.get(stack)
        assertEquals(serverEvaluation, resolved1)
        assertEquals(serverEvaluation, resolved2)
        assertEquals("Remote mode must not invoke local evaluateCardOptions", 0, localCalls.get())

        val dragSession = CombatDragSessionState().apply {
            targetBounds["hand"] = Rect(0f, 400f, 360f, 560f)
            cardBounds[stack.primaryPhysicalId] = Rect(20f, 420f, 110f, 550f)
            startDrag(stack.primaryPhysicalId, cardBounds.getValue(stack.primaryPhysicalId), Offset(50f, 450f))
            finishDrag(cardDrag!!, Offset(100f, 200f), accepted = true)
        }
        assertTrue(dragSession.releasedDrag != null)
        dragSession.clear()
        assertNull(dragSession.cardDrag)
        assertNull(dragSession.releasedDrag)
        assertFalse(dragSession.releaseAccepted)
        assertTrue(dragSession.dragGeometry.isEmpty())
        assertTrue("Measured bounds remain intact across turn clears", dragSession.targetBounds.containsKey("hand"))
    }
}
