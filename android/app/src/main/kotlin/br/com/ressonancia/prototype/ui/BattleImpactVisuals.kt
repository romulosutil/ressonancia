package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import br.com.ressonancia.prototype.ui.vfx.BoundedColorCache
import br.com.ressonancia.prototype.ui.vfx.VFX_COLOR_CACHE_CAPACITY
import br.com.ressonancia.prototype.ui.vfx.VfxSprites
import br.com.ressonancia.prototype.ui.vfx.drawVfxSprite
import kotlin.math.cos
import kotlin.math.sin

/** One drawing kit per effect. Geometry and pens are reused across the visual clock. */
internal class BattleImpactInk(density: Float, val sprites: VfxSprites? = null) {
    val path = Path()
    val line = Stroke(1.6f * density, cap = StrokeCap.Round)
    val glow = Stroke(6f * density, cap = StrokeCap.Round)
    val elemental = ElementalInk()
    val slash = TaperedSlashInk()
    private val groundWaveBrushes = BoundedColorCache<Brush>(VFX_COLOR_CACHE_CAPACITY)

    internal fun groundWaveBrush(tint: Color): Brush =
        groundWaveBrushes[tint] ?: groundWaveBrushes.put(tint, createGroundWaveBrush(tint))

    internal val groundWaveBrushCacheSize: Int
        get() = groundWaveBrushes.size
}

internal fun createGroundWaveBrush(tint: Color): Brush = Brush.radialGradient(
    0.00f to tint.copy(alpha = .14f),
    0.55f to tint.copy(alpha = .08f),
    0.78f to tint.copy(alpha = .42f),
    0.92f to tint.copy(alpha = .16f),
    1.00f to Color.Transparent,
    center = Offset.Zero,
    radius = 1f
)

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
    val elementalPoint = if (footing == null) point else point + (footing - point) * (.73f + .19f * (1f - pulse))
    val time = if (reduced) .32f else (1f - pulse) * .47f + beat * .22f
    when (signature) {
        BattleSignature.EMBER -> {
            if (!reduced) {
                ink.slash.draw(this, point, radius * 1.32f, side, -17f + time * 27f, pulse)
            }
            drawFlameImpact(elementalPoint, radius * .87f, side, pulse, reduced, ink.elemental, time)
            if (!reduced) drawDebris(ink, point, radius, pulse, tint, side, false, 7)
        }
        BattleSignature.CRYSTAL -> {
            drawGroundWave(ink, elementalPoint, radius * .73f, tint, pulse * .67f, 1)
            drawIceImpact(elementalPoint, radius, side, pulse, reduced, ink.elemental, time)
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
            if (!reduced) {
                ink.slash.draw(this, point, radius * 1.17f, side, 13f - time * 29f, pulse)
                drawDebris(ink, point, radius, pulse, tint, side, false, 6)
            }
        }
    }
}

/** Traço de corte afilado, com núcleo aditivo e marcas descontínuas na trajetória. */
internal class TaperedSlashInk(tint: Color = Color(0xFFFF9D42)) {
    private val path = Path()
    private val edge = Stroke(.025f, cap = StrokeCap.Round)
    private val bloom = Stroke(.136f, cap = StrokeCap.Round)
    private val light = Brush.linearGradient(
        0f to Color.Transparent, .18f to tint.copy(alpha = .38f), .57f to tint,
        .77f to Color(0xFFFFF4D7), 1f to Color.Transparent,
        start = Offset(-1.15f, .48f), end = Offset(1.02f, -.83f))

