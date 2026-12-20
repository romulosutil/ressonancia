package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import br.com.ressonancia.prototype.ui.BATTLE_IMPACT
import br.com.ressonancia.core.model.HeroId

/**
 * Paleta oficial dos efeitos VFX 2.5D do Projeto Ressonância,
 * mantendo alto contraste entre núcleo luminoso e borda saturada.
 */
internal object VfxPalette {
    // Assinatura de Rhen (Fogo / Combate Físico)
    val RhenCore = Color(0xFFFFF8E7)
    val RhenMid = Color(0xFFFF8C00)
    val RhenEdge = Color(0xFFD9381E)
    val RhenEmber = Color(0xFF7A160B)

    // Assinatura de Ilsa (Magia Etérea / Ressonância)
    val IlsaCore = Color(0xFFF2FFFF)
    val IlsaCyan = Color(0xFF7DF9FF)
    val IlsaDeepCyan = Color(0xFF36C8F5)
    val IlsaGold = Color(0xFFFFD700)

    // Carta ativada e Dueto / Vitória
    val CardGoldHot = Color(0xFFFFF8E7)
    val CardGold = Color(0xFFFFD700)
    val CardGoldDeep = Color(0xFFC88A1E)

    // Ataques de Inimigos (Solvarra e Voltéria)
    val EnemyCore = Color(0xFFFFF2DE)
    val EnemyClaw = Color(0xFFFF5A36)
    val EnemyCrimson = Color(0xFFC41E24)
    val EnemySeismic = Color(0xFFE8A45C)
    val EnemySeismicDeep = Color(0xFF7D4B24)
    val VolteriaEnemyCore = Color(0xFFFFECFA)
    val VolteriaEnemyGlow = Color(0xFFFF4DA6)
    val VolteriaEnemyCyan = Color(0xFF3FD6E0)

    // Feedback de Combate (Dano, Guarda, Cura, Bloqueado)
    val DamageText = Color(0xFFFFDFC4)
    val DamageGlow = Color(0xFFFF7D3B)
    val GuardText = Color(0xFFBBE9FC)
    val GuardGainText = Color(0xFFC7F4E3)
    val GuardGlow = Color(0xFF56C2F6)
    val HealText = Color(0xFFE8FFF4)
    val HealGlow = Color(0xFF5CE6A8)
    val BlockedText = Color(0xFFDCE3EC)
    val TextOutline = Color(0xFF10090B)
    val FloorShadow = Color(0xB808050D)
}

/** Categorias principais de efeito orquestradas pelo [VfxEngine]. */
internal enum class VfxEffectKind {
    RHEN_FLAME_STRIKE,
    ILSA_RESONANCE_WAVE,
    DUET_RESONANCE,
    ILSA_CRYSTAL,
    BRIDGE_TRANSFER,
    RANK_ARRIVAL,
    ENEMY_BEAST_CLAW,
    ENEMY_HEAVY_SLAM,
    ENEMY_BOSS_CLEAVE,
    GUARD_SHIELD,
    HEAL_RESTORE,
    VICTORY_CELEBRATION,
    SEQUENCE_COMPLETE,
    /** Quebra em Dupla (5.0-J.5): a dupla quebra o golpe carregado de um inimigo. */
    BLOW_BROKEN
}

/**
 * Ordem de renderização imutável consumida pelo [VfxCanvasOverlay] a 60 fps.
 * Todos os campos são puramente visuais e amostrados pelo cursor [progress].
 */
internal data class VfxCue(
    val kind: VfxEffectKind,
    val origin: Offset,
    val target: Offset,
    val groundOriginY: Float,
    val groundTargetY: Float,
    val secondaryOrigin: Offset? = null,
    val progress: Float,
    val impactProgress: Float = BATTLE_IMPACT,
    val flashStrength: Float = 0f,
    val hitCount: Int = 1,
    val emphasized: Boolean = false,
    val reducedMotion: Boolean = false,
    val seed: Int = 0,
    val accentOverride: Color? = null,
    val cameraStrike: CameraStrike? = null
)

/** Tipo visual de número flutuante sobre o palco de combate. */
internal enum class VfxPopupKind {
    DAMAGE,
    GUARD_LOST,
    GUARD_GAINED,
    HEAL,
    BLOCKED
}

/** Linha individual exibida pelo overlay de números flutuantes com física de mola. */
internal data class VfxFloatingNumber(
    val text: String,
    val kind: VfxPopupKind,
    val emphasis: Float = 0f
)

internal enum class CameraGuard { NONE, ABSORBED, BROKEN }

internal data class CameraStrike(val hero: HeroId, val guard: CameraGuard) {
    val side: Float get() = if (hero == HeroId.RHEN) -1f else 1f
}
