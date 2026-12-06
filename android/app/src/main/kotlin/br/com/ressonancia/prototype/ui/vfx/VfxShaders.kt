package br.com.ressonancia.prototype.ui.vfx

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Luz na borda voltada ao horizonte, amostrada da transparência da própria pintura. */
@RequiresApi(33)
internal class SpriteLightShaderHolder {
    private val shader = RuntimeShader("""
        uniform shader art;
        uniform float2 extent;
        uniform float side;
        uniform float veil;
        uniform float3 sky;
        uniform float4 bounce;
        half4 main(float2 p) {
            half4 base = art.eval(p);
            float2 uv = p / extent;
            float facing = side > 0.0 ? 1.0 - uv.x : uv.x;
            float neighbor = art.eval(p - float2(side * extent.x * 0.012, extent.y * 0.006)).a;
            float rim = max(base.a - neighbor, 0.0);
            float key = facing * (1.0 - 0.5 * uv.y);
            half3 rgb = mix(base.rgb, sky * base.a, veil + 0.09 * key + 0.31 * rim);
            float reflected = smoothstep(0.16, 0.95, uv.y) * bounce.a;
            return half4(mix(rgb, bounce.rgb * base.a, reflected), base.a);
        }
    """)

    fun configure(
        texture: android.graphics.Shader,
        width: Float,
        height: Float,
        direction: Float,
        air: Float,
        tint: Color,
        reflection: Color?
    ): RuntimeShader {
        shader.setInputShader("art", texture)
        shader.setFloatUniform("extent", width, height)
        shader.setFloatUniform("side", direction)
        shader.setFloatUniform("veil", air)
        shader.setFloatUniform("sky", tint.red, tint.green, tint.blue)
        val color = reflection ?: Color.Transparent
        shader.setFloatUniform("bounce", color.red, color.green, color.blue, color.alpha * .34f)
        return shader
    }
}

@RequiresApi(33)
internal fun spriteLightShader(texture: android.graphics.Shader, width: Float, height: Float,
    direction: Float, air: Float, tint: Color, reflection: Color?): android.graphics.Shader =
    SpriteLightShaderHolder().configure(texture, width, height, direction, air, tint, reflection)

private const val AGSL_NOISE_LIB = """
    float hash21(float2 p) {
        p = fract(p * float2(123.34, 456.21));
        p += dot(p, p + 45.32);
        return fract(p.x * p.y);
    }
    float vnoise(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        f = f * f * (3.0 - 2.0 * f);
        float a = hash21(i);
        float b = hash21(i + float2(1.0, 0.0));
        float c = hash21(i + float2(0.0, 1.0));
        float d = hash21(i + float2(1.0, 1.0));
        return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
    }
    float fbm3(float2 p) {
        float sum = 0.0;
        float amp = 0.52;
        float2x2 rot = float2x2(0.80, 0.60, -0.60, 0.80);
        for (int i = 0; i < 3; ++i) {
            sum += amp * vnoise(p);
            p = rot * p * 2.03 + float2(17.1, 31.7);
            amp *= 0.48;
        }
        return sum;
    }
"""

