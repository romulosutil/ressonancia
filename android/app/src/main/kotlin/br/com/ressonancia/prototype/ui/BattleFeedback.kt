package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler

internal enum class BattleSignature(val tint: Color) {
    EMBER(Color(0xFFFF9453)), CRYSTAL(Color(0xFF78E8FF)), DUET(Color(0xFFFFD67B)),
    MARK(Color(0xFFD9ACFF)), DETONATION(Color(0xFFE8B9FF)), GRID(Color(0xFFF17BD0)), NEUTRAL(Color(0xFFF3BA96))
}

internal fun heroSignature(hero: HeroId?) = when (hero) {
    HeroId.RHEN -> BattleSignature.EMBER
    HeroId.ILSA -> BattleSignature.CRYSTAL
    null -> BattleSignature.NEUTRAL
}

internal fun rankMetal(rank: CardRank) = when (rank) {
    CardRank.BRONZE -> Color(0xFFE8A676)
    CardRank.SILVER -> Color(0xFFC3E4F5)
    CardRank.GOLD -> Color(0xFFFFD376)
}

internal fun battleSignature(frame: BattleFrame): BattleSignature = when (val event = frame.event) {
    is CombatDomainEvent.BridgeTransferred, is CombatDomainEvent.CardPromoted -> BattleSignature.DUET
    is CombatDomainEvent.DamageDealtToEnemy -> if (event.isResonance) BattleSignature.DUET else heroSignature(event.sourceHeroId)
    is CombatDomainEvent.DelayedStrikeMarked -> BattleSignature.MARK
    is CombatDomainEvent.DelayedStrikeDetonated -> BattleSignature.DETONATION
    is CombatDomainEvent.OverloadStarted -> BattleSignature.GRID
    is CombatDomainEvent.MultiHitOverflow -> heroSignature(event.sourceHeroId)
    else -> heroSignature(frame.card?.heroId)
}

/** Cosmetic rhythm over an aggregate hit. A transbordo supplies the confirmed split between targets. */
internal fun battleHitCounts(frames: List<BattleFrame>): IntArray {
    val counts = IntArray(frames.size) { 1 }
    for (frame in frames) {
        val hit = frame.event as? CombatDomainEvent.DamageDealtToEnemy ?: continue
        val card = frame.card ?: continue
        val ability = card.abilityId ?: continue
        val definition = RulesetCatalogue.cardDefinition(ability, card.rules)
        val op = LegacyCardCompiler.compile(definition, card.rank, card.rules)
            .firstOrNull { it is EffectOp.MultiHit } as? EffectOp.MultiHit ?: continue
        var remaining = op.hits
        for (i in frame.index - 1 downTo 0) {
            val event = frames[i].event
            if (event is CombatDomainEvent.ActionExecuted || event is CombatDomainEvent.DamageDealtToEnemy) break
            if (event is CombatDomainEvent.MultiHitOverflow && event.toEnemyId == hit.targetEnemyId) {
                remaining = event.remainingHits
                break
            }
        }
        for (i in frame.index + 1 until frames.size) {
            val event = frames[i].event
            if (event is CombatDomainEvent.ActionExecuted || event is CombatDomainEvent.DamageDealtToEnemy ||
                event is CombatDomainEvent.PlayedStackDiscarded) break
            if (event is CombatDomainEvent.MultiHitOverflow && event.fromEnemyId == hit.targetEnemyId) {
                remaining -= event.remainingHits
                break
            }
        }
        counts[frame.index] = remaining.coerceIn(1, 4)
    }
    return counts
}

internal enum class BattleSoundKind { CUT_IN, HIT, RANK_UP, COOP, MARK, DETONATE, OVERFLOW, READY }

internal data class BattleSound(
    val kind: BattleSoundKind,
    val signature: BattleSignature,
    val rank: CardRank = CardRank.BRONZE,
    val beat: Int = 0,
    val frameIndex: Int = 0
)

internal fun battleSoundFor(frame: BattleFrame, beat: Int): BattleSound? {
    val kind = when (val event = frame.event) {
        is CombatDomainEvent.HandMerged, is CombatDomainEvent.CardPromoted -> BattleSoundKind.RANK_UP
        is CombatDomainEvent.BridgeTransferred -> BattleSoundKind.COOP
        is CombatDomainEvent.DamageDealtToEnemy -> if (event.isResonance) BattleSoundKind.COOP else BattleSoundKind.HIT
        is CombatDomainEvent.DelayedStrikeMarked -> BattleSoundKind.MARK
        is CombatDomainEvent.DelayedStrikeDetonated -> BattleSoundKind.DETONATE
        is CombatDomainEvent.MultiHitOverflow -> BattleSoundKind.OVERFLOW
        else -> return null
    }
    val rank = (frame.event as? CombatDomainEvent.CardPromoted)?.toRank ?: frame.card?.rank ?: CardRank.BRONZE
    return BattleSound(kind, battleSignature(frame), rank, beat, frame.index)
}

internal val LocalBattleSfx = staticCompositionLocalOf<(BattleSound) -> Boolean> { { false } }
internal val LocalStopBattleSfx = staticCompositionLocalOf<() -> Unit> { {} }
