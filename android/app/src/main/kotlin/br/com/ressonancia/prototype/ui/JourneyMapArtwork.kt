package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.sin

// The same route is used by the map and the traversal. Each curved segment has its own
// length so the pennant follows the actual ink line even when the map changes aspect ratio.
@Composable
internal fun JourneyMapArtwork(
    acts: Int,
    current: Int,
    finished: Boolean,
    compact: Boolean,
    pulse: State<Float>,
    modifier: Modifier = Modifier,
    from: Int? = null,
    travel: State<Float>? = null
) {
    val world = LocalWorldVisualTheme.current
    val volteria = world == VolteriaVisualTheme
    Box(modifier.drawWithCache {
        val corner = CornerRadius(if (compact) 7.dp.toPx() else 12.dp.toPx())
        val w = size.width
        val h = size.height
        val markSize = (if (compact) 10.dp else 16.dp).toPx()
        val margin = if (compact) 19.dp.toPx() else 26.dp.toPx()
        val mapWidth = (w - 2f * margin - if (compact) 54.dp.toPx() else 0f).coerceAtLeast(1f)
        val hills = floatArrayOf(.54f, .70f, .36f, .62f, .40f, .62f)
        val marks = List(acts) { i -> Offset(margin + mapWidth * i / (acts - 1), h * hills[i]) }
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
        val fog = Brush.radialGradient(listOf(hint.copy(alpha = .27f), hint.copy(alpha = 0f)), center = Offset.Zero, radius = markSize * 3.9f)
        val halo = Brush.radialGradient(listOf(metal.copy(alpha = .58f), metal.copy(alpha = 0f)), center = Offset.Zero, radius = markSize * 2.4f)
        val scenery = engravedTerrain(w, h, volteria)
        val landmarks = List(acts) { i -> mapLandmark(if (i == acts - 1) 4 else i % 4, volteria, markSize) }
        val pennant = glyph(markSize * .68f, -1f, .60f, -.87f, -.95f, .82f, -.83f, .34f, -.28f, -.70f, -.24f)
        val marker = glyph(markSize * .74f, 0f, .69f, -1f, -.18f, -.52f, -1.03f, .52f, -1.03f, 1f, -.18f)
        val markerLeft = glyph(markSize * .74f, 0f, .44f, -.75f, -.20f, -.42f, -.80f, 0f, -.80f)
        val markerRight = glyph(markSize * .74f, 0f, .44f, 0f, -.80f, .42f, -.80f, .75f, -.20f)
        val currentMark = current.coerceIn(marks.indices)

        onDrawBehind {
            val elapsed = pulse.value
            val step = travel?.value ?: 1f
            val leg = from?.let { distances.getOrNull(it) }
            val length = (leg?.length ?: 0f) * step
            val active = if (leg != null) leg.getPosition(length) else marks[currentMark]
            val completed = if (finished) acts else from ?: currentMark
            drawRoundRect(ground, cornerRadius = corner)
            drawPath(scenery, etching, alpha = if (compact) .21f else .34f, style = fineLine)
            drawRoundRect(hint.copy(alpha = .67f), cornerRadius = corner, style = hairline)

            for (i in legs.indices) {
                drawPath(legs[i], ink.copy(alpha = .78f), style = routeShadow)
                if (i < completed) drawPath(legs[i], metal, style = routeLine)
                else drawPath(legs[i], hint.copy(alpha = .65f), style = routeAhead)
            }
            if (leg != null && length > 0f) {
                routeReveal.reset()
                leg.getSegment(0f, length, routeReveal, true)
                drawPath(routeReveal, metal, style = routeLine)
            }
            for (i in marks.indices) {
                val position = marks[i]
                val future = i > currentMark
                val distant = future || (i == currentMark && from != null)
                val revealed = if (i == currentMark && from != null) (step * 1.7f - .7f).coerceIn(0f, 1f) else 0f
                val inkStrength = if (distant) .56f + revealed * .44f else 1f
                translate(position.x, position.y) {
                    if (distant) drawCircle(fog, markSize * 3.9f, Offset.Zero, (1f - revealed) * .88f)
                    if (future && i == marks.lastIndex) {
                        val threat = .14f + .10f * (1f + sin(elapsed * 6.2831855f))
                        drawCircle(world.danger, markSize * 1.19f, Offset.Zero, threat, style = hairline)
                    }
                    drawCircle(ink, markSize * 1.03f, Offset.Zero, inkStrength * .95f)
                    drawCircle(if (distant) hint else metal, markSize * 1.05f, Offset.Zero, inkStrength, style = hairline)
                    drawPath(landmarks[i], if (distant) hint else metal, alpha = inkStrength)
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
                    drawPath(marker, metal)
                    drawPath(markerLeft, world.secondary)
                    drawPath(markerRight, world.defense)
                    drawPath(marker, Color(0xFFFCE9B3), style = hairline)
                }
            }
        }
    })
}

private fun engravedTerrain(w: Float, h: Float, volteria: Boolean): Path = Path().apply {
    if (volteria) {
        for (i in 0..5) {
            val x = w * (.08f + i * .17f)
            val y = h * (.20f + i % 2 * .07f)
            moveTo(x - w * .075f, y)
            lineTo(x, y)
            lineTo(x + w * .023f, y - h * .08f)
            lineTo(x + w * .053f, y - h * .08f)
            moveTo(x - w * .09f, h - y * .42f)
            lineTo(x - w * .018f, h - y * .42f)
            lineTo(x + w * .02f, h - y)
            lineTo(x + w * .07f, h - y)
        }
    } else {
        for (i in 0..7) {
            val x = w * (.05f + i * .13f)
            val y = if (i % 3 == 1) h * .25f else h * .81f
            val peak = h * (.14f + i % 3 * .065f)
            moveTo(x - w * .041f, y)
            lineTo(x - w * .008f, y - peak)
            lineTo(x + w * .003f, y - peak * .75f)
            lineTo(x + w * .016f, y - peak * .91f)
            lineTo(x + w * .05f, y)
            moveTo(x - w * .023f, y - peak * .45f)
            lineTo(x, y - peak * .54f)
            lineTo(x + w * .016f, y - peak * .62f)
        }
    }
    moveTo(w * .035f, h * .09f)
    lineTo(w * .092f, h * .09f)
    moveTo(w * .908f, h * .91f)
    lineTo(w * .965f, h * .91f)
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
