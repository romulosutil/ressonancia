package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.model.*
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Immersion of the enemies (0.4.0, packages B, C and G): emissive glow, Carga ring, special-intention telegraph and defeat dissolve.
 * Everything here reads confirmed state (HP, Carga, announced intention) and the enemy's [EnemyVisualSpec]; nothing changes rules,
 * numbers or RNG, and nothing tells enemy kinds apart.
 */

// ---------------------------------------------------------------------------------------------------------------- glow (B1/B2)

internal object EnemyGlowTuning {
    /** The idle clock completes a turn every 3.6 s; the glow runs 1.385x faster: one slow pulse every ~2.6 s. */
    const val clockFactor = 3.6f / 2.6f
    const val maxAlpha = 1f
}

/** Carga to draw (0..3); zero for dead enemies and for specs without a Carga telegraph. */
internal fun cargaToShow(enemy: EnemyCombatState, spec: EnemyVisualSpec): Int =
    if (enemy.isAlive && spec.personality.carga != null) enemy.charge.coerceIn(0, 3) else 0

/** Glow intensity 0..1 from confirmed state: more Carga, a pending special and the second phase make the embers burn brighter. */
internal fun enemyGlowLevel(enemy: EnemyCombatState, spec: EnemyVisualSpec): Float {
    if (!enemy.isAlive) return 0f
    val personality = spec.personality
    var level = cargaToShow(enemy, spec) / 3f * (personality.carga?.glowWeight ?: 0f)
    personality.glow.phase2Level?.let { if (enemy.isPhase2) level = max(level, it) }
    if (enemy.currentIntention.isSpecial && !enemy.currentIntention.isCancelled) level = 1f
    return level.coerceIn(0f, 1f)
}

/** Alpha of the additive ember layer. Slow sinusoid per enemy phase; constant (medium, level-dependent) under reduced motion. */
internal fun enemyGlowAlpha(clock: Float, phase: Float, level: Float, reduced: Boolean, profile: GlowProfile): Float {
    val l = level.coerceIn(0f, 1f)
    val base = profile.base + profile.gain * l
    if (reduced) return base.coerceIn(0f, EnemyGlowTuning.maxAlpha)
    val wave = sin(clock * EnemyGlowTuning.clockFactor + phase)
    return (base + (profile.amplitude + profile.amplitudeGain * l) * wave).coerceIn(0f, EnemyGlowTuning.maxAlpha)
}

internal fun clockSeconds(clock: Float): Float = clock * (EnemySceneTuning.idlePeriodMs / 1000f) / (2f * PI.toFloat())

/**
 * What the sprite needs to draw its glow layer; all values are read in the draw phase (clock and defeat state are plain State reads).
 * [visibility] fades the glow with a dissolving enemy, [heat] (0..1) turns it white-hot (light cracks before the defeat), [boost] adds to the level.
 */
internal class EnemyGlowSpec(val profile: GlowProfile, val clock: State<Float>, val phase: Float, val level: Float, val reduced: Boolean,
    val visibility: () -> Float = { 1f }, val heat: () -> Float = { 0f }, val boost: () -> Float = { 0f }) {
    fun alpha(): Float = enemyGlowAlpha(clock.value, phase, (level + boost()).coerceAtMost(1f), reduced, profile) * visibility().coerceIn(0f, 1f)
}

private val whiteHot = Color(0xFFFFF3D6)

/** Draws the glow mask exactly where a `ContentScale.Fit` + `BottomCenter` image of the same aspect would sit in this scope. */
internal fun DrawScope.drawEnemyGlow(mask: ImageBitmap, glow: EnemyGlowSpec, tint: ColorFilter) {
    val alpha = glow.alpha()
    if (alpha <= .005f) return
    val scale = min(size.width / mask.width, size.height / mask.height)
    val width = (mask.width * scale).roundToInt()
    val height = (mask.height * scale).roundToInt()
    val heat = glow.heat().coerceIn(0f, 1f)
    val origin = IntOffset(((size.width - width) / 2f).roundToInt(), (size.height - height).roundToInt())
    val bounds = IntSize(width, height)
    if (heat < .99f) drawImage(mask, dstOffset = origin, dstSize = bounds,
        alpha = alpha * (1f - heat), colorFilter = tint, blendMode = BlendMode.Plus)
    if (heat > .01f) drawImage(mask, dstOffset = origin, dstSize = bounds,
        alpha = alpha * heat, colorFilter = hotGlowFilter, blendMode = BlendMode.Plus)
}

private val hotGlowFilter by lazy { ColorFilter.tint(whiteHot, BlendMode.SrcIn) }

