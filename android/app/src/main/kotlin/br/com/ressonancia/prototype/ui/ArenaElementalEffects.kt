package br.com.ressonancia.prototype.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class Particle(val phase: Float, val drift: Float, val lift: Float, val size: Float, val twist: Float)

/** As partículas são amostras fixas. O relógio do replay pode pausar ou voltar sem reconstruir a emissão. */
internal class ElementalInk {
    val shape = Path()
    val iceEdge = Stroke(.021f, cap = StrokeCap.Round)
    val iceLight = Brush.linearGradient(
        0f to Color(0xFFE0F7FF), .37f to Color(0xFF9DE5F4), .67f to Color(0xFF4382A9),
        1f to Color(0xFF1C374B), start = Offset(-.15f, -.85f), end = Offset(.20f, .25f)
    )
    val emberAir = halo(Color(0xD6FFF3B0), Color(0x9AFF7B00), Color(0x629E1B00))
    val frostAir = halo(Color(0x78D8F4FF), Color(0x5B7FAEC1), Color(0x2A345B7D))
    val contact = halo(Color(0xB4000610), Color(0x690B0F1B), Color(0x26181B2A))
    private val particles = Array(26) { i ->
        Particle(((i * 37 + 5) % 89) / 89f, ((i * 23 + 3) % 41) / 20f - 1f,
            .57f + (i % 11) * .086f, .055f + (i % 9) * .023f, i * 2.399963f)
    }
    private val fire = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        runCatching { TurbulentFire() }.getOrNull() else null

    fun drawFire(scope: DrawScope, time: Float, energy: Float, side: Float, reduced: Boolean) = with(scope) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && fire != null &&
            drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
            fire.draw(this, time, energy, side)
        } else {
            for (i in 0 until 9) {
                val p = particles[i]
                val t = cycle(p.phase + time * .94f)
                val x = p.drift * (.40f + t * .21f) + sin(time * 9f + p.twist) * .16f * t + side * t * .21f
                localHalo(emberAir, Offset(x, .03f - t * p.lift), p.size * (1.4f + t),
                    p.size * (2.1f + t), energy * (1f - t) * .93f, BlendMode.Plus)
            }
        }
        for (i in 0 until (if (reduced) 8 else particles.size)) {
            val p = particles[i]
            val t = cycle(p.phase + time * p.lift)
            val x = p.drift * (.48f + t * .62f) + sin(t * 5.3f + p.twist) * .20f + side * t * .26f
            val y = .12f - t * (1.05f + p.lift)
            val flicker = .62f + .38f * cos(t * 23f + p.twist)
            val alpha = energy * (1f - t) * flicker
            val glow = p.size * (.19f + .26f * (1f - t))
            val at = Offset(x, y)
            drawLine(Color(0xFFFF7B00), at + Offset(-.035f * side, glow * 3.6f), at,
                glow * .55f, StrokeCap.Round, alpha = alpha, blendMode = BlendMode.Screen)
            drawCircle(Color(0xFFFFF3B0), glow * .42f, at, alpha * .94f, blendMode = BlendMode.Plus)
        }
    }

    fun drawSnow(scope: DrawScope, time: Float, energy: Float, side: Float, reduced: Boolean) = with(scope) {
        for (i in 0 until (if (reduced) 6 else 15)) {
            val p = particles[i]
            val t = cycle(p.phase + time * .72f)
            val x = p.drift * (.47f + t * .85f) + side * t * .26f
            val y = .05f - sin(t * 2.68f) * p.lift
            val at = Offset(x, y)
            val extent = p.size * .60f
            val alpha = energy * (1f - t * .78f)
            rotate(p.twist * 39f + t * 245f, at) {
                drawLine(Color(0xFFE0F7FF), at - Offset(extent, extent * .53f),
                    at + Offset(extent, extent * .53f), extent * .32f, StrokeCap.Round, alpha = alpha)
                drawLine(Color(0xFF9BCDDF), at - Offset(extent * .37f, -extent * .63f),
                    at + Offset(extent * .37f, -extent * .63f), extent * .20f, alpha = alpha * .7f)
            }
        }
    }

    private fun halo(hot: Color, mid: Color, outer: Color) =
        Brush.radialGradient(0f to hot, .34f to mid, .69f to outer, 1f to Color.Transparent,
            center = Offset.Zero, radius = 1f)
}

