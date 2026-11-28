package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.ActionTarget
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.EnemyTargetSpec
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import br.com.ressonancia.core.rules.effects.isWholeEffectOnPartner

/** What a PLAY of a card aims at, read from its compiled ops (never from its id). The UI picks the target controls from it. */
enum class PlayTargetKind {
    /**
     * One living enemy the player picks: damage on the chosen enemy, or a status on it (Runa da Fissura Bronze: only Estilhaçar), or a
     * golpe adiado (Sentença em Contagem: only the mark).
     */
    CHOSEN_ENEMY,
    /** Every living enemy (Investida Rubra Ouro): no choice; the action names the first living enemy, as before. */
    ALL_ENEMIES,
    /** A standing hero the player picks (Véu Espelhado Bronze/Prata). */
    CHOSEN_HERO,
    /** The whole effect is on the partner (Elo de Inspiração Bronze). */
    PARTNER,
    /** Cards of the partner's hand to promote (Elo de Inspiração Prata/Ouro). */
    PROMOTION,
    /** The one who plays (Postura do Leão, Bigorna Firme, Véu Ouro): the action names the actor. */
    SELF
}

/**
 * The one reading of "which target does this play need" for the UI (card dialog, drag) and test harnesses. Pure: it only looks at the ops
 * [LegacyCardCompiler] compiles for the card at that rank, the same ops the engine resolves and validates.
 */
object CardPlayTargets {
    fun kindOf(ops: List<EffectOp>): PlayTargetKind = when {
        ops.any { it is EffectOp.Promote } -> PlayTargetKind.PROMOTION
        ops.any { it is EffectOp.Damage && it.target == EnemyTargetSpec.ALL_ENEMIES } -> PlayTargetKind.ALL_ENEMIES
        ops.any {
            it is EffectOp.Damage || it is EffectOp.MultiHit || it is EffectOp.Shatter || it is EffectOp.Freeze || it is EffectOp.Stun ||
                it is EffectOp.Scorch || it is EffectOp.ReduceBossCharge || it is EffectOp.MarkDelayedStrike
        } -> PlayTargetKind.CHOSEN_ENEMY
        ops.any {
            (it is EffectOp.GainGuard && it.target == HeroTargetSpec.CHOSEN_HERO) ||
                (it is EffectOp.Reflect && it.target == HeroTargetSpec.CHOSEN_HERO) ||
                (it is EffectOp.DebuffShield && it.target == HeroTargetSpec.CHOSEN_HERO) ||
                (it is EffectOp.RequireHeroStanding && it.target == HeroTargetSpec.CHOSEN_HERO)
        } -> PlayTargetKind.CHOSEN_HERO
        ops.isWholeEffectOnPartner() -> PlayTargetKind.PARTNER
        else -> PlayTargetKind.SELF
    }

    fun kindOf(abilityId: CardAbilityId, rank: CardRank, config: RulesetConfig): PlayTargetKind =
        kindOf(LegacyCardCompiler.compile(abilityId, rank, config))

    /** True when the player picks an enemy for this play (a selector or one button per living enemy). */
    fun choosesEnemy(kind: PlayTargetKind): Boolean = kind == PlayTargetKind.CHOSEN_ENEMY

    /**
     * The [ActionTarget] of a PLAY of [kind] by [actor]: [enemyId] for the enemy kinds, [chosenHero] (default: the actor) for a chosen hero,
     * the partner, the [promotionIds] or the actor.
     */
    fun targetFor(
        kind: PlayTargetKind,
        actor: HeroId,
        enemyId: String?,
        chosenHero: HeroId? = null,
        promotionIds: List<String> = emptyList()
    ): ActionTarget = when (kind) {
        PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.ALL_ENEMIES -> ActionTarget.EnemyTarget(enemyId ?: "")
        PlayTargetKind.CHOSEN_HERO -> ActionTarget.HeroTarget(chosenHero ?: actor)
        PlayTargetKind.PARTNER -> ActionTarget.HeroTarget(actor.partner())
        PlayTargetKind.PROMOTION -> ActionTarget.PromotionTargets(promotionIds)
        PlayTargetKind.SELF -> ActionTarget.HeroTarget(actor)
    }
}
