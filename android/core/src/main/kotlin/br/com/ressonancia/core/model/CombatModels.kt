@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.core.model

import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class PhysicalCard(
    val id: String,
    val owner: HeroId,
    val abilityId: CardAbilityId,
    val cardType: CardType
)

@Serializable
data class HandStack(
    val abilityId: CardAbilityId,
    val cardType: CardType,
    val rank: CardRank,
    val members: List<PhysicalCard>,
    val inspired: Boolean = false,
    val inTransit: Boolean = false
) {
    val primaryPhysicalId: String
        get() = members.first().id

    fun containsPhysicalId(physicalCardId: String): Boolean =
        members.any { it.id == physicalCardId }

    val canMergeAutomatically: Boolean
        get() = rank != CardRank.GOLD && !inspired

    val canActOrBePromoted: Boolean
        get() = !inTransit
}

@Serializable
data class ExiledCardRecord(
    val physicalCard: PhysicalCard,
    val exiledAtTurn: Int
)

@Serializable
data class HeroCombatState(
    val heroId: HeroId,
    val maxHp: Int,
    val hp: Int,
    val guard: Int = 0,
    val hand: List<HandStack> = emptyList(),
    val drawPile: List<PhysicalCard> = emptyList(),
    val discardPile: List<PhysicalCard> = emptyList(),
    val exilePile: List<ExiledCardRecord> = emptyList(),
    val sparks: Int = 0,
    val sparksGainedThisTurn: Int = 0,
    val careerSparksGained: Int = 0,
    val sparksRefusedByCapThisCombat: Int = 0,
    val ultimateState: UltimateState = UltimateState.INACTIVE,
    val ultimateTurnsRemaining: Int = 0,
    val usedUltimateThisTurn: Boolean = false,
    val firstUltimateReadyTurn: Int? = null,
    val firstUltimateUsedTurn: Int? = null,
    val ultimateExpiredCount: Int = 0,
    // Turn/combat status effects
    val hasProvoke: Boolean = false,
    val postureDamageReductionPct: Int = 0,
    val postureCounterAttack: Int = 0,
    val postureDebuffImmunity: Boolean = false,
    val veilReflection: Int = 0,
    val veilDebuffProtection: Boolean = false,
    val nextAttackBonusFixed: Int = 0,
    val weakenAmount: Int = 0,
    val hasSootCurrentTurn: Boolean = false,
    val hasSootNextTurn: Boolean = false
) {
    val isFallen: Boolean
        get() = hp <= 0

    /** Rhen's Brasa Crescente from the central catalogue (rhenBrasaPctPerSpark / rhenBrasaMaxPct). */
    fun brasaBonusPct(config: RulesetConfig): Int =
        when (heroId) {
            HeroId.RHEN -> minOf(config.rhenBrasaMaxPct, careerSparksGained * config.rhenBrasaPctPerSpark)
            HeroId.ILSA -> 0
        }

    fun findStackByPhysicalId(physicalId: String): HandStack? =
        hand.firstOrNull { it.containsPhysicalId(physicalId) }

    fun findStackIndexByPhysicalId(physicalId: String): Int =
        hand.indexOfFirst { it.containsPhysicalId(physicalId) }
}

@Serializable
data class PartnerCardPublicView(
    val positionIndex: Int,
    val primaryPhysicalId: String,
    val memberPhysicalIds: List<String>,
    val cardType: CardType,
    val rank: CardRank,
    val inspired: Boolean,
    val inTransit: Boolean
)

@Serializable
data class PartnerPublicState(
    val heroId: HeroId,
    val hp: Int,
    val maxHp: Int,
    val guard: Int,
    val isFallen: Boolean,
    val sparks: Int,
    val ultimateState: UltimateState,
    val ultimateTurnsRemaining: Int,
    val handView: List<PartnerCardPublicView>,
    val pings: List<PingType>,
    val promotionRequest: PromotionRequest? = null,
    val planConfirmed: Boolean = false
)

