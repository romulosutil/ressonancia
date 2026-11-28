package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.sin
import kotlin.math.PI

/** One clock for arrival, committed HUD changes, hit-stop and sound. */
internal const val BATTLE_IMPACT = .56f
internal const val BATTLE_REVEAL_END = .22f
internal const val FUSION_APPROACH_END = .36f
internal const val RANK_CONTACT_SCALE = .90f

/** The directional flash finishes during hit-stop instead of staying at its peak with the frozen pose. */
internal val LocalBattleImpactFlash = staticCompositionLocalOf<() -> Float> { { 0f } }

/** Maps elapsed presentation time to the cursor, including a resumable hold at impact. */
internal fun battleProgress(elapsedMs: Float, durationMs: Int, hitstopMs: Int): Float {
    val impactMs = durationMs * BATTLE_IMPACT
    return when {
        elapsedMs <= impactMs -> elapsedMs / durationMs
        elapsedMs <= impactMs + hitstopMs -> BATTLE_IMPACT
        else -> ((elapsedMs - hitstopMs) / durationMs).coerceAtMost(1f)
    }
}

internal fun rankUpScale(progress: Float, reduced: Boolean): Float {
    if (reduced) return 1f
    if (progress < BATTLE_IMPACT) return 1f - (1f - RANK_CONTACT_SCALE) * battleFlightProgress(progress)
    val t = ((progress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)).coerceIn(0f, 1f)
    val remaining = 1f - t
    // Rebound once from the compressed contact pose; the new rank then settles to full size.
    return 1f - (1f - RANK_CONTACT_SCALE) * remaining * remaining +
        .24f * remaining * remaining * sin(t * 1.5f * PI.toFloat())
}

/** The source faces approach opposite sides before collapsing together on the confirmed beat. */
internal fun battleFusionPoint(from: Offset, contact: Offset, spread: Offset, progress: Float): Offset {
    val approachPoint = contact + spread
    if (progress < FUSION_APPROACH_END) {
        val t = (progress / FUSION_APPROACH_END).coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t)
        val arc = -kotlin.math.abs(spread.x) * .65f * 4f * t * (1f - t)
        return from + (approachPoint - from) * eased + Offset(0f, arc)
    }
    val t = ((progress - FUSION_APPROACH_END) / (BATTLE_IMPACT - FUSION_APPROACH_END)).coerceIn(0f, 1f)
    return approachPoint + (contact - approachPoint) * (t * t) +
        Offset(0f, kotlin.math.abs(spread.x) * .34f * 4f * t * (1f - t))
}

/** The new face appears on the contact beat while the card passes edge-on. */
internal fun battleRankFlip(progress: Float, side: Float = 1f): Float {
    val start = BATTLE_IMPACT - .16f
    val end = BATTLE_IMPACT + .18f
    val before = ((progress - start) / (BATTLE_IMPACT - start)).coerceIn(0f, 1f)
    val after = ((end - progress) / (end - BATTLE_IMPACT)).coerceIn(0f, 1f)
    return side * if (progress < BATTLE_IMPACT) 88f * before * before else -88f * after * after
}

internal fun battlePulseAt(progress: Float, hit: Int, count: Int): Float {
    val interval = (1f - BATTLE_IMPACT) / count
    val t = (progress - BATTLE_IMPACT - hit * interval) / interval
    return if (t in 0f..1f) (1f - t) * (1f - t) else 0f
}

internal fun battleBeatAt(progress: Float, count: Int): Int =
    if (progress < BATTLE_IMPACT) -1 else
        (((progress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)) * count).toInt().coerceIn(0, count - 1)

internal fun battleMotionReduced(preference: Boolean, systemScaleZero: Boolean): Boolean =
    preference || systemScaleZero

/** Uses the fixed hand lane, never bounds left behind by a removed/fused physical card. */
internal fun battleHandCardCenter(lane: Rect, handSize: Int, index: Int, density: Float): Offset {
    val width = 40f * density
    val step = ((lane.width - width) / maxOf(1, handSize - 1)).coerceIn(0f, 32f * density)
    return Offset(lane.left + width / 2 + step * index.coerceAtLeast(0), lane.top + 31f * density)
}

/** The played face settles in the arena while its effect travels to the target. */
internal fun battleRevealPoint(from: Offset, showcase: Offset, progress: Float): Offset {
    val t = (progress / BATTLE_REVEAL_END).coerceIn(0f, 1f)
    val eased = 1f - (1f - t) * (1f - t)
    return from + (showcase - from) * eased
}

internal fun battleEffectProgress(progress: Float, hasReveal: Boolean): Float =
    if (!hasReveal) progress else ((progress - BATTLE_REVEAL_END) / (BATTLE_IMPACT - BATTLE_REVEAL_END))
        .coerceIn(0f, 1f) * BATTLE_IMPACT

internal fun battleFlightProgress(progress: Float): Float {
    val t = (progress / BATTLE_IMPACT).coerceIn(0f, 1f)
    // The card always advances. Acceleration replaces the old linear slide.
    return t * t * (2f - t)
}

internal fun battleFlightPoint(from: Offset, to: Offset, progress: Float, bend: Float = 0f): Offset {
    val t = battleFlightProgress(progress)
    return from + (to - from) * t + Offset(sin(t * PI).toFloat() * bend, 0f)
}

internal fun battleBridgePoint(from: Offset, to: Offset, progress: Float, height: Float): Offset {
    val t = battleFlightProgress(progress)
    return from + (to - from) * t - Offset(0f, 4f * t * (1f - t) * height)
}

internal fun battleImpactPulse(progress: Float): Float =
    if (progress < BATTLE_IMPACT) 0f else ((1f - progress) / (1f - BATTLE_IMPACT)).coerceIn(0f, 1f)
