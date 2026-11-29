package br.com.ressonancia.prototype.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** One cycle follows the lifecycle-aware clock shared by the map. The paint stays still while a dialog covers the scene. */
@Composable
internal fun JourneyAtmosphere(modifier: Modifier, reducedMotion: Boolean) {
    val world = LocalWorldVisualTheme.current
    val phase = rememberMapPulse(!reducedMotion)
    Spacer(modifier.drawWithCache {
        val w = size.width
        val h = size.height
        val veil = Brush.verticalGradient(0f to world.background.copy(alpha = .73f),
            .25f to world.background.copy(alpha = .38f), .57f to world.background.copy(alpha = .61f),
            1f to world.background.copy(alpha = .91f))
        val vignette = Brush.radialGradient(listOf(Color.Transparent, world.background.copy(alpha = .63f)),
            Offset(w * .54f, h * .34f), h * .74f)
        val radius = 3.dp.toPx()
        val tint = if (world == VolteriaVisualTheme) world.defense else world.gold
        val mote = Brush.radialGradient(listOf(tint.copy(alpha = .77f), tint.copy(alpha = .21f), Color.Transparent),
            Offset.Zero, radius)
        onDrawBehind {
            drawRect(veil)
            drawRect(vignette)
            if (!reducedMotion) {
                val clock = phase.floatValue
                for (i in 0 until 12) {
                    val t = (clock + i * .381966f) % 1f
                    val x = w * ((i * .618034f) % 1f) + radius * 2f * sin(t * 6.283185f)
                    val y = h * (.74f * ((i * .41421f) % 1f) + .16f - t * .12f)
                    translate(x, y) { drawCircle(mote, radius, Offset.Zero, .58f * sin(t * 3.14159f)) }
                }
            }
        }
    })
}

/** Clouds share one shader per map. The same local coordinates work for every unrevealed stop. */
internal class JourneyFog(private val radius: Float, tint: Color) {
    private val brush = Brush.radialGradient(listOf(tint.copy(alpha = .78f), tint.copy(alpha = .38f), Color.Transparent),
        Offset.Zero, radius)
    private val shader = if (Build.VERSION.SDK_INT >= 33) CloudShader(radius, tint) else null

    fun draw(scope: DrawScope, phase: Float, opacity: Float) = with(scope) {
        if (Build.VERSION.SDK_INT >= 33 && shader != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
            shader.draw(this, phase, opacity)
        } else {
            val sway = sin(phase * 6.283185f)
            translate(-radius * .28f, radius * (.09f + sway * .09f)) { drawCircle(brush, radius, Offset.Zero, opacity * .72f) }
            translate(radius * .23f, -radius * .16f) { drawCircle(brush, radius, Offset.Zero, opacity * .62f) }
        }
    }
}

@RequiresApi(33)
private class CloudShader(private val radius: Float, tint: Color) {
    private val shader = RuntimeShader("""
        uniform float radius;
        uniform float2 drift;
        uniform float3 tint;
        float hash(float2 p) { return fract(sin(dot(p, float2(127.1,311.7))) * 43758.5453); }
        float noise(float2 p) {
            float2 i = floor(p), f = fract(p);
            f = f*f*(3.-2.*f);
            return mix(mix(hash(i), hash(i+float2(1,0)), f.x),
                       mix(hash(i+float2(0,1)), hash(i+float2(1,1)), f.x), f.y);
        }
        half4 main(float2 pos) {
            float2 uv = pos/radius;
            float2 p = uv*2.8 + drift;
            float n = .56*noise(p) + .29*noise(p*2.13+4.) + .15*noise(p*4.37);
            float edge = 1.-smoothstep(.14, 1., length(uv*float2(1.,1.23)));
            float a = edge*(.23+.69*smoothstep(.22,.77,n));
            return half4(tint*a, a);
        }
    """.trimIndent()).apply {
        setFloatUniform("radius", radius)
        setFloatUniform("tint", tint.red, tint.green, tint.blue)
    }
    private val paint = ShaderBrush(shader)

    fun draw(scope: DrawScope, phase: Float, opacity: Float) {
        val angle = phase * 6.283185f
        shader.setFloatUniform("drift", cos(angle) * .45f, sin(angle) * .45f)
        with(scope) { drawCircle(paint, radius, Offset.Zero, opacity) }
    }
}

/** Grazing light across the painted surface lifts the active choice without taking space from its text. */
internal fun Modifier.journeyInlay(tint: Color, active: Boolean) = drawWithCache {
    val glow = Brush.radialGradient(listOf(tint.copy(alpha = if (active) .32f else .11f), Color.Transparent),
        Offset(size.width * .15f, 0f), size.width.coerceAtLeast(1f) * .84f)
    val lip = Brush.horizontalGradient(listOf(Color.Transparent, tint.copy(alpha = if (active) .84f else .38f), Color.Transparent))
    val top = Offset(size.width, 0f)
    val thickness = 1.dp.toPx()
    onDrawBehind {
        drawRect(glow)
        drawLine(lip, Offset.Zero, top, thickness)
    }
}
