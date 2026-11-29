package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Presentation-only particles of the arena (0.4.0). They never touch the engine, its RNG or the saved state.
 *
 * The system is a fixed pool of slots whose state is a pure function of `(seed, slot, time)`: a slot's position is derived from a hash of
 * its index and its current cycle, so there is nothing to step, nothing to allocate per frame, no drift between frame rates and the
 * same seed and time always give the same picture (determinism, seekable pause). The pool is bounded by [ArenaParticles.MAX_LIVE].
 */
enum class ParticleKind {
    EMBER_RISING, ASH_FALLING, AURA_SPARK,
    /** Single-shot kinds (time = seconds since the effect started): ash rising off a dissolving enemy, chips thrown by a stone enemy that is
     * hit, sparks of an armoured enemy that is hit, chunks of a crumbling enemy. */
    ASH_BURST, HURT_CHIP, HURT_SPARK, CRUMBLE,
    /** Dust thrown sideways along the floor by a stone enemy's slam (0.4.0 W12). */
    GROUND_DUST;
    val isBurst: Boolean get() = this == ASH_BURST || this == HURT_CHIP || this == HURT_SPARK || this == CRUMBLE || this == GROUND_DUST
}

/** Ambient set of a combat backdrop. */
enum class AmbientParticleStyle { NONE, EMBERS, EMBERS_AND_ASH, DUST, GRID }

internal val AmbientParticleStyle.emberSlots: Int get() = when (this) {
    AmbientParticleStyle.NONE, AmbientParticleStyle.DUST -> 0
    AmbientParticleStyle.EMBERS -> ArenaParticles.AMBIENT_BUDGET
    AmbientParticleStyle.EMBERS_AND_ASH -> 12
    AmbientParticleStyle.GRID -> 6
}
internal val AmbientParticleStyle.ashSlots: Int get() = when (this) {
    AmbientParticleStyle.EMBERS_AND_ASH -> ArenaParticles.AMBIENT_BUDGET - 12
    AmbientParticleStyle.DUST -> 10
    AmbientParticleStyle.GRID -> 4
    else -> 0
}

/** Reused output of [ArenaParticles.sample]: x/y are fractions of the drawing region (0,0 = top left), size is in dp, heat 0 = ash, 1 = ember. */
internal class ParticleSample {
    var x = 0f
    var y = 0f
    var sizeDp = 0f
    var alpha = 0f
    var heat = 0f
}

internal object ArenaParticles {
    /** Hard cap of simultaneously live particles in one combat view. */
    const val MAX_LIVE = 48
    /** Slots of the ambient layer (embers + ash). */
    const val AMBIENT_BUDGET = 22
    /** Slots of the aura sparks of an enemy with Carga (a combat has at most one such enemy). */
    const val AURA_BUDGET = 8
    /** Slots of the single-shot effect of one enemy (hit reaction or defeat, never both at once); up to three enemies per fight. */
    const val BURST_BUDGET = 6
    const val MAX_ENEMIES = 3
    const val BURST_SECONDS = .6f
    const val INTRO_ASH = 10
    const val INTRO_EMBERS = 8

    /** Worst case of all layers together; kept at or under [MAX_LIVE] (unit-tested). */
    val worstCaseLive: Int get() = AMBIENT_BUDGET + AURA_BUDGET +
        maxOf(BURST_BUDGET * MAX_ENEMIES, INTRO_ASH + INTRO_EMBERS)

    fun slots(kind: ParticleKind, requested: Int): Int = requested.coerceIn(0, when (kind) {
        ParticleKind.EMBER_RISING, ParticleKind.ASH_FALLING -> AMBIENT_BUDGET
        ParticleKind.AURA_SPARK -> AURA_BUDGET
        ParticleKind.ASH_BURST, ParticleKind.HURT_CHIP, ParticleKind.HURT_SPARK, ParticleKind.CRUMBLE, ParticleKind.GROUND_DUST -> BURST_BUDGET
    })

    /** Number of aura sparks for a Carga value (0..3). */
    fun auraSlots(charge: Int): Int = if (charge <= 0) 0 else slots(ParticleKind.AURA_SPARK, (charge.coerceAtMost(3) * 8 + 2) / 3)

    /** Stable seed of a combat (not the mechanical RNG: only a hash of the combat identifier). */
    fun seedOf(text: String): Long {
        var hash = -0x340d631b7bdddcdbL // FNV-1a offset
        text.forEach { hash = (hash xor it.code.toLong()) * 0x100000001b3L }
        return hash
    }

