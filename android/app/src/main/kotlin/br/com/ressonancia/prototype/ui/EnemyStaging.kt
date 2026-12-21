package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import br.com.ressonancia.prototype.ui.vfx.VfxSprites
import br.com.ressonancia.prototype.ui.vfx.drawVfxSweepSprite
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Staging of the enemies (0.4.0 W12, packages A, D, E, F and the boss part of G/H): attack poses and movement per [AttackStyle], the screen
 * shake and hitstop of heavy blows, the boss bar, the phase-2 flash and grade, the entrance card, the Kael collapse. Presentation only:
 * everything here reads confirmed state and the enemy's [EnemyVisualSpec]; nothing changes a rule, number, RNG draw or the playback order.
 * Under reduced motion the stage only switches between the painted poses.
 */

/** Whether the boss entrance may play. False by default (UI tests drive screens directly); [br.com.ressonancia.prototype.RessonanciaAppRoot] turns it on. */
internal val LocalBossIntroEnabled = compositionLocalOf { false }

/** Plays a named sound effect (an [EnemySounds] id); a no-op unless the app root provides the sound manager. */
internal val LocalEnemySfx = staticCompositionLocalOf<(String) -> Unit> { {} }

// ---------------------------------------------------------------------------------------------------------------- attack staging (D)

internal object EnemyStagingTuning {
    /** Share of the playback timeline of a hit that is the wind-up (the impact is at [BATTLE_IMPACT]). */
    const val GOLPE_UNTIL = BATTLE_IMPACT + .30f
    const val LEAP_HOP_DP = 30f
    const val SLASH_FROM = .44f
    const val SLASH_TO = .74f
    const val SHAKE_SECONDS = .25f
    const val SHAKE_MAX_DP = 8f
    const val GROUND_CONTACT_SECONDS = .25f
    /** The hitstop of a Supremo (Rhen's / Ilsa's ultimate or the Ressonância) landing on an enemy. */
    const val SUPREMO_HITSTOP_MS = 70
    /** Playback time multiplier of the lethal blow on a boss (slow motion before it falls). */
    const val BOSS_SLOW_MOTION = 2f
}

/**
 * Ground travel and height are independent: the contact shadow tracks the floor while the body is airborne.
 * All offsets are in dp from the resting floor position, sampled from the confirmed playback cursor.
 */
internal data class AttackStaging(
    val pose: EnemyPose? = null,
    val groundOffset: Offset = Offset.Zero,
    val lift: Float = 0f,
    val facing: Int? = null,
    val contactOffset: Offset = Offset.Zero,
    val sinceImpact: Float = -1f,
    val slash: Float = -1f,
    val lensScale: Float = 1f,
    val squash: Float = 0f,
    val focusGlow: Float = 0f
) {
    companion object { val None = AttackStaging() }
}

