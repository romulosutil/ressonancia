package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import kotlin.math.*

/** Presentation tuning only: never sampled by the engine, preview or bot. Distances are dp. */
internal object EnemySceneTuning {
    const val idlePeriodMs = 3600
    const val rearGroundY = .88f
    const val frontGroundY = .95f
    const val rearScale = .88f
    const val frontScale = 1f
    const val recoilX = 19f
    const val spriteWidthFraction = .90f
    const val spriteHeightFraction = .82f
    /** How far (dp) a display-scaled sprite may rise above the top of the ground plane. */
    const val scaledSpriteRise = 28f
    const val scaledBossRise = 14f
}

/**
 * Display scale of a figure, per enemy kind (presentation only, never read by the engine): it now lives in the enemy's [EnemyVisualSpec]
 * ([EnemyFraming.displayScale]); it multiplies the sprite box height and is still capped at the feet line plus [enemyDisplayRise].
 */
internal fun enemyDisplayScale(kind: br.com.ressonancia.core.model.EnemyKind): Float = EnemyVisualRegistry.of(kind).framing.displayScale

/** How far (dp) a display-scaled sprite of this kind may rise above the ground plane ([EnemyFraming.riseDp]). */
internal fun enemyDisplayRise(kind: br.com.ressonancia.core.model.EnemyKind): Float = EnemyVisualRegistry.of(kind).framing.riseDp

internal data class EnemyGroundPose(val x: Float, val y: Float) {
    val depth: Float get() = ((y - EnemySceneTuning.rearGroundY) /
        (EnemySceneTuning.frontGroundY - EnemySceneTuning.rearGroundY)).coerceIn(0f, 1f)
    val scale: Float get() = EnemySceneTuning.rearScale + depth *
        (EnemySceneTuning.frontScale - EnemySceneTuning.rearScale)
    val zIndex: Float get() = y
}

internal fun enemyGroundPose(index: Int, count: Int): EnemyGroundPose =
    if (count <= 1) EnemyGroundPose(.5f, EnemySceneTuning.frontGroundY)
    else EnemyGroundPose((index + .5f) / count, if (index % 2 == 0)
        EnemySceneTuning.frontGroundY else EnemySceneTuning.rearGroundY)

/** A stable pseudo-random phase per physical enemy, independent of gameplay RNG and recomposition. */
internal fun enemyIdlePhase(instanceId: String): Float {
    var hash = 0x811c9dc5u
    instanceId.forEach { hash = (hash xor it.code.toUInt()) * 16777619u }
    hash = (hash xor (hash shr 16)) * 2246822519u
    hash = (hash xor (hash shr 13)) * 3266489917u
    hash = hash xor (hash shr 16)
    return (hash.toDouble() / UInt.MAX_VALUE.toDouble() * 2.0 * PI).toFloat()
}

/** Closed form damped impulse: seekable, frame-rate independent and frozen with playback. */
internal fun enemySpringImpulse(progress: Float): Float {
    if (progress <= BATTLE_IMPACT || progress >= 1f) return 0f
    val t = (progress - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)
    return (sin(t * 18f) * exp(-5f * t) * 1.7f * (1f - t) * (1f - t))
}

internal data class EnemyImpactPose(val offset: Offset = Offset.Zero, val flash: Float = 0f) {
    /** Personality of the hit reaction ([HurtProfile.recoilScale]): stone hardly moves, a wolf recoils more. The flash is unchanged. */
    fun withRecoilScale(scale: Float) = if (scale == 1f) this else copy(offset = Offset(offset.x * scale, offset.y * scale))
}
internal fun enemyImpactPose(progress: Float, direction: Float, hit: Boolean, reduced: Boolean): EnemyImpactPose {
    if (!hit) return EnemyImpactPose()
    val flash = if (progress < BATTLE_IMPACT) 0f else
        (1f - (progress - BATTLE_IMPACT) / .16f).coerceIn(0f, 1f) * .65f
    val impulse = if (reduced) 0f else enemySpringImpulse(progress)
    if (impulse == 0f) return EnemyImpactPose(Offset.Zero, flash)
    return EnemyImpactPose(Offset(direction * EnemySceneTuning.recoilX * impulse, 0f), flash)
}