@Serializable
data class PromotionRequest(
    val actionSlotNumber: Int, // 1..3
    val targetPhysicalCardIds: List<String> // up to 2 physical card IDs of Rhen
)

@Serializable
sealed class MoveTarget {
    @Serializable
    data object ToStart : MoveTarget()

    @Serializable
    data class AfterAnchor(val anchorPhysicalCardId: String) : MoveTarget()
}

@Serializable
sealed class ActionTarget {
    @Serializable
    data object None : ActionTarget()

    @Serializable
    data class MoveDestination(val moveTarget: MoveTarget) : ActionTarget()

    @Serializable
    data class EnemyTarget(val enemyInstanceId: String) : ActionTarget()

    @Serializable
    data class HeroTarget(val heroId: HeroId) : ActionTarget()

    @Serializable
    data class PromotionTargets(val targetPhysicalCardIds: List<String>) : ActionTarget()
}

@Serializable
data class PlannedAction(
    val verb: ActionVerb,
    val originPhysicalCardId: String? = null,
    val target: ActionTarget = ActionTarget.None
) {
    companion object {
        fun pass(): PlannedAction = PlannedAction(ActionVerb.PASS, null, ActionTarget.None)
    }
}

@Serializable
data class HeroTurnPlan(
    val heroId: HeroId,
    val freeMove: PlannedAction? = null, // null or ActionVerb.FREE_MOVE / PASS
    val paidActions: List<PlannedAction> = listOf(
        PlannedAction.pass(),
        PlannedAction.pass(),
        PlannedAction.pass()
    ),
    val freeDiscardPhysicalCardId: String? = null,
    val pings: List<PingType> = emptyList(),
    val promotionRequest: PromotionRequest? = null,
    val isConfirmed: Boolean = false,
    // Planning metadata only; absent in old saves. Never affects action execution.
    val botPolicyVersion: String? = null
) {
    fun normalizedPaidActions(): List<PlannedAction> {
        val list = paidActions.take(3).toMutableList()
        while (list.size < 3) {
            list.add(PlannedAction.pass())
        }
        return list
    }
}

@Serializable
enum class IntentionTargetRule {
    NONE,
    HIGHEST_HP,
    LOWEST_HP,
    ALL_STANDING,
    HIGHEST_HP_AND_OTHER
}

@Serializable
data class AnnouncedDamageComponent(
    val targetHeroId: HeroId,
    val basePlusFuriaDamage: Int,
    val appliesSoot: Boolean = false
)

@Serializable
data class EnemyIntention(
    val intentionId: String,
    val titlePt: String,
    val isSpecial: Boolean = false,
    val targetRule: IntentionTargetRule = IntentionTargetRule.NONE,
    val damageComponents: List<AnnouncedDamageComponent> = emptyList(),
    val guardGain: Int = 0,
    val permanentAttackBuffGain: Int = 0,
    val immediateChargeGain: Int = 0,
    val isCancelled: Boolean = false
)