internal fun enemyMotionEase(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

internal fun enemyAttackStaging(
    style: AttackStyle, progress: Float, lensTravel: Float, reduced: Boolean, durationMs: Int
): AttackStaging {
    val p = progress.coerceIn(0f, 1f)
    val impact = BATTLE_IMPACT
    if (reduced) return AttackStaging(pose = EnemyPose.GOLPE)
    if (p >= 1f) return AttackStaging.None

    val launch = .32f
    val approach = enemyMotionEase((p - launch) / (impact - launch))
    val recoveryTime = ((p - impact) / (1f - impact)).coerceIn(0f, 1f)
    val recovery = (1f - recoveryTime) * (1f - recoveryTime) * (1f + 2f * recoveryTime)
    val advance = approach * recovery
    val windup = sin((p / launch).coerceIn(0f, 1f) * PI.toFloat())
    val depth = when (style) {
        AttackStyle.ARC_LEAP, AttackStyle.CHARGE -> .38f
        AttackStyle.GROUND_SLAM -> .28f
        AttackStyle.SLASH_HITSTOP -> .32f
    }
    val lift = when (style) {
        AttackStyle.ARC_LEAP, AttackStyle.CHARGE -> 18f
        AttackStyle.GROUND_SLAM -> 4f
        AttackStyle.SLASH_HITSTOP -> 8f
    }
    val travel = Offset(lensTravel * (.28f * windup + .72f * advance), 0f)
    val slash = if (style == AttackStyle.SLASH_HITSTOP && p in EnemyStagingTuning.SLASH_FROM..EnemyStagingTuning.SLASH_TO)
        (p - EnemyStagingTuning.SLASH_FROM) / (EnemyStagingTuning.SLASH_TO - EnemyStagingTuning.SLASH_FROM) else -1f
    return AttackStaging(
        pose = when {
            p < impact -> EnemyPose.PREPARO
            p < EnemyStagingTuning.GOLPE_UNTIL -> EnemyPose.GOLPE
            else -> null
        },
        groundOffset = travel,
        lift = lift * advance,
        sinceImpact = if (p >= impact) (p - impact) * durationMs / 1000f else -1f,
        slash = slash,
        lensScale = 1f + depth * advance,
        squash = .11f * windup,
        focusGlow = maxOf(windup * .55f, advance * .82f)
    )
}

/** Stage shake (dp, horizontal) [seconds] after the impact of a heavy blow: at most [EnemyStagingTuning.SHAKE_MAX_DP], 250 ms, decaying. 0 under reduced motion. */
internal fun stageShakeDp(amplitudeDp: Float, secondsSinceImpact: Float, reduced: Boolean): Float {
    if (reduced || amplitudeDp <= 0f || secondsSinceImpact < 0f || secondsSinceImpact > EnemyStagingTuning.SHAKE_SECONDS) return 0f
    val decay = 1f - secondsSinceImpact / EnemyStagingTuning.SHAKE_SECONDS
    return min(amplitudeDp, EnemyStagingTuning.SHAKE_MAX_DP) * decay * sin(secondsSinceImpact * 95f)
}

/** Sounds, hitstop and slow motion that the confirmed frame asks for; see [enemyFrameCues]. */
internal data class EnemyFrameCues(
    val windup: String? = null,
    val impact: String? = null,
    val fall: String? = null,
    /** Extra freeze at the impact, ms (60..80 for Kael's blows and the Supremos; 0 for ordinary hits). */
    val hitstopMs: Int = 0,
    /** Multiplier of the frame's duration (> 1 = slower): the lethal blow on a boss. */
    val slowMotion: Float = 1f
)

internal fun enemyFrameCues(frame: BattleFrame, specOf: (EnemyKind) -> EnemyVisualSpec = EnemyVisualRegistry::of): EnemyFrameCues {
    when (val ev = frame.event) {
        is CombatDomainEvent.DamageDealtToHero -> {
            val attacker = frame.before.enemies.firstOrNull { it.instanceId == ev.sourceEnemyId } ?: return EnemyFrameCues()
            val spec = specOf(attacker.kind)
            val sounds = spec.personality.sounds
            val special = attacker.currentIntention.isSpecial
            return EnemyFrameCues(
                windup = sounds.windup?.takeIf { !sounds.windupOnlyForSpecial || special },
                impact = sounds.impact,
                hitstopMs = spec.personality.attack.hitstopMs
            )
        }
        is CombatDomainEvent.DamageDealtToEnemy -> {
            val victim = frame.before.enemies.firstOrNull { it.instanceId == ev.targetEnemyId } ?: return EnemyFrameCues()
            val after = frame.after.enemies.firstOrNull { it.instanceId == ev.targetEnemyId }
            val spec = specOf(victim.kind)
            val supremo = frame.card?.ultimate == true || ev.isResonance
            val dies = victim.isAlive && after != null && !after.isAlive
            val boss = spec.role == EnemyRole.CHEFE
            return EnemyFrameCues(
                fall = if (dies && boss) spec.personality.sounds.fall else null,
                hitstopMs = if (supremo) EnemyStagingTuning.SUPREMO_HITSTOP_MS else 0,
                slowMotion = if (dies && boss) EnemyStagingTuning.BOSS_SLOW_MOTION else 1f
            )
        }
        else -> return EnemyFrameCues()
    }
}

// ---------------------------------------------------------------------------------------------------- slash, shockwave, cracks (D, G)

private val whiteHot = Color(0xFFFFF3D6)

/** Ember slash arc of a strong blow, swept in front of the figure. [sweep] 0..1; mirrored by [facing]. Drawn in the sprite's own box. */
internal class EnemySlashInk(private val tint: Color?, private val sprites: VfxSprites? = null) {
    private val slash = TaperedSlashInk(tint ?: Color(0xFFFF9D42))

    fun draw(scope: DrawScope, sweep: Float, facing: Int) = with(scope) {
        if (sweep !in 0f..1f) return@with
        val eased = enemyMotionEase(sweep)
        val radius = minOf(size.width * .53f, size.height * .46f)
        val center = Offset(size.width * .5f + facing * radius * .45f * eased, size.height * (.35f + eased * .19f))
        if (sprites != null) {
            drawVfxSweepSprite(
                image = sprites.flameSlash,
                center = center,
                widthPx = radius * 1.95f,
                heightPx = radius * 1.72f,
                sweep = sweep,
                rotationDeg = -32f + eased * 82f,
                flipX = facing.toFloat(),
                alpha = (1f - sweep * sweep) * 0.88f,
                blendMode = BlendMode.Screen,
                tint = tint
            )
            return@with
        }
        slash.draw(this, center, radius, facing.toFloat(), -35f + eased * 96f, 1f - sweep * sweep)
    }
}

/** Ramos de luz do desmonte. Os pontos da rachadura são calculados uma vez por inimigo. */
internal class EnemyCrackInk(seed: Long, density: Float, private val tint: Color) {
    private val path = Path()
    private val glow = Stroke(5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val core = Stroke(1.6f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val branches = FloatArray(9 * 5 * 2).apply {
        var index = 0
        for (k in 0 until 9) {
            var angle = k / 9f * 2f * PI.toFloat() + (ArenaParticles.unit(seed, k, 0, 1) - .5f) * .6f
            val length = (.16f + .22f * ArenaParticles.unit(seed, k, 0, 2)) / 5f
            var x = 0f
            var y = 0f
            for (step in 1..5) {
                angle += ArenaParticles.unit(seed, k, step, 3) - .5f
                x += cos(angle) * length
                y += sin(angle) * length
                this[index++] = x
                this[index++] = y
            }
        }
    }

    fun draw(scope: DrawScope, imageAspect: Float, level: Float) = with(scope) {
        if (level <= .01f) return@with
        val imageHeight = min(size.width / imageAspect, size.height)
        val cx = size.width * .5f
        val cy = size.height - imageHeight * .58f
        val spread = imageHeight * level
        path.rewind()
        var index = 0
        for (k in 0 until 9) {
            path.moveTo(cx, cy)
            repeat(5) {
                path.lineTo(cx + branches[index++] * spread, cy + branches[index++] * spread)
            }
        }
        drawPath(path, tint, alpha = .38f * level, style = glow, blendMode = BlendMode.Plus)
        drawPath(path, whiteHot, alpha = level, style = core, blendMode = BlendMode.Plus)
    }
}

// ----------------------------------------------------------------------------------------------------------------- boss bar (A)

/**
 * Boss stage geometry (0.5.x, after "Kael escondido a 360 dp"): the whole boss, in every pose, stands under the boss bar and above the hero row.
 * Until 0.5.0 the boss rose 40 dp above the stage, behind the header and the bar, so at 360x640 dp the helmet and the chest were hidden.
 * Values in dp.
 */
internal object BossStageTuning {
    /** Clear gap between the bottom of the boss bar and the top of the boss's tallest pose. */
    const val BAR_GAP_DP = 3f
    /** The painting stands this far above the bottom of its box (the floor-shadow strip of [EnemySceneSprite]). */
    const val SPRITE_FLOOR_PADDING_DP = 9f
    /** The box bottom sits this far above the bottom of the ground plane (the hero row starts right below it). */
    const val FEET_ABOVE_PLANE_DP = 2f
    /** Height of the compact boss bar before it is first measured (name/life row + Carga/intention row), times the font scale. */
    const val BAR_ESTIMATE_DP = 42f
    /**
     * 0.5.1: when the boss bar lives in the screen header (combat and playback), the top of the boss's tallest pose may reach the top of the
     * stage itself: the header row and the spacing above the stage already keep it clear of the bar.
     */
    const val HEADER_GAP_DP = 0f
}

/** Poses a boss may show where no confirmed attack plays (the planning view): the resting ones; a hit or a strike only exists in the playback. */
internal val BOSS_REST_POSES = setOf(EnemyPose.ESPERA, EnemyPose.FASE2_ESPERA)

/** Tallest painted margin above the resting canvas. Pose changes keep the same scale and floor point. */
internal fun bossPoseHeadroom(spec: EnemyVisualSpec, attackPoses: Boolean = true): Float =
    EnemyPose.entries.filter { attackPoses || it in BOSS_REST_POSES }.maxOf { spec.art(it).extraTop }

/**
 * Height (dp) of a boss sprite box whose bottom is at [footY] (dp from the top of the ground plane), so that the top of its tallest pose
 * ([headroom], from [bossPoseHeadroom]) stays [gap] below [barBottom] (the boss bar at the top of the plane; 0.5.1: with the bar in the
 * screen header, [barBottom] is the top of the plane and [gap] is [BossStageTuning.HEADER_GAP_DP]).
 * Never taller than [scaled] (the framing's display scale). A boss is height-bound in its box: the resting painting is the box height minus
 * the floor padding, and every pose grows upward from the feet.
 *
 * Box top t, painting height r = footY - pad - t, highest point t - r * headroom >= barBottom + gap
 *   => t >= (barBottom + gap + (footY - pad) * headroom) / (1 + headroom).
 */
internal fun bossSpriteBoxHeight(footY: Float, barBottom: Float, scaled: Float, headroom: Float, gap: Float = BossStageTuning.BAR_GAP_DP): Float {
    val top = (barBottom + gap + (footY - BossStageTuning.SPRITE_FLOOR_PADDING_DP) * headroom) / (1f + headroom)
    return min(scaled, footY - top).coerceAtLeast(0f)
}

/**
 * Name, Vida, Carga and intention of the boss in a compact full-width bar at the top of the stage; the boss stands entirely below it
 * ([bossSpriteBoxHeight]). Two rows: name, life line and numbers; then phase, Carga and statuses on the left and the intention on the right.
 * The plate behind it is legible on any backdrop; the intention keeps its `enemy-intent` tag and the life box (`enemy-life`) keeps its tag in
 * the stage.
 */
@Composable
internal fun BossBar(enemy: EnemyCombatState, turn: Int, modifier: Modifier = Modifier, compact: Boolean = false, frostTurnsLeft: Int? = null,
    /** Quebra em Dupla (5.0-J.5): the counter of the charged blow, on its own row so no font size cuts it. */
    breakLine: DuoBreakLine? = null, rules: RulesetConfig? = null,
    /** L1-2: what the own plan does to the boss (ghost on the life line, struck intention). L1-6 never reaches Kael (EnemyForecast leaves him out). */
    plan: EnemyPlanFieldPt? = null, forecast: ForecastLinePt? = null) {
    val world = LocalWorldVisualTheme.current
    val largeFont = LocalDensity.current.fontScale > 1.2f
    val tightLarge = compact && largeFont
    val tightTextStyle = if (tightLarge) {
        LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    } else {
        LocalTextStyle.current
    }
    val shape = RoundedCornerShape(8.dp)
    Column(modifier.fillMaxWidth().background(world.background.copy(alpha = .72f), shape)
        .padding(horizontal = 8.dp, vertical = if (tightLarge) 1.dp else 3.dp).testTag("boss-bar:${enemy.instanceId}"),
        verticalArrangement = Arrangement.spacedBy(if (tightLarge) 0.dp else 1.dp)) {
        val statuses = buildList {
            if (enemy.isAlive && enemy.scorchStacks > 0) add("Brasa ${enemy.scorchStacks}")
            if (enemy.isAlive && enemy.hasShatter) add("Estilhaçar")
            if (enemy.isAlive && enemy.resistanceUntilEndOfTurn >= turn) add("Resistência")
            // Sentença em Contagem (0.6.0 Etapa 5): the hourglass of a mark that detonates at the end of the turn.
            delayedMarkChipPt(enemy, tight = true)?.let(::add)
        }
        val frost = frostTurnsLeft?.takeIf { enemy.isAlive }
        val statusDescription = buildList {
            if (enemy.scorchStacks > 0) add("Chamuscado ${enemy.scorchStacks}")
            if (enemy.hasShatter) add("Estilhaçar")
            if (enemy.resistanceUntilEndOfTurn >= turn) add("Resistência")
            delayedMarkDescriptionPt(enemy)?.let(::add)
            if (frost != null) add(frostDescriptionPt(frost))
        }.joinToString(", ")
        // Compact status copy shares the upper row with boss health.
        val statusLine: @Composable (String, String) -> Unit = { lead, frostLabel ->
            Text(buildAnnotatedString {
                append(if (lead.isEmpty()) statuses.joinToString(" ") else lead + statuses.joinToString("") { " · $it" })
                if (frost != null) {
                    if (lead.isNotEmpty() || statuses.isNotEmpty()) append(if (lead.isEmpty()) " " else " · ")
                    withStyle(SpanStyle(color = world.control.copy(alpha = .88f))) { append(frostLabel) }
                }
            }, color = world.secondary,
                fontSize = if (tightLarge) 9.sp else 11.sp,
                lineHeight = if (tightLarge) 11.sp else 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                style = tightTextStyle,
                modifier = (if (frost == null) Modifier else Modifier.testTag("enemy-frost:${enemy.instanceId}")).then(
                    if (statusDescription.isEmpty()) Modifier else Modifier.semantics {
                        contentDescription = (if (lead.isEmpty()) "" else "${enemy.charge} de 3 Carga. ") + statusDescription }))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            // In the header (0.5.1, [compact]) the bar shares the row with the menu: the short name ("Kael") leaves room for the life line,
            // and the statuses move up next to the numbers so the intention keeps the second row.
            Text(if (compact) bossShortName(enemy) else enemy.kind.displayName, color = world.text, fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont, fontSize = if (tightLarge) 12.5.sp else 15.sp,
                // Compact: the short name keeps its own width and the life line takes all the rest (a 3:1 weight split left it ~25 dp wide).
                lineHeight = if (tightLarge) 14.5.sp else 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = tightTextStyle,
                modifier = if (compact) Modifier else Modifier.weight(3f, fill = false))
            if (enemy.isAlive) {
                LinearProgressIndicator(progress = { (enemy.hp.toFloat() / enemy.maxHp).coerceIn(0f, 1f) },
                    color = if (enemy.isPhase2) world.attack else world.secondary, trackColor = world.track,
                    modifier = Modifier.weight(1f).height(if (tightLarge) 5.dp else 6.dp).testTag("boss-life-line")
                        .planGhost(enemy, plan))
                Text("${enemy.hp}/${enemy.maxHp}", color = world.text,
                    fontSize = if (tightLarge) 9.5.sp else 12.sp,
                    lineHeight = if (tightLarge) 11.5.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, style = tightTextStyle)
                if (compact && (statuses.isNotEmpty() || frost != null)) statusLine("", "Geada $frost")
            } else {
                CombatGlyphIcon(CombatGlyph.DOWN, world.muted, Modifier.size(11.dp))
                Text("Vencido", color = world.muted, fontSize = if (tightLarge) 9.5.sp else 11.5.sp, maxLines = 1, style = tightTextStyle)
            }
        }
        if (!enemy.isAlive) return@Column
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CombatGlyphIcon(CombatGlyph.CHARGE, world.secondary, Modifier.size(if (tightLarge) 10.dp else 12.dp))
            val carga = "${if (enemy.isPhase2) "II · " else ""}${enemy.charge}/3 Carga"
            if (compact) Text(carga, color = world.secondary,
                fontSize = if (tightLarge) 9.sp else 11.5.sp,
                lineHeight = if (tightLarge) 11.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1, style = tightTextStyle)
            else statusLine(carga, "Geada $frost")
            val intent = if (enemy.currentIntention.isCancelled) "Cancelado" else compactEnemyIntentionPt(enemy, rules)
            EnemyIntentionLine(enemy, intent, compact, Modifier.weight(1f), compactLargeFont = tightLarge,
                struckThrough = plan?.strikesIntention == true, spokenPt = enemyIntentionSpokenPt(enemy, rules))
        }
        if (plan != null) EnemyPlanLine(enemy.instanceId, plan, if (tightLarge) 10.sp else 11.5.sp, if (tightLarge) 12.sp else 13.5.sp,
            Modifier.fillMaxWidth(), tightTextStyle)
        if (forecast != null) EnemyForecastLine(enemy.instanceId, forecast, if (tightLarge) 10.sp else 11.sp, if (tightLarge) 12.sp else 13.sp,
            Modifier.fillMaxWidth(), tightTextStyle)
        if (breakLine != null) DuoBreakEnemyLine(enemy.instanceId, breakLine, if (tightLarge) 10.5.sp else 12.sp, if (tightLarge) 12.sp else 14.sp,
            Modifier.fillMaxWidth(), tightTextStyle)
    }
}

/** "Kael, General das Cinzas" -> "Kael": the name before the epithet, for the boss bar in the header. */
internal fun bossShortName(enemy: EnemyCombatState): String = enemy.kind.displayName.substringBefore(',').trim()

/**
 * The ghost of the Vida and Guarda the own plan takes away: ivory ("Marfim" of the art direction), so on device it reads apart from the
 * life left (amber) and from the empty track (dark). A darker wash, tried first, looked like Vida already lost.
 */
internal val PlanGhostColor = Color(0xFFF4E7C9).copy(alpha = 0.86f)

/**
 * L1-2: over a life line drawn from 0 to the current Vida, paints in [PlanGhostColor] the stretch the own plan takes away (from `hpAfter`
 * to `hp`) and tags it `enemy-projected:<id>`. TalkBack reads the plan from its own line ([EnemyPlanLine]), not twice. No plan: the
 * original line, untagged.
 */
internal fun Modifier.planGhost(enemy: EnemyCombatState, plan: EnemyPlanFieldPt?): Modifier {
    if (plan == null) return this
    val maxHp = enemy.maxHp.coerceAtLeast(1)
    val from = plan.outcome.hpAfter.coerceIn(0, maxHp).toFloat() / maxHp
    val to = enemy.hp.coerceIn(0, maxHp).toFloat() / maxHp
    return testTag("enemy-projected:${enemy.instanceId}")
        .drawWithContent {
            drawContent()
            if (from < to) drawRect(PlanGhostColor, topLeft = Offset(size.width * from, 0f), size = Size(size.width * (to - from), size.height))
        }
}

/**
 * The boss bar with its life box (`enemy-life`, tappable to target the boss like the sprite). In the stage until 0.5.0; from 0.5.1 the combat
 * and playback screens put it in their header row ([compact]), so the boss gets the whole height of the stage.
 */
@Composable
internal fun BossBarSlot(enemy: EnemyCombatState, turn: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier,
    compact: Boolean = false, frostTurnsLeft: Int? = null, breakLine: DuoBreakLine? = null, rules: RulesetConfig? = null,
    plan: EnemyPlanFieldPt? = null, forecast: ForecastLinePt? = null) {
    Box(modifier.testTag("enemy-life:${enemy.instanceId}")
        // UX-8: the boss plate is one button for TalkBack too ("Kael…, 300 de 300, ataca Rhen com 18" + "Escolher alvo").
        .then(if (onClick != null && enemy.isAlive) Modifier
            .clickable(onClickLabel = ENEMY_TARGET_CLICK_LABEL_PT, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = enemyPlateDescriptionPt(enemy.kind.displayName, enemy) }
            else Modifier)) {
        BossBar(enemy, turn, compact = compact, frostTurnsLeft = frostTurnsLeft, breakLine = breakLine, rules = rules, plan = plan, forecast = forecast)
    }
}

/** The boss among [enemies] (role [EnemyRole.CHEFE]), alive or not; null in an ordinary fight. */
internal fun bossOf(enemies: List<EnemyCombatState>, specOf: (EnemyKind) -> EnemyVisualSpec = EnemyVisualRegistry::of): EnemyCombatState? =
    enemies.firstOrNull { specOf(it.kind).role == EnemyRole.CHEFE }

// ------------------------------------------------------------------------------------------------------------------- frost (0.5.1)

/**
 * "Olhar do Inverno" (0.5.1): how many turns, this one included, the frost of Ilsa's Congelar still lingers on [enemy]: the same state the
 * engine reads ([PerkTriggerState.frostUntilTurnByEnemy], [PerkTriggerState.isFrosted]). Null without the blessing, once the frost is over or
 * when the enemy is defeated. Presentation only: it changes no damage.
 */
internal fun enemyFrostTurnsLeft(state: CombatState, enemy: EnemyCombatState): Int? {
    if ((state.modifiers?.frozenTargetIlsaPct ?: 0) <= 0 || !enemy.isAlive) return null
    val until = state.perkTriggers.frostUntilTurnByEnemy[enemy.instanceId] ?: return null
    return (until - state.turnNumber + 1).takeIf { it > 0 }
}

/** Accessible sentence of the frost chip. */
internal fun frostDescriptionPt(turnsLeft: Int): String =
    "Com geada por ${if (turnsLeft == 1) "1 turno" else "$turnsLeft turnos"}: Olhar do Inverno, Ilsa causa mais dano"

// ------------------------------------------------------------------------------------------------------------- phase 2 flash/grade (F)

/** Short orange flash around the boss at the moment of the transition. [pulse] 1 at the impact, 0 after; nothing at 0. Never drawn under reduced motion. */
@Composable
internal fun PhaseFlash(pulse: () -> Float, modifier: Modifier = Modifier) {
    Box(modifier.testTag("phase-flash").drawWithCache {
        val center = Offset(size.width / 2f, size.height * .4f)
        val radius = size.maxDimension * .66f
        val light = Brush.radialGradient(listOf(Color(0x8CFFB24A), Color(0x4DFF7A1A), Color.Transparent), center, radius)
        onDrawBehind {
            val p = pulse()
            if (p > .01f) drawCircle(light, radius, center, alpha = p, blendMode = BlendMode.Plus)
        }
    })
}

/** Warm grade over a whole screen while a boss is in its second phase: edges glow dark red, centre untouched. Full-screen, so it has no visible edge. */
@Composable
internal fun PhaseWarmGrade(active: Boolean, modifier: Modifier = Modifier, tint: Color? = null) {
    if (!active) return
    Box(modifier.testTag("phase-grade").drawWithCache {
        val center = Offset(size.width / 2f, size.height * .38f)
        val radius = size.maxDimension * .75f
        // A skin of another era (the Aurora, B4.9) grades the screen in its own colour, never Solvarra's ember.
        val edge = tint ?: Color(0xFFB3261E)
        val grade = Brush.radialGradient(listOf(edge.copy(alpha = 0f), edge.copy(alpha = .13f), edge.copy(alpha = .34f)), center, radius)
        val wash = (tint ?: Color(0xFFFF8A2A)).copy(alpha = .06f)
        onDrawBehind {
            drawRect(grade)
            drawRect(wash)
        }
    })
}

/** The colour of the second-phase grade for [enemies]: the tint's ring of a skin in its second phase (B4.9), or null (Solvarra's ember). */
internal fun phaseGradeTintOf(enemies: List<br.com.ressonancia.core.model.EnemyCombatState>): Color? =
    enemies.firstOrNull { it.isAlive && it.isPhase2 }?.let { EnemyVisualRegistry.of(it.kind).tint?.ring }

// --------------------------------------------------------------------------------------------------------------- boss entrance (E)

internal enum class BossIntroVariant(val durationMs: Int, val reducedDurationMs: Int) { LONG(2500, 2000), SHORT(800, 800) }

/** Which boss entrances this process already played: the first time of each adventure and boss is the long one, repeats (retries) the short one. */
internal object BossIntroMemory {
    private val seen = HashSet<String>()
    @Synchronized fun variantFor(key: String): BossIntroVariant = if (seen.add(key)) BossIntroVariant.LONG else BossIntroVariant.SHORT
    @Synchronized fun forget() = seen.clear()
}

/** Shows the boss entrance on top of a combat that has just started (turn 1); see [BossIntroOverlay]. Never changes state. */
@Composable
internal fun BossIntroHost(combat: CombatState, adventureId: String, reduced: Boolean, modifier: Modifier = Modifier) {
    if (!LocalBossIntroEnabled.current) return
    val boss = combat.enemies.firstOrNull { it.isAlive && EnemyVisualRegistry.of(it.kind).let { s -> s.role == EnemyRole.CHEFE && s.introSubtitlePt != null } }
    var show by remember(combat.combatId) { mutableStateOf(boss != null && combat.turnNumber <= 1) }
    // The long/short choice is made once the entrance really starts (an effect, not `remember`: a composition that is thrown away must not use up the
    // first, long, entrance). Until then an opaque black frame hides the combat so the screen never flashes before the card.
    var variant by remember(combat.combatId) { mutableStateOf<BossIntroVariant?>(null) }
    LaunchedEffect(combat.combatId, show) {
        if (show && boss != null && variant == null) { variant = BossIntroMemory.variantFor("$adventureId:${boss.kind}") }
    }
    if (show && boss != null) {
        val chosen = variant
        if (chosen == null) Box(modifier.fillMaxSize().background(Color.Black))
        else BossIntroOverlay(boss, EnemyVisualRegistry.of(boss.kind), chosen, reduced, modifier) { show = false }
    }
}

/**
 * Entrance card: the screen darkens, the key art ([EnemyVisualSpec.introArtRes], `bg_kael_entrada` from lote 5; without it the boss sprite enlarged) rises slowly over
 * the dark arena with ash and embers, a banner shows the name and a subtitle, a low boom sounds. A tap skips. Reduced motion: the same card and text,
 * static, with a plain fade in and out. The long version is 2.5 s, repeats 0.8 s.
 */
@Composable
internal fun BossIntroOverlay(enemy: EnemyCombatState, spec: EnemyVisualSpec, variant: BossIntroVariant, reduced: Boolean,
    modifier: Modifier = Modifier, onDone: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val sfx = LocalEnemySfx.current
    val total = if (reduced) variant.reducedDurationMs else variant.durationMs
    val progress = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }
    val finish = { if (!finished) { finished = true; onDone() } }
    LaunchedEffect(Unit) {
        // The first frames of a combat decode the big paintings (slow on weak GPUs); the card's clock starts after them so its time is not eaten by that stall.
        repeat(3) { withFrameNanos { } }
        spec.personality.sounds.intro?.let(sfx)
        if (reduced) kotlinx.coroutines.delay(total.toLong())
        else progress.animateTo(1f, tween(total, easing = LinearEasing))
        finish()
    }
    val keyArt = spec.introArtRes ?: 0
    val seed = remember(enemy.instanceId) { ArenaParticles.seedOf(enemy.instanceId + "-intro") }
    val sample = remember { ParticleSample() }
    val subtitle = spec.introSubtitlePt.orEmpty()
    // The dark base is opaque from the first frame (the combat never shows through while the card fades in); only the content fades in, and the
    // whole card fades out at the end.
    Box(modifier.fillMaxSize().testTag("boss-intro")
        .graphicsLayer {
            val t = progress.value
            alpha = if (reduced) 1f else ((1f - t) / .12f).coerceIn(0f, 1f)
        }
        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .97f), Color.Black.copy(alpha = .93f), Color.Black)))
        .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "${enemy.kind.displayName}. $subtitle. Toque para pular a entrada." }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Pular entrada") { finish() }) {
      Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = if (reduced) 1f else (progress.value / .12f).coerceIn(0f, 1f)
      }) {
        if (keyArt != 0) Image(painterResource(keyArt), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            .graphicsLayer { val s = if (reduced) 1f else 1f + .08f * progress.value; scaleX = s; scaleY = s })
        else Image(painterResource(spec.art(EnemyPose.ESPERA).spriteRes), null, contentScale = ContentScale.Fit, alignment = Alignment.Center,
            colorFilter = spec.tint?.colorFilter,
            modifier = Modifier.align(Alignment.Center).fillMaxHeight(.8f).fillMaxWidth()
                .graphicsLayer { val s = if (reduced) 1.08f else 1.0f + .14f * progress.value; scaleX = s; scaleY = s; translationY = -size.height * .04f })
        if (!reduced) Canvas(Modifier.fillMaxSize()) {
            val seconds = progress.value * total / 1000f
            drawArenaParticles(ParticleKind.ASH_FALLING, seed, ArenaParticles.INTRO_ASH, seconds + 2f, sample, 0f, 0f, size.width, size.height)
            // Embers belong to Solvarra: a skin of Voltéria (B4.9) enters with the ash only.
            if (spec.tint == null) drawArenaParticles(ParticleKind.EMBER_RISING, seed xor 0x77L, ArenaParticles.INTRO_EMBERS, seconds + 3f, sample, 0f, 0f, size.width, size.height)
        }
        // Scrim under the banner: the name stays legible over the bright armour.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.45f)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .9f)))))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
            .graphicsLayer {
                val t = progress.value
                val rise = if (reduced) 1f else (t / .3f).coerceIn(0f, 1f)
                alpha = if (reduced) 1f else rise
                translationY = if (reduced) 0f else (1f - rise) * 24.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(enemy.kind.displayName, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black, fontFamily = GameDisplayFont,
                textAlign = TextAlign.Center, lineHeight = 32.sp, modifier = Modifier.testTag("boss-intro-title"),
                style = TextStyle(shadow = Shadow(Color(0xFFB3261E), Offset(0f, 0f), 18f)))
            Box(Modifier.width(120.dp).height(2.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, world.accent, Color.Transparent))))
            Text(subtitle, color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.testTag("boss-intro-subtitle"))
            if (variant == BossIntroVariant.LONG) Text("Toque para pular", color = world.muted, fontSize = 10.sp)
        }
      }
    }
}