    private fun mix(seed: Long, slot: Int, cycle: Int, salt: Int): Int {
        var h = seed xor (slot * -0x61c8864680b583ebL) xor (cycle.toLong() * 0x2545F4914F6CDD1DL) xor (salt * 0x9E3779B1L)
        h = (h xor (h ushr 30)) * -0x40a7b892e31b1a47L
        h = (h xor (h ushr 27)) * -0x6b2fb644ecceee15L
        return ((h xor (h ushr 31)) ushr 33).toInt()
    }

    /** Uniform value in 0..1 of a (seed, slot, cycle, salt) tuple. */
    fun unit(seed: Long, slot: Int, cycle: Int, salt: Int): Float = (mix(seed, slot, cycle, salt) and 0xFFFFFF) / 16777216f

    private fun envelope(u: Float): Float = sin(u.coerceIn(0f, 1f) * PI.toFloat()).let { it * it }

    /**
     * Fills [out] with slot [slot] of [kind] at [timeSeconds] and returns false when that slot is not live then (never drawn).
     * [timeSeconds] of ASH_BURST is the time since the burst started; the other kinds loop forever.
     */
    fun sample(kind: ParticleKind, seed: Long, slot: Int, timeSeconds: Float, out: ParticleSample): Boolean {
        val life: Float
        val start: Float
        when (kind) {
            ParticleKind.EMBER_RISING -> { life = 5f + 4f * unit(seed, slot, 0, 1); start = unit(seed, slot, 0, 2) }
            ParticleKind.ASH_FALLING -> { life = 8f + 5f * unit(seed, slot, 0, 1); start = unit(seed, slot, 0, 2) }
            ParticleKind.AURA_SPARK -> { life = 1.3f + 1.0f * unit(seed, slot, 0, 1); start = unit(seed, slot, 0, 2) }
            ParticleKind.ASH_BURST -> { life = .25f + .15f * unit(seed, slot, 0, 1); start = .04f + .16f * unit(seed, slot, 0, 2) }
            ParticleKind.HURT_CHIP, ParticleKind.HURT_SPARK -> { life = .22f + .14f * unit(seed, slot, 0, 1); start = .02f * slot }
            ParticleKind.CRUMBLE -> { life = .3f + .1f * unit(seed, slot, 0, 1); start = .02f + .17f * unit(seed, slot, 0, 2) }
            ParticleKind.GROUND_DUST -> { life = .35f + .2f * unit(seed, slot, 0, 1); start = .01f * slot }
        }
        val phase: Float
        val cycle: Int
        if (kind.isBurst) {
            val local = (timeSeconds - start) / life
            if (local < 0f || local > 1f) return false
            phase = local; cycle = 0
        } else {
            val total = timeSeconds / life + start
            cycle = floor(total).toInt()
            phase = total - cycle
        }
        val rx = unit(seed, slot, cycle, 3)
        val rs = unit(seed, slot, cycle, 4)
        val rw = unit(seed, slot, cycle, 5)
        val sway = sin(timeSeconds * (.6f + rw) + rw * 6.2832f)
        when (kind) {
            ParticleKind.EMBER_RISING -> {
                out.x = rx + .035f * sway
                out.y = 1.02f - 1.1f * phase
                out.sizeDp = .8f + .9f * rs
                out.alpha = envelope(phase) * (.55f + .4f * rs)
                out.heat = .65f + .35f * (1f - phase)
            }
            ParticleKind.ASH_FALLING -> {
                out.x = rx + .09f * phase + .02f * sway
                out.y = -.04f + 1.08f * phase
                out.sizeDp = .7f + .8f * rs
                out.alpha = envelope(phase) * (.3f + .25f * rs)
                out.heat = .05f
            }
            ParticleKind.AURA_SPARK -> {
                out.x = .28f + .44f * rx + .03f * sway
                out.y = .82f - .62f * phase
                out.sizeDp = .8f + .8f * rs
                out.alpha = envelope(phase) * (.6f + .4f * rs)
                out.heat = .8f + .2f * (1f - phase)
            }
            ParticleKind.HURT_CHIP -> {
                // Chips fly out of the body and fall.
                out.x = .5f + (rx - .5f) * .6f + (rw - .5f) * .8f * phase
                out.y = .35f + .3f * rs - .12f * phase + .55f * phase * phase
                out.sizeDp = 1.5f + 1.7f * rs
                out.alpha = (1f - phase * phase) * .95f
                out.heat = .05f
            }
            ParticleKind.HURT_SPARK -> {
                out.x = .5f + (rx - .5f) * .35f + (rw - .5f) * 1.1f * phase
                out.y = .32f + .3f * rs - .3f * phase + .4f * phase * phase
                out.sizeDp = 1.2f + 1.1f * rs
                out.alpha = (1f - phase) * .95f
                out.heat = 1f
            }
            ParticleKind.CRUMBLE -> {
                out.x = .15f + .7f * rx + .05f * sway * phase
                out.y = .2f + .5f * rs + .55f * phase * phase
                out.sizeDp = 1.6f + 2.2f * rs
                out.alpha = (1f - phase * phase * phase) * .95f
                out.heat = .6f * (1f - phase)
            }
            ParticleKind.GROUND_DUST -> {
                // Spreads out from the feet along the floor to both sides, rising a little and thinning.
                val side = if (slot % 2 == 0) -1f else 1f
                out.x = .5f + side * (.06f + .4f * phase) * (.5f + rx * .8f)
                out.y = .93f - .1f * rs * phase - .04f * rw
                out.sizeDp = 2f + 2.4f * rs
                out.alpha = (1f - phase) * (.5f + .3f * rw)
                out.heat = 0f
            }
            ParticleKind.ASH_BURST -> {
                out.x = .2f + .6f * rx + .06f * sway * phase
                out.y = .85f - .55f * rs - .5f * phase
                out.sizeDp = 1.3f + 1.5f * rs
                out.alpha = (1f - phase) * (.55f + .4f * rw)
                out.heat = .55f * (1f - phase)
            }
        }
        return out.alpha > .01f
    }
}

