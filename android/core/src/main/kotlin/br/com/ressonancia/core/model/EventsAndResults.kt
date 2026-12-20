package br.com.ressonancia.core.model

import kotlinx.serialization.Serializable

object DamageAccounting {
    const val LEGACY_VERSION = 1
    const val CURRENT_VERSION = 2
}

/** Confirmed movement between logical combat zones. Hand indices are zero-based. */
@Serializable
enum class CardMotionZone { DRAW_PILE, HAND, ACTION_SLOT, DISCARD_PILE, EXILE_PILE }

@Serializable
data class CardMotionEndpoint(
    val zone: CardMotionZone,
    val heroId: HeroId? = null,
    val handIndex: Int? = null,
    val slotLabel: String? = null
)

@Serializable
data class CardMotion(
    val physicalCardIds: List<String>,
    val from: CardMotionEndpoint,
    val to: CardMotionEndpoint,
    /** Owner of each physical card when a stack splits across discard or exile piles. */
    val destinationOwnerByPhysicalCardId: Map<String, HeroId> = emptyMap()
)

@Serializable
sealed class CombatDomainEvent {
    /**
     * A journey trigger blessing acted (0.5.0): Brasa Rancorosa consumed, Olhar do Inverno, Martelo e Bigorna, Gelo e Brasa,
     * Luz-fátua, Ponte Protetora. The arena shows the emblem ([perkId]) and [perkNamePt] over [heroId]; [targetEnemyId] is the enemy
     * hit (null for Luz-fátua and Ponte Protetora). Emitted by the same resolution the preview and the bot simulate.
     */
    @Serializable
    data class PerkTriggered(
        val perkId: JourneyPerkId,
        val heroId: HeroId,
        val targetEnemyId: String? = null,
        val perkNamePt: String,
        val detailPt: String
    ) : CombatDomainEvent()

    @Serializable
    data class TurnStarted(
        val turnNumber: Int,
        val initiative: HeroId
    ) : CombatDomainEvent()

    @Serializable
    data class CalmariaTriggered(
        val heroId: HeroId,
        val sparkGranted: Boolean,
        val refusedByCap: Boolean = false
    ) : CombatDomainEvent()

    @Serializable
    data class InspiredExpiredAndMerged(
        val heroId: HeroId,
        val mergesCount: Int
    ) : CombatDomainEvent()

    @Serializable
    data class CardDrawn(
        val heroId: HeroId,
        val physicalCardId: String,
        val abilityId: CardAbilityId,
        val mergesTriggered: Int,
        val cardMotion: CardMotion? = null
    ) : CombatDomainEvent()

    @Serializable
    data class DeckReshuffled(
        val heroId: HeroId,
        val cardsCount: Int
    ) : CombatDomainEvent()

    @Serializable
    data class ActionExecuted(
        val heroId: HeroId,
        val slotLabel: String, // "M", "1", "2", "3"
        val verb: ActionVerb,
        val originPhysicalCardId: String? = null,
        val abilityId: CardAbilityId? = null,
        val resolvedRank: CardRank? = null,
        val summaryPt: String,
        val cardMotion: CardMotion? = null,
        val precedingHandMergesCount: Int = 0
    ) : CombatDomainEvent()

    @Serializable
    data class ActionFailed(
        val heroId: HeroId,
        val slotLabel: String,
        val verb: ActionVerb,
        val originPhysicalCardId: String? = null,
        val reason: ActionFailureReason,
        val costSpent: Boolean,
        val precedingOutcomeEventsCount: Int = 0
    ) : CombatDomainEvent()

    @Serializable
    data class HandMerged(
        val heroId: HeroId,
        val abilityId: CardAbilityId,
        val resultingRank: CardRank,
        val memberIds: List<String>,
        val fromDrawOrUninspire: Boolean,
        val cardMotion: CardMotion? = null
    ) : CombatDomainEvent()

    @Serializable
    data class SparkGained(
        val heroId: HeroId,
        val sourcePt: String,
        val newSparks: Int,
        val careerSparks: Int
    ) : CombatDomainEvent()