@Serializable
data class EnemyCombatState(
    val instanceId: String,
    val kind: EnemyKind,
    val maxHp: Int,
    val hp: Int,
    val guard: Int = 0,
    val positionIndex: Int,
    // Statuses
    val scorchStacks: Int = 0, // Chamuscar: 0..3
    val scorchTurnsRemaining: Int = 0, // 0..2
    val hasShatter: Boolean = false, // Estilhaçar: +shatterBonusPct on next Attack card
    val isControlledThisTurn: Boolean = false, // Congelar / Atordoar active for current turn
    val resistanceUntilEndOfTurn: Int = 0, // Resistência protects through end of turn N
    // AI / Cycle / Boss state
    val cycleStep: Int = 0,
    val permanentAttackBonus: Int = 0,
    val charge: Int = 0, // 0..3 for boss/elite
    val specialMitigationPoints: Int = 0, // 0..2 (each 20%, max 40%)
    val lastNormalIntentionId: String? = null,
    val currentIntention: EnemyIntention,
    // Role fixed at setup by wolf ordinal; serialized so resuming never changes pack roles.
    val targetsLowestHp: Boolean = false,
    /**
     * Journey perk "Gelo e Brasa" (0.3.0): Ilsa froze this enemy and Rhen's next Attack card on it deals extra damage (consumed by
     * that hit). Stays false unless the perk is active, and [EncodeDefault] NEVER keeps it out of every serialized form while false.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val followupArmed: Boolean = false,
    /**
     * Journey perk "Olhar do Inverno" (0.5.0): the control of this turn is a Congelar (not an Atordoar). Only written while the perk
     * is active (default false otherwise, never serialized at the default) and only meaningful with [isControlledThisTurn].
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val controlIsFreeze: Boolean = false,
    /**
     * OP-3 golpe adiado (0.6.0 Etapa 5, B5.4): the visible marks on this enemy (Sentença em Contagem), in the order they were applied. They
     * detonate at the start of the end of the turn and are then removed; a dead enemy loses its marks. Empty (never serialized) outside a
     * turn with such a card, so every other save, remote room and digest stays byte-identical.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val delayedStrikes: List<DelayedStrike> = emptyList()
) {
    val isAlive: Boolean
        get() = hp > 0

    /** Congelado this turn (Congelar applied and still active). */
    val isFrozen: Boolean
        get() = isControlledThisTurn && controlIsFreeze

    /** Fase 2 of Kael's profile (Kael, or the Aurora Perpétua that plays as him): at half the Vida máx. or less. */
    val isPhase2: Boolean
        get() = EnemySkinCatalogue.profileOf(kind) == EnemyKind.KAEL && hp <= (maxHp / 2)
}

/**
 * Per-fight state of the 0.5.0 trigger blessings (resume-safe: it is part of [CombatState]). Stays at the default unless a trigger
 * blessing is active, and [CombatState.perkTriggers] is never serialized at the default.
 */
@Serializable
data class PerkTriggerState(
    /** "Brasa Rancorosa": Rhen lost Vida to an enemy; his next Attack card gets the bonus (consumed by that card, never stacks). */
    val grudgeArmed: Boolean = false,
    /** "Martelo e Bigorna": the turn [firstHitterByEnemy] and [secondHitPaid] refer to (stale entries of older turns are ignored). */
    val hitsTurn: Int = 0,
    /** First hero who hit each enemy (instance id) in [hitsTurn]. */
    val firstHitterByEnemy: Map<String, HeroId> = emptyMap(),
    /** Enemies whose second-hero bonus was already paid in [hitsTurn]. */
    val secondHitPaid: Set<String> = emptySet(),
    /** "Luz-fátua" already saved someone in this fight. */
    val lastStandUsed: Boolean = false,
    /**
     * "Olhar do Inverno" (0.5.1): per enemy (instance id), the last turn in which the frost of Ilsa's Congelar still lingers (the turn
     * of the freeze plus [CombatModifiers.frozenTargetIlsaLingerTurns]). Kept here, not on the enemy, so the wire view of the enemy
     * keeps its 0.5.0 shape. Only written while the blessing lingers; empty (never serialized) otherwise.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val frostUntilTurnByEnemy: Map<String, Int> = emptyMap()
) {
    /** "Olhar do Inverno": [enemy] is Congelado now, or the frost of an earlier Congelar still lingers in [turn]. */
    fun isFrosted(enemy: EnemyCombatState, turn: Int): Boolean =
        enemy.isFrozen || (frostUntilTurnByEnemy[enemy.instanceId] ?: 0) >= turn

    fun firstHitter(turn: Int, enemyId: String): HeroId? = if (hitsTurn == turn) firstHitterByEnemy[enemyId] else null

    fun secondHitAlreadyPaid(turn: Int, enemyId: String): Boolean = hitsTurn == turn && enemyId in secondHitPaid
}

