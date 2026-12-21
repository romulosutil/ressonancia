package br.com.ressonancia.prototype.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.compositionLocalOf
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent

/**
 * MOB-5: vibração curta do replay. Só lê quadros confirmados (nada de regra, RNG ou motor) e decide, por quadro em destaque, se ele
 * vibra. Teto de 1 vibração por quadro; um evento repetido (o mesmo golpe acertando de novo, o mesmo inimigo mordendo de novo) não vibra
 * outra vez. A tela só chama o aparelho no impacto, com o interruptor "Vibração" ligado e sem movimento reduzido.
 */
internal enum class BattleHapticMoment(val strong: Boolean) {
    SUPREMO(true), RESONANCE(true), BREAK(true), DEATH(true), GOLD_HIT(false), HURT(false)
}

/** Interruptor "Vibração" das preferências (ligado por padrão). Fornecido pela MainActivity a partir do estado do app. */
internal val LocalBattleHapticsEnabled = compositionLocalOf { true }

/** Quadro (índice cru) → momento que vibra. Só quadros em destaque; no máximo um por quadro. */
internal fun battleHapticsByFrame(frames: List<BattleFrame>): Map<Int, BattleHapticMoment> {
    val fired = mutableSetOf<String>()
    val out = linkedMapOf<Int, BattleHapticMoment>()
    for (frame in frames) {
        if (!frame.isFeatured) continue
        val candidates = battleHapticCandidates(frame)
        if (candidates.isEmpty()) continue
        val chosen = candidates.firstOrNull { it.second !in fired }
        // The whole frame counts as seen: a Gold hit that also kills does not vibrate a second time for the death later.
        candidates.forEach { fired += it.second }
        if (chosen != null) out[frame.index] = chosen.first
    }
    return out
}

/** Momentos do quadro em ordem de prioridade, cada um com a chave que o identifica no turno (para não repetir). */
private fun battleHapticCandidates(frame: BattleFrame): List<Pair<BattleHapticMoment, String>> = buildList {
    when (val ev = frame.event) {
        is CombatDomainEvent.DamageDealtToEnemy -> {
            val card = frame.card
            if (card?.ultimate == true) add(BattleHapticMoment.SUPREMO to "supremo:${card.heroId}")
            if (ev.isResonance) add(BattleHapticMoment.RESONANCE to "resonance")
            val before = frame.before.enemies.firstOrNull { it.instanceId == ev.targetEnemyId }
            if (before?.isAlive == true && ev.remainingHp <= 0) add(BattleHapticMoment.DEATH to "death:${ev.targetEnemyId}")
            if (card != null && !card.ultimate && !ev.isResonance && !ev.isReaction && card.rank == CardRank.GOLD) {
                add(BattleHapticMoment.GOLD_HIT to "gold:${card.heroId}:${card.physicalIds.sorted().joinToString(",")}")
            }
        }
        is CombatDomainEvent.DamageDealtToHero -> {
            val wasStanding = frame.before.hero(ev.targetHeroId).hp > 0
            if (wasStanding && ev.remainingHp <= 0) add(BattleHapticMoment.DEATH to "death:${ev.targetHeroId}")
            if (ev.hpLost > 0) add(BattleHapticMoment.HURT to "hurt:${ev.sourceEnemyId}:${ev.targetHeroId}")
        }
        is CombatDomainEvent.EnemyBlowBroken -> add(BattleHapticMoment.BREAK to "break:${ev.enemyId}")
        else -> Unit
    }
}

/** Vibra só com o interruptor ligado e sem movimento reduzido (que inclui as animações do sistema desligadas). */
internal fun battleHapticsAllowed(enabled: Boolean, reducedMotion: Boolean): Boolean = enabled && !reducedMotion

/**
 * Pulso curto pelo sistema (sem permissão VIBRATE; respeita a vibração ao toque do aparelho). Forte: Supremo, Ressonância, Quebra e
 * morte; leve: acerto Ouro e dano na Vida.
 */
internal fun View.performBattleHaptic(moment: BattleHapticMoment) {
    performHapticFeedback(if (moment.strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
}