    @Serializable
    data class SparkGainRefused(
        val heroId: HeroId,
        val sourcePt: String,
        val refusedByTurnCap: Boolean,
        val reasonPt: String
    ) : CombatDomainEvent()

    @Serializable
    data class BridgeTransferred(
        val fromHero: HeroId,
        val toHero: HeroId,
        val memberIds: List<String>,
        val mergedWithReceiverBridge: Boolean,
        val resultingRank: CardRank,
        val cardMotion: CardMotion? = null,
        val receiverMergesCount: Int = 0,
        val senderMergesCount: Int = 0
    ) : CombatDomainEvent()

    @Serializable
    data class CardPromoted(
        val targetHeroId: HeroId,
        val targetPhysicalCardId: String,
        val fromRank: CardRank,
        val toRank: CardRank,
        /** Ability of the promoted stack (presentation only). Null in events saved before 0.6.0-dev.8. */
        val abilityId: CardAbilityId? = null,
        /** Card that promoted it (Elo de Inspiração, Ignição Compartilhada), played by the partner of [targetHeroId]. */
        val sourceAbilityId: CardAbilityId? = null
    ) : CombatDomainEvent() {
        /**
         * Frozen to the pre-0.6.0-dev.8 shape: the golden behaviour digests hash `events.joinToString`, and the two
         * presentation fields above must not change them. Equality and serialization still include every field.
         */
        override fun toString(): String =
            "CardPromoted(targetHeroId=$targetHeroId, targetPhysicalCardId=$targetPhysicalCardId, fromRank=$fromRank, toRank=$toRank)"
    }

    @Serializable
    data class PromotionInvalid(
        val targetHeroId: HeroId,
        val targetPhysicalCardId: String,
        val reason: ActionFailureReason
    ) : CombatDomainEvent()

    @Serializable
    data class StackExiled(
        val heroId: HeroId,
        val abilityId: CardAbilityId,
        val memberIds: List<String>,
        val turnNumber: Int,
        val cardMotion: CardMotion? = null
    ) : CombatDomainEvent()

    @Serializable
    data class GuardRemovedBeforeHit(
        val targetEnemyId: String,
        val targetNamePt: String,
        val removedGuard: Int
    ) : CombatDomainEvent()

    @Serializable
    data class DamageDealtToEnemy(
        val sourceHeroId: HeroId?,
        val sourceLabelPt: String,
        val targetEnemyId: String,
        val targetNamePt: String,
        val rawDamage: Int,
        val receivedDamage: Int,
        val absorbedByGuard: Int,
        val hpLost: Int,
        val remainingHp: Int,
        val remainingGuard: Int,
        val isReaction: Boolean = false,
        val isResonance: Boolean = false,
        val overkillDamage: Int = 0,
        // Missing on old saves: hpLost then included overkill. Never relabel old data as effective.
        val damageAccountingVersion: Int = DamageAccounting.LEGACY_VERSION
    ) : CombatDomainEvent()

    @Serializable
    data class DamageDealtToHero(
        val sourceEnemyId: String,
        val sourceNamePt: String,
        val targetHeroId: HeroId,
        val rawDamage: Int,
        val receivedDamage: Int,
        val absorbedByGuard: Int,
        val hpLost: Int,
        val remainingHp: Int,
        val remainingGuard: Int,
        val overkillDamage: Int = 0,
        val damageAccountingVersion: Int = DamageAccounting.LEGACY_VERSION
    ) : CombatDomainEvent()

    @Serializable
    data class GuardGainedByHero(
        val heroId: HeroId,
        val amount: Int,
        val newGuard: Int,
        val sourcePt: String
    ) : CombatDomainEvent()

    /**
     * Sobrecarga (W-1): a Guarda gain of [heroId] in a Sobrecarga turn lost a third ([gainBefore] -> [gainAfter]); follows the
     * [GuardGainedByHero] of the same gain (whose amount is [gainAfter]). Only in fights with an era rule; no remote room emits it.
     */
    @Serializable
    data class GuardReducedByOverload(
        val heroId: HeroId,
        val gainBefore: Int,
        val gainAfter: Int,
        val sourcePt: String
    ) : CombatDomainEvent()

