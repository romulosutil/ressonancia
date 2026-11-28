package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Pigments and paths in local units. Every flame and prism reuses this geometry. */
internal class ElementalInk {
    val shape = Path()
    val fireShell = Brush.linearGradient(
        .0f to Color(0xFFD13B25), .43f to Color(0xFFFF5D22), .76f to Color(0xFFFFA32D),
        1f to Color(0xFFFFDD70), start = Offset(.19f, -1.32f), end = Offset(0f, .20f)
    )
    val fireCore = Brush.linearGradient(
        listOf(Color(0xFFFF9526), Color(0xFFFFD14B), Color(0xFFFFF5CA)),
        start = Offset(0f, -.78f), end = Offset(0f, .16f)
    )
    val iceLight = Brush.linearGradient(
        listOf(Color(0xFFF0FFFF), Color(0xFF99F0FF), Color(0xFF498FC9), Color(0xFF245789)),
        start = Offset(-.25f, -1.42f), end = Offset(.17f, .16f)
    )
    val iceShade = Brush.linearGradient(
        listOf(Color(0xFFA0D6F3), Color(0xFF3976B5), Color(0xFF152D54)),
        start = Offset(-.14f, -1.12f), end = Offset(.36f, .19f)
    )
    val emberAir = halo(Color(0xA1F66B29), Color(0x40A03B1E))
    val frostAir = halo(Color(0xA5AFEFFF), Color(0x3A457DB5))
    val contact = halo(Color(0xDA130D1A), Color(0x80482035))

    private fun halo(core: Color, fringe: Color) =
        Brush.radialGradient(listOf(core, fringe, Color.Transparent), Offset.Zero, 1f)
}

internal fun DrawScope.drawFlameImpact(
    point: Offset,
    radius: Float,
    side: Float,
    pulse: Float,
    reduced: Boolean,
    ink: ElementalInk
) {
    val spread = 1f - pulse
    translate(point.x, point.y + radius * .37f) {
        scale(radius, radius, Offset.Zero) {
            localHalo(ink.contact, Offset(0f, .16f), 1.15f, .24f, pulse * .62f)
            localHalo(ink.emberAir, Offset(0f, -.32f), 1.28f, .92f, pulse * .76f)
            for (i in 0 until 5) {
                val x = (i - 2) * (.29f + spread * .12f)
                val depth = if (i % 2 == 0) 0f else .19f
                val tongue = .60f + (1f - kotlin.math.abs(x) * .75f) * (.56f + (i % 3) * .1f)
                val lean = side * (.12f + .27f * spread) +
                    if (reduced) 0f else sin(i * 1.71f + spread * 7f) * .17f
                translate(x, depth) {
                    flameTongue(.22f + (i % 2) * .065f, tongue, lean, pulse * if (depth == 0f) .80f else 1f, ink)
                }
            }
        }
    }
}

/** The path curls at the tip and wraps back around a smaller hot inner tongue. */
private fun DrawScope.flameTongue(width: Float, height: Float, lean: Float, pulse: Float, ink: ElementalInk) {
    flameShape(ink.shape, width, height, lean)
    drawPath(ink.shape, ink.fireShell, alpha = pulse)
    flameShape(ink.shape, width * .53f, height * .63f, lean * .48f)
    drawPath(ink.shape, ink.fireCore, alpha = pulse * .97f)
}

private fun flameShape(path: Path, w: Float, h: Float, lean: Float) = with(path) {
    rewind()
    moveTo(-w * .91f, .13f)
    cubicTo(-w * 1.49f, -.25f * h, -w * .40f, -.46f * h, lean - w * .23f, -.74f * h)
    quadraticTo(lean + w * .04f, -.88f * h, lean - w * .15f, -h)
    cubicTo(lean + w * .65f, -.89f * h, lean + w * .56f, -.70f * h, lean + w * .22f, -.50f * h)
    quadraticTo(w * .27f, -.36f * h, w * .83f, -.56f * h)
    cubicTo(w * 1.46f, -.37f * h, w * 1.13f, -.13f * h, w * .89f, .12f)
    quadraticTo(w * .19f, .26f, -w * .91f, .13f)
    close()
}

internal fun DrawScope.drawIceImpact(
    point: Offset,
    radius: Float,
    side: Float,
    pulse: Float,
    reduced: Boolean,
    ink: ElementalInk
) {
    val expansion = if (reduced) 0f else (1f - pulse) * .19f
    translate(point.x, point.y + radius * .41f) {
        scale(radius, radius, Offset.Zero) {
            localHalo(ink.contact, Offset(0f, .15f), 1.14f, .25f, pulse * .63f)
            localHalo(ink.frostAir, Offset(0f, .07f), 1.18f, .35f, pulse * .89f)
            val spread = .66f + expansion
            translate(-spread, -.12f) { icePrism(.17f, .76f, -.33f, pulse * .85f, ink) }
            translate(spread, -.08f) { icePrism(.15f, .67f, .31f, pulse * .88f, ink) }
            translate(-side * .30f, -.10f) { icePrism(.22f, 1.19f, -side * .19f, pulse, ink) }
            translate(side * .28f, .13f) { icePrism(.25f, .92f, side * .30f, pulse, ink) }
            translate(-side * .27f, .21f) { icePrism(.12f, .45f, -side * .20f, pulse * .92f, ink) }
        }
    }
}