/** Pulsing heart of the figure (Sentinela Ancestral) tied to the Carga: faster and brighter with each point. Same Fit/BottomCenter placement. */
internal fun DrawScope.drawCoreGlow(core: CoreGlow, brush: Brush, imageAspect: Float, clock: Float, phase: Float, charge: Int,
    reduced: Boolean, visibility: Float) {
    if (visibility <= .01f) return
    val scale = min(size.width / imageAspect, size.height)
    val width = imageAspect * scale
    val left = (size.width - width) / 2f
    val top = size.height - scale
    val center = Offset(left + core.x * width, top + core.y * scale)
    val radius = core.radiusFraction * width * (1f + .25f * charge)
    val speed = 1.2f + .8f * charge
    val pulse = if (reduced) .6f else .5f + .5f * sin(clock * speed + phase)
    val alpha = (.12f + .16f * charge) * (.55f + .45f * pulse) * visibility
    drawArenaLightEllipse(brush, center, radius, radius, alpha, BlendMode.Plus)
}

// ---------------------------------------------------------------------------------------------------------- defeat dissolve (G1)

internal object EnemyDeathTuning {
    /** After the dissolve of [DefeatProfile.durationMs] the existing faded "defeated" look is eased in during [ghostMs]. */
    const val ghostMs = 240
    const val ghostAlpha = .08f
    /** Total death progress for a dissolve of [durationMs]: 1 = end of the dissolve. */
    fun total(durationMs: Int): Float = (durationMs + ghostMs).toFloat() / durationMs
}

/** Opacity of a defeated enemy for a death progress `p` in 0..[total] (1 = end of the dissolve). */
internal fun defeatedAlpha(p: Float, total: Float, reduced: Boolean): Float = when {
    reduced -> EnemyDeathTuning.ghostAlpha + (1f - EnemyDeathTuning.ghostAlpha) * (1f - p.coerceIn(0f, 1f))
    p < 1f -> 1f
    else -> EnemyDeathTuning.ghostAlpha * ((p - 1f) / (total - 1f)).coerceIn(0f, 1f)
}

/** Dissolve progress 0..1 once the light-crack lead-in [crackFraction] is over (0 while the cracks show). */
internal fun dissolveAfterCracks(p: Float, crackFraction: Float): Float =
    if (crackFraction <= 0f) p.coerceIn(0f, 1f) else ((p - crackFraction) / (1f - crackFraction)).coerceIn(0f, 1f)

/** 0..1 while the light cracks build up before the dissolve, 0 afterwards. */
internal fun crackLevel(p: Float, crackFraction: Float): Float =
    if (crackFraction <= 0f || p >= crackFraction) 0f else (p / crackFraction).coerceIn(0f, 1f)