    /** Sobrecarga (W-1): at step 7 of an ordinary turn the Rede rose [oldValue] -> [newValue]; the next turn overloads at [threshold]. */
    @Serializable
    data class GridMeterRose(
        val oldValue: Int,
        val newValue: Int,
        val threshold: Int
    ) : CombatDomainEvent()

    /** Sobrecarga (W-1): at step 7 of a Sobrecarga turn the Rede went back from [oldValue] to [newValue] (0, or 1 in a Fase 2 with rise 2). */
    @Serializable
    data class GridMeterReset(
        val oldValue: Int,
        val newValue: Int
    ) : CombatDomainEvent()

    /**
     * Sobrecarga (W-1): turn [turnNumber] starts with the Rede at the threshold. The first Attack card of each hero gets [attackBonusPct]
     * and every Guarda a hero gains loses ⌊gain / [guardLossDivisor]⌋. Emitted right after the [TurnStarted] of that turn.
     */
    @Serializable
    data class OverloadStarted(
        val turnNumber: Int,
        val attackBonusPct: Int,
        val guardLossDivisor: Int
    ) : CombatDomainEvent()

    @Serializable
    data class GuardGainedByEnemy(
        val enemyId: String,
        val enemyNamePt: String,
        val amount: Int,
        val newGuard: Int
    ) : CombatDomainEvent()

    @Serializable
    data class StatusAppliedToEnemy(
        val enemyId: String,
        val enemyNamePt: String,
        val statusNamePt: String,
        val detailPt: String
    ) : CombatDomainEvent()

    @Serializable
    data class ControlBlockedByResistance(
        val enemyId: String,
        val enemyNamePt: String
    ) : CombatDomainEvent()

    @Serializable
    data class DebuffAppliedOrBlockedOnHero(
        val heroId: HeroId,
        val debuffNamePt: String,
        val blockedByImmunity: Boolean,
        val blockedByVeilProtection: Boolean
    ) : CombatDomainEvent()

    @Serializable
    data class BossChargeChanged(
        val enemyId: String,
        val enemyNamePt: String,
        val oldCharge: Int,
        val newCharge: Int,
        val specialMitigationPoints: Int,
        val reasonPt: String
    ) : CombatDomainEvent()

    @Serializable
    data class DoubleResonanceTriggered(
        val targetEnemyId: String,
        val targetNamePt: String,
        val fixedDamage: Int,
        val stunned: Boolean
    ) : CombatDomainEvent()

    @Serializable
    data class HeroFallen(
        val heroId: HeroId
    ) : CombatDomainEvent()

    @Serializable
    data class EnemyDefeated(
        val enemyId: String,
        val enemyNamePt: String
    ) : CombatDomainEvent()

    @Serializable
    data class CombatEnded(
        val victory: Boolean,
        val turnNumber: Int
    ) : CombatDomainEvent()

    @Serializable
    data class CardDiscarded(
        val heroId: HeroId,
        val physicalCardId: String,
        val abilityId: CardAbilityId,
        val rankBeforeDiscard: CardRank,
        val memberIds: List<String>,
        val isExcessDiscard: Boolean = false,
        val cardMotion: CardMotion? = null
    ) : CombatDomainEvent()

    @Serializable
    data class PlayedStackDiscarded(
        val heroId: HeroId,
        val slotLabel: String,
        val abilityId: CardAbilityId,
        val memberIds: List<String>,
        val cardMotion: CardMotion,
        val precedingOutcomeEventsCount: Int = 0
    ) : CombatDomainEvent()

    @Serializable
    data class BossPhase2Entered(
        val enemyId: String,
        val enemyNamePt: String,
        val currentHp: Int,
        val thresholdHp: Int
    ) : CombatDomainEvent()

