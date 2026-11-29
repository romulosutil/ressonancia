package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Mantém a pintura e a perspectiva do piso fixas em relação ao palco. */
@Composable
internal fun BattleSceneBackdrop(
    resource: Int,
    label: String?,
    groundY: Float,
    modifier: Modifier = Modifier,
    groundFraction: Float = .79f,
    reducedMotion: Boolean = true,
    camera: () -> Offset = { Offset.Zero }
) {
    val backgroundColor = LocalWorldVisualTheme.current.background
    val volteria = remember(resource) { VolteriaBackdrop.ofRes(resource) }
    val ground = remember(resource) { ArenaGround.of(resource) }
    val lighting = ArenaLighting.of(resource)
    val image = battleBitmapResource(volteria?.combatPainting ?: resource)
    val painting = remember(image, volteria, ground, groundY, groundFraction, backgroundColor, lighting) {
        Modifier.drawWithCache {
            val baseline = (if (groundY > 0f) groundY else size.height * .52f).coerceIn(0f, size.height)
            val depth = (if (volteria != null) 46.dp else 55.dp).toPx()
            val imageHeight = size.width / image.width * image.height
            val imageStart = IntOffset(0, (baseline - imageHeight * groundFraction).roundToInt())
            val imageSize = IntSize(size.width.roundToInt(), imageHeight.roundToInt())
            val cover = Brush.verticalGradient(listOf(backgroundColor.copy(alpha = .40f), Color.Transparent),
                startY = 0f, endY = (baseline * .58f).coerceAtLeast(1f))
            val horizon = ArenaHorizonLight(size.width, size.height, baseline, lighting)
            val floor = ArenaFloorSketch(size.height, baseline, ground, depth)
            onDrawBehind {
                if (imageSize.width > 0 && imageSize.height > 0)
                    drawImage(image, dstOffset = imageStart, dstSize = imageSize)
                drawRect(cover)
                horizon.draw(this)
                floor.draw(this, size.width)
            }
        }
    }
    Box(modifier.testTag("combat-background").background(backgroundColor)
        .semantics { if (label != null) contentDescription = label }
        .graphicsLayer {
            val travel = if (reducedMotion) Offset.Zero else camera()
            scaleX = 1f + .013f * travel.y
            scaleY = scaleX
            translationX = (4f * travel.x).dp.toPx()
        }) {
        Box(Modifier.fillMaxSize().then(painting))
        HorizonAtmosphere(lighting, image, groundY, groundFraction, reducedMotion)
    }
}