/**
 * One mark of the OP-3 golpe adiado (B5.4), written on the target when the card is played and resolved once at the start of the end of
 * the turn ([br.com.ressonancia.core.rules.DelayedStrikeRules]). The attacker sources are frozen here at play ([frozenFixedBonus],
 * [frozenOffensivePct], [frozenWeaken]); the target's (Guarda, Chamuscar, Olhar do Inverno) are read at the detonation.
 */
@Serializable
data class DelayedStrike(
    /** Deterministic id of the effect: turn, order of application and the physical card played. */
    val effectId: String,
    val ownerHeroId: HeroId,
    /** "Sentença em Contagem (Prata)": the label of the damage event. */
    val sourceLabelPt: String,
    val baseDamage: Int,
    /** After the hit, if the target still stands, it gets Estilhaçar (for the next Attack card). */
    val appliesShatter: Boolean = false,
    val frozenFixedBonus: Int = 0,
    val frozenOffensivePct: Int = 0,
    val frozenWeaken: Int = 0,
    /** Order of application among every mark of the turn (1, 2, ...): the detonation order. */
    val order: Int,
    val markedOnTurn: Int
)

/** One hit that counts for the Sincronia (OP-1): a card or Supremo of [heroId] dealt ≥ 1 received damage (before Guarda) to the enemy. */
@Serializable
data class SyncHit(val heroId: HeroId, val enemyInstanceId: String)

/**
 * The Sincronia log of one turn (OP-1, B5.3): [hits] belong to [turnNumber]; a log of an older turn reads as empty. Only written while
 * [CombatState.syncTracking] is on.
 */
@Serializable
data class SyncHitLog(val turnNumber: Int = 0, val hits: List<SyncHit> = emptyList()) {
    fun hit(turn: Int, heroId: HeroId, enemyInstanceId: String): Boolean =
        turnNumber == turn && hits.any { it.heroId == heroId && it.enemyInstanceId == enemyInstanceId }

    fun with(turn: Int, hit: SyncHit): SyncHitLog {
        val current = if (turnNumber == turn) this else SyncHitLog(turn)
        return if (hit in current.hits) current else current.copy(hits = current.hits + hit)
    }
}

/** How many cards (or Supremos) of [heroId] hit the enemy this turn (5.0-J.5; an action counts at most 1 per enemy). */
@Serializable
data class BreakHit(val heroId: HeroId, val enemyInstanceId: String, val count: Int)

/**
 * Quebra em Dupla (5.0-J.5), one turn of it: it belongs to [turnNumber], and one of an older turn reads as empty. Written and read only
 * through [br.com.ressonancia.core.rules.DuoBreakRules]. The three maps are the announcement (they would be fields of [EnemyIntention],
 * which is frozen in the 0.2.2 wire schema). All maps and sets are keyed by enemy instance id.
 */
@Serializable
data class DuoBreakState(
    val turnNumber: Int = 0,
    val hits: List<BreakHit> = emptyList(),
    /** Enemies hit by the action being resolved; always empty between actions. */
    val pendingEnemyIds: Set<String> = emptySet(),
    val brokenEnemyIds: Set<String> = emptySet(),
    /** "Golpe carregado · Quebra N": the N of each charged blow announced this turn. */
    val breakThresholds: Map<String, Int> = emptyMap(),
    /** Enemies answering the Chamado da Matilha this turn, each with the Lobo Alfa that called it. */
    val calledByEnemyId: Map<String, String> = emptyMap(),
    /** Who each Cobrir protects (absent: the Sentinela itself). */
    val guardTargetEnemyId: Map<String, String> = emptyMap()
)

@Serializable
data class DeterministicRngSnapshot(
    val version: String = "splitmix64-v1",
    val initialSeed: Long,
    val currentState: Long,
    val stepCount: Long = 0L
)

