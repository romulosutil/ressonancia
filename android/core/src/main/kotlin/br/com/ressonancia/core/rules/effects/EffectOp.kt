package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.model.ActionFailureReason

enum class EnemyTargetSpec {
    CHOSEN_ENEMY,
    ALL_ENEMIES
}

enum class HeroTargetSpec {
    SELF,
    PARTNER,
    CHOSEN_HERO,
    ALL_STANDING_HEROES
}

enum class AnnouncementTiming {
    BEFORE_EFFECTS,
    AFTER_EFFECTS
}

sealed class AnnouncementStyle {
    data object Played : AnnouncementStyle()
    data object Activated : AnnouncementStyle()
    data object ProtectedPairGold : AnnouncementStyle()
    data object GrantedGuardToTarget : AnnouncementStyle()
    data class InspiredPartner(val bonusFixed: Int) : AnnouncementStyle()
    data object PromotionSummary : AnnouncementStyle()
}

sealed interface EffectOp {
    /**
     * Emitted for every [br.com.ressonancia.core.model.CardType.INSPIRATION] card: limit of 1 Inspiration per turn. Sets
     * [br.com.ressonancia.core.model.CombatState.eloResolvedThisTurn] (serialized name kept) to true.
     */
    data object MarkInspirationUsedThisTurn : EffectOp

    /**
     * Consumes the acting hero's Attack bonuses (nextAttackBonusFixed of the Elo/Runa and the armed "Brasa Rancorosa"). The compiler
     * emits it for every [br.com.ressonancia.core.model.CardType.ATTACK] card right after its damage/status/wave ops: every hit of the
     * card had the bonus, and nothing after it (Guarda) can lose it.
     */
    data object ConsumeAttackBonuses : EffectOp

    /**
     * Requires the specified hero target to not be Fallen.
     * If Fallen, emits ActionFailed(reason, costSpent = true) and halts further card effects.
     */
    data class RequireHeroStanding(
        val target: HeroTargetSpec,
        val failureReason: ActionFailureReason = ActionFailureReason.TARGET_HERO_FALLEN
    ) : EffectOp

    /**
     * Descriptor for emitting [CombatDomainEvent.ActionExecuted].
     */
    data class Announce(
        val timing: AnnouncementTiming,
        val style: AnnouncementStyle
    ) : EffectOp

    /** Applies primary damage to either the chosen living enemy or all living enemies. */
    data class Damage(
        val amount: Int,
        val target: EnemyTargetSpec = EnemyTargetSpec.CHOSEN_ENEMY,
        val removesGuardBeforeHit: Boolean = false
    ) : EffectOp

    /** Applies Scorch stacks to the primary enemy target if still alive in PLANNING phase. */
    data class Scorch(val stacks: Int) : EffectOp

    /** Applies Freeze control to the primary enemy target if still alive in PLANNING phase. */
    data object Freeze : EffectOp

    /** Applies Stun control to the primary enemy target if still alive in PLANNING phase. */
    data object Stun : EffectOp

    /** Applies Shatter to the primary enemy target if still alive in PLANNING phase. */
    data object Shatter : EffectOp

    /** Deals damage to all other living enemies (excluding the primary target) as a wave. */
    data class SplashOthers(val amount: Int) : EffectOp

    /** Grants guard to hero(es) who are not Fallen. */
    data class GainGuard(
        val amount: Int,
        val target: HeroTargetSpec,
        val sourceLabelOverride: String? = null,
        val alwaysEmitEvent: Boolean = false
    ) : EffectOp

    /** Sets veil reflection on the target hero if not Fallen. */
    data class Reflect(
        val amount: Int,
        val target: HeroTargetSpec = HeroTargetSpec.CHOSEN_HERO
    ) : EffectOp

    /** Sets veil debuff protection on standing heroes. */
    data class DebuffShield(
        val target: HeroTargetSpec
    ) : EffectOp

    /** Activates hero posture (provoke, damage reduction %, counter-attack, debuff immunity). */
    data class Posture(
        val provoke: Boolean,
        val reductionPct: Int,
        val counterAttack: Int,
        val debuffImmunity: Boolean
    ) : EffectOp

    /** Grants a fixed attack bonus to the partner for their next Attack card this turn. */
    data class PartnerNextAttackFixed(val amount: Int) : EffectOp

    /** Promotes eligible card(s) in the partner's hand by one rank. */
    data class Promote(
        val maxTargets: Int,
        val onlyBronzeTargets: Boolean
    ) : EffectOp

    /** Marker indicating that the played stack must be moved to the exile pile instead of discard. */
    data object ExileStackOnPlay : EffectOp

    // ---- 0.6.0 Etapa 5 (técnicas de Voltéria). New ops only: no existing op changed shape (card-ops-5.0.txt only gains lines).

    /**
     * OP-1 Sincronia (B5.3): the next [Damage] of the card gets +[amount] fixed (inside the fixed-bonus cap) on each target that a card
     * or the Supremo of the actor's partner already hit this turn ([br.com.ressonancia.core.model.CombatState.partnerHitsThisTurn]).
     * Emitted right before the card's [Damage].
     */
    data class SyncBonusFixed(val amount: Int) : EffectOp

    /**
     * OP-4 on a card (B5.5): removes up to [amount] Carga from the primary target if it is a living boss or elite (a common enemy is
     * untouched). After an announced, not cancelled Especial each point becomes mitigation, like the Supremo of Ilsa.
     */
    data class ReduceBossCharge(val amount: Int) : EffectOp

    /**
     * P-2 on the actor (B5.6): +[amount] fixed on the actor's own next Attack card this turn
     * ([br.com.ressonancia.core.model.CombatState.selfNextAttackBonusFixed]), summed with the partner's bonus before the cap.
     */
    data class SelfNextAttackFixed(val amount: Int) : EffectOp

    /**
     * OP-3 golpe adiado (B5.4): marks the primary target ([br.com.ressonancia.core.model.EnemyCombatState.delayedStrikes]); at the start of
     * the end of the turn it takes [amount] through the central damage function, with the actor's bonuses frozen now and the target's read
     * then, and, if [appliesShatter] and it still stands, Estilhaçar. Not a direct hit: no reflection, no counter-attack, no Sincronia.
     */
    data class MarkDelayedStrike(val amount: Int, val appliesShatter: Boolean) : EffectOp

    /**
     * OP-2 golpes múltiplos (0.7.0, R3): [hits] golpes de [perHit] somam no alvo escolhido usando o menor k que cobre Guarda + Vida
     * dele, com fórmula central uma única vez por alvo. Bônus fixo e [removesGuardBeforeHit] valem só no alvo principal; golpes
     * restantes transbordam ao próximo inimigo vivo emitindo [CombatDomainEvent.MultiHitOverflow].
     */
    data class MultiHit(
        val hits: Int,
        val perHit: Int,
        val removesGuardBeforeHit: Boolean = false
    ) : EffectOp
}

/**
 * The card's whole effect is on the partner (the Elo: promotion or a bonus for the partner's next Attack, no damage or status of its own):
 * the compiler then requires the partner standing ([EffectOp.RequireHeroStanding] with [HeroTargetSpec.PARTNER]). Rules and texts that
 * used to ask "is this the Elo?" ask this instead.
 */
fun List<EffectOp>.isWholeEffectOnPartner(): Boolean =
    any { it is EffectOp.RequireHeroStanding && it.target == HeroTargetSpec.PARTNER }

/** True when the card counts as the turn's Inspiration (limit of 1 per turn). */
fun List<EffectOp>.usesInspirationLimit(): Boolean = any { it is EffectOp.MarkInspirationUsedThisTurn }
