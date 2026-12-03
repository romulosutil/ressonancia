package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class EnemySceneInteractionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun isolatedSpriteFlashDoesNotTintItsNeighbour() {
        val start = GameEngine.setupCombat("sprite-flash", "attempt", 20261022L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        var progress by mutableFloatStateOf(.54f)
        compose.setContent { RessonanciaTheme {
            val clock = remember { mutableFloatStateOf(0f) }
            Row {
                start.enemies.forEachIndexed { i, enemy ->
                    Box(Modifier.weight(1f).height(240.dp).fillMaxWidth()) {
                        val flash = if (i == 0 && progress >= BATTLE_IMPACT) .83f else 0f
                        CompositionLocalProvider(LocalBattleImpactFlash provides { flash }) {
                            EnemySceneSprite(enemy, enemyGroundPose(i, 2), clock,
                                { enemyImpactPose(progress, -1f, i == 0, false) }, false, false, false, null,
                                placement = Modifier.matchParentSize(), modifier = Modifier.matchParentSize(),
                                hurtSeconds = if (i == 0) ({ 0f }) else null, hitTint = Color(0xFFFF9548))
                        }
                    }
                }
            }
        } }
        val target = compose.onNodeWithTag("enemy-sprite:${start.enemies[0].instanceId}")
        val neighbour = compose.onNodeWithTag("enemy-sprite:${start.enemies[1].instanceId}")
        val targetBefore = target.captureToImage().asAndroidBitmap()
        val neighbourBefore = neighbour.captureToImage().asAndroidBitmap()
        compose.runOnIdle { progress = .60f }
        val targetAfter = target.captureToImage().asAndroidBitmap()
        val neighbourAfter = neighbour.captureToImage().asAndroidBitmap()
        val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "depth-evidence").apply { mkdirs() }
        listOf("neighbour-before" to neighbourBefore, "neighbour-after" to neighbourAfter).forEach { (name, bitmap) ->
            File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertFalse(targetBefore.sameAs(targetAfter))
        val beforePixels = IntArray(neighbourBefore.width * neighbourBefore.height)
        val afterPixels = IntArray(beforePixels.size)
        neighbourBefore.getPixels(beforePixels, 0, neighbourBefore.width, 0, 0, neighbourBefore.width, neighbourBefore.height)
        neighbourAfter.getPixels(afterPixels, 0, neighbourAfter.width, 0, 0, neighbourAfter.width, neighbourAfter.height)
        val spriteBodyRows = (neighbourBefore.height * 0.85f).toInt()
        var bodyMaxDelta = 0
        var floorMaxDelta = 0
        for (y in 0 until neighbourBefore.height) {
            for (x in 0 until neighbourBefore.width) {
                val index = y * neighbourBefore.width + x
                for (shift in 0..24 step 8) {
                    val d = kotlin.math.abs(((beforePixels[index] ushr shift) and 255) - ((afterPixels[index] ushr shift) and 255))
                    if (y < spriteBodyRows) bodyMaxDelta = maxOf(bodyMaxDelta, d)
                    else floorMaxDelta = maxOf(floorMaxDelta, d)
                }
            }
        }
        // O corpo do vizinho não pode receber flash/tinta; na faixa do chão, apenas a sombra projetada suave do atacante pode encostar na borda.
        assertTrue("Only raster rounding is allowed on the neighbour sprite: max delta $bodyMaxDelta", bodyMaxDelta <= 4)
        assertTrue("Neighbour floor shadow edge delta too large: $floorMaxDelta", floorMaxDelta <= 8)
        listOf(targetBefore, targetAfter, neighbourBefore, neighbourAfter).forEach { it.recycle() }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrument = InstrumentationRegistry.getInstrumentation()
        instrument.waitForIdleSync()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            val folder = File(instrument.targetContext.getExternalFilesDir(null), "depth-evidence").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        } finally { image.recycle() }
    }

    @Test fun naturalWolvesFitAndDraggingKeepsTargetsAndMechanicalStateStable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "depth-${System.nanoTime()}").apply { mkdirs() }))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.mainClock.autoAdvance = false
        compose.setContent { val ui by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(ui, vm) } }
        compose.mainClock.advanceTimeBy(2_400L)
        val before = vm.uiState.value.activeCombat!!
        val plane = compose.onNodeWithTag("enemy-ground-plane").fetchSemanticsNode().boundsInRoot
        val enemies = before.enemies.map { compose.onNodeWithTag("enemy-sprite:${it.instanceId}").fetchSemanticsNode().boundsInRoot }
        // 0.4.0 W12, on purpose: the whole-painting wolf is 1.25x and may rise EnemyFraming.riseDp into the strip under the header (like the other
        // scaled figures); the feet and the sides stay inside the plane.
        val rise = EnemyVisualRegistry.of(EnemyKind.ECO_LOBO).framing.riseDp * InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics.density
        val roomy = androidx.compose.ui.geometry.Rect(plane.left, plane.top - rise, plane.right, plane.bottom)
        enemies.forEach { assertTrue("$it not in $roomy", roomy.contains(it.topLeft) && roomy.contains(it.bottomRight - Offset(.01f, .01f))) }
        assertTrue(enemies[0].bottom > enemies[1].bottom)
        val density = context.resources.displayMetrics.density
        capture("wolves-idle")
        enemies.forEach { assertTrue("Reserve visible presence for full sprites: ${it.height / density}dp, plane ${plane.height / density}dp", it.height >= 64f * density) }
        val attack = before.rhen.hand.first { it.cardType == CardType.ATTACK }
        val handCard = compose.onNodeWithTag("hand-card:${attack.primaryPhysicalId}")
        val source = handCard.fetchSemanticsNode().boundsInRoot
        val start = Offset(8f, source.height * .5f)
        val travel = enemies.first().center - (source.topLeft + start)
        handCard.performTouchInput {
            down(start)
            moveBy(travel * .24f, 100)
            moveBy(travel * .76f, 400)
        }
        compose.mainClock.advanceTimeBy(160L)
        val lifted = compose.onNodeWithTag("dragging-card").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("A cópia da carta acompanha o dedo para fora da mão", lifted.center.y < source.center.y - 20f)
        before.enemies.forEachIndexed { i, enemy ->
            assertEquals(enemies[i], compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").fetchSemanticsNode().boundsInRoot)
        }
        capture("wolves-drag")
        handCard.performTouchInput { cancel() }
        compose.mainClock.advanceTimeBy(250L)
        compose.runOnIdle { assertEquals(before, vm.uiState.value.activeCombat) }
        capture("wolves-rest")
    }

    @Test fun confirmedImpactRetainsGroundBoundsAndUsesTheConfirmedTarget() {
        val start = GameEngine.setupCombat("impact-depth", "attempt", 20261022L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val attack = start.rhen.hand.first { it.cardType == CardType.ATTACK }
        val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(start.enemies[0].instanceId)))), HeroTurnPlan(HeroId.ILSA))
        val frame = CombatPresentation.frames(result).first { it.event is CombatDomainEvent.DamageDealtToEnemy }
        var progress by mutableFloatStateOf(.54f)
        compose.setContent { RessonanciaTheme { BattlefieldStage(frame.before, HeroId.RHEN, false,
            Modifier.fillMaxSize(), frame = frame, progress = { progress }, motionRunning = false) } }
        val tag = "enemy-sprite:${start.enemies[0].instanceId}"
        val neighbour = "enemy-sprite:${start.enemies[1].instanceId}"
        val bounds = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val targetBefore = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val neighbourBounds = compose.onNodeWithTag(neighbour).fetchSemanticsNode().boundsInRoot
        capture("before-hit")
        compose.runOnIdle { progress = .60f }
        compose.onNodeWithTag("impact-feedback").assertIsDisplayed()
        assertEquals(bounds, compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot)
        val targetAfter = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        assertFalse("Damage must visibly move or light the target", targetBefore.sameAs(targetAfter))
        assertEquals(neighbourBounds, compose.onNodeWithTag(neighbour).fetchSemanticsNode().boundsInRoot)
        assertEquals(frame.before.enemies[1], frame.after.enemies[1])
        listOf(targetBefore, targetAfter).forEach { it.recycle() }
        capture("spring-hit")
        compose.runOnIdle { progress = 1f }
        assertEquals(bounds, compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot)
        assertEquals(start.rng, frame.before.rng)
        capture("settled")
    }
}