    /**
     * OP-3 (0.6.0 Etapa 5, B5.4): [ownerHeroId] marked [targetEnemyId] with a golpe adiado ([effectId]): [baseDamage] at the end of the
     * turn, then Estilhaçar if [appliesShatter]. Only cards of J.2 (local) emit it; no remote room does, and the legacy projection drops it.
     */
    @Serializable
    data class DelayedStrikeMarked(
        val effectId: String,
        val ownerHeroId: HeroId,
        val targetEnemyId: String,
        val targetNamePt: String,
        val sourceLabelPt: String,
        val baseDamage: Int,
        val appliesShatter: Boolean = false
    ) : CombatDomainEvent()

    /**
     * OP-3: the mark [effectId] detonated at the start of the end of the turn (its [DamageDealtToEnemy] follows, then the Estilhaçar).
     * Emitted once: the mark is removed in the same confirmed turn.
     */
    @Serializable
    data class DelayedStrikeDetonated(
        val effectId: String,
        val ownerHeroId: HeroId,
        val targetEnemyId: String,
        val targetNamePt: String,
        val sourceLabelPt: String,
        val baseDamage: Int
    ) : CombatDomainEvent()

    /**
     * OP-2 (0.7.0, R3): ao abater [fromEnemyId] antes de esgotar todos os golpes de um [EffectOp.MultiHit], os [remainingHits] golpes
     * restantes transbordam para o próximo inimigo vivo [toEnemyId].
     */
    @Serializable
    data class MultiHitOverflow(
        val sourceHeroId: HeroId,
        val sourceLabelPt: String,
        val fromEnemyId: String,
        val fromEnemyNamePt: String,
        val toEnemyId: String,
        val toEnemyNamePt: String,
        val remainingHits: Int
    ) : CombatDomainEvent()

    /**
     * Quebra em Dupla (5.0-J.5 only, local): the pair broke the charged blow [intentionTitlePt] of [enemyId]; [finishingHeroId] played the
     * card that completed the count. A common enemy loses the blow; a Especial ([isSpecial]) loses part of its damage. The enemies of the
     * Chamado da Matilha whose answer was undone are [dispersedEnemyIds]. With [wasAlreadyCancelled] (a control came first) there was no blow
     * left to weaken. The Estilhaçar follows as its own event.
     */
    @Serializable
    data class EnemyBlowBroken(
        val enemyId: String,
        val enemyNamePt: String,
        val intentionTitlePt: String,
        val finishingHeroId: HeroId,
        val isSpecial: Boolean,
        val dispersedEnemyIds: List<String>,
        val wasAlreadyCancelled: Boolean = false
    ) : CombatDomainEvent()

    /**
     * 5.0-J.5 only, local: [heroId] brought down the Lobo Alfa [alphaId] before the enemies' turn, so the [dispersedEnemyIds] that answered
     * its Chamado no longer attack. An Alfa that falls during the enemies' turn disperses nobody.
     */
    @Serializable
    data class PackDispersed(
        val alphaId: String,
        val heroId: HeroId,
        val dispersedEnemyIds: List<String>
    ) : CombatDomainEvent()
}

@Serializable
enum class PlaybackSoundCue {
    SELECT,
    CONFIRM,
    DRAW,
    MERGE,
    BRIDGE,
    PROMOTE,
    ATTACK,
    DEFENSE,
    CONTROL,
    ULTIMATE_RESONANCE,
    ENEMY_HIT,
    PHASE_2,
    VICTORY,
    DEFEAT
}

@Serializable
enum class EnemyVisualAnimationState {
    IDLE,
    PREPARE_INTENTION,
    ATTACKING,
    HIT_IMPACT,
    GUARD_UP,
    CONTROLLED,
    PHASE_2_TRANSITION,
    DEFEATED
}

@Serializable
enum class CardMovementAnimationKind {
    NONE,
    DRAW,
    MOVE,
    MERGE,
    PROMOTE,
    BRIDGE_SEND,
    PLAY,
    DISCARD,
    EXILE
}