private val ashColor = Color(0xFFB8AEA6)
private val stoneColor = Color(0xFF8F8A86)
private val emberColor = Color(0xFFFF9A3C)
private val sparkColor = Color(0xFFFFD27A)

private val unitEmberMote = Brush.radialGradient(
    0.00f to Color(0xFFFFF4D2),
    0.28f to Color(0xFFFF9A3C).copy(alpha = 0.78f),
    0.65f to Color(0xFFD9381E).copy(alpha = 0.24f),
    1.00f to Color.Transparent,
    center = Offset.Zero,
    radius = 1f
)

private val unitAshMote = Brush.radialGradient(
    0.00f to Color(0xFFC8BEB6).copy(alpha = 0.65f),
    0.48f to Color(0xFF8F8A86).copy(alpha = 0.30f),
    1.00f to Color.Transparent,
    center = Offset.Zero,
    radius = 1f
)

/**
 * Draws [slots] particles of [kind] inside the rectangle at ([left], [top]) of size ([width], [height]) pixels. No allocation per call
 * ([sample] is reused; colors and offsets are value classes).
 */
internal fun DrawScope.drawArenaParticles(kind: ParticleKind, seed: Long, slots: Int, timeSeconds: Float, sample: ParticleSample,
    left: Float, top: Float, width: Float, height: Float, spreadX: Float = 1f, tint: Color? = null,
    particleScale: Float = 1f, opacity: Float = 1f, diffuseMote: Brush? = null) {
    val density = this.density
    val isColdKind = kind == ParticleKind.ASH_FALLING || kind == ParticleKind.HURT_CHIP ||
        kind == ParticleKind.CRUMBLE || kind == ParticleKind.GROUND_DUST
    for (slot in 0 until ArenaParticles.slots(kind, slots)) {
        if (!ArenaParticles.sample(kind, seed, slot, timeSeconds, sample)) continue
        val cx = left + (.5f + (sample.x - .5f) * spreadX) * width
        val cy = top + sample.y * height
        val half = sample.sizeDp * density * particleScale
        val a = (sample.alpha * opacity).coerceIn(0f, 1f)
        if (diffuseMote != null) {
            drawArenaLightEllipse(diffuseMote, Offset(cx, cy), half * 2.8f, half * 2.1f, a, BlendMode.Screen)
        } else if (tint != null) {
            val glowR = half * 2.1f
            drawCircle(tint.copy(alpha = a * 0.34f), glowR, Offset(cx, cy), blendMode = BlendMode.Screen)
            drawCircle(lerpColor(Color.White, tint, 0.35f).copy(alpha = a * 0.85f), half * 0.75f, Offset(cx, cy), blendMode = BlendMode.Plus)
        } else if (isColdKind && sample.heat < 0.25f) {
            val r = half * (if (kind == ParticleKind.GROUND_DUST) 2.6f else 1.7f)
            translate(cx, cy) {
                scale(r, r * 0.85f, Offset.Zero) {
                    drawCircle(unitAshMote, 1f, Offset.Zero, alpha = a * 0.78f)
                }
            }
        } else {
            val r = half * 2.2f
            translate(cx, cy) {
                scale(r, r, Offset.Zero) {
                    drawCircle(unitEmberMote, 1f, Offset.Zero, alpha = a * 0.86f, blendMode = BlendMode.Screen)
                }
            }
            val base = if (kind == ParticleKind.AURA_SPARK || kind == ParticleKind.HURT_SPARK) sparkColor else emberColor
            val color = lerpColor(ashColor, base, sample.heat)
            drawCircle(color.copy(alpha = a * 0.90f), half * 0.52f, Offset(cx, cy), blendMode = BlendMode.Plus)
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)
