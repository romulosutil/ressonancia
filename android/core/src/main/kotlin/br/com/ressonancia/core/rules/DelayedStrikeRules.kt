package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

/**
 * OP-3 golpe adiado, simples (0.6.0 Etapa 5, B5.4; Sentença em Contagem). A card marks an enemy; the mark detonates once at the start of
 * the end of the turn ([detonateAll], first thing of step 7, after the enemies acted), in the order the marks were applied, through the
 * central damage function ([DamageAndEffectsRules.applyDamageToEnemy] with the mark). Not the `pending`/`Prepare` zone of 0.7.
 *
 * - Frozen at play: the attacker's sources ([DamageAndEffectsRules.frozenDelayedStrikeBonuses]). Read at the detonation: the target's.
 * - Not a direct hit: no reflection, no counter-attack (those belong to enemy hits on heroes), no Sincronia, no Spark, no Ímpeto.
 * - The target's Estilhaçar is neither used nor consumed; the mark's own Estilhaçar comes after the hit (it is for the next Attack card).
 * - A dead target loses its marks; a Caído owner does not cancel them; a defeat decided by the enemies' actions skips step 7 entirely.
 * - A detonation that defeats the last enemy ends the fight in victory, and the remaining marks are lost.
 * - Once: the marks leave the state in the same confirmed turn, so a saved and reloaded fight never detonates them again.
 */
object DelayedStrikeRules {
    /** Deterministic id of a mark: turn, order of application in the turn and the physical card played. */
    fun effectIdOf(turnNumber: Int, order: Int, originPhysicalCardId: String): String = "delayed:t$turnNumber:$order:$originPhysicalCardId"

    /** Every mark on the living enemies, in the order of application. */
    fun marksInOrder(state: CombatState): List<Pair<String, DelayedStrike>> =
        state.enemies.flatMap { e -> e.delayedStrikes.map { e.instanceId to it } }.sortedBy { it.second.order }

    /** The mark the actor would write now (also what the preview evaluates): bonuses of the attacker frozen from [state]. */
    fun newMark(
        state: CombatState,
        heroId: HeroId,
        cardType: CardType,
        sourceLabelPt: String,
        amount: Int,
        appliesShatter: Boolean,
        originPhysicalCardId: String,
        config: RulesetConfig
    ): DelayedStrike {
        val frozen = DamageAndEffectsRules.frozenDelayedStrikeBonuses(
            state, heroId, isAttackCard = cardType == CardType.ATTACK, isBridgeCard = cardType == CardType.BRIDGE, config = config
        )
        // Only grows inside the turn: the marks lost with a dead target still count, so no later mark repeats an order (or an effectId).
        val order = maxOf(state.delayedStrikesMarkedThisTurn, state.enemies.maxOfOrNull { e -> e.delayedStrikes.maxOfOrNull { it.order } ?: 0 } ?: 0) + 1
        return DelayedStrike(
            effectId = effectIdOf(state.turnNumber, order, originPhysicalCardId),
            ownerHeroId = heroId,
            sourceLabelPt = sourceLabelPt,
            baseDamage = amount,
            appliesShatter = appliesShatter,
            frozenFixedBonus = frozen.fixed,
            frozenOffensivePct = frozen.offensivePct,
            frozenWeaken = frozen.weaken,
            order = order,
            markedOnTurn = state.turnNumber
        )
    }

    /** Writes [mark] on the living [targetEnemyId] and emits [CombatDomainEvent.DelayedStrikeMarked]. */
    fun applyMark(state: CombatState, targetEnemyId: String, mark: DelayedStrike, eventsOut: MutableList<CombatDomainEvent>): CombatState {
        val target = state.enemies.firstOrNull { it.instanceId == targetEnemyId }?.takeIf { it.isAlive } ?: return state
        eventsOut.add(
            CombatDomainEvent.DelayedStrikeMarked(
                effectId = mark.effectId,
                ownerHeroId = mark.ownerHeroId,
                targetEnemyId = target.instanceId,
                targetNamePt = target.kind.displayName,
                sourceLabelPt = mark.sourceLabelPt,
                baseDamage = mark.baseDamage,
                appliesShatter = mark.appliesShatter
            )
        )
        return state.copy(
            enemies = state.enemies.map {
                if (it.instanceId == target.instanceId) it.copy(delayedStrikes = it.delayedStrikes + mark) else it
            },
            delayedStrikesMarkedThisTurn = maxOf(state.delayedStrikesMarkedThisTurn, mark.order)
        )
    }

