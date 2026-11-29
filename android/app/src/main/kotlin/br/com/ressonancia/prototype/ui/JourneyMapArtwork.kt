package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import kotlin.math.ceil
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// The same route is used by the map and the traversal. Each curved segment has its own
// length so the pennant follows the actual ink line even when the map changes aspect ratio.
@Composable
internal fun JourneyMapArtwork(
    acts: Int,
    current: Int,
    finished: Boolean,
    compact: Boolean,
    pulse: FloatState,
    modifier: Modifier = Modifier,
    from: Int? = null,
    travel: FloatState? = null
) {
    val world = LocalWorldVisualTheme.current
    val volteria = world == VolteriaVisualTheme
    if (acts == 0) return
    Box(modifier.clip(RoundedCornerShape(if (compact) 7.dp else 12.dp))
        .paintedMaterial(if (volteria) world.assets.slatePanelRes else world.assets.parchmentPanelRes, parchment = !volteria)
        .drawWithCache {
            val corner = CornerRadius(if (compact) 7.dp.toPx() else 12.dp.toPx())
            val w = size.width
            val h = size.height
            val markSize = (if (compact) 10.dp else 16.dp).toPx()
            val margin = if (compact) 19.dp.toPx() else 26.dp.toPx()
            val mapWidth = (w - 2f * margin - if (compact) 54.dp.toPx() else 0f).coerceAtLeast(1f)
            val hills = floatArrayOf(.54f, .70f, .36f, .62f, .40f, .62f)
            val marks = List(acts) { i -> Offset(margin + mapWidth * i / (acts - 1).coerceAtLeast(1), h * hills[i % hills.size]) }
            val legs = marks.zipWithNext { a, b ->
                val dx = b.x - a.x
                Path().apply {
                    moveTo(a.x, a.y)
                    cubicTo(a.x + dx * .56f, a.y, b.x - dx * .56f, b.y, b.x, b.y)
                }
            }
            val distances = legs.map { leg -> PathMeasure().apply { setPath(leg, false) } }
            val routeReveal = Path()
            val routeLine = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            val routeShadow = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            val routeAhead = Stroke(
                1.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()))
            )
            val hairline = Stroke(1.dp.toPx(), join = StrokeJoin.Round)
            val fineLine = Stroke(.65.dp.toPx())
            val metal = if (volteria) Color(0xFFF1CD84) else Color(0xFFF3D18E)
            val ink = if (volteria) Color(0xFF071B25) else Color(0xFF321B16)
            val hint = if (volteria) Color(0xFF83B9BD) else Color(0xFFD4AD7C)
            val etching = if (volteria) Color(0xFF61C9D1) else Color(0xFFF2B06E)
            val ground = Brush.linearGradient(
                if (volteria) listOf(Color(0xFF1D4B55), Color(0xFF112B3E), Color(0xFF272948))
                else listOf(Color(0xFF815538), Color(0xFF4A2C21), Color(0xFF693D2A)),
                Offset.Zero, Offset(w, h)
            )
            val fog = JourneyFog(markSize * 2.95f, if (volteria) Color(0xFF528C9D) else Color(0xFFA89A86))
            val haloTint = if (volteria) world.defense else metal
            fun bloom(color: Color, radius: Float) =
                Brush.radialGradient(listOf(color, color.copy(alpha = .0f)), Offset.Zero, radius)
            val halo = bloom(haloTint.copy(alpha = .8f), markSize * 2.35f)
            val bossHalo = bloom(world.danger.copy(alpha = .76f), markSize * 2.4f)
            val shadow = bloom(Color(0xDF130F10), markSize * 1.42f)
            val well = Brush.radialGradient(listOf(androidx.compose.ui.graphics.lerp(ink, etching, .49f), ink, Color(0xFF161216)),
                Offset(-markSize * .38f, -markSize * .55f), markSize * 1.64f)
            val rim = Brush.linearGradient(listOf(ink, hint, Color(0xFFFFEDC2), ink, metal, ink),
                Offset(-markSize, -markSize), Offset(markSize, markSize))
            val relief = Brush.linearGradient(listOf(Color(0xFFF9EDD0), metal, hint, ink),
                Offset(0f, -markSize), Offset(markSize * .35f, markSize))
            val metallicTrail = Brush.linearGradient(listOf(hint, metal, Color(0xFFF9DF9F), hint, metal),
                Offset.Zero, Offset(w, h))
            val glint = Stroke(.85.dp.toPx(), cap = StrokeCap.Round)
            val wake = Path()
            val wakeStroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            val vignette = Brush.radialGradient(listOf(Color.Transparent, ink.copy(alpha = .57f)),
                Offset(w * .48f, h * .37f), w * .58f)
            val scenery = engravedTerrain(w, h, volteria)
            val terrain = ImageBitmap(ceil(w).toInt().coerceAtLeast(1), ceil(h).toInt().coerceAtLeast(1))
            CanvasDrawScope().draw(this, layoutDirection, Canvas(terrain), size) {
                drawRoundRect(ground, cornerRadius = corner, alpha = if (volteria) .61f else .38f)
                translate(0f, 1.dp.toPx()) { drawPath(scenery, ink, alpha = .52f, style = fineLine) }
                drawPath(scenery, etching, alpha = if (compact) .21f else .34f, style = fineLine)
                drawRect(vignette)
                drawRoundRect(hint.copy(alpha = .47f), cornerRadius = corner, style = hairline)
            }
            val landmarks = List(acts) { i -> mapLandmark(if (i == acts - 1) 4 else i % 4, volteria, markSize) }
            val pennant = glyph(markSize * .68f, -1f, .60f, -.87f, -.95f, .82f, -.83f, .34f, -.28f, -.70f, -.24f)
            val marker = glyph(markSize * .74f, 0f, .69f, -1f, -.18f, -.52f, -1.03f, .52f, -1.03f, 1f, -.18f)
            val markerLeft = glyph(markSize * .74f, 0f, .44f, -.75f, -.20f, -.42f, -.80f, 0f, -.80f)
            val markerRight = glyph(markSize * .74f, 0f, .44f, 0f, -.80f, .42f, -.80f, .75f, -.20f)
            val currentMark = current.coerceIn(marks.indices)

            onDrawBehind {
                val elapsed = pulse.floatValue
                val step = travel?.floatValue ?: 1f
                val leg = from?.let { distances.getOrNull(it) }
                val length = (leg?.length ?: 0f) * step
                val active = if (leg != null) leg.getPosition(length) else marks[currentMark]
                val completed = if (finished) acts else from ?: currentMark
                drawImage(terrain)

                for (i in legs.indices) {
                    drawPath(legs[i], ink.copy(alpha = .78f), style = routeShadow)
                    if (i < completed) {
                        drawPath(legs[i], haloTint, alpha = .26f, style = wakeStroke)
                        drawPath(legs[i], metallicTrail, style = routeLine)
                        translate(0f, -.55.dp.toPx()) { drawPath(legs[i], metal, alpha = .8f, style = glint) }
                    } else drawPath(legs[i], hint.copy(alpha = .65f), style = routeAhead)
                }
                if (leg != null && length > 0f) {
                    routeReveal.reset()
                    leg.getSegment(0f, length, routeReveal, true)
                    drawPath(routeReveal, metallicTrail, style = routeLine)
                    wake.reset()
                    leg.getSegment((length - markSize * 2.7f).coerceAtLeast(0f), length, wake, true)
                    drawPath(wake, haloTint, alpha = .34f, style = wakeStroke)
                    drawPath(wake, metal, style = glint)
                }
                for (i in marks.indices) {
                    val position = marks[i]
                    val future = i > currentMark
                    val distant = future || (i == currentMark && from != null)
                    val revealed = if (i == currentMark && from != null) (step * 1.7f - .7f).coerceIn(0f, 1f) else 0f
                    val inkStrength = if (distant) .56f + revealed * .44f else 1f
                    translate(position.x, position.y) {
                        if (i == marks.lastIndex) drawCircle(bossHalo, markSize * 2.4f, Offset.Zero,
                            .52f + .12f * sin(elapsed * 6.2831855f))
                        translate(markSize * .12f, markSize * .28f) {
                            drawCircle(shadow, markSize * 1.42f, Offset.Zero)
                        }
                        drawCircle(rim, markSize * 1.13f, Offset.Zero)
                        drawCircle(well, markSize * .95f, Offset.Zero)
                        translate(0f, 1.dp.toPx()) { drawPath(landmarks[i], ink) }
                        drawPath(landmarks[i], relief, alpha = inkStrength)
                        if (distant) fog.draw(this, elapsed, (1f - revealed) * .66f)
                        if (i < completed) translate(markSize * .82f, -markSize * .49f) {
                            drawPath(pennant, ink, style = routeShadow)
                            drawPath(pennant, metal)
                            drawLine(metal, Offset(-markSize * .67f, -markSize * .70f), Offset(-markSize * .67f, markSize * .49f), 1.dp.toPx())
                        }
                    }
                }
                if (!finished) {
                    val breath = sin(elapsed * 6.2831855f)
                    translate(active.x, active.y) {
                        drawCircle(halo, markSize * 2.4f, Offset.Zero, .69f + breath * .19f)
                        drawCircle(metal, markSize * (1.31f + breath * .08f), Offset.Zero, .74f, style = hairline)
                    }
                    val lift = if (from == null) 1.02f else .51f + .24f * kotlin.math.abs(sin(step * 31.415926f))
                    translate(active.x, active.y - markSize * lift) {
                        drawPath(marker, ink, style = routeShadow)
                        drawPath(marker, rim)
                        drawPath(markerLeft, relief)
                        drawPath(markerRight, well)
                        drawPath(marker, Color(0xFFFCE9B3), style = hairline)
                    }
                }
            }
        })
}

