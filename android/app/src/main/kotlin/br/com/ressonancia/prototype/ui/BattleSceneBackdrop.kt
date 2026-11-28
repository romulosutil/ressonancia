package br.com.ressonancia.prototype.ui

import android.graphics.Picture
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import kotlin.math.sin

/** Paisagem e piso partem da linha dos pés medida no palco. Só o plano médio acompanha a câmera. */
@Composable
internal fun BattleSceneBackdrop(
    resource: Int,
    label: String?,
    groundY: Float,
    modifier: Modifier = Modifier,
    groundFraction: Float = .79f,
    reducedMotion: Boolean = true,
    motionRunning: Boolean = true,
    cameraFrame: BattleFrame? = null,
    cameraProgress: () -> Float = { 0f }
) {
    val world = LocalWorldVisualTheme.current
    val volteria = remember(resource) { VolteriaBackdrop.ofRes(resource) }
    val ground = remember(resource) { ArenaGround.of(resource) }
    val image = if (volteria == null) battleBitmapResource(resource) else null
    val clock = rememberEnemyIdleClock(!reducedMotion && motionRunning && cameraFrame == null, stepMs = 42)
    val strength = remember(cameraFrame, reducedMotion) { if (reducedMotion) 0f else arenaCameraStrength(cameraFrame) }
    val focus = remember(cameraFrame) { arenaCameraFocusX(cameraFrame) }
    val painting = remember(resource, image, groundY, groundFraction) {
        Modifier.drawWithCache {
            val baseline = arenaBackdropBaseline(groundY, size.height)
            val picture = volteria?.takeIf { size.width >= 1f && size.height >= 1f }?.let { scene ->
                Picture().apply {
                    val canvas = Canvas(beginRecording(size.width.roundToInt(), size.height.roundToInt()))
                    CanvasDrawScope().draw(this@drawWithCache, layoutDirection, canvas, size) {
                        drawVolteriaBackdrop(scene, baseline - 46.dp.toPx(), projectFloor = false)
                    }
                    endRecording()
                }
            }
            val imageHeight = image?.let { size.width / it.width * it.height } ?: 0f
            val imageStart = IntOffset(0, (baseline - imageHeight * groundFraction).roundToInt())
            val imageSize = IntSize(size.width.roundToInt(), imageHeight.roundToInt())
            onDrawBehind {
                if (image != null && imageSize.width > 0 && imageSize.height > 0)
                    drawImage(image, dstOffset = imageStart, dstSize = imageSize)
                if (picture != null) drawContext.canvas.nativeCanvas.drawPicture(picture)
            }
        }
    }
    val terrain = remember(resource, groundY) {
        Modifier.drawWithCache {
            val baseline = arenaBackdropBaseline(groundY, size.height)
            val depth = (if (volteria != null) 46.dp else 55.dp).toPx()
            val horizonLight = ArenaHorizonLight(size.width, size.height, baseline, ground)
            val floor = ArenaFloorSketch(size.width, size.height, baseline, ground, depth)
            val seam = Stroke((if (volteria != null) 1.dp else .75.dp).toPx())
            onDrawBehind {
                horizonLight.draw(this)
                floor.draw(this, size.width, seam)
            }
        }
    }
    Box(modifier.testTag("combat-background").background(world.background)
        .semantics { if (label != null) contentDescription = label }) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val breathing = if (!reducedMotion && cameraFrame == null) sin(clockSeconds(clock.value) * .83f) else 0f
            val push = if (strength > 0f) strength * arenaCameraPush(cameraProgress()) else 0f
            val mag = if (reducedMotion) 1f else 1.02f + .035f * push
            transformOrigin = TransformOrigin(.5f, arenaBackdropBaseline(groundY, size.height) / size.height.coerceAtLeast(1f))
            scaleX = mag
            scaleY = mag
            translationX = 3.dp.toPx() * breathing + (.5f - focus) * size.width * .062f * push
        }.then(painting))
        Box(Modifier.fillMaxSize().graphicsLayer().then(terrain))
    }
}

private fun arenaBackdropBaseline(groundY: Float, height: Float): Float =
    (if (groundY > 0f) groundY else height * .52f).coerceIn(0f, height)
