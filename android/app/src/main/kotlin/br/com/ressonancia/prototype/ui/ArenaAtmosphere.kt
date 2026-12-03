package br.com.ressonancia.prototype.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatState
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** A câmera lê somente o relógio do replay. Volta à posição de repouso entre dois eventos. */
internal fun arenaCameraStrength(frame: BattleFrame?): Float = when (val event = frame?.event) {
    is CombatDomainEvent.BossPhase2Entered -> 1f
    is CombatDomainEvent.HandMerged, is CombatDomainEvent.CardPromoted -> .85f
    is CombatDomainEvent.DelayedStrikeDetonated, is CombatDomainEvent.OverloadStarted -> .79f
    is CombatDomainEvent.DamageDealtToEnemy -> when {
        event.isResonance || frame.card?.ultimate == true -> 1f
        frame.card?.rank == CardRank.GOLD || frame.card?.rank == CardRank.SILVER -> .88f
        frame.card != null -> .73f
        else -> 0f
    }
    is CombatDomainEvent.DamageDealtToHero -> .76f
    else -> 0f
}

internal fun arenaCameraPush(progress: Float): Float {
    if (progress <= BATTLE_IMPACT) return enemyMotionEase(progress / BATTLE_IMPACT)
    val t = ((progress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)).coerceIn(0f, 1f)
    return exp(-3.6f * t) * cos(2.05f * t) * (1f - t)
}

internal fun arenaCameraFocusX(frame: BattleFrame?): Float {
    frame ?: return .5f
    val target = when (val event = frame.event) {
        is CombatDomainEvent.DamageDealtToEnemy -> event.targetEnemyId
        is CombatDomainEvent.DamageDealtToHero -> event.sourceEnemyId
        is CombatDomainEvent.BossPhase2Entered -> event.enemyId
        is CombatDomainEvent.DelayedStrikeDetonated -> event.targetEnemyId
        else -> return .5f
    }
    val enemies = frame.before.enemies
    val index = enemies.indexOfFirst { it.instanceId == target }
    return if (index >= 0) enemyGroundPose(index, enemies.size).x else .5f
}

internal fun arenaThreatTint(state: CombatState, fallback: Color): Color? = when {
    state.overloadThisTurn -> VolteriaPalette.Magenta
    state.enemies.any { it.isAlive && it.isPhase2 } -> phaseGradeTintOf(state.enemies) ?: fallback
    else -> null
}

/** A cor entra pelas laterais. As barras e o centro da arena continuam livres. */
@Composable
internal fun ArenaThreatLight(
    tint: Color,
    reducedMotion: Boolean,
    clock: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(modifier.drawWithCache {
        val left = Offset(-size.width * .055f, size.height * .45f)
        val right = Offset(size.width * 1.055f, size.height * .39f)
        val radius = (size.maxDimension * .61f).coerceAtLeast(1f)
        val colors = listOf(tint.copy(alpha = .35f), tint.copy(alpha = .09f), Color.Transparent)
        val leftGlow = Brush.radialGradient(colors, left, radius)
        val rightGlow = Brush.radialGradient(colors, right, radius)
        onDrawBehind {
            val level = if (reducedMotion) .38f else .55f + .25f * sin(clock() * 2.3f)
            drawRect(leftGlow, alpha = level, blendMode = BlendMode.Screen)
            drawRect(rightGlow, alpha = level, blendMode = BlendMode.Screen)
        }
    })
}

/** Lavagens atmosféricas suaves (sem arestas retas). Cada era empresta a luz da sua paisagem. */
internal class ArenaHorizonLight(private val width: Float, height: Float, private val groundY: Float, lighting: ArenaLighting) {
    private val tint = lighting.tint
    private val lightX = width * lighting.sourceX
    private val lightY = height * .07f
    private val radius = width * .81f
    private val spread = lighting.castDirection
    private val halo = Brush.radialGradient(
        listOf(tint.copy(alpha = .20f), tint.copy(alpha = .052f), Color.Transparent),
        center = Offset(lightX, lightY), radius = radius.coerceAtLeast(1f)
    )
    private val wash = Brush.radialGradient(
        0.00f to tint.copy(alpha = .15f),
        0.48f to tint.copy(alpha = .055f),
        1.00f to Color.Transparent,
        center = Offset.Zero, radius = 1f
    )