/** Three visible faces for each crystal, with a shaded side, a bevel, and a narrow specular edge. */
private fun DrawScope.icePrism(w: Float, h: Float, lean: Float, pulse: Float, ink: ElementalInk) {
    val path = ink.shape
    val top = Offset(lean, -h)
    val ridge = Offset(lean * .73f + w * .04f, -h * .72f)
    val left = Offset(lean * .63f - w * .77f, -h * .64f)
    val right = Offset(lean * .68f + w * .71f, -h * .66f)
    val foot = Offset(w * .17f, .17f)
    path.rewind()
    path.moveTo(left.x, left.y)
    path.lineTo(ridge.x, ridge.y)
    path.lineTo(foot.x, foot.y)
    path.lineTo(-w, .07f)
    path.close()
    drawPath(path, ink.iceLight, alpha = pulse)
    path.rewind()
    path.moveTo(ridge.x, ridge.y)
    path.lineTo(right.x, right.y)
    path.lineTo(w * .89f, .02f)
    path.lineTo(foot.x, foot.y)
    path.close()
    drawPath(path, ink.iceShade, alpha = pulse)
    path.rewind()
    path.moveTo(top.x, top.y)
    path.lineTo(right.x, right.y)
    path.lineTo(ridge.x, ridge.y)
    path.lineTo(left.x, left.y)
    path.close()
    drawPath(path, Color(0xFFD6F9FF), alpha = pulse * .92f)
    drawLine(Color(0xFFF1FFFF), top, ridge, .024f, StrokeCap.Round, alpha = pulse)
    drawLine(Color(0xFFD1F4FF), ridge, foot, .021f, StrokeCap.Round, alpha = pulse * .82f)
    drawLine(Color(0xFFB3DCFA), left, Offset(-w, .07f), .017f, StrokeCap.Round, alpha = pulse * .67f)
}

internal fun DrawScope.drawElementalTrail(
    signature: BattleSignature,
    tail: Offset,
    tip: Offset,
    ink: ElementalInk
) {
    val direction = tip - tail
    val reach = direction.getDistance()
    if (reach < 1f) return
    // Local up points down the flight path, while the two axes keep the elemental volume.
    val bearing = (atan2(direction.y, direction.x) * 57.29578f) + 90f
    val unit = (reach * .45f).coerceAtLeast(1f)
    val center = tip - direction * .32f
    translate(center.x, center.y) {
        rotate(bearing, Offset.Zero) {
            scale(unit, unit, Offset.Zero) {
                if (signature == BattleSignature.EMBER) {
                    localHalo(ink.emberAir, Offset(0f, -.15f), .80f, 1.25f, .85f)
                    translate(-.26f, .34f) { flameTongue(.26f, .88f, -.23f, .68f, ink) }
                    translate(.26f, .29f) { flameTongue(.24f, .96f, .31f, .74f, ink) }
                    flameTongue(.39f, 1.45f, .08f, .98f, ink)
                } else {
                    localHalo(ink.frostAir, Offset.Zero, .72f, 1.17f, .74f)
                    translate(-.24f, .35f) { icePrism(.14f, .66f, -.17f, .80f, ink) }
                    translate(.26f, .24f) { icePrism(.14f, .75f, .27f, .82f, ink) }
                    icePrism(.25f, 1.40f, .08f, .98f, ink)
                }
            }
        }
    }
}

internal fun DrawScope.drawFantasyDust(
    center: Offset,
    radius: Float,
    phase: Float,
    energy: Float,
    tint: Color,
    ink: ElementalInk
) {
    if (energy <= 0f || radius <= 0f) return
    localHalo(ink.frostAir, center, radius * 1.03f, radius * .55f, energy * .29f)
    for (i in 0 until 9) {
        val angle = i * 2.399963f + phase * 3.7f
        val spread = radius * (.49f + (i % 4) * .17f)
        val point = center + Offset(cos(angle) * spread, sin(angle) * spread * .52f - radius * phase * .20f)
        val r = radius * if (i % 3 == 0) .093f else .052f
        val color = when (i % 3) {
            0 -> Color(0xFFFFF1C9)
            1 -> tint
            else -> Color(0xFFD9C0FF)
        }
        if (i % 3 == 0) {
            val path = ink.shape
            path.rewind()
            path.moveTo(point.x, point.y - r * 1.70f)
            path.quadraticTo(point.x + r * .16f, point.y - r * .21f, point.x + r, point.y)
            path.quadraticTo(point.x + r * .18f, point.y + r * .21f, point.x, point.y + r * 1.70f)
            path.quadraticTo(point.x - r * .16f, point.y + r * .21f, point.x - r, point.y)
            path.quadraticTo(point.x - r * .18f, point.y - r * .21f, point.x, point.y - r * 1.70f)
            path.close()
            drawPath(path, color, alpha = energy)
        } else {
            drawCircle(color, r * .51f, point, alpha = energy * .77f)
            drawCircle(color, r * 1.19f, point, alpha = energy * .20f)
        }
    }
}

private fun DrawScope.localHalo(brush: Brush, point: Offset, rx: Float, ry: Float, alpha: Float) {
    if (rx <= 0f || ry <= 0f) return
    translate(point.x, point.y) {
        scale(rx, ry, Offset.Zero) { drawCircle(brush, 1f, Offset.Zero, alpha) }
    }
}
