package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.prototype.R

/** The material under the enemies, selected from the arena's art. */
internal enum class ArenaGround(val debris: Color, val light: Color) {
    DIRT(Color(0xFFBA9774), Color(0xFFE0BD8E)),
    STONE(Color(0xFF9D8F82), Color(0xFFD4BDA0)),
    ASH(Color(0xFFA67761), Color(0xFFFFAC68)),
    GRID(Color(0xFF548D9D), Color(0xFFC1FAFF));

    companion object {
        fun of(resource: Int): ArenaGround = when {
            VolteriaBackdrop.ofRes(resource) != null -> GRID
            resource == R.drawable.bg_kael_arena_v2 || resource == R.drawable.bg_kael_combat -> ASH
            resource == R.drawable.bg_vila_combat || resource == R.drawable.bg_rastros_combat ||
                resource == R.drawable.bg_ato4_ruinas_sentinela -> STONE
            else -> DIRT
        }
    }
}

/** Revestimento projetado sobre o próprio cenário, sem mover a junção entre chão e patas. */
internal class ArenaFloorSketch(height: Float, footY: Float, ground: ArenaGround, perspectiveDepth: Float) {
    private val horizon = (footY - perspectiveDepth).coerceAtLeast(height * .15f)
    private val floorHeight = (height - horizon).coerceAtLeast(1f)
    private val grid = ground == ArenaGround.GRID
    private val light = ground.light
    private val dark = when (ground) {
        ArenaGround.DIRT -> Color(0xFF231A19)
        ArenaGround.STONE -> Color(0xFF20202B)
        ArenaGround.ASH -> Color(0xFF281516)
        ArenaGround.GRID -> VolteriaPalette.Indigo
    }
    private val contrast = Brush.verticalGradient(
        0f to Color.Transparent,
        .22f to dark.copy(alpha = if (grid) .14f else .16f),
        .55f to dark.copy(alpha = .22f),
        1f to dark.copy(alpha = .63f),
        startY = horizon, endY = height
    )
    private val reflection = if (grid) VolteriaFloorLight() else null

    fun draw(scope: DrawScope, width: Float) = with(scope) {
        drawRect(contrast, Offset(0f, horizon), Size(width, floorHeight))
        reflection?.draw(this, width, horizon, floorHeight)
    }
}

internal enum class ArenaResidue { EMBER, FROST, CRACK, CIRCUIT }

internal data class ArenaFloorImpact(val tint: Color, val residue: ArenaResidue, val targetId: String?)

internal fun arenaFloorImpact(frame: BattleFrame?): ArenaFloorImpact? {
    frame ?: return null
    val signature = battleSignature(frame)
    val target = when (val event = frame.event) {
        is CombatDomainEvent.DamageDealtToEnemy -> {
            if (event.hpLost == 0 && event.absorbedByGuard == 0) return null
            event.targetEnemyId
        }
        is CombatDomainEvent.DelayedStrikeDetonated -> event.targetEnemyId
        is CombatDomainEvent.BossPhase2Entered -> event.enemyId
        is CombatDomainEvent.HandMerged, is CombatDomainEvent.CardPromoted, is CombatDomainEvent.OverloadStarted -> null
        else -> return null
    }
    val residue = when (signature) {
        BattleSignature.EMBER -> ArenaResidue.EMBER
        BattleSignature.CRYSTAL -> ArenaResidue.FROST
        BattleSignature.GRID -> ArenaResidue.CIRCUIT
        else -> ArenaResidue.CRACK
    }
    return ArenaFloorImpact(signature.tint, residue, target)
}

/** Um gradiente unitário compartilhado. A transformação preserva brilho e penumbra sem reconstruir Brushes. */
internal fun DrawScope.drawArenaLightEllipse(
    light: Brush, center: Offset, radius: Float, height: Float, alpha: Float = 1f,
    blendMode: BlendMode = BlendMode.SrcOver
) {
    if (radius <= 0f || height <= 0f || alpha <= 0f) return
    translate(center.x, center.y) {
        scale(radius, height, pivot = Offset.Zero) {
            drawCircle(light, 1f, Offset.Zero, alpha = alpha, blendMode = blendMode)
        }
    }
}

