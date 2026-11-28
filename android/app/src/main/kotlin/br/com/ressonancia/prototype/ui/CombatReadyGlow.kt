package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** O aro do Supremo conserva a luz de prontidão depois que o reflexo se dissipa. */
@Composable
internal fun Modifier.readyGlow(active: Boolean, reduced: Boolean, tint: Color, motionRunning: Boolean = true): Modifier {
    val glow = remember(active, reduced) { Animatable(if (active && !reduced) .6f else 0f) }
    LaunchedEffect(glow, motionRunning) {
        if (motionRunning && glow.value > 0f) glow.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
    }
    if (!active) return this
    return drawWithCache {
        val stroke = Stroke(1.dp.toPx())
        val aura = Stroke(4.dp.toPx())
        val inset = aura.width
        val topLeft = Offset(inset, inset)
        val outlineSize = Size((size.width - 2f * inset).coerceAtLeast(0f), (size.height - 2f * inset).coerceAtLeast(0f))
        val radius = CornerRadius(4.dp.toPx())
        onDrawWithContent {
            drawContent()
            drawRoundRect(tint, topLeft, outlineSize, radius, alpha = .42f, style = stroke)
            if (glow.value > 0f) drawRoundRect(tint, topLeft, outlineSize, radius, alpha = glow.value * .44f, style = aura)
        }
    }
}