    fun draw(scope: DrawScope) = with(scope) {
        drawCircle(halo, radius, Offset(lightX, lightY))
        for (i in 0..2) {
            val midX = lightX + spread * (i + 0.5f) * width * .11f
            val midY = groundY * (0.46f + i * 0.05f)
            val rx = width * (.14f + i * .03f)
            val ry = groundY * .54f
            translate(midX, midY) {
                rotate(spread * (-16f - i * 6f), Offset.Zero) {
                    drawArenaLightEllipse(wash, Offset.Zero, rx, ry, 0.78f, BlendMode.Screen)
                }
            }
        }
    }
}

/** Faixa distante, independente da pintura gravada. Só este pequeno trecho refrata a imagem. */
@Composable
internal fun HorizonAtmosphere(lighting: ArenaLighting, image: ImageBitmap?,
    groundY: Float, groundFraction: Float, reduced: Boolean) {
    val clock = rememberEnemyIdleClock(!reduced, stepMs = 80)
    Box(Modifier.fillMaxSize().graphicsLayer().drawWithCache {
        val baseline = if (groundY > 0f) groundY else size.height * .52f
        val band = minOf(size.width * .32f, baseline * .38f).coerceAtLeast(1f)
        val centerY = baseline - band * .93f
        val color = lighting.tint
        val bloom = Brush.radialGradient(listOf(color.copy(alpha = .26f),
            color.copy(alpha = .10f), Color.Transparent), Offset.Zero, 1f)
        val arcane = lighting == ArenaLighting.ARCANE
        val cool = lighting == ArenaLighting.RUINS || lighting == ArenaLighting.RUINS_ECLIPSE || lighting == ArenaLighting.RUINS_EMBER
        val mist = if (arcane) Brush.radialGradient(listOf(VolteriaPalette.Magenta.copy(alpha = .30f),
            Color.Transparent), Offset.Zero, 1f) else bloom
        val imageScale = if (image != null) size.width / image.width else 0f
        val refraction = if (Build.VERSION.SDK_INT >= 33 && !reduced && !arcane && !cool &&
            image != null && imageScale > 0f) runCatching {
            HorizonHeat(image, imageScale, baseline - image.height * imageScale * groundFraction,
                centerY, band, size.width, lighting.sourceX)
        }.getOrNull() else null
        onDrawBehind {
            val t = if (reduced) 0f else clock.value
            if (Build.VERSION.SDK_INT >= 33 && refraction != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                drawRect(refraction.at(t), Offset(0f, centerY - band * .5f),
                    Size(size.width, band))
            }
            val sway = sin(t * .57f + .42f * sin(t * .37f))
            val source = Offset(size.width * lighting.sourceX, centerY)
            drawArenaLightEllipse(bloom, source, size.width * .49f, band * .57f,
                .54f + .16f * sway, BlendMode.Screen)
            if (cool) {
                for (i in 0..2) {
                    val at = Offset(source.x + size.width * (i * .13f + .012f * sway), centerY - band * .55f)
                    rotate(-23f, at) {
                        drawArenaLightEllipse(bloom, at, size.width * (.048f + .013f * i), band * 1.16f,
                            .57f, BlendMode.Screen)
                    }
                }
            }
            if (arcane) {
                drawArenaLightEllipse(mist, Offset(size.width * (.24f + sway * .05f), centerY + band * .20f),
                    size.width * .55f, band * .42f, .90f, BlendMode.Screen)
                drawArenaLightEllipse(bloom, Offset(size.width * (.67f - sway * .04f), baseline + band * .10f),
                    size.width * .37f, band * .20f, .82f, BlendMode.Screen)
            }
        }
    })
}

