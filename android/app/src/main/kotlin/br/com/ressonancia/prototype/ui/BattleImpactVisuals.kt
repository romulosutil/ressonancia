package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** One drawing kit per effect. Geometry and pens are reused across the visual clock. */
internal class BattleImpactInk(density: Float) {
    val path = Path()
    val line = Stroke(1.6f * density, cap = StrokeCap.Round)
    val glow = Stroke(6f * density, cap = StrokeCap.Round)
    val elemental = ElementalInk()
}

internal fun DrawScope.drawBattleImpact(
    signature: BattleSignature,
    tint: Color,
    target: Offset,
    source: Offset,
    progress: Float,
    reduced: Boolean,
    count: Int,
    emphasized: Boolean,
    ink: BattleImpactInk,
    footing: Offset? = null
) {
    val beat = battleBeatAt(progress, count).coerceAtLeast(0)
    val pulse = if (reduced) .72f else battlePulseAt(progress, beat, count)
    if (pulse <= 0f) return
    val radius = (if (emphasized) 39.dp else 30.dp).toPx() * (1f + beat * .07f)
    val side = if ((source.x <= target.x) == (beat % 2 == 0)) 1f else -1f
    val point = target + Offset(if (reduced) 0f else beat % 2 * side * .16f * radius, 0f)
    val elementalPoint = if (footing == null) point else point + (footing - point) * (.56f + .25f * (1f - pulse))
    when (signature) {
        BattleSignature.EMBER -> {
            if (!reduced) {
                blade(ink.path, point + Offset(-side * radius * .2f, radius * .16f), radius * 1.25f, side, .37f)
                drawPath(ink.path, Color(0xFF6A3229), alpha = pulse * .46f)
            }
            drawFlameImpact(elementalPoint, radius, side, pulse, reduced, ink.elemental)
            if (!reduced) drawDebris(ink, point, radius, pulse, tint, side, false, 7)
        }
        BattleSignature.CRYSTAL -> {
            drawGroundWave(ink, elementalPoint, radius * .73f, tint, pulse * .67f, 1)
            drawIceImpact(elementalPoint, radius, side, pulse, reduced, ink.elemental)
            if (!reduced) drawDebris(ink, point, radius, pulse, tint, side, true, 8)
        }
        BattleSignature.MARK -> {
            val phase = if (reduced) 0f else (1f - pulse) * radius * .35f
            drawRunes(ink, point, radius * .83f + phase, tint, pulse, 6)
            facet(ink.path, point, radius * .28f, radius * .37f, 0f)
            drawPath(ink.path, tint, alpha = pulse * .22f)
            drawPath(ink.path, tint, alpha = pulse, style = ink.line)
        }
        BattleSignature.DETONATION, BattleSignature.DUET -> {
            drawGroundWave(ink, point, radius, tint, pulse, 2)
            drawRunes(ink, point, radius * (1.12f - pulse * .58f), tint, pulse * .73f, 8)
            if (!reduced) drawDebris(ink, point, radius, pulse, tint, side, true, 8)
        }
        else -> {
            drawGroundWave(ink, point, radius * .72f, tint, pulse, 1)
            if (!reduced) drawDebris(ink, point, radius, pulse, tint, side, false, 6)
        }
    }
}

private fun blade(path: Path, center: Offset, r: Float, side: Float, width: Float) {
    val x = r * side
    path.rewind()
    path.moveTo(center.x - 1.18f * x, center.y + .56f * r)
    path.cubicTo(center.x - .23f * x, center.y + .92f * r,
        center.x + .87f * x, center.y + .29f * r, center.x + 1.02f * x, center.y - .83f * r)
    path.cubicTo(center.x + .53f * x, center.y + (.27f - width) * r,
        center.x - .15f * x, center.y + (.65f - width) * r, center.x - 1.18f * x, center.y + .56f * r)
    path.close()
}

private fun facet(path: Path, center: Offset, x: Float, y: Float, tilt: Float) {
    path.rewind()
    path.moveTo(center.x - y * tilt, center.y - y)
    path.lineTo(center.x + x, center.y - y * .15f)
    path.lineTo(center.x + y * tilt * .5f, center.y + y * .72f)
    path.lineTo(center.x - x, center.y + y * .14f)
    path.close()
}

private fun DrawScope.drawRunes(ink: BattleImpactInk, center: Offset, radius: Float, tint: Color, alpha: Float, count: Int) {
    drawCircle(tint, radius, center, alpha = alpha * .46f, style = ink.line)
    drawCircle(tint, radius * .83f, center, alpha = alpha * .38f, style = ink.line)
    for (i in 0 until count) {
        val a = i * 6.283185f / count + (1f - alpha) * .75f
        val unit = Offset(cos(a), sin(a))
        drawLine(tint, center + unit * (radius * .75f), center + unit * (radius * 1.08f),
            ink.line.width, StrokeCap.Square, alpha = alpha)
    }
}