    /**
     * Step 7, before anything else of the end of the turn (Postura and bonuses still on, Chamuscar not yet decremented, no discard): each
     * mark, in the order of application, hits its target if it is still alive. Returns with every mark removed. If a detonation wins the
     * fight the phase is [CombatPhase.VICTORY] and the caller stops the end of the turn there. The count of marks of the turn
     * ([CombatState.delayedStrikesMarkedThisTurn]) goes back to 0 here, even when every marked target already died.
     */
    fun detonateAll(state: CombatState, eventsOut: MutableList<CombatDomainEvent>, config: RulesetConfig): CombatState {
        val reset = if (state.delayedStrikesMarkedThisTurn == 0) state else state.copy(delayedStrikesMarkedThisTurn = 0)
        if (reset.enemies.none { it.delayedStrikes.isNotEmpty() }) return reset
        var current = reset
        for ((enemyId, mark) in marksInOrder(state)) {
            if (current.phase != CombatPhase.PLANNING) break
            val target = current.enemies.firstOrNull { it.instanceId == enemyId } ?: continue
            if (!target.isAlive || target.delayedStrikes.none { it.effectId == mark.effectId }) continue
            eventsOut.add(
                CombatDomainEvent.DelayedStrikeDetonated(
                    effectId = mark.effectId,
                    ownerHeroId = mark.ownerHeroId,
                    targetEnemyId = enemyId,
                    targetNamePt = target.kind.displayName,
                    sourceLabelPt = mark.sourceLabelPt,
                    baseDamage = mark.baseDamage
                )
            )
            // The mark leaves before its hit: whatever happens next, it is resolved.
            current = current.copy(enemies = current.enemies.map {
                if (it.instanceId == enemyId) it.copy(delayedStrikes = it.delayedStrikes.filterNot { m -> m.effectId == mark.effectId }) else it
            })
            current = DamageAndEffectsRules.applyDamageToEnemy(
                state = current,
                sourceHeroId = mark.ownerHeroId,
                sourceLabelPt = mark.sourceLabelPt,
                targetEnemyId = enemyId,
                baseDamage = mark.baseDamage,
                isAttackCard = false,
                isBridgeCard = false,
                removesGuardBeforeHit = false,
                isFixedReactionOrResonance = false,
                isReaction = false,
                isResonance = false,
                eventsOut = eventsOut,
                config = config,
                countsForSync = false,
                delayedStrike = mark
            )
            if (mark.appliesShatter && current.phase == CombatPhase.PLANNING) {
                current = DamageAndEffectsRules.applyShatterToEnemy(current, enemyId, eventsOut, config)
            }
        }
        // Victory: the remaining marks are lost. Otherwise none is left (each one was removed as it detonated, or with its dead target).
        return if (current.enemies.any { it.delayedStrikes.isNotEmpty() }) {
            current.copy(enemies = current.enemies.map { if (it.delayedStrikes.isEmpty()) it else it.copy(delayedStrikes = emptyList()) })
        } else current
    }

    /**
     * The preview of a mark of [amount] by [heroId] on [enemy], as if it detonated on the state the plan is in now (the target's Guarda,
     * Chamuscar and frost may still change before the end of the turn; the resolution reads them then). Same function as the detonation.
     */
    fun previewAgainst(
        state: CombatState,
        heroId: HeroId,
        cardType: CardType,
        amount: Int,
        enemy: EnemyCombatState,
        config: RulesetConfig
    ): ComputedHit {
        val mark = newMark(state, heroId, cardType, "", amount, appliesShatter = false, originPhysicalCardId = "preview", config = config)
        return DamageAndEffectsRules.computeDelayedStrikeAgainstEnemy(state, mark, enemy, config)
    }
}