private fun cycle(t: Float): Float = t - kotlin.math.floor(t)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class TurbulentFire {
    private val shader = RuntimeShader(
        """
        uniform float clock;
        uniform float lean;
        float noise(float2 p) {
            float2 cell = floor(p);
            float2 t = fract(p);
            t = t * t * (3.0 - 2.0 * t);
            float4 q = float4(dot(cell, float2(127.1,311.7)), 0.0, 0.0, 0.0);
            q.yzw = q.xxx + float3(127.1,311.7,438.8);
            q = fract(sin(q) * 43758.5453);
            return mix(mix(q.x,q.y,t.x),mix(q.z,q.w,t.x),t.y);
        }
        half4 main(float2 xy) {
            float rise = clamp(-xy.y / 1.57, 0.0, 1.0);
            float2 drift = float2(xy.x - lean * rise * 0.24, xy.y);
            float2 stream = drift * float2(4.0,3.7) + float2(0.0,clock*6.2);
            float n = 0.72 * noise(stream) + 0.28 * noise(stream * 2.47);
            float body = 1.0 - length(float2(drift.x * (1.12 + rise * 0.92), (xy.y + 0.51) * 0.91));
            float heat = body + (n - 0.52) * (0.64 + rise * 0.74);
            float a = smoothstep(0.17, 0.68, heat) * smoothstep(-1.59,-1.18,xy.y) *
                (1.0 - smoothstep(0.03,0.30,xy.y));
            float3 color = mix(float3(.62,.106,0.0),float3(1.0,.48,0.0),smoothstep(.27,.74,heat));
            color = mix(color,float3(1.0,.953,.69),smoothstep(.68,1.06,heat));
            return half4(color * a,a);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, time: Float, energy: Float, side: Float) {
        shader.setFloatUniform("clock", time)
        shader.setFloatUniform("lean", side)
        scope.drawRect(brush, Offset(-1.18f, -1.60f), androidx.compose.ui.geometry.Size(2.36f, 1.92f),
            alpha = energy * .84f, blendMode = BlendMode.Plus)
    }
}

internal fun DrawScope.drawFlameImpact(
    point: Offset, radius: Float, side: Float, pulse: Float, reduced: Boolean, ink: ElementalInk, time: Float = .57f
) {
    if (pulse <= 0f || radius <= 0f) return
    translate(point.x, point.y + radius * .16f) {
        scale(radius, radius, Offset.Zero) {
            localHalo(ink.contact, Offset(0f, .16f), 1.14f, .23f, pulse * .70f)
            localHalo(ink.emberAir, Offset(0f, -.12f), .96f, .72f, pulse * .34f, BlendMode.Screen)
            ink.drawFire(this, if (reduced) .57f else time, pulse, side, reduced)
        }
    }
}

internal fun DrawScope.drawIceImpact(
    point: Offset, radius: Float, side: Float, pulse: Float, reduced: Boolean, ink: ElementalInk, time: Float = .46f
) {
    if (pulse <= 0f || radius <= 0f) return
    val spread = 1f - pulse
    val moment = if (reduced) .46f else time
    translate(point.x, point.y + radius * .30f) {
        scale(radius, radius, Offset.Zero) {
            localHalo(ink.contact, Offset(.23f, .10f), 1.28f, .20f, pulse * .84f)
            for (i in 0 until 4) {
                val wave = sin(moment * 3.4f + i * 1.8f) * .17f
                val mid = Offset((i - 1.5f) * (.38f + spread * .32f) + wave, .09f + (i % 2) * .09f)
                localHalo(ink.frostAir, mid, .56f + .31f * spread, .13f + .049f * i, pulse * .55f, BlendMode.Screen)
            }
            for (i in 0 until 6) {
                val x = (i - 2.5f) * (.25f + spread * .12f)
                val height = (.33f + ((i * 17 + 9) % 13) * .049f) * (.72f + pulse * .28f)
                translate(x, (i % 3) * .081f) {
                    crystal(.072f + (i % 3) * .024f, height, x * .47f + side * .09f, pulse, ink)
                }
            }
            ink.drawSnow(this, moment, pulse, side, reduced)
        }
    }
}

private fun DrawScope.crystal(w: Float, h: Float, lean: Float, alpha: Float, ink: ElementalInk) {
    val path = ink.shape
    val tip = Offset(lean, -h)
    val cut = Offset(lean * .66f - w * .70f, -h * .71f)
    val edge = Offset(lean * .81f + w * .54f, -h * .59f)
    val ridge = Offset(lean * .68f - w * .04f, -h * .51f)
    val heel = Offset(-w * .12f, .08f)
    val bevel = Offset(w * .65f, -.01f)
    path.rewind()
    path.moveTo(tip.x, tip.y)
    path.lineTo(cut.x, cut.y)
    path.lineTo(-w, -.06f)
    path.lineTo(heel.x, heel.y)
    path.lineTo(bevel.x, bevel.y)
    path.lineTo(edge.x, edge.y)
    path.close()
    drawPath(path, ink.iceLight, alpha = alpha)
    drawPath(path, Color(0xFFD0EEFA), alpha = alpha * .53f, style = ink.iceEdge)
    path.rewind()
    path.moveTo(tip.x, tip.y)
    path.lineTo(edge.x, edge.y)
    path.lineTo(bevel.x, bevel.y)
    path.lineTo(heel.x, heel.y)
    path.lineTo(ridge.x, ridge.y)
    path.close()
    drawPath(path, Color(0xFF204057), alpha = alpha * .64f)
    drawLine(Color(0xFFE0F7FF), tip, ridge, .024f, StrokeCap.Round, alpha = alpha)
    drawLine(Color(0xFFD7F9FF), ridge, heel, .015f, StrokeCap.Round, alpha = alpha * .70f)
    for (i in 1..3) {
        val a = cut + (Offset(-w, -.06f) - cut) * (i * .21f)
        val b = ridge + (heel - ridge) * (i * .17f)
        drawLine(Color(0xFFDCF7FF), a, b, .009f, alpha = alpha * .32f)
    }
}

internal fun DrawScope.drawElementalTrail(signature: BattleSignature, tail: Offset, tip: Offset, ink: ElementalInk) {
    val direction = tip - tail
    val reach = direction.getDistance()
    if (reach < 1f) return
    val center = tip - direction * .32f
    val unit = reach * .43f
    translate(center.x, center.y) {
        rotate(atan2(direction.y, direction.x) * 57.29578f + 90f, Offset.Zero) {
            scale(unit, unit, Offset.Zero) {
                if (signature == BattleSignature.EMBER) {
                    ink.drawFire(this, reach * .012f, .72f, -.40f, false)
                } else {
                    localHalo(ink.frostAir, Offset.Zero, .73f, 1.10f, .80f, BlendMode.Screen)
                    crystal(.11f, .72f, -.08f, .90f, ink)
                    ink.drawSnow(this, reach * .014f, .83f, .42f, false)
                }
            }
        }
    }
}

internal fun DrawScope.drawFantasyDust(center: Offset, radius: Float, phase: Float, energy: Float, tint: Color, ink: ElementalInk) {
    if (energy <= 0f || radius <= 0f) return
    localHalo(ink.frostAir, center, radius * 1.03f, radius * .55f, energy * .28f)
    for (i in 0 until 9) {
        val angle = i * 2.399963f + phase * 3.1f
        val spread = radius * (.44f + (i % 4) * .16f)
        val axis = Offset(cos(angle), sin(angle) * .54f)
        val point = center + axis * spread - Offset(0f, radius * phase * .22f)
        val moteR = radius * (.026f + (i % 3) * .014f)
        drawCircle(tint, radius = moteR * 2.1f, center = point, alpha = energy * .28f, blendMode = BlendMode.Screen)
        drawCircle(Color(0xFFFFEAC9), radius = moteR * .85f, center = point, alpha = energy * .68f, blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.localHalo(brush: Brush, point: Offset, rx: Float, ry: Float, alpha: Float,
    blend: BlendMode = BlendMode.SrcOver) {
    if (rx <= 0f || ry <= 0f || alpha <= 0f) return
    translate(point.x, point.y) {
        scale(rx, ry, Offset.Zero) { drawCircle(brush, 1f, Offset.Zero, alpha, blendMode = blend) }
    }
}