private fun DrawScope.drawDebris(
    ink: BattleImpactInk, center: Offset, radius: Float, pulse: Float, tint: Color,
    side: Float, crystal: Boolean, count: Int
) {
    val time = 1f - pulse
    for (i in 0 until count) {
        val angle = i * 2.399963f
        val speed = radius * (.51f + (i % 3) * .24f)
        val dx = cos(angle) * speed * (.7f + time) + side * time * speed * .45f
        val dy = sin(angle) * speed * (.5f + time) - time * speed * .41f + time * time * speed * .62f
        val point = center + Offset(dx, dy)
        if (crystal) {
            val twist = cos(angle + 4.6f * time) * .63f
            facet(ink.path, point, radius * .047f, radius * (.13f + (i % 2) * .051f), twist)
            drawPath(ink.path, if (i % 3 == 0) Color.White else tint, alpha = pulse * .8f)
        } else {
            drawLine(tint, point, point + Offset(-dx * .22f, -dy * .20f), ink.line.width,
                StrokeCap.Round, alpha = pulse * .72f)
            drawCircle(Color(0xFFFFF6D6), ink.line.width * .67f, point, alpha = pulse * .88f)
        }
    }
}

private fun DrawScope.drawGroundWave(ink: BattleImpactInk, point: Offset, radius: Float, tint: Color, pulse: Float, count: Int) {
    for (index in 0 until count) {
        val w = radius * (.75f + (1f - pulse) * 1.4f + .33f * index)
        val h = w * .24f
        val top = point + Offset(-w, radius * .48f - h)
        drawOval(tint, top, Size(w * 2f, h * 2f), alpha = pulse * .18f, style = ink.glow)
        drawOval(tint, top, Size(w * 2f, h * 2f), alpha = pulse * (.84f - .24f * index), style = ink.line)
    }
}

internal fun DrawScope.drawBattleTrail(
    signature: BattleSignature, tint: Color, trail: Offset, tip: Offset, ink: BattleImpactInk
) {
    if ((tip - trail).getDistanceSquared() < 1f) return
    when (signature) {
        BattleSignature.EMBER, BattleSignature.CRYSTAL -> drawElementalTrail(signature, trail, tip, ink.elemental)
        else -> {
            drawLine(tint, trail, tip, ink.glow.width, StrokeCap.Round, alpha = .38f)
            drawLine(Color(0xFFFFF0C3), trail, tip, ink.line.width, StrokeCap.Round, alpha = .91f)
        }
    }
}

internal fun DrawScope.drawDirectionalImpactFlash(
    target: Offset, source: Offset, tint: Color, strength: Float, ink: BattleImpactInk
) {
    if (strength <= 0f) return
    val vector = target - source
    val direction = vector / vector.getDistance().coerceAtLeast(1f)
    val length = 34.dp.toPx()
    val back = target - direction * length * .48f
    val front = target + direction * length
    drawLine(tint, back, front, ink.glow.width * 1.5f, StrokeCap.Round, alpha = strength * .43f)
    drawLine(Color(0xFFFFF4D2), back, front, ink.line.width, StrokeCap.Round, alpha = strength * .73f)
}

internal fun DrawScope.drawRankArrival(
    center: Offset, cardSize: Size, tint: Color, progress: Float, reduced: Boolean, ink: BattleImpactInk
) {
    val scale = rankUpScale(progress, reduced)
    val pulse = if (reduced) .66f else battleImpactPulse(progress)
    val frame = Size(cardSize.width * scale, cardSize.height * scale)
    val point = center + Offset(0f, frame.height * .29f)
    drawGroundWave(ink, point, frame.width * .54f, tint, pulse, if (reduced) 1 else 2)
    drawFantasyDust(point, frame.width * (.75f + .26f * (1f - pulse)), 1f - pulse, pulse, tint, ink.elemental)
}