/**
 * Shader AGSL de atmosfera de Vitória (API 33+):
 * Feixes volumétricos suaves (God Rays) emanando do foco no chão sem nenhuma aresta reta,
 * combinados a uma piscina de luz âmbar/dourada com cintilação orgânica por FBM.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class VictoryAtmosphereShader {
    private val shader = RuntimeShader(
        """
        uniform float clock;
        uniform float fade;
        uniform float aspect;
        uniform float originY;
        $AGSL_NOISE_LIB
        half4 main(float2 uv) {
            float2 d = float2((uv.x - 0.5) * aspect, originY - uv.y);
            float dist = length(d);
            float2 dir = d / max(dist, 0.0005);
            float upward = smoothstep(-0.22, 0.42, dir.y);
            float lateral = exp(-abs(dir.x) * 2.15);
            float falloff = smoothstep(1.05, 0.04, dist);

            float t = clock * 6.283185;
            float driftA = sin(t) * 0.22;
            float driftB = cos(t) * 0.22;
            float2 shaftCoord = dir.xy * float2(4.2, 2.1) + float2(driftA, driftB);
            float n1 = fbm3(shaftCoord);
            float n2 = fbm3(dir.xy * float2(8.5, 3.6) - float2(driftB, driftA));
            float rays = smoothstep(0.28, 0.78, n1 * 0.65 + n2 * 0.42) * upward * lateral * falloff;

            float2 poolCoord = float2(d.x * 1.45, (uv.y - originY) * 4.8);
            float poolDist = length(poolCoord);
            float poolNoise = 0.80 + 0.35 * fbm3(poolCoord * 3.2 + float2(driftA * 2.0, -driftB * 2.0));
            float pool = exp(-poolDist * poolDist * 7.5) * poolNoise;

            float core = exp(-dist * dist * 42.0);
            float warmBody = clamp(rays * 0.55 + pool * 0.48, 0.0, 1.0);
            float alpha = clamp((rays * 0.50 + pool * 0.44 + core * 0.52) * fade, 0.0, 0.82);

            float3 amberDeep = float3(0.68, 0.40, 0.14);
            float3 goldAged  = float3(0.96, 0.74, 0.34);
            float3 ivorySoft = float3(1.00, 0.94, 0.78);
            float3 col = mix(amberDeep, goldAged, smoothstep(0.10, 0.58, warmBody));
            col = mix(col, ivorySoft, smoothstep(0.55, 1.0, core + pool * 0.45));
            return half4(col * alpha, alpha);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, floorCenterY: Float, clock: Float, fade: Float) {
        if (fade <= 0.005f || scope.size.width <= 1f || scope.size.height <= 1f) return
        val w = scope.size.width
        val h = scope.size.height
        shader.setFloatUniform("clock", clock)
        shader.setFloatUniform("fade", fade)
        shader.setFloatUniform("aspect", w / h)
        shader.setFloatUniform("originY", (floorCenterY / h).coerceIn(0.1f, 0.98f))
        scope.scale(w, h, Offset.Zero) {
            drawRect(brush, Offset.Zero, Size(1f, 1f), blendMode = BlendMode.Screen)
        }
    }
}

/**
 * Shader AGSL de anel etéreo/rúnico orgânico em perspectiva 2.5D (API 33+).
 * Substitui arcos geométricos duros por correntes fluidas quebradas por FBM periódico sem costura polar.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class ArcaneRingShader {
    private val shader = RuntimeShader(
        """
        uniform float clock;
        uniform float alpha;
        layout(color) uniform half4 primary;
        layout(color) uniform half4 secondary;
        $AGSL_NOISE_LIB
        half4 main(float2 xy) {
            float r = length(xy);
            if (r > 1.02) return half4(0.0);
            float edgeOut = 1.0 - smoothstep(0.84, 1.02, r);
            float2 unitDir = xy / max(r, 0.0005);
            float c = cos(clock);
            float s = sin(clock);
            float2 rotDir = float2(unitDir.x * c - unitDir.y * s, unitDir.x * s + unitDir.y * c);

            float flowA = fbm3(rotDir * 2.4 + float2(r * 2.2, clock * 0.35));
            float flowB = fbm3(float2(-rotDir.y, rotDir.x) * 3.1 - float2(clock * 0.45, r * 2.5));

            float outerBand = exp(-pow((r - 0.77) / 0.11, 2.0)) * smoothstep(0.24, 0.72, flowA);
            float innerBand = exp(-pow((r - 0.54) / 0.09, 2.0)) * smoothstep(0.30, 0.78, flowB);
            float softPool  = exp(-r * r * 3.8) * 0.20;
            float shimmer   = smoothstep(0.66, 0.92, flowA * flowB * 1.8) * exp(-pow((r - 0.76) / 0.16, 2.0));

            float total = clamp((outerBand * 0.78 + innerBand * 0.56 + softPool + shimmer * 0.65) * edgeOut, 0.0, 1.0);
            float a = total * alpha;
            half3 col = mix(primary.rgb, secondary.rgb, half(clamp(innerBand * 0.85 + shimmer * 0.60, 0.0, 1.0)));
            return half4(col * a, a);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, center: Offset, rx: Float, ry: Float, clock: Float, alpha: Float, primary: Color, secondary: Color) {
        if (rx <= 1f || ry <= 1f || alpha <= 0.005f) return
        shader.setFloatUniform("clock", clock)
        shader.setFloatUniform("alpha", alpha.coerceIn(0f, 1f))
        shader.setColorUniform("primary", primary.toArgb())
        shader.setColorUniform("secondary", secondary.toArgb())
        scope.translate(center.x, center.y) {
            scope.scale(rx, ry, Offset.Zero) {
                drawRect(brush, Offset(-1.02f, -1.02f), Size(2.04f, 2.04f), blendMode = BlendMode.Screen)
            }
        }
    }
}

/**
 * Shader AGSL de cúpula/barreira de Guarda (API 33+).
 * Fresnel suave com onda de impacto concêntrica e micro-facetação cristalina sutil, sem hexágonos wireframe.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class WardBarrierShader {
    private val shader = RuntimeShader(
        """
        uniform float age;
        uniform float pulse;
        uniform float fullBlock;
        $AGSL_NOISE_LIB
        half4 main(float2 xy) {
            float r = length(xy);
            if (r > 1.0) return half4(0.0);
            float edgeFade = 1.0 - smoothstep(0.76, 1.0, r);
            float fresnel = pow(smoothstep(0.18, 0.86, r), 1.65) * edgeFade;

            float waveR = 0.08 + age * 0.82;
            float impactWave = exp(-pow((r - waveR) / 0.13, 2.0)) * (1.0 - age * 0.65) * edgeFade;

            float facetField = vnoise(xy * 5.5 + float2(age * 1.4, -age * 1.1));
            float shimmerLines = smoothstep(0.42, 0.56, abs(fract(xy.x * 2.6 + xy.y * 1.5 + facetField * 0.45) - 0.5));
            float microFacet = (1.0 - shimmerLines) * (impactWave * 0.55 + fresnel * 0.28);

            float fracture = mix(smoothstep(0.32, 0.72, fbm3(xy * 4.5 + age * 2.0)), 1.0, fullBlock);
            float body = (fresnel * 0.52 + impactWave * 0.68 + microFacet * 0.42 + exp(-r * r * 5.0) * 0.16) * fracture;
            float a = clamp(body * pulse, 0.0, 0.76);

            float3 cyanDeep = float3(0.21, 0.72, 0.96);
            float3 iceBright = float3(0.84, 0.97, 1.00);
            float3 col = mix(cyanDeep, iceBright, clamp(impactWave + microFacet * 0.65, 0.0, 1.0));
            return half4(col * a, a);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, center: Offset, rx: Float, ry: Float, age: Float, pulse: Float, fullBlock: Boolean) {
        if (rx <= 1f || ry <= 1f || pulse <= 0.005f) return
        shader.setFloatUniform("age", age.coerceIn(0f, 1f))
        shader.setFloatUniform("pulse", pulse.coerceIn(0f, 1f))
        shader.setFloatUniform("fullBlock", if (fullBlock) 1f else 0f)
        scope.translate(center.x, center.y) {
            scope.scale(rx, ry, Offset.Zero) {
                drawRect(brush, Offset(-1f, -1f), Size(2f, 2f), blendMode = BlendMode.Screen)
            }
        }
    }
}

/**
 * Shader AGSL de onda térmica e fogo orgânico para o impacto de Rhen (API 33+).
 * Línguas de chama por FBM 3-oitavas sem costura polar e gradiente térmico controlado (nunca disco branco chapado).
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class FlameImpactShader {
    private val shader = RuntimeShader(
        """
        uniform float clock;
        uniform float pulse;
        $AGSL_NOISE_LIB
        half4 main(float2 xy) {
            float dist = length(xy);
            if (dist > 1.02) return half4(0.0);
            float2 dir = xy / max(dist, 0.0005);
            float expand = 0.24 + (1.0 - pulse) * 0.66;
            float turb = fbm3(dir * 2.8 + float2(dist * 3.4 - clock * 2.2, clock * 1.4));
            float ring = exp(-pow((dist - expand - (turb - 0.5) * 0.16) / 0.14, 2.0));
            float core = exp(-dist * dist * 6.5) * pulse * (0.72 + 0.45 * turb);
            float heat = clamp(core * 0.72 + ring * (0.48 + 0.52 * turb), 0.0, 1.0);
            float edge = 1.0 - smoothstep(0.58, 1.02, dist);
            float alpha = clamp(heat * pulse * edge * 0.78, 0.0, 0.78);

            float3 emberDark = float3(0.48, 0.08, 0.03);
            float3 crimson   = float3(0.85, 0.22, 0.11);
            float3 flame     = float3(1.00, 0.55, 0.06);
            float3 creamHot  = float3(1.00, 0.91, 0.70);
            float3 col = mix(emberDark, crimson, smoothstep(0.08, 0.36, heat));
            col = mix(col, flame, smoothstep(0.36, 0.72, heat));
            col = mix(col, creamHot, smoothstep(0.72, 0.98, heat));
            return half4(col * alpha, alpha);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, center: Offset, radius: Float, clock: Float, pulse: Float) {
        if (radius <= 0f || pulse <= 0f) return
        shader.setFloatUniform("clock", clock)
        shader.setFloatUniform("pulse", pulse)
        scope.translate(center.x, center.y) {
            scope.scale(radius, radius, Offset.Zero) {
                drawRect(brush, Offset(-1.02f, -1.02f), Size(2.04f, 2.04f), alpha = (pulse * 0.88f).coerceIn(0f, 1f), blendMode = BlendMode.Screen)
            }
        }
    }
}

/**
 * Shader AGSL de onda etérea e ressonância rúnica para Ilsa (API 33+).
 * Filamentos fluidos por FBM periódico entre ciano luminoso (#7DF9FF) e dourado suave (#FFD700).
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class EtherealDistortionShader {
    private val shader = RuntimeShader(
        """
        uniform float clock;
        uniform float pulse;
        $AGSL_NOISE_LIB
        half4 main(float2 xy) {
            float r = length(xy);
            if (r > 1.04) return half4(0.0);
            float2 dir = xy / max(r, 0.0005);
            float n1 = fbm3(dir * 2.6 + float2(r * 3.0 - clock * 1.4, clock * 0.8));
            float n2 = fbm3(float2(-dir.y, dir.x) * 3.4 - float2(clock * 1.1, r * 2.2));
            float ringPos = 0.28 + (1.0 - pulse) * 0.56 + (n1 - 0.5) * 0.14;
            float primaryRing = exp(-pow((r - ringPos) / 0.12, 2.0));
            float goldFilament = exp(-pow((r - ringPos * 0.70) / 0.08, 2.0)) * smoothstep(0.32, 0.76, n2);
            float mistHalo = exp(-r * r * 4.2) * (0.28 + 0.24 * n1);
            float edgeFade = 1.0 - smoothstep(0.66, 1.04, r);

            float3 cyanCol = float3(0.49, 0.96, 1.00);
            float3 goldCol = float3(1.00, 0.84, 0.36);
            float3 col = cyanCol * (primaryRing * 0.85 + mistHalo) + goldCol * goldFilament * 0.90;
            float alpha = clamp((primaryRing * 0.72 + mistHalo * 0.55 + goldFilament * 0.65) * pulse * edgeFade, 0.0, 0.76);
            return half4(col * alpha, alpha);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, center: Offset, radiusX: Float, radiusY: Float, clock: Float, pulse: Float) {
        if (radiusX <= 0f || radiusY <= 0f || pulse <= 0f) return
        shader.setFloatUniform("clock", clock)
        shader.setFloatUniform("pulse", pulse)
        scope.translate(center.x, center.y) {
            scope.scale(radiusX, radiusY, Offset.Zero) {
                drawRect(brush, Offset(-1.04f, -1.04f), Size(2.08f, 2.08f), alpha = (pulse * 0.85f).coerceIn(0f, 1f), blendMode = BlendMode.Screen)
            }
        }
    }
}

/** Onda cinética com dispersão cromática suave no plano frontal (sem periodicidade em flor). */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class CameraImpactShader {
    private val shader = RuntimeShader("""
        uniform float age;
        uniform float pulse;
        layout(color) uniform half4 tint;
        $AGSL_NOISE_LIB
        half4 main(float2 xy) {
            float r = length(xy);
            if (r > 1.0) return half4(0.0);
            float2 dir = xy / max(r, 0.0005);
            float turb = fbm3(dir * 3.1 + float2(age * 2.5, r * 2.0)) - 0.5;
            float fringe = 0.16 + age * 0.72 + turb * 0.09;
            float edge = 1.0 - smoothstep(0.62, 1.0, r);
            float warm = exp(-pow((r - fringe) / 0.068, 2.0)) * edge;
            float cold = exp(-pow((r - (fringe + 0.035)) / 0.055, 2.0)) * edge;
            float a = clamp(pulse * (warm * 0.72 + cold * 0.38), 0.0, 0.72);
            half3 rgb = mix(tint.rgb, half3(0.45, 0.88, 1.0), half(clamp(cold * 0.72, 0.0, 1.0)));
            return half4(rgb * a, a);
        }
    """.trimIndent())
    private val brush = ShaderBrush(shader)

    fun draw(scope: DrawScope, center: Offset, radius: Float, age: Float, pulse: Float, tint: Color) {
        if (radius <= 0f || pulse <= 0.005f) return
        shader.setFloatUniform("age", age)
        shader.setFloatUniform("pulse", pulse)
        shader.setColorUniform("tint", tint.toArgb())
        scope.translate(center.x, center.y) {
            scope.scale(radius, radius * 0.82f, Offset.Zero) {
                drawRect(brush, Offset(-1f, -1f), Size(2f, 2f), blendMode = BlendMode.Screen)
            }
        }
    }
}