private fun engravedTerrain(w: Float, h: Float, volteria: Boolean): Path = Path().apply {
    if (volteria) {
        for (ring in 1..6) {
            val scale = .22f + ring * .15f
            for (axis in 0..2) {
                for (point in 0..96) {
                    val angle = point * (6.2831855f / 96f)
                    val x = w * scale * cos(angle) * .56f
                    val y = h * scale * sin(angle) * .53f
                    val px = w * .48f + x
                    val py = h * .54f + y + x * ((axis - 1) * .35f)
                    if (point == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
        }
        return@apply
    }

    // Each contour samples the same height field. Adjacent ridges therefore meet in valleys
    // instead of engraving intersecting rings. All sampling happens once, when the map is sized.
    val columns = 80
    val rows = 32
    val heights = Array(rows + 1) { row ->
        FloatArray(columns + 1) { col ->
            val x = col.toFloat() / columns
            val y = row.toFloat() / rows
            val ridge = 14f * x + 3.6f * y + .8f * sin(7f * y)
            .60f * cos(ridge) + .49f * sin(8f * x - 6f * y) + .24f * sin(16f * x + 11f * y) +
                .09f * cos(29f * x - 14f * y)
        }
    }
    val cornersX = intArrayOf(0, 1, 1, 0)
    val cornersY = intArrayOf(0, 0, 1, 1)
    for (level in -7..7) {
        val elevation = level * .17f
        for (row in 0 until rows) for (col in 0 until columns) {
            var startX = Float.NaN
            var startY = 0f
            for (edge in 0..3) {
                val next = (edge + 1) % 4
                val x = col + cornersX[edge]
                val y = row + cornersY[edge]
                val endX = col + cornersX[next]
                val endY = row + cornersY[next]
                val a = heights[y][x]
                val b = heights[endY][endX]
                if ((a < elevation) == (b < elevation)) continue
                val t = (elevation - a) / (b - a)
                val px = (x + t * (endX - x)) * w / columns
                val py = (y + t * (endY - y)) * h / rows
                if (startX.isNaN()) {
                    startX = px
                    startY = py
                } else {
                    moveTo(startX, startY)
                    lineTo(px, py)
                    startX = Float.NaN
                }
            }
        }
    }
}

private fun glyph(radius: Float, vararg points: Float): Path = Path().apply {
    moveTo(points[0] * radius, points[1] * radius)
    for (i in 2 until points.size step 2) lineTo(points[i] * radius, points[i + 1] * radius)
    close()
}

private fun mapLandmark(index: Int, volteria: Boolean, r: Float): Path {
    if (volteria) return when (index) {
        0 -> glyph(r, -.78f, .55f, -.78f, -.25f, -.48f, -.25f, -.48f, -.56f, -.17f, -.56f, -.17f, .23f, .12f, .23f, .12f, -.65f, .48f, -.65f, .48f, -.29f, .74f, -.29f, .74f, .55f)
        1 -> glyph(r, -.82f, .58f, -.26f, -.59f, .30f, -.59f, .82f, .58f, .30f, .58f, .03f, .03f, -.25f, .58f)
        2 -> glyph(r, -.78f, .34f, -.38f, -.04f, -.49f, -.36f, -.26f, -.61f, .07f, -.69f, -.04f, -.40f, .22f, -.23f, .47f, -.50f, .50f, -.15f, .31f, .09f, -.04f, .12f, -.49f, .63f)
        3 -> glyph(r, -.68f, -.50f, -.52f, -.67f, 0f, -.24f, .52f, -.67f, .68f, -.50f, .15f, -.07f, .46f, .63f, -.46f, .63f, -.15f, -.07f)
        else -> glyph(r, 0f, -.76f, .25f, -.25f, .72f, -.42f, .56f, .18f, .76f, .55f, .17f, .45f, 0f, .75f, -.17f, .45f, -.76f, .55f, -.56f, .18f, -.72f, -.42f, -.25f, -.25f)
    }
    return when (index) {
        0 -> glyph(r, -.75f, .40f, -.49f, .12f, -.39f, -.39f, -.16f, -.58f, -.08f, -.73f, .08f, -.73f, .16f, -.58f, .39f, -.39f, .49f, .12f, .75f, .40f, .75f, .50f, .20f, .50f, .12f, .67f, -.12f, .67f, -.20f, .50f, -.75f, .50f)
        1 -> glyph(r, -.81f, .63f, -.55f, .21f, -.11f, -.09f, -.10f, -.29f, -.40f, -.57f, .32f, -.55f, .53f, -.23f, .35f, .06f, .05f, .33f, .02f, .63f)
        2 -> glyph(r, -.79f, .60f, -.63f, .44f, -.32f, .49f, -.59f, .18f, -.34f, -.35f, -.17f, -.02f, .10f, -.76f, .38f, -.35f, .49f, .01f, .67f, -.14f, .62f, .26f, .36f, .48f, .63f, .44f, .80f, .60f)
        3 -> glyph(r, -.73f, .62f, -.73f, -.50f, -.48f, -.64f, -.48f, -.34f, -.20f, -.41f, -.20f, .40f, .13f, .40f, .13f, -.34f, .48f, -.55f, .68f, -.41f, .68f, .62f)
        else -> glyph(r, -.76f, -.45f, -.33f, -.16f, 0f, -.63f, .33f, -.16f, .76f, -.45f, .57f, .52f, -.57f, .52f)
    }
}