internal fun DrawScope.drawGuardArrival(
    center: Offset, tint: Color, pulse: Float, reduced: Boolean, ink: BattleImpactInk
) {
    val radius = (22f + (1f - pulse) * 7f).dp.toPx()
    if (!reduced) drawRunes(ink, center, radius * 1.15f, tint, pulse * .77f, 6)
    val path = ink.path
    path.rewind()
    path.moveTo(center.x, center.y - radius)
    path.lineTo(center.x + radius * .79f, center.y - radius * .56f)
    path.lineTo(center.x + radius * .66f, center.y + radius * .43f)
    path.lineTo(center.x, center.y + radius)
    path.lineTo(center.x - radius * .66f, center.y + radius * .43f)
    path.lineTo(center.x - radius * .79f, center.y - radius * .56f)
    path.close()
    drawPath(path, tint, alpha = pulse * .24f)
    drawPath(path, tint, alpha = pulse * .92f, style = ink.line)
    drawLine(tint, center - Offset(0f, radius), center + Offset(0f, radius), ink.line.width, alpha = pulse * .59f)
    drawLine(tint, center + Offset(-radius * .73f, -.20f * radius),
        center + Offset(radius * .73f, -.20f * radius), ink.line.width, alpha = pulse * .55f)
}

/** Bridge stays connected through transit, with a visible packet arriving at the real hand edge. */
internal fun DrawScope.drawBridgeArc(
    from: Offset, to: Offset, progress: Float, depth: Float, ink: BattleImpactInk, reduced: Boolean
) {
    val tint = BattleSignature.DUET.tint
    val strength = if (reduced) .56f else 1f - .78f * (progress - BATTLE_IMPACT).coerceAtLeast(0f) / (1f - BATTLE_IMPACT)
    val path = ink.path
    path.rewind()
    path.moveTo(from.x, from.y)
    path.quadraticTo((from.x + to.x) / 2f, (from.y + to.y) / 2f - depth * 2f, to.x, to.y)
    drawPath(path, tint, alpha = strength * .28f, style = ink.glow)
    drawPath(path, tint, alpha = strength * .84f, style = ink.line)
    if (!reduced && progress < BATTLE_IMPACT) {
        val tip = battleBridgePoint(from, to, progress, depth)
        drawFantasyDust(tip, 13.dp.toPx(), progress, strength, tint, ink.elemental)
    }
}

internal fun DrawScope.drawPromotionThread(
    from: Offset, target: Offset, progress: Float, ink: BattleImpactInk
) {
    val tint = BattleSignature.DUET.tint
    val flight = battleFlightProgress(progress)
    val width = (1f - flight) * 27.dp.toPx()
    val tip = from + (target - from) * (.42f + flight * .58f)
    val path = ink.path
    for (i in -1..1) {
        path.rewind()
        val bend = width * i
        path.moveTo(from.x, from.y)
        path.cubicTo(from.x + bend, from.y - 16.dp.toPx(), tip.x - bend, tip.y + 24.dp.toPx(), tip.x, tip.y)
        drawPath(path, tint, alpha = if (i == 0) .82f else .30f, style = ink.line)
    }
    val loop = ((flight - .48f) * 1.92f).coerceIn(0f, 1f)
    if (loop > 0f) {
        val widthPx = 52.dp.toPx() * loop
        val heightPx = 17.dp.toPx() * loop
        drawOval(tint, target - Offset(widthPx / 2, heightPx * .24f),
            Size(widthPx, heightPx), alpha = loop * .76f, style = ink.line)
        drawFantasyDust(target, 22.dp.toPx(), flight, loop * .82f, tint, ink.elemental)
    }
}

internal fun DrawScope.drawDuetClimax(
    rhen: Offset, ilsa: Offset, focalPoint: Offset, progress: Float, reduced: Boolean, ink: BattleImpactInk
) {
    val t = battleFlightProgress(progress)
    val pulse = if (reduced) .70f else battleImpactPulse(progress)
    val center = Offset((rhen.x + ilsa.x) / 2f, (rhen.y + ilsa.y) / 2f) * .43f + focalPoint * .57f
    if (reduced || progress >= BATTLE_IMPACT) {
        val gold = BattleSignature.DUET.tint
        val radius = 29.dp.toPx()
        drawGroundWave(ink, center, radius, gold, pulse, 2)
        drawRunes(ink, center, radius * (.64f + (1f - pulse) * .86f), gold, pulse, 8)
        if (!reduced) {
            drawBattleTrail(BattleSignature.DUET, gold, center, focalPoint, ink)
            drawDebris(ink, center, radius, pulse, gold, 1f, true, 8)
        }
        return
    }
    val rhenTip = rhen + (center - rhen) * t
    val ilsaTip = ilsa + (center - ilsa) * t
    val tail = (t - .44f).coerceAtLeast(0f)
    drawBattleTrail(BattleSignature.EMBER, BattleSignature.EMBER.tint, rhen + (center - rhen) * tail, rhenTip, ink)
    drawBattleTrail(BattleSignature.CRYSTAL, BattleSignature.CRYSTAL.tint, ilsa + (center - ilsa) * tail, ilsaTip, ink)
}
