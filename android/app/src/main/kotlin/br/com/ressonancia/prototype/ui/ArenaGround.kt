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
internal class ArenaFloorSketch(width: Float, height: Float, footY: Float, ground: ArenaGround, perspectiveDepth: Float) {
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
    private val litSeams = Brush.verticalGradient(
        0f to Color.Transparent,
        .23f to light.copy(alpha = if (grid) .20f else .115f),
        .66f to light.copy(alpha = if (grid) .31f else .19f),
        1f to light.copy(alpha = .023f),
        startY = horizon, endY = height
    )
    private val grain = Path().apply {
        for (i in 0 until 36) {
            val depth = ((i * 41 + 7) % 83) / 82f
            val y = horizon + floorHeight * depth * depth
            val x = width * (((i * 37 + 13) % 89) / 88f)
            val step = width * (.003f + .016f * depth)
            moveTo(x - step, y)
            lineTo(x, y - step * .31f)
            if (ground != ArenaGround.DIRT) lineTo(x + step * .60f, y + step * .22f)
        }
    }
    private val seams = Path().apply {
        val vanish = width * .5f
        when (ground) {
            ArenaGround.STONE, ArenaGround.GRID -> {
                val spacing = if (grid) .27f else .23f
                for (i in -4..4) {
                    moveTo(vanish, horizon)
                    lineTo(vanish + i * width * spacing, height)
                }
                for (i in 1..7) {
                    val y = horizon + floorHeight * i * i / 49f
                    moveTo(0f, y)
                    lineTo(width, y)
                }
            }
            ArenaGround.DIRT, ArenaGround.ASH -> {
                // Sulcos descontínuos da estrada e do leito de cinzas.
                for (i in -3..3) {
                    if (i == 0) continue
                    val bearing = i * width * .18f
                    val reach = .58f + (i + 3) * .031f
                    moveTo(vanish + bearing * .13f, horizon)
                    quadraticTo(vanish + bearing * .47f, horizon + floorHeight * .31f,
                        vanish + bearing * reach, horizon + floorHeight * reach)
                }
            }
        }
    }

    fun draw(scope: DrawScope, width: Float, line: Stroke) = with(scope) {
        drawRect(contrast, Offset(0f, horizon), Size(width, floorHeight))
        drawPath(seams, litSeams, style = line)
        drawPath(grain, litSeams, style = line, alpha = if (grid) .45f else .83f)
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

/** Pulso curto que ilumina o piso e deixa um vestígio no mesmo ponto enquanto o golpe se dissolve. */
internal class ArenaFloorReaction(private val impact: ArenaFloorImpact, lineWidth: Float) {
    private val light = Brush.radialGradient(
        listOf(impact.tint.copy(alpha = .73f), impact.tint.copy(alpha = .33f), Color.Transparent),
        center = Offset.Zero, radius = 1f
    )
    private val rim = Stroke(lineWidth)
    private val mark = Path().apply {
        for (i in 0 until 7) {
            val x = (i - 3) * .19f
            val y = .11f - (i * 3 % 7) * .043f
            when (impact.residue) {
                ArenaResidue.EMBER -> {
                    moveTo(x - .04f, y)
                    lineTo(x, y - .043f)
                    lineTo(x + .07f, y - .027f)
                    lineTo(x + .028f, y + .011f)
                    close()
                }
                ArenaResidue.FROST, ArenaResidue.CRACK -> {
                    moveTo(0f, 0f)
                    lineTo(x * .48f, y)
                    lineTo(x, y * .7f)
                    lineTo(x * 1.32f, y * 1.25f)
                    moveTo(x * .48f, y)
                    lineTo(x * .65f, y * 1.31f)
                }
                ArenaResidue.CIRCUIT -> {
                    moveTo(x, -.16f)
                    lineTo(x * 1.2f, -.01f)
                    lineTo(x * 1.2f, .12f)
                }
            }
        }
    }

    fun draw(scope: DrawScope, center: Offset, baseRadius: Float, progress: Float) = with(scope) {
        if (progress < BATTLE_IMPACT || progress >= 1f) return@with
        val elapsed = (progress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)
        val left = 1f - elapsed
        val spread = .57f + .57f * enemyMotionEase(elapsed)
        val radius = baseRadius * spread
        drawArenaLightEllipse(light, center, radius, radius * .22f, left * left, BlendMode.Screen)
        if (impact.residue != ArenaResidue.EMBER) {
            val h = radius * .19f
            drawOval(impact.tint, Offset(center.x - radius, center.y - h), Size(radius * 2f, h * 2f),
                alpha = left * left * .52f, style = rim)
        }
        translate(center.x, center.y) {
            scale(baseRadius, baseRadius, pivot = Offset.Zero) {
                drawPath(mark, impact.tint, alpha = left * .54f)
                drawPath(mark, impact.tint, alpha = left * .52f, style = MarkStroke)
            }
        }
    }

    private companion object {
        val MarkStroke = Stroke(.019f)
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
    outline: Stroke
) {
    if (progress !in 0f..<1f) return
    val fade = 1f - progress
    val spread = (10f + enemyMotionEase(progress) * 35f) * strength
    val radius = spread.dp.toPx()
    val flat = radius * .18f
    drawOval(ground.debris.copy(alpha = .26f * fade), Offset(center.x - radius, center.y - flat), Size(radius * 2f, flat * 2f))
    if (ground != ArenaGround.DIRT || strength >= 1f) {
        drawOval(ground.light.copy(alpha = .50f * fade), Offset(center.x - radius, center.y - flat),
            Size(radius * 2f, flat * 2f), style = outline)
    }
    for (i in 0 until 8) {
        val t = (i + .5f) / 8f
        val outward = t * 2f - 1f
        val height = (4f + (i % 3) * 4f).dp.toPx() * strength * 4f * progress * fade
        val fragment = center + Offset(radius * (outward + direction * progress * .15f), flat * outward * .5f - height)
        when (ground) {
            ArenaGround.DIRT, ArenaGround.ASH -> drawCircle(ground.debris.copy(alpha = .65f * fade),
                (2.3f + i % 3).dp.toPx() * strength, fragment)
            ArenaGround.STONE -> drawRect(ground.debris.copy(alpha = .82f * fade), fragment,
                Size((2.5f + i % 3).dp.toPx() * strength, 2.5f.dp.toPx() * strength))
            ArenaGround.GRID -> drawLine(ground.light.copy(alpha = .82f * fade), fragment,
                fragment - Offset(0f, (3f + i % 3).dp.toPx() * strength), strokeWidth = 1.5f.dp.toPx())
        }
    }
}