@Serializable
data class CombatState(
    val rulesetVersion: String,
    val contentVersion: String,
    val combatId: String,
    val attemptId: String,
    val isReferenceScenario: Boolean = false,
    val scenarioName: String? = null,
    val rng: DeterministicRngSnapshot,
    val turnNumber: Int = 1,
    val phase: CombatPhase = CombatPhase.PLANNING,
    val initiative: HeroId = HeroId.ILSA,
    val rhen: HeroCombatState,
    val ilsa: HeroCombatState,
    val enemies: List<EnemyCombatState>,
    val planRhen: HeroTurnPlan = HeroTurnPlan(HeroId.RHEN),
    val planIlsa: HeroTurnPlan = HeroTurnPlan(HeroId.ILSA),
    val activePlannerInDuo: HeroId = HeroId.ILSA,
    val awaitingPassDeviceScreen: Boolean = false,
    val bridgeBonusDamageFixed: Int = 0, // +4 from Preparar a Ponte in Kael fight
    val anyHeroLostHpLastTurn: Boolean = false,
    val anyHeroLostHpThisTurn: Boolean = false,
    val eloResolvedThisTurn: Boolean = false,
    /**
     * 0.7.0 (5.0-J.4, R1): heróis que já resolveram uma carta de Inspiração neste turno ([RulesetConfig.inspirationLimitPerHero]).
     * [EncodeDefault.Mode.NEVER] mantém saves e wire antigos idênticos.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val inspirationResolvedBy: Set<HeroId> = emptySet(),
    val ultimatesResolvedThisTurn: Int = 0,
    val resonanceTriggeredThisCombat: Boolean = false,
    val pendingExcessDiscardHero: HeroId? = null,
    val lastTurnResultId: String? = null,
    val confirmedCommandIds: Set<String> = emptySet(),
    /**
     * Rhen's Ímpeto bookkeeping (T.3-cand2 E1): Rhen dealt damage to an enemy with a card or Supremo in the turn being resolved /
     * the turn in which the Ímpeto Centelha was last granted. Both stay at their defaults unless the ruleset's rhenImpetoMode is not
     * OFF, and [EncodeDefault] NEVER keeps them out of every serialized form while they are at the default, so T.1/T.2 saves,
     * remote rooms and digests are byte-identical to before these fields existed.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val rhenDealtDamageThisTurn: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val rhenImpetoLastGrantTurn: Int = 0,
    /**
     * Journey modifiers (5.0-J.1 only): enemy level scaling, hero Vida máx. and the perks the group picked. null in T.1/T.2/remote
     * ([EncodeDefault] NEVER: byte-identical saves). [br.com.ressonancia.core.content.RulesetCatalogue.configFor] derives the config of
     * this fight from it, so the preview, the bot and the resolution read the same numbers.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val modifiers: CombatModifiers? = null,
    /** 0.5.0 trigger blessings of this fight ([EncodeDefault] NEVER: absent from every fight that never triggered one). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val perkTriggers: PerkTriggerState = PerkTriggerState(),
    /**
     * Sobrecarga (W-1, B4.5): the public Rede meter, 0..threshold, updated at step 7 before the +1 Carga of the bosses
     * ([br.com.ressonancia.core.rules.OverloadRules.advanceMeter]). null = a fight without an era rule; [EncodeDefault] NEVER keeps it,
     * and the two fields below, out of the serialized form while at the default, so every save, remote room and digest without the rule
     * stays byte-identical.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val gridMeter: Int? = null,
    /** This turn started with Rede ≥ threshold: a Sobrecarga turn (first Attack card of each hero +%, Guarda of the heroes reduced). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val overloadThisTurn: Boolean = false,
    /** Heroes whose first Attack card of this Sobrecarga turn already got the bonus (in the order they played; empty outside Sobrecarga). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val overloadAttackBonusSpentBy: List<HeroId> = emptyList(),
    /**
     * P-2 (0.6.0 Etapa 5, B5.6): fixed bonus of each hero's OWN next Attack card this turn (Fornalha Azul), summed with
     * [HeroCombatState.nextAttackBonusFixed] before the cap, consumed by that card and cleared at the end of the turn. Kept here, not on
     * the hero, because HeroCombatState is frozen in the 0.2.2 wire schema. Empty (never serialized) outside a fight with such a card.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val selfNextAttackBonusFixed: Map<HeroId, Int> = emptyMap(),
    /**
     * OP-1 Sincronia (B5.3): true when a starting deck carries a card with Sincronia (set by setupCombat). Only then is
     * [partnerHitsThisTurn] written, so a fight without such a card keeps exactly the state it had before Etapa 5.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val syncTracking: Boolean = false,
    /** OP-1 Sincronia: which hero hit which enemy with a card or Supremo in [SyncHitLog.turnNumber] (stale turns are ignored). */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val partnerHitsThisTurn: SyncHitLog = SyncHitLog(),
    /**
     * OP-3 golpe adiado (B5.4): how many marks were applied in this turn, counting those already gone with a dead target, so the order
     * of the next mark only grows inside the turn (and its effectId never repeats). Zeroed by
     * [br.com.ressonancia.core.rules.DelayedStrikeRules.detonateAll] at the start of the end of the turn; 0 (never serialized) outside a
     * turn with such a card, so every other save, remote room and digest stays byte-identical.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val delayedStrikesMarkedThisTurn: Int = 0,
    /**
     * Quebra em Dupla (5.0-J.5): what was announced this turn on top of each enemy's intention, and who hit whom. Stays at the default
     * (never serialized) in every ruleset without [RulesetConfig.duoBreak], so their saves, rooms and digests are byte-identical.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val duoBreak: DuoBreakState = DuoBreakState()
) {
    fun hero(heroId: HeroId): HeroCombatState =
        when (heroId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }

    fun updateHero(heroId: HeroId, transform: (HeroCombatState) -> HeroCombatState): CombatState =
        when (heroId) { HeroId.RHEN -> copy(rhen = transform(rhen)); HeroId.ILSA -> copy(ilsa = transform(ilsa)) }

    fun planFor(heroId: HeroId): HeroTurnPlan =
        when (heroId) { HeroId.RHEN -> planRhen; HeroId.ILSA -> planIlsa }

    fun updatePlan(heroId: HeroId, transform: (HeroTurnPlan) -> HeroTurnPlan): CombatState =
        when (heroId) { HeroId.RHEN -> copy(planRhen = transform(planRhen)); HeroId.ILSA -> copy(planIlsa = transform(planIlsa)) }

    fun publicPartnerStateFor(observer: HeroId): PartnerPublicState {
        val partnerId = observer.partner()
        val partner = hero(partnerId)
        val partnerPlan = planFor(partnerId)
        return PartnerPublicState(
            heroId = partnerId,
            hp = partner.hp,
            maxHp = partner.maxHp,
            guard = partner.guard,
            isFallen = partner.isFallen,
            sparks = partner.sparks,
            ultimateState = partner.ultimateState,
            ultimateTurnsRemaining = partner.ultimateTurnsRemaining,
            handView = partner.hand.mapIndexed { idx, stack ->
                PartnerCardPublicView(
                    positionIndex = idx,
                    primaryPhysicalId = stack.primaryPhysicalId,
                    memberPhysicalIds = stack.members.map { it.id },
                    cardType = stack.cardType,
                    rank = stack.rank,
                    inspired = stack.inspired,
                    inTransit = stack.inTransit
                )
            },
            pings = partnerPlan.pings,
            promotionRequest = partnerPlan.promotionRequest,
            planConfirmed = partnerPlan.isConfirmed
        )
    }
}