/** Pulso curto que ilumina o piso e deixa um reflexo suave no mesmo ponto enquanto o golpe se dissolve. */
internal class ArenaFloorReaction(private val impact: ArenaFloorImpact, @Suppress("UNUSED_PARAMETER") lineWidth: Float) {
    private val light = Brush.radialGradient(
        listOf(impact.tint.copy(alpha = .58f), impact.tint.copy(alpha = .24f), Color.Transparent),
        center = Offset.Zero, radius = 1f
    )
    private val ringWave = Brush.radialGradient(
        0.00f to Color.Transparent,
        0.60f to impact.tint.copy(alpha = .12f),
        0.78f to impact.tint.copy(alpha = .44f),
        0.92f to impact.tint.copy(alpha = .14f),
        1.00f to Color.Transparent,
        center = Offset.Zero, radius = 1f
    )

    fun draw(scope: DrawScope, center: Offset, baseRadius: Float, progress: Float) = with(scope) {
        if (progress < BATTLE_IMPACT || progress >= 1f) return@with
        val elapsed = (progress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)
        val left = 1f - elapsed
        val spread = .57f + .57f * enemyMotionEase(elapsed)
        val radius = baseRadius * spread
        drawArenaLightEllipse(light, center, radius * 0.92f, radius * .22f, left * left, BlendMode.Screen)
        if (impact.residue != ArenaResidue.EMBER) {
            drawArenaLightEllipse(ringWave, center, radius, radius * .24f, left * left * .80f, BlendMode.Screen)
        }
        for (i in 0 until 6) {
            val angle = i * 1.0472f + elapsed * 0.4f
            val dist = baseRadius * (0.32f + (i % 3) * 0.22f)
            val motePos = center + Offset(kotlin.math.cos(angle) * dist, kotlin.math.sin(angle) * dist * 0.24f)
            drawArenaLightEllipse(light, motePos, baseRadius * 0.10f, baseRadius * 0.045f, left * 0.72f, BlendMode.Screen)
        }
    }
}

internal const val ENEMY_ARRIVAL_MS = 680
internal const val ENEMY_ARRIVAL_STAGGER_MS = 90

/** Offset and landing, sampled from the same clock as the entrance. */
internal data class EnemyArrival(
    var groundOffset: Offset = Offset.Zero,
    var lift: Float = 0f,
    var visibility: Float = 1f,
    var approaching: Boolean = false,
    var contact: Float = 1f
)

internal fun enemyArrival(progress: Float, direction: Int, style: AttackStyle, sample: EnemyArrival = EnemyArrival()): EnemyArrival {
    val p = progress.coerceIn(0f, 1f)
    val travel = (p / .68f).coerceAtMost(1f)
    val pace = enemyMotionEase(travel)
    val leaping = style == AttackStyle.ARC_LEAP
    val distance = if (leaping) 32f else 13f
    sample.groundOffset = if (travel < 1f) Offset(-direction * distance * (1f - pace), -12f * (1f - pace)) else Offset.Zero
    sample.lift = if (leaping) 4f * travel * (1f - travel) * 11f else 0f
    sample.visibility = enemyMotionEase((p - .08f) / .25f)
    sample.approaching = travel < 1f
    sample.contact = if (p == 1f) 1f else (p - .68f) / .32f
    return sample
}

/** A brief reaction drawn on and in front of the floor; [center] stays where the feet landed. */
internal fun DrawScope.drawGroundContact(
    ground: ArenaGround,
    center: Offset,
    progress: Float,
    strength: Float,
    direction: Int,
    @Suppress("UNUSED_PARAMETER") outline: Stroke
) {
    if (progress !in 0f..<1f) return
    val fade = 1f - progress
    val spread = (10f + enemyMotionEase(progress) * 35f) * strength
    val radius = spread.dp.toPx()
    val flat = radius * .20f
    drawCircle(ground.debris.copy(alpha = .18f * fade), radius * 0.88f, center)
    if (ground != ArenaGround.DIRT || strength >= 1f) {
        drawOval(ground.light.copy(alpha = .24f * fade), Offset(center.x - radius, center.y - flat),
            Size(radius * 2f, flat * 2f), blendMode = BlendMode.Screen)
    }
    for (i in 0 until 8) {
        val t = (i + .5f) / 8f
        val outward = t * 2f - 1f
        val height = (4f + (i % 3) * 4f).dp.toPx() * strength * 4f * progress * fade
        val fragment = center + Offset(radius * (outward + direction * progress * .15f), flat * outward * .5f - height)
        val r = (2.8f + (i % 3) * 1.1f).dp.toPx() * strength
        drawCircle(ground.debris.copy(alpha = .32f * fade), r * 1.9f, fragment)
        if (ground == ArenaGround.GRID) {
            drawCircle(ground.light.copy(alpha = .72f * fade), r * 0.55f, fragment, blendMode = BlendMode.Plus)
        } else {
            drawCircle(ground.light.copy(alpha = .48f * fade), r * 0.65f, fragment)
        }
    }
}