@Serializable
data class CauseAndEffectEntry(
    val stepIndex: Int = 0,
    val actorHeroId: HeroId? = null,
    val slotLabel: String? = null,
    val causeTitlePt: String,
    val effectSummaryPt: String,
    val physicalCardIds: List<String> = emptyList(),
    val targetEnemyId: String? = null,
    val targetHeroId: HeroId? = null,
    val damageToHp: Int = 0,
    val damageToGuard: Int = 0,
    val guardGained: Int = 0,
    val cancelledIntention: Boolean = false,
    val sparksGained: Int = 0,
    val soundCue: PlaybackSoundCue = PlaybackSoundCue.CONFIRM,
    val cardMovementKind: CardMovementAnimationKind = CardMovementAnimationKind.NONE,
    val enemyAnimationState: EnemyVisualAnimationState = EnemyVisualAnimationState.IDLE,
    val cardMotion: CardMotion? = null,
    /** Confirmed source event for presentation; never executed by the player/replay. */
    val confirmedEvent: CombatDomainEvent? = null
)

@Serializable
data class HeroTurnContribution(
    val heroId: HeroId,
    val actionsExecuted: Int = 0,
    val damageToEnemyHp: Int = 0,
    val damageToEnemyGuard: Int = 0,
    val guardGrantedOrGained: Int = 0,
    val damageAbsorbedByOwnGuard: Int = 0,
    val intentionsCancelled: Int = 0,
    val sparksGained: Int = 0,
    val mergesTriggered: Int = 0,
    val bridgeCardsSent: Int = 0,
    val promotionsGranted: Int = 0,
    val overkillDamageToEnemy: Int = 0
) {
    val totalOffensiveOutput: Int get() = damageToEnemyHp + damageToEnemyGuard
    val totalDefensiveOutput: Int get() = guardGrantedOrGained + damageAbsorbedByOwnGuard
    val hasActiveContribution: Boolean
        get() = actionsExecuted > 0 ||
            totalOffensiveOutput > 0 ||
            totalDefensiveOutput > 0 ||
            intentionsCancelled > 0 ||
            sparksGained > 0 ||
            bridgeCardsSent > 0 ||
            promotionsGranted > 0
}

@Serializable
data class TurnContributionSummary(
    val rhen: HeroTurnContribution = HeroTurnContribution(HeroId.RHEN),
    val ilsa: HeroTurnContribution = HeroTurnContribution(HeroId.ILSA),
    val resonanceTriggered: Boolean = false,
    val resonanceDamage: Int = 0,
    val agencyHeadlinePt: String = ""
) {
    fun forHero(heroId: HeroId): HeroTurnContribution =
        when (heroId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
}

@Serializable
data class TurnResolutionResult(
    val resultId: String,
    val turnNumber: Int,
    val nextState: CombatState,
    val events: List<CombatDomainEvent>,
    val headlineSummariesPt: List<String>,
    val causeAndEffectSteps: List<CauseAndEffectEntry> = emptyList(),
    val contributionSummary: TurnContributionSummary = TurnContributionSummary(),
    /** Additive save field: old results remain readable and use their text history. */
    val presentationStartState: CombatState? = null
)

@Serializable
data class ActionPreviewDetail(
    val slotLabel: String, // "M", "1", "2", "3"
    val verb: ActionVerb,
    val summaryPt: String,
    val predictedDamage: Int? = null,
    val modifierBreakdownPt: List<String> = emptyList(),
    val warningsPt: List<String> = emptyList(),
    val isValidInPreview: Boolean = true,
    // Rank the action resolved with in the preview (null when it did not execute). Absent in old payloads.
    val resolvedRank: CardRank? = null
)

@Serializable
data class PlanPreview(
    val heroId: HeroId,
    val simulatedHandAfterPlan: List<HandStack>,
    val predictedSparksGainedOwnActions: Int,
    val actionPreviews: List<ActionPreviewDetail>,
    val disclaimerPt: String = "Prévia baseada nas suas ações e estados públicos; o plano secreto da dupla pode alterar o resultado."
)

@Serializable
data class ValidationResult(
    val isValid: Boolean,
    val failureReason: ActionFailureReason? = null,
    val messagePt: String? = null
)