/**
 * Kit pré-alocado por instância de overlay para garantir zero alocação por quadro em 60/120 fps.
 * Todos os caminhos, traços, gradientes e shaders ficam em memória durante a vida do `Canvas`.
 */
internal object CachedVfxStrokes {
    private val thin = Array(65) { Stroke(it / 8f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    private val wide = Array(416) { Stroke(8f + it / 2f, cap = StrokeCap.Round, join = StrokeJoin.Round) }

    operator fun get(width: Float): Stroke = if (width <= 8f) {
        thin[(width * 8f).roundToInt().coerceIn(1, thin.lastIndex)]
    } else wide[((width - 8f) * 2f).roundToInt().coerceIn(0, wide.lastIndex)]
}

internal val LocalVfxRenderKit = staticCompositionLocalOf<VfxRenderKit?> { null }

/**
 * Resolve o [VfxRenderKit] completo de produção, sempre vinculado aos sprites pintados carregados por [rememberVfxSprites].
 * Telas e overlays de produção devem usar este helper em vez de instanciar `VfxRenderKit(density)` sem sprites.
 */
@Composable
internal fun rememberVfxRenderKit(): VfxRenderKit {
    LocalVfxRenderKit.current?.let { return it }
    val density = LocalDensity.current.density
    val sprites = rememberVfxSprites()
    return remember(density, sprites) { VfxRenderKit(density, sprites) }
}

/**
 * Conjunto de recursos pré-alocados (shaders AGSL, brushes e sprites pintados 2D).
 * Atenção: [sprites] = null é reservado apenas para testes unitários em software/CPU; em telas reais, use [rememberVfxRenderKit].
 */
internal class VfxRenderKit(
    val density: Float,
    val sprites: VfxSprites? = null
) {
    fun stroke(width: Float): Stroke = CachedVfxStrokes[width]

    val primaryPath = Path()
    val secondaryPath = Path()
    val ribbonPath = Path()

    val thinStroke = Stroke(1.35f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val mediumStroke = Stroke(2.4f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val lensCrackStroke = Stroke(.95f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glowStroke = Stroke(6.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val flameRadial = Brush.radialGradient(
        0.00f to VfxPalette.RhenCore.copy(alpha = 0.84f),
        0.28f to VfxPalette.RhenMid.copy(alpha = 0.68f),
        0.65f to VfxPalette.RhenEdge.copy(alpha = 0.34f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val emberAura = Brush.radialGradient(
        0.00f to VfxPalette.RhenMid.copy(alpha = 0.64f),
        0.48f to VfxPalette.RhenEdge.copy(alpha = 0.28f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val etherealRadial = Brush.radialGradient(
        0.00f to VfxPalette.IlsaCore.copy(alpha = 0.78f),
        0.34f to VfxPalette.IlsaCyan.copy(alpha = 0.54f),
        0.70f to VfxPalette.IlsaDeepCyan.copy(alpha = 0.20f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val goldRadial = Brush.radialGradient(
        0.00f to VfxPalette.CardGoldHot.copy(alpha = 0.82f),
        0.34f to VfxPalette.CardGold.copy(alpha = 0.46f),
        0.72f to VfxPalette.CardGoldDeep.copy(alpha = 0.16f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val victoryShaftWash = Brush.radialGradient(
        0.00f to VfxPalette.CardGoldHot.copy(alpha = 0.38f),
        0.32f to VfxPalette.CardGold.copy(alpha = 0.22f),
        0.68f to Color(0xFFAE6824).copy(alpha = 0.08f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val guardRadial = Brush.radialGradient(
        0.00f to VfxPalette.GuardGainText.copy(alpha = 0.72f),
        0.42f to VfxPalette.GuardGlow.copy(alpha = 0.40f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val guardDomeRing = Brush.radialGradient(
        0.00f to VfxPalette.GuardGlow.copy(alpha = 0.10f),
        0.58f to VfxPalette.GuardGlow.copy(alpha = 0.24f),
        0.82f to VfxPalette.GuardText.copy(alpha = 0.52f),
        0.94f to VfxPalette.GuardGlow.copy(alpha = 0.18f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val healRadial = Brush.radialGradient(
        0.00f to VfxPalette.HealText.copy(alpha = 0.78f),
        0.44f to VfxPalette.HealGlow.copy(alpha = 0.42f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val floorShadow = Brush.radialGradient(
        0.00f to VfxPalette.FloorShadow,
        0.52f to VfxPalette.FloorShadow.copy(alpha = 0.32f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val enemyCrimsonRadial = Brush.radialGradient(
        0.00f to VfxPalette.EnemyCore.copy(alpha = 0.80f),
        0.36f to VfxPalette.EnemyClaw.copy(alpha = 0.54f),
        0.72f to VfxPalette.EnemyCrimson.copy(alpha = 0.22f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val volteriaMagentaRadial = Brush.radialGradient(
        0.00f to VfxPalette.VolteriaEnemyCore.copy(alpha = 0.82f),
        0.38f to VfxPalette.VolteriaEnemyGlow.copy(alpha = 0.52f),
        0.74f to VfxPalette.VolteriaEnemyCyan.copy(alpha = 0.20f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    // Motes ópticos suaves (substituem estrelas vetoriais de 4 pontas).
    val softMoteGold = Brush.radialGradient(
        0.00f to VfxPalette.CardGoldHot.copy(alpha = 0.92f),
        0.24f to VfxPalette.CardGold.copy(alpha = 0.52f),
        0.62f to VfxPalette.CardGoldDeep.copy(alpha = 0.16f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val softMoteCyan = Brush.radialGradient(
        0.00f to VfxPalette.IlsaCore.copy(alpha = 0.92f),
        0.26f to VfxPalette.IlsaCyan.copy(alpha = 0.52f),
        0.64f to VfxPalette.IlsaDeepCyan.copy(alpha = 0.16f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val softMoteEmber = Brush.radialGradient(
        0.00f to VfxPalette.RhenCore.copy(alpha = 0.92f),
        0.26f to VfxPalette.RhenMid.copy(alpha = 0.56f),
        0.64f to VfxPalette.RhenEdge.copy(alpha = 0.18f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val softMoteGuard = Brush.radialGradient(
        0.00f to VfxPalette.GuardGainText.copy(alpha = 0.90f),
        0.28f to VfxPalette.GuardGlow.copy(alpha = 0.50f),
        0.66f to VfxPalette.IlsaDeepCyan.copy(alpha = 0.14f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val softMoteHeal = Brush.radialGradient(
        0.00f to VfxPalette.HealText.copy(alpha = 0.90f),
        0.28f to VfxPalette.HealGlow.copy(alpha = 0.50f),
        0.66f to VfxPalette.CardGold.copy(alpha = 0.14f),
        1.00f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    val slashGradientRhen = Brush.linearGradient(
        0.00f to Color.Transparent,
        0.16f to VfxPalette.RhenEdge.copy(alpha = 0.55f),
        0.54f to VfxPalette.RhenMid.copy(alpha = 0.92f),
        0.84f to VfxPalette.RhenCore,
        1.00f to Color.Transparent,
        start = Offset(-1.05f, 0.46f),
        end = Offset(0.98f, -0.78f)
    )

    val slashGradientEnemy = Brush.linearGradient(
        0.00f to Color.Transparent,
        0.18f to VfxPalette.EnemyCrimson.copy(alpha = 0.55f),
        0.56f to VfxPalette.EnemyClaw.copy(alpha = 0.90f),
        0.84f to VfxPalette.EnemyCore,
        1.00f to Color.Transparent,
        start = Offset(-1f, -0.7f),
        end = Offset(1f, 0.7f)
    )

    val slashGradientVolteria = Brush.linearGradient(
        0.00f to Color.Transparent,
        0.18f to VfxPalette.VolteriaEnemyCyan.copy(alpha = 0.52f),
        0.56f to VfxPalette.VolteriaEnemyGlow.copy(alpha = 0.90f),
        0.84f to VfxPalette.VolteriaEnemyCore,
        1.00f to Color.Transparent,
        start = Offset(-1f, -0.7f),
        end = Offset(1f, 0.7f)
    )

    private val flameShader by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { FlameImpactShader() }.getOrNull() else null
    }

    private val etherealShader by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { EtherealDistortionShader() }.getOrNull() else null
    }

    private val cameraShader by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { CameraImpactShader() }.getOrNull() else null
    }

    private val victoryShader by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { VictoryAtmosphereShader() }.getOrNull() else null
    }

    private val arcaneRingShader by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { ArcaneRingShader() }.getOrNull() else null
    }

    private val wardBarrierShader by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { WardBarrierShader() }.getOrNull() else null
    }

    fun canUseAgsl(scope: DrawScope): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            scope.drawContext.canvas.nativeCanvas.isHardwareAccelerated

    fun drawCameraImpact(scope: DrawScope, center: Offset, radius: Float, age: Float, pulse: Float, tint: Color) {
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canUseAgsl(scope)) cameraShader else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.draw(scope, center, radius, age, pulse, tint)
        } else {
            val ring = radius * (.20f + age * .65f)
            scope.drawUnitRadial(
                if (tint == VfxPalette.VolteriaEnemyGlow) volteriaMagentaRadial else enemyCrimsonRadial,
                center, ring, ring * .78f, pulse * .36f, BlendMode.Screen
            )
            scope.drawUnitRadial(etherealRadial, center, ring * 1.06f, ring * .83f, pulse * .18f, BlendMode.Screen)
        }
    }

    fun drawFlameShaderOrFallback(scope: DrawScope, center: Offset, radius: Float, clock: Float, pulse: Float) {
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canUseAgsl(scope)) flameShader else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.draw(scope, center, radius, clock, pulse)
        } else {
            scope.drawUnitRadial(emberAura, center, radius * 1.15f, radius * 1.02f, pulse * 0.56f, BlendMode.Screen)
            scope.drawUnitRadial(flameRadial, center, radius * 0.72f, radius * 0.66f, pulse * 0.52f, BlendMode.Screen)
        }
    }

    fun drawEtherealShaderOrFallback(scope: DrawScope, center: Offset, rx: Float, ry: Float, clock: Float, pulse: Float) {
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canUseAgsl(scope)) etherealShader else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.draw(scope, center, rx, ry, clock, pulse)
        } else {
            scope.drawUnitRadial(etherealRadial, center, rx, ry, pulse * 0.58f, BlendMode.Screen)
            scope.drawUnitRadial(goldRadial, center, rx * 0.58f, ry * 0.58f, pulse * 0.36f, BlendMode.Screen)
        }
    }

    fun drawVictoryAtmosphereOrFallback(
        scope: DrawScope,
        floorCenter: Offset,
        radius: Float,
        clock: Float,
        fade: Float,
        reducedMotion: Boolean
    ) {
        val shader = if (!reducedMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canUseAgsl(scope)) victoryShader else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.draw(scope, floorCenter.y, clock, fade)
            return
        }
        // Fallback suave em elipses radiais atmosféricas (zero trapézios ou bordas duras).
        val beamLen = minOf(radius * 1.55f, floorCenter.y * 0.92f)
        scope.drawUnitRadial(goldRadial, floorCenter, radius * 0.85f, radius * 0.24f, fade * 0.44f, BlendMode.Screen)
        scope.drawUnitRadial(softMoteGold, floorCenter, radius * 0.26f, radius * 0.11f, fade * 0.56f, BlendMode.Plus)
        if (!reducedMotion) {
            for (i in -2..2) {
                val angle = i * 16f + sin(clock * 2f * PI.toFloat() + i) * 3.5f
                val w = radius * (0.20f + (2 - kotlin.math.abs(i)) * 0.04f)
                scope.translate(floorCenter.x, floorCenter.y) {
                    scope.rotate(angle, Offset.Zero) {
                        scope.drawUnitRadial(
                            victoryShaftWash,
                            Offset(0f, -beamLen * 0.52f),
                            w,
                            beamLen * 0.58f,
                            fade * (0.48f - kotlin.math.abs(i) * 0.08f),
                            BlendMode.Screen
                        )
                    }
                }
            }
        }
    }

    fun drawArcaneRingOrFallback(
        scope: DrawScope,
        center: Offset,
        rx: Float,
        ry: Float,
        rotation: Float,
        alpha: Float,
        primary: Color,
        secondary: Color
    ) {
        if (rx <= 1f || ry <= 1f || alpha <= 0.01f) return
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canUseAgsl(scope)) arcaneRingShader else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.draw(scope, center, rx, ry, rotation, alpha, primary, secondary)
            return
        }
        scope.drawUnitRadial(
            if (primary == VfxPalette.RhenMid || primary == VfxPalette.EnemySeismic) emberAura else etherealRadial,
            center, rx * 0.92f, ry * 0.92f, alpha * 0.46f, BlendMode.Screen
        )
        scope.drawUnitRadial(goldRadial, center, rx * 0.62f, ry * 0.62f, alpha * 0.30f, BlendMode.Screen)
        val deg = (rotation * 57.29578f) % 360f
        val topLeft = Offset(center.x - rx * 0.78f, center.y - ry * 0.78f)
        val sz = Size(rx * 1.56f, ry * 1.56f)
        scope.drawArc(primary, deg, 118f, false, topLeft, sz, alpha = alpha * 0.34f, style = glowStroke, blendMode = BlendMode.Screen)
        scope.drawArc(secondary, deg + 180f, 96f, false, topLeft, sz, alpha = alpha * 0.42f, style = thinStroke, blendMode = BlendMode.Screen)
    }

    fun drawWardBarrierOrFallback(
        scope: DrawScope,
        center: Offset,
        rx: Float,
        ry: Float,
        age: Float,
        pulse: Float,
        fullBlock: Boolean
    ) {
        if (rx <= 1f || ry <= 1f || pulse <= 0.01f) return
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canUseAgsl(scope)) wardBarrierShader else null
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader.draw(scope, center, rx, ry, age, pulse, fullBlock)
            return
        }
        val effective = pulse * if (fullBlock) 1f else (1f - age * 2.2f).coerceIn(0.25f, 1f)
        scope.drawUnitRadial(guardRadial, center, rx * 0.95f, ry * 0.95f, effective * 0.56f, BlendMode.Screen)
        scope.drawUnitRadial(guardDomeRing, center, rx, ry, effective * 0.78f, BlendMode.Screen)
        val wave = 0.28f + age * 0.68f
        scope.drawUnitRadial(softMoteGuard, center, rx * wave, ry * wave, effective * (1f - age) * 0.55f, BlendMode.Screen)
    }
}

internal fun DrawScope.drawUnitRadial(
    brush: Brush,
    center: Offset,
    rx: Float,
    ry: Float,
    alpha: Float,
    blendMode: BlendMode = BlendMode.SrcOver
) {
    if (rx <= 0f || ry <= 0f || alpha <= 0f) return
    translate(center.x, center.y) {
        scale(rx, ry, Offset.Zero) {
            drawCircle(brush, radius = 1f, center = Offset.Zero, alpha = alpha.coerceIn(0f, 1f), blendMode = blendMode)
        }
    }
}