    fun draw(scope: DrawScope, center: Offset, radius: Float, side: Float, angle: Float, pulse: Float) = with(scope) {
        translate(center.x, center.y) {
            rotate(angle * side, Offset.Zero) {
                scale(radius * side, radius, Offset.Zero) {
                    path.rewind()
                    path.moveTo(-1.18f, .56f)
                    path.cubicTo(-.23f, .99f, .87f, .31f, 1.02f, -.83f)
                    path.cubicTo(.45f, .16f, -.11f, .55f, -1.18f, .56f)
                    path.close()
                    drawPath(path, light, alpha = pulse * .40f, style = bloom, blendMode = BlendMode.Screen)
                    drawPath(path, light, alpha = pulse * .79f, blendMode = BlendMode.Plus)
                    path.rewind()
                    path.moveTo(-1.13f, .57f)
                    path.cubicTo(-.23f, .95f, .86f, .29f, 1.02f, -.83f)
                    drawPath(path, light, alpha = pulse, style = edge, blendMode = BlendMode.Plus)
                    for (i in 0..7) {
                        val t = i / 7f
                        val x = -.69f + t * 1.49f
                        val y = .63f - t * t * .92f
                        drawLine(Color(0xFFFFD38E), Offset(x, y), Offset(x + .09f, y - (.04f + t * .06f)),
                            .010f, alpha = pulse * (.32f + t * .57f))
                    }
                }
            }
        }
    }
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
    drawCircle(tint.copy(alpha = alpha * .24f), radius, center, blendMode = BlendMode.Screen)
    drawArc(tint, (1f - alpha) * 45f, 128f, false, center - Offset(radius, radius), Size(radius * 2f, radius * 2f),
        alpha = alpha * .46f, style = ink.glow, blendMode = BlendMode.Screen)
    drawArc(tint, (1f - alpha) * 45f + 180f, 128f, false, center - Offset(radius, radius), Size(radius * 2f, radius * 2f),
        alpha = alpha * .52f, style = ink.line, blendMode = BlendMode.Screen)
    for (i in 0 until count) {
        val a = i * 6.283185f / count + (1f - alpha) * .75f
        val pos = center + Offset(cos(a), sin(a)) * (radius * .88f)
        drawCircle(tint.copy(alpha = alpha * .42f), ink.line.width * 2.2f, pos, blendMode = BlendMode.Screen)
        drawCircle(Color(0xFFFFF4D2).copy(alpha = alpha * .75f), ink.line.width * .7f, pos, blendMode = BlendMode.Plus)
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
        val dx = cos(angle) * speed * (.29f + time) + side * time * speed * 1.32f
        val dy = sin(angle) * speed * (.38f + time) - time * speed * .87f + time * time * speed * .93f
        val point = center + Offset(dx, dy)
        if (crystal) {
            val twist = cos(angle + 4.6f * time) * .63f
            facet(ink.path, point, radius * .047f, radius * (.13f + (i % 2) * .051f), twist)
            drawPath(ink.path, if (i % 3 == 0) Color.White else tint, alpha = pulse * .8f)
        } else {
            val tail = point + Offset(-dx * .25f - side * speed * .11f, -dy * .19f + speed * .05f)
            drawLine(tint, point, tail, ink.line.width * .67f,
                StrokeCap.Round, alpha = pulse * .55f, blendMode = BlendMode.Screen)
            drawLine(Color(0xFFFFF6D6), point, point + (tail - point) * .37f, ink.line.width * .38f,
                StrokeCap.Round, alpha = pulse * .90f, blendMode = BlendMode.Plus)
        }
    }
}

private fun DrawScope.drawGroundWave(ink: BattleImpactInk, point: Offset, radius: Float, tint: Color, pulse: Float, count: Int) {
    val ringBrush = ink.groundWaveBrush(tint)
    val cy = point.y + radius * .48f
    for (index in 0 until count) {
        val w = radius * (.75f + (1f - pulse) * 1.4f + .33f * index)
        val h = w * .24f
        translate(point.x, cy) {
            scale(w, h, Offset.Zero) {
                drawCircle(ringBrush, 1f, Offset.Zero, alpha = pulse * (.84f - .22f * index), blendMode = BlendMode.Screen)
            }
        }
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
    val sprites = ink.sprites
    if (sprites != null) {
        val age = if (reduced) 0.34f else (1f - pulse)
        val span = frame.width * (1.26f + 0.32f * age)
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = point,
            widthPx = span,
            rotationDeg = age * 95f,
            alpha = pulse * 0.78f,
            blendMode = BlendMode.Screen,
            tint = tint
        )
        drawVfxSprite(
            image = sprites.arcaneAura,
            center = point,
            widthPx = span * 0.72f,
            rotationDeg = -age * 120f,
            flipX = -1f,
            alpha = pulse * 0.48f,
            blendMode = BlendMode.Screen,
            tint = Color(0xFFFFEAC9)
        )
    } else {
        drawFantasyDust(point, frame.width * (.75f + .26f * (1f - pulse)), 1f - pulse, pulse, tint, ink.elemental)
    }
}

internal fun DrawScope.drawGuardArrival(
    center: Offset, tint: Color, pulse: Float, reduced: Boolean, ink: BattleImpactInk
) {
    val radius = (24f + (1f - pulse) * 8f).dp.toPx()
    if (!reduced) drawRunes(ink, center, radius * 1.15f, tint, pulse * .64f, 6)
    drawCircle(tint.copy(alpha = pulse * .26f), radius * 1.05f, center, blendMode = BlendMode.Screen)
    drawCircle(tint.copy(alpha = pulse * .52f), radius * .86f, center, style = ink.glow, blendMode = BlendMode.Screen)
    drawCircle(Color(0xFFE4F8FF).copy(alpha = pulse * .65f), radius * .86f, center, style = ink.line, blendMode = BlendMode.Plus)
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