@RequiresApi(33)
internal class HorizonHeat(image: ImageBitmap, scale: Float, top: Float,
    center: Float, band: Float, width: Float, source: Float) {
    private val shader = RuntimeShader("""
        uniform shader art;
        uniform float4 region;
        uniform float2 daylight;
        uniform float time;
        half4 main(float2 p) {
            float y = (p.y - region.z) / region.w;
            float x = p.x / daylight.x;
            float envelope = (1.0 - smoothstep(0.02, 0.5, abs(y))) *
                (1.0 - smoothstep(0.05, 0.63, abs(x - daylight.y)));
            float wave = sin(y * 18.0 + time * 2.4 + sin(x * 31.0 - time));
            float2 sampleAt = (p - float2(0.0, region.y)) / region.x;
            sampleAt.x += wave * daylight.x * 0.0023 * envelope / region.x;
            return art.eval(sampleAt) * (envelope * 0.60);
        }
    """).apply {
        setInputShader("art", android.graphics.BitmapShader(image.asAndroidBitmap(),
            android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP))
        setFloatUniform("region", scale, top, center, band)
        setFloatUniform("daylight", width, source)
    }
    private val brush = ShaderBrush(shader)
    fun at(clock: Float): Brush {
        shader.setFloatUniform("time", clock)
        return brush
    }
}

/** Névoa baixa em uma faixa pequena. Só a ondulação lê o relógio de um golpe. */
@Composable
internal fun ArenaGroundMist(
    ground: ArenaGround,
    modifier: Modifier = Modifier,
    focusX: Float = .5f,
    clock: () -> Float = { 0f },
    compression: (() -> Float)? = null
) {
    val tint = if (ground == ArenaGround.GRID) Color(0xFF6CA5BB) else ground.light
    val rippleShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { ArenaMistShader() }.getOrNull() else null
    }
    Box(modifier) {
        Box(Modifier.fillMaxSize().graphicsLayer().drawWithCache {
            val haze = Brush.verticalGradient(
                0f to Color.Transparent,
                .42f to tint.copy(alpha = .04f),
                .67f to tint.copy(alpha = .10f),
                1f to Color.Transparent
            )
            val banks = Brush.radialGradient(
                listOf(tint.copy(alpha = .17f), tint.copy(alpha = .03f), Color.Transparent),
                center = Offset.Zero, radius = 1f
            )
            onDrawBehind {
                drawRect(haze)
                val t = clock()
                drawArenaLightEllipse(banks, Offset(size.width * (.20f + .13f * kotlin.math.sin(t * .39f)),
                    size.height * .61f), size.width * .44f, size.height * .37f)
                drawArenaLightEllipse(banks, Offset(size.width * (.82f - .15f * kotlin.math.sin(t * .31f)),
                    size.height * .72f), size.width * .46f, size.height * .33f)
                drawArenaLightEllipse(banks, Offset(size.width * (.48f + .19f * kotlin.math.sin(t * .23f)),
                    size.height * .44f), size.width * .28f, size.height * .28f, .51f)
            }
        })
        if (compression != null) {
            Box(Modifier.fillMaxSize().graphicsLayer().drawWithCache {
                val fallback = Brush.radialGradient(
                    listOf(tint.copy(alpha = .21f), Color.Transparent), center = Offset.Zero, radius = 1f
                )
                onDrawBehind {
                    val pulse = compression()
                    if (pulse <= .015f) return@onDrawBehind
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        rippleShader != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated
                    ) {
                        drawRect(rippleShader.brushAt(size.width, size.height, tint, focusX, pulse))
                    } else {
                        drawArenaLightEllipse(fallback, Offset(size.width * focusX, size.height * .56f),
                            size.width * (.14f + .05f * (1f - pulse)), size.height * .37f, pulse)
                    }
                }
            })
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ArenaMistShader {
    private val shader = RuntimeShader(
        """
        uniform float2 extent;
        uniform float impact;
        uniform float focusX;
        uniform float3 lightTint;
        half4 main(float2 coord) {
            float2 uv = coord / extent;
            float distanceX = uv.x - focusX;
            float compression = max(0.0, 1.0 - abs(distanceX) * 3.1) * impact;
            float ribbon = uv.y + compression * sin(distanceX * 33.0 - impact * 5.0) * 0.23;
            float gradient = smoothstep(0.05, 0.52, ribbon) * (1.0 - smoothstep(0.56, 0.98, ribbon));
            float a = gradient * compression * 0.17;
            return half4(lightTint * a, a);
        }
        """.trimIndent()
    )
    private val brush = ShaderBrush(shader)

    fun brushAt(width: Float, height: Float, tint: Color, focusX: Float, impact: Float): Brush {
        shader.setFloatUniform("extent", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
        shader.setFloatUniform("focusX", focusX)
        shader.setFloatUniform("lightTint", tint.red, tint.green, tint.blue)
        shader.setFloatUniform("impact", impact)
        return brush
    }
}
