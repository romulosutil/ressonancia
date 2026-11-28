package br.com.ressonancia.prototype.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent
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

/** A cor entra pelas laterais. As barras e o centro da arena continuam livres. */
@Composable
internal fun ArenaThreatLight(
    tint: Color,
    reducedMotion: Boolean,
    clock: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(modifier.drawWithCache {
        val edge = Brush.horizontalGradient(
            0f to tint.copy(alpha = .24f),
            .23f to tint.copy(alpha = .055f),
            .48f to Color.Transparent,
            .77f to tint.copy(alpha = .05f),
            1f to tint.copy(alpha = .23f)
        )
        onDrawBehind {
            val level = if (reducedMotion) .38f else .55f + .25f * sin(clock() * 2.3f)
            drawRect(edge, alpha = level)
        }
    })
}

/** Feixes largos, sem raios duros sobre os textos. Cada era empresta a luz da sua paisagem. */
internal class ArenaHorizonLight(width: Float, height: Float, groundY: Float, ground: ArenaGround) {
    private val arcane = ground == ArenaGround.GRID
    private val tint = if (arcane) VolteriaPalette.Cyan else ground.light
    private val lightX = width * (if (arcane) .73f else .24f)
    private val lightY = height * .07f
    private val radius = width * .81f
    private val halo = Brush.radialGradient(
        listOf(tint.copy(alpha = .20f), tint.copy(alpha = .052f), Color.Transparent),
        center = Offset(lightX, lightY), radius = radius.coerceAtLeast(1f)
    )
    private val beam = Brush.verticalGradient(
        listOf(tint.copy(alpha = .24f), tint.copy(alpha = .05f), Color.Transparent),
        lightY, (groundY + height * .12f).coerceAtLeast(lightY + 1f)
    )
    private val shafts = Path().apply {
        val spread = if (arcane) -1f else 1f
        for (i in 0..2) {
            val x = lightX + (i - 1) * width * .075f
            val strike = x + (i + 1) * spread * width * .13f
            moveTo(x, 0f)
            lineTo(strike - width * .09f, groundY)
            lineTo(strike + width * .035f, groundY)
            lineTo(x + width * .022f, 0f)
            close()
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        drawCircle(halo, radius, Offset(lightX, lightY))
        drawPath(shafts, beam, alpha = .86f)
    }
}

/** Névoa baixa em uma faixa pequena. Só a ondulação lê o relógio de um golpe. */
@Composable
internal fun ArenaGroundMist(
    ground: ArenaGround,
    modifier: Modifier = Modifier,
    focusX: Float = .5f,
    compression: (() -> Float)? = null
) {
    val tint = if (ground == ArenaGround.GRID) Color(0xFF6CA5BB) else ground.light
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
                drawArenaLightEllipse(banks, Offset(size.width * .20f, size.height * .61f), size.width * .44f, size.height * .37f)
                drawArenaLightEllipse(banks, Offset(size.width * .82f, size.height * .72f), size.width * .46f, size.height * .33f)
            }
        })
        if (compression != null) Box(Modifier.fillMaxSize().graphicsLayer().drawWithCache {
            val ripple = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                runCatching { ArenaMistShader(size.width, size.height, tint, focusX) }.getOrNull() else null
            val fallback = Brush.radialGradient(
                listOf(tint.copy(alpha = .21f), Color.Transparent), center = Offset.Zero, radius = 1f
            )
            onDrawBehind {
                val pulse = compression()
                if (pulse <= .015f) return@onDrawBehind
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ripple != null && drawContext.canvas.nativeCanvas.isHardwareAccelerated
                ) {
                    drawRect(ripple.brushAt(pulse))
                } else {
                    drawArenaLightEllipse(fallback, Offset(size.width * focusX, size.height * .56f),
                        size.width * (.14f + .05f * (1f - pulse)), size.height * .37f, pulse)
                }
            }
        })
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class ArenaMistShader(width: Float, height: Float, tint: Color, focusX: Float) {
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
    ).apply {
        setFloatUniform("extent", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
        setFloatUniform("focusX", focusX)
        setFloatUniform("lightTint", tint.red, tint.green, tint.blue)
    }
    private val brush = ShaderBrush(shader)

    fun brushAt(impact: Float): Brush {
        shader.setFloatUniform("impact", impact)
        return brush
    }
}
