package br.com.ressonancia.prototype.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Coplanar segments and a shaded interior keep the aim marker on the arena floor. */
internal class GroundTargetInk(tint: Color, private val focused: Boolean, density: Float) {
    private val light = Brush.radialGradient(
        listOf(tint.copy(alpha = .43f), tint.copy(alpha = .15f), Color.Transparent), Offset.Zero, 1f
    )
    private val dark = Brush.radialGradient(
        listOf(Color(0xD0141016), Color(0x60100D12), Color.Transparent), Offset.Zero, 1f
    )
    private val rim = tint.copy(alpha = if (focused) .97f else .58f)
    private val stroke = Stroke(density * if (focused) 1.5f else 1.1f, cap = StrokeCap.Round)

    fun draw(scope: DrawScope, feet: Offset, radius: Float, opacity: Float) = with(scope) {
        if (radius <= 0f || opacity <= 0f) return@with
        val height = radius * .24f
        val point = feet + Offset(0f, height * .15f)
        drawArenaLightEllipse(dark, point, radius * 1.11f, height * 1.32f, opacity * .78f)
        drawArenaLightEllipse(light, point, radius, height, opacity * if (focused) .92f else .46f)
        val start = point - Offset(radius, height)
        val ellipse = Size(radius * 2f, height * 2f)
        drawArc(rim, 15f, 150f, false, start, ellipse, alpha = opacity, style = stroke)
        drawArc(rim, 209f, 123f, false, start, ellipse, alpha = opacity * .47f, style = stroke)
    }
}

/** The cast shadow points away from the map's light; the paw-contact shadows are drawn separately. */
internal fun DrawScope.drawEnemyCastShadow(
    brush: Brush,
    feet: Offset,
    width: Float,
    height: Float,
    lift: Float,
    opacity: Float,
    floor: ArenaGround
) {
    val direction = if (floor == ArenaGround.GRID) -1f else 1f
    val center = feet + Offset(direction * width * (.21f + lift * .10f), -height * .23f)
    rotate(-13f * direction, center) {
        drawArenaLightEllipse(brush, center, width * (.63f + lift * .15f),
            height * (.10f + lift * .025f), opacity)
    }
}

/** Portraits sit over the HUD. Available, hovered and threatened portraits keep separate visual cues. */
internal fun Modifier.heroPortraitDepth(target: Color?, focused: Boolean, threat: Color?, affinity: Color): Modifier = drawWithCache {
    val radius = size.minDimension * .5f
    val at = Offset(size.width * .5f, size.height * .5f)
    val cast = Brush.radialGradient(
        listOf(Color(0xDD100B16), Color(0x7718121C), Color.Transparent), Offset.Zero, 1f
    )
    val ring = Stroke((if (focused) 1.75.dp else 1.15.dp).toPx(), cap = StrokeCap.Round)
    val edge = Stroke(.8.dp.toPx(), cap = StrokeCap.Round)
    onDrawWithContent {
        drawArenaLightEllipse(cast, at + Offset(2.dp.toPx(), radius * .84f), radius * 1.32f, radius * .48f)
        drawContent()
        val rim = (radius - edge.width).coerceAtLeast(0f)
        val region = Size(rim * 2f, rim * 2f)
        val top = at - Offset(rim, rim)
        drawArc(affinity, 190f, 142f, false, top, region, alpha = .64f, style = edge)
        drawArc(Color(0xE6121019), 17f, 148f, false, top, region, style = edge)
        if (target != null) {
            val r = radius + 2.dp.toPx()
            val outside = at - Offset(r, r)
            val ellipse = Size(r * 2f, r * 2f)
            drawArc(target, 18f, 145f, false, outside, ellipse, alpha = if (focused) 1f else .82f, style = ring)
            drawArc(target, 205f, 130f, false, outside, ellipse, alpha = if (focused) .89f else .52f, style = ring)
        }
        if (threat != null) drawArc(threat, 231f, 80f, false, top, region, style = ring)
    }
}

/** A dark recess and a lit front lip underneath the cards, with a notch at the measured insertion. */
internal fun Modifier.handTrayDepth(lipTint: Color, insertionX: Dp?, accepted: Boolean): Modifier = drawWithCache {
    val rim = minOf(12.dp.toPx(), size.width * .05f)
    val back = size.height * .80f
    val front = (size.height - 2.dp.toPx()).coerceAtLeast(back)
    val rise = 5.dp.toPx()
    val dark = Brush.verticalGradient(
        listOf(Color(0x08101116), Color(0xAF16131A), Color(0xE0121016)), back, front.coerceAtLeast(back + 1f)
    )
    val bed = Path().apply {
        moveTo(0f, front - rise)
        lineTo(rim, back)
        lineTo(size.width - rim, back)
        lineTo(size.width, front - rise)
        lineTo(size.width - 3.dp.toPx(), front)
        lineTo(3.dp.toPx(), front)
        close()
    }
    val lining = lipTint.copy(alpha = .43f)
    val guideX = insertionX?.toPx()?.coerceIn(rim, (size.width - rim).coerceAtLeast(rim))
    val notch = if (guideX != null) Path().apply {
        moveTo(guideX - 6.dp.toPx(), front - 6.dp.toPx())
        lineTo(guideX, front)
        lineTo(guideX + 6.dp.toPx(), front - 6.dp.toPx())
    } else null
    val guide = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round)
    onDrawBehind {
        drawPath(bed, dark)
        drawLine(Color(0xCC0E0A12), Offset(2.dp.toPx(), front), Offset(size.width - 2.dp.toPx(), front), 3.dp.toPx())
        drawLine(lining, Offset(rim, front - rise), Offset(size.width - rim, front - rise), 1.dp.toPx())
        if (notch != null) drawPath(notch, lipTint, alpha = if (accepted) 1f else .65f, style = guide)
    }
}

/** Shading inside the action slot frames the thumbnail without adding an outer rectangle. */
internal fun Modifier.actionInset(surface: Color, edge: Color): Modifier = drawWithCache {
    val corner = CornerRadius(5.dp.toPx())
    val well = Brush.verticalGradient(listOf(Color(0xEF15131B), surface.copy(alpha = .92f), Color(0xF016141C)))
    val rim = size.height - 1.7.dp.toPx()
    onDrawBehind {
        drawRoundRect(well, cornerRadius = corner)
        drawLine(Color(0xE009070D), Offset(5.dp.toPx(), 1.dp.toPx()), Offset(size.width - 5.dp.toPx(), 1.dp.toPx()), 1.dp.toPx())
        drawLine(edge.copy(alpha = .48f), Offset(5.dp.toPx(), rim), Offset(size.width - 5.dp.toPx(), rim), 1.dp.toPx())
    }
}
