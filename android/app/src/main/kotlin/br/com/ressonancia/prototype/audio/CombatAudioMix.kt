package br.com.ressonancia.prototype.audio

import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.BattleSignature
import br.com.ressonancia.prototype.ui.BattleSound
import br.com.ressonancia.prototype.ui.BattleSoundKind

internal const val MUSIC_FADE_MS = 650f

internal data class MusicScene(
    val bed: Int,
    val fallback: Int,
    val volume: Float,
    val drone: Float = 0f,
    val pulse: Boolean = false
)

internal fun musicSceneFor(volteria: Boolean, combat: Boolean, trial: Boolean, bossPhase: Int, overload: Boolean): MusicScene {
    val fallback = if (combat) R.raw.music_battle_loop else R.raw.music_solvarra_loop
    if (trial && !combat) return MusicScene(R.raw.music_prova_loop, fallback, .27f)
    val bed = when {
        !volteria -> fallback
        combat -> R.raw.music_volteria_battle_loop
        else -> R.raw.music_volteria_loop
    }
    val drone = if (combat) when (bossPhase) {
        1 -> .13f
        2 -> .25f
        else -> 0f
    } else 0f
    return MusicScene(bed, fallback, if (combat) .44f else .36f, drone, volteria && combat && overload)
}

internal fun availableMusic(scene: MusicScene, current: Int, available: (Int) -> Boolean): Int =
    when {
        available(scene.bed) -> scene.bed
        current != 0 -> current
        scene.fallback != scene.bed && available(scene.fallback) -> scene.fallback
        else -> 0
    }

internal fun musicDuck(narrating: Boolean, stinger: Boolean): Float = when {
    narrating -> .22f
    stinger -> .54f
    else -> 1f
}

internal data class TacticalSample(val resource: Int, val volume: Float, val priority: Int, val rate: Float)

internal fun tacticalSample(sound: BattleSound): TacticalSample {
    val rankRate = when (sound.rank) {
        CardRank.BRONZE -> .92f
        CardRank.SILVER -> 1.04f
        CardRank.GOLD -> 1.18f
    }
    val variation = ((sound.frameIndex % 5) - 2) * .022f
    val crystal = sound.signature == BattleSignature.CRYSTAL
    return when (sound.kind) {
        BattleSoundKind.CUT_IN -> TacticalSample(
            if (crystal) R.raw.sfx_e3_ilsa_cut else R.raw.sfx_e3_rhen_cut, .43f + sound.rank.stars * .05f, 3, rankRate + variation)
        BattleSoundKind.HIT -> TacticalSample(
            if (crystal) R.raw.sfx_e3_crystal_hit else R.raw.sfx_attack,
            if (sound.beat == 0) .66f else .46f + .045f * sound.beat, 2, rankRate + variation + .09f * sound.beat)
        BattleSoundKind.RANK_UP -> TacticalSample(R.raw.sfx_e3_rank, .69f, 3, rankRate)
        BattleSoundKind.COOP -> TacticalSample(R.raw.sfx_e3_coop, .78f, 4, if (sound.signature == BattleSignature.DUET) rankRate else 1f)
        BattleSoundKind.MARK -> TacticalSample(R.raw.sfx_e3_mark, .55f, 2, .94f)
        BattleSoundKind.DETONATE -> TacticalSample(R.raw.sfx_e3_mark, .70f, 3, 1.24f)
        BattleSoundKind.OVERFLOW -> TacticalSample(R.raw.sfx_e3_rhen_cut, .41f, 2, 1.25f)
        BattleSoundKind.READY -> TacticalSample(R.raw.sfx_e3_coop, .47f, 3, rankRate)
    }
}