private fun noiseMap(width: Int, height: Int, salt: Int): ImageBitmap {
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val pixels = IntArray(width * height) {
        val gray = (ArenaParticles.unit(0x5EEDL, it, 0, salt) * 255f).toInt().coerceIn(0, 255)
        (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
    }
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
}

/** Fine grain (ash) and coarse blocks (crumbling stone); each cell is one sample of a deterministic noise. */
private val fineNoise: ImageBitmap by lazy { noiseMap(48, 72, 9) }
private val coarseNoise: ImageBitmap by lazy { noiseMap(11, 16, 11) }

private fun thresholdMatrix(threshold: Float, r: Float, g: Float, b: Float): ColorMatrix = ColorMatrix(floatArrayOf(
    0f, 0f, 0f, 0f, r * 255f,
    0f, 0f, 0f, 0f, g * 255f,
    0f, 0f, 0f, 0f, b * 255f,
    -30f, 0f, 0f, 0f, 30f * threshold * 255f))

private object DissolveInk {
    const val lastStep = 58
    val glow by lazy {
        Array(lastStep + 1) { i -> ColorFilter.colorMatrix(thresholdMatrix(i * 1.12f / lastStep, 1f, .55f, .2f)) }
    }
    val erase by lazy {
        Array(lastStep + 1) { i -> ColorFilter.colorMatrix(thresholdMatrix(i * 1.12f / lastStep - .1f, 0f, 0f, 0f)) }
    }
}

/**
 * Noise dissolve: cells of a noise map whose value falls below the moving threshold are erased (DstOut) and the cells about to go
 * are tinted ember. [progress] is the dissolve in 0..1 (read at draw time); outside (0, 1) nothing is drawn and no offscreen layer is used.
 */
internal fun Modifier.ashDissolve(coarse: Boolean, progress: () -> Float): Modifier = this
    .graphicsLayer { compositingStrategy = if (progress() > 0f && progress() < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
    .drawWithCache {
        val noise = if (coarse) coarseNoise else fineNoise
        val size = IntSize(size.width.roundToInt(), size.height.roundToInt())
        val glow = DissolveInk.glow
        val erase = DissolveInk.erase
        onDrawWithContent {
            drawContent()
            val p = progress()
            if (p > 0f && p < 1f) {
                val sample = (p * DissolveInk.lastStep).roundToInt()
                drawImage(noise, dstSize = size, colorFilter = glow[sample],
                    blendMode = BlendMode.SrcAtop, filterQuality = FilterQuality.None)
                drawImage(noise, dstSize = size, colorFilter = erase[sample],
                    blendMode = BlendMode.DstOut, filterQuality = FilterQuality.None)
            }
        }
    }

// ------------------------------------------------------------------------------------------------------ Carga telegraph (C1)

/** Ember ring on the ground that grows with the Carga (1/3, 2/3, 3/3). Drawn behind the sprite. */
@Composable
internal fun ChargeRing(charge: Int, color: Color, clock: State<Float>, reduced: Boolean, enemyId: String, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    // The ring is recorded once per Carga value; the slow pulse only changes the layer opacity (no re-recording per frame).
    Canvas(modifier.testTag("enemy-charge-ring:$enemyId").graphicsLayer {
        alpha = if (reduced) 1f else .88f + .12f * sin(clock.value * 1.6f)
    }) {
        if (charge <= 0) return@Canvas
        val fraction = charge / 3f
        val cx = size.width / 2f
        val footY = size.height - 9.dp.toPx() - 4.dp.toPx()
        val maxRx = size.width * .46f
        val rx = maxRx * (.38f + .62f * fraction)
        val ry = rx * .17f
        // The full ring that the Carga is heading to, faint.
        drawOval(color.copy(alpha = .16f), Offset(cx - maxRx, footY - maxRx * .17f), Size(maxRx * 2f, maxRx * .34f), style = Stroke(1.2.dp.toPx()))
        drawOval(Brush.radialGradient(listOf(color.copy(alpha = .10f + .10f * charge), Color.Transparent), Offset(cx, footY), rx),
            Offset(cx - rx, footY - ry), Size(rx * 2f, ry * 2f))
        val ringAlpha = (.55f + .12f * charge).coerceIn(0f, 1f)
        drawOval(color.copy(alpha = ringAlpha), Offset(cx - rx, footY - ry), Size(rx * 2f, ry * 2f), style = Stroke((1.8f + .9f * charge).dp.toPx()))
        if (charge >= 2) drawOval(world.highlight.copy(alpha = ringAlpha * .35f), Offset(cx - rx * .86f, footY - ry * .86f),
            Size(rx * 1.72f, ry * 1.72f), style = Stroke(1.dp.toPx()))
        if (charge >= 3) drawOval(lerp(color, whiteHot, .45f).copy(alpha = ringAlpha * .8f), Offset(cx - rx * 1.08f, footY - ry * 1.08f),
            Size(rx * 2.16f, ry * 2.16f), style = Stroke(1.6.dp.toPx()))
    }
}

/**
 * Sparks rising from the armour while the Carga is up. Nothing is drawn under reduced motion. [tint] (P9, B5.15): the enemy's era colour
 * ([particleTintOf]); null keeps the Solvarra spark and ember colours.
 */
@Composable
internal fun ChargeSparks(charge: Int, kind: ParticleKind, clock: State<Float>, seed: Long, reduced: Boolean, modifier: Modifier = Modifier, tint: Color? = null) {
    if (reduced || charge <= 0) return
    val sample = remember { ParticleSample() }
    Canvas(modifier) {
        drawArenaParticles(kind, seed, ArenaParticles.auraSlots(charge), clockSeconds(clock.value), sample,
            0f, 0f, size.width, size.height - 9.dp.toPx(), tint = tint)
    }
}

/**
 * The colour of the particles of an enemy (P9, B5.15): a skin of Voltéria sparks and bursts in its tint's [EnemyTint.glow] (the same
 * colour as its emissive layer); an enemy without a tint keeps today's colours (null).
 */
internal fun particleTintOf(spec: EnemyVisualSpec): Color? = spec.tint?.glow

/**
 * Single-shot particles of one enemy (ash or chunks of a dissolving enemy, chips or sparks of a hit): [progress] is 0..1 of the effect and
 * is read at draw time; outside (0, 1) nothing is drawn.
 */
@Composable
internal fun ParticleBurst(kind: ParticleKind, progress: () -> Float, seed: Long, spreadX: Float = 1f, modifier: Modifier = Modifier, tint: Color? = null) {
    val sample = remember { ParticleSample() }
    Canvas(modifier) {
        val p = progress()
        if (p <= 0f || p >= 1f) return@Canvas
        drawArenaParticles(kind, seed, ArenaParticles.BURST_BUDGET, p * ArenaParticles.BURST_SECONDS, sample,
            0f, 0f, size.width, size.height - 9.dp.toPx(), spreadX, tint)
    }
}

// --------------------------------------------------------------------------------------------- special-intention telegraph (C2)

/** The announced special of an enemy (Kael's Juízo das Cinzas, the Ancestral's Marco Ancestral) as the HUD needs it. */
internal data class SpecialTelegraph(val enemyId: String, val intentionId: String, val titlePt: String, val primary: HeroId?, val secondary: HeroId?) {
    fun markerFor(hero: HeroId): TargetMarker = when (hero) { primary -> TargetMarker.PRIMARY; secondary -> TargetMarker.SECONDARY; else -> TargetMarker.NONE }
}

internal enum class TargetMarker(val labelPt: String, val describedAs: String) {
    NONE("", ""), PRIMARY("◎ Principal", "alvo principal"), SECONDARY("◎ Secundário", "secundário")
}

/** Pending (revealed, not cancelled) special of a living enemy; null otherwise. */
internal fun specialTelegraph(enemies: List<EnemyCombatState>): SpecialTelegraph? = enemies.firstOrNull {
    it.isAlive && it.currentIntention.isSpecial && !it.currentIntention.isCancelled
}?.let { enemy ->
    val targets = enemy.currentIntention.damageComponents.map { it.targetHeroId }
    SpecialTelegraph(enemy.instanceId, enemy.currentIntention.intentionId, enemy.currentIntention.titlePt,
        targets.firstOrNull(), targets.drop(1).firstOrNull { it != targets.firstOrNull() })
}

/**
 * Red pulsing vignette while the special is pending. Soft by construction (0.4.0 W12): an elliptical radial gradient inscribed in the stage that is
 * clear in the middle, reddest near the rim and reaches zero opacity at the stage boundary, so no edge, frame or rectangle is ever drawn (the
 * stage is not full screen: a vignette that is still opaque at its boundary shows as a hard-edged translucent box). Static under reduced motion.
 * Never intercepts touches.
 */
@Composable
internal fun SpecialVignette(clock: State<Float>, reduced: Boolean, modifier: Modifier = Modifier) {
    val red = Color(0xFFB3121E)
    // Recorded once; the pulse changes only the layer opacity.
    Canvas(modifier.testTag("special-vignette").graphicsLayer {
        alpha = if (reduced) .9f else (.78f + .22f * sin(clock.value * 2.3f)).coerceIn(0f, 1f)
    }) {
        val rx = size.width / 2f
        val ry = size.height / 2f
        if (rx <= 0f || ry <= 0f) return@Canvas
        withTransform({ translate(rx, ry); scale(1f, ry / rx, Offset.Zero) }) {
            drawCircle(Brush.radialGradient(
                0f to Color.Transparent, .5f to Color.Transparent, .68f to red.copy(alpha = .16f), .84f to red.copy(alpha = .42f),
                .94f to red.copy(alpha = .2f), 1f to red.copy(alpha = 0f), center = Offset.Zero, radius = rx), rx, Offset.Zero)
        }
    }
}

/**
 * Banner with the name of the special, sweeping once across the stage when it is revealed (key = enemy, intention and turn).
 * Reduced motion: the same banner, static in the middle for a short reading time, no sweep.
 */
@Composable
internal fun SpecialBanner(telegraph: SpecialTelegraph, turn: Int, reduced: Boolean, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    val sweep = remember(telegraph.enemyId, telegraph.intentionId, turn) { Animatable(0f) }
    var visible by remember(telegraph.enemyId, telegraph.intentionId, turn) { mutableStateOf(true) }
    LaunchedEffect(telegraph.enemyId, telegraph.intentionId, turn, reduced) {
        if (reduced) {
            sweep.snapTo(.5f)
            kotlinx.coroutines.delay(3000)
        } else sweep.animateTo(1f, tween(1900, easing = LinearEasing))
        visible = false
    }
    if (!visible) return
    BoxWithConstraints(modifier.fillMaxSize()) {
        val widthPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx() }
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(46.dp).graphicsLayer {
            val t = sweep.value
            // Enter fast from the right (0..0.28), hold in the middle, leave to the left (0.72..1).
            translationX = when {
                reduced -> 0f
                t < .28f -> widthPx * (1f - t / .28f).let { it * it }
                t > .72f -> -widthPx * ((t - .72f) / .28f).let { it * it }
                else -> 0f
            }
        }.background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF9E1B24).copy(alpha = .92f), Color(0xFF9E1B24).copy(alpha = .92f), Color.Transparent)))
            .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "${telegraph.titlePt} anunciado" }
            .testTag("special-banner"), contentAlignment = Alignment.Center) {
            Text(telegraph.titlePt, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black,
                fontFamily = GameDisplayFont, textAlign = TextAlign.Center, maxLines = 1,
                style = androidx.compose.ui.text.TextStyle(shadow = Shadow(Color.Black, Offset(2f, 2f), 6f)))
        }
    }
}

