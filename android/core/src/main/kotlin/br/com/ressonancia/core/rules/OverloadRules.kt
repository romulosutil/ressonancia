package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.OverloadRule
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.core.model.HeroId

/**
 * Sobrecarga (W-1, cartas-mundos §2.2 and §4.4, B4.5): the public Rede meter of an era with [RulesetConfig.overload]. Everything here reads
 * the state of the fight ([CombatState.gridMeter], [CombatState.overloadThisTurn], [CombatState.overloadAttackBonusSpentBy]) and the rule
 * of the config, so the preview, the bot (which simulates through the engine) and the resolution see the same numbers. No card reads the
 * Rede. Without the rule every function is the identity and nothing is written to the state.
 */
object OverloadRules {
    /** The rule acting in this fight, or null (no era rule, or a variant that never overloads). */
    fun ruleOf(config: RulesetConfig): OverloadRule? = config.overload?.takeIf { it.enabled }

    /** Rede at the start of a fight: 0 with the rule, null without it (the state of every fight without an era rule stays unchanged). */
    fun initialMeter(config: RulesetConfig): Int? = if (ruleOf(config) != null) 0 else null

    /** The Sobrecarga % the hit of an Attack card of [heroId] gets now: only the first Attack card of each hero in a Sobrecarga turn. */
    fun attackBonusPct(state: CombatState, heroId: HeroId?, isAttackCard: Boolean, config: RulesetConfig): Int {
        val rule = ruleOf(config) ?: return 0
        if (!state.overloadThisTurn || !isAttackCard || heroId == null) return 0
        return if (heroId in state.overloadAttackBonusSpentBy) 0 else rule.attackBonusPct
    }

    /**
     * After an Attack card of [heroId] resolved (every hit of the card had the bonus): its first Attack card of this Sobrecarga turn is
     * spent. Outside Sobrecarga the state is returned unchanged.
     */
    fun afterAttackCard(state: CombatState, heroId: HeroId, config: RulesetConfig): CombatState {
        if (ruleOf(config) == null || !state.overloadThisTurn || heroId in state.overloadAttackBonusSpentBy) return state
        return state.copy(overloadAttackBonusSpentBy = state.overloadAttackBonusSpentBy + heroId)
    }

    /** The Guarda a hero receives from a gain of [amount]: `g − ⌊g / divisor⌋` in a Sobrecarga turn, [amount] otherwise. */
    fun guardAfterOverload(state: CombatState, amount: Int, config: RulesetConfig): Int {
        val rule = ruleOf(config) ?: return amount
        if (!state.overloadThisTurn || amount <= 0) return amount
        return amount - amount / rule.guardLossDivisor
    }

    /** The rise `s` of the Rede at the end of this turn: [OverloadRule.risePerTurn], or the largest Fase 2 twist of a living enemy. */
    fun riseFor(state: CombatState, rule: OverloadRule): Int =
        state.enemies.filter { it.isAlive && it.isPhase2 }.mapNotNull { rule.phase2RiseByKind[it.kind] }.maxOrNull() ?: rule.risePerTurn

    /**
     * Step 7 (a), before the +1 Carga of the bosses and the reveal of the next intentions: an ordinary turn ends with
     * `Rede = min(threshold, Rede + s)`, a Sobrecarga turn with `Rede = s − 1`. Then the next turn is a Sobrecarga turn when it starts with
     * Rede ≥ threshold, and nobody has spent the bonus of that turn yet. Emits [CombatDomainEvent.GridMeterRose] or
     * [CombatDomainEvent.GridMeterReset] (part of the confirmed turn: a repeated or reloaded turn never emits again).
     */
    fun advanceMeter(state: CombatState, eventsOut: MutableList<CombatDomainEvent>, config: RulesetConfig): CombatState {
        val rule = ruleOf(config) ?: return state
        val threshold = rule.threshold ?: return state
        val old = state.gridMeter ?: 0
        val rise = riseFor(state, rule)
        val new = if (state.overloadThisTurn) rise - 1 else minOf(threshold, old + rise)
        if (state.overloadThisTurn) {
            eventsOut.add(CombatDomainEvent.GridMeterReset(oldValue = old, newValue = new))
        } else if (new != old) {
            eventsOut.add(CombatDomainEvent.GridMeterRose(oldValue = old, newValue = new, threshold = threshold))
        }
        return state.copy(gridMeter = new, overloadThisTurn = new >= threshold, overloadAttackBonusSpentBy = emptyList())
    }

    /**
     * Step 7 (c): the twist of [enemy]'s kind on the Guarda intention just revealed for a Sobrecarga turn ([CombatState.overloadThisTurn]
     * of the state after [advanceMeter]). The extra Guarda is part of the announced intention; any other turn keeps the intention as is.
     */
    fun withIntentionTwist(enemy: EnemyCombatState, nextTurnIsOverload: Boolean, config: RulesetConfig): EnemyCombatState {
        val rule = ruleOf(config) ?: return enemy
        if (!nextTurnIsOverload || !enemy.isAlive) return enemy
        val bonus = rule.overloadIntentGuardBonusByKind[enemy.kind] ?: return enemy
        val intention = enemy.currentIntention
        if (intention.guardGain <= 0 || intention.isCancelled) return enemy
        return enemy.copy(currentIntention = intention.copy(guardGain = intention.guardGain + bonus))
    }

    /** Step 1 of a turn that starts in Sobrecarga: [CombatDomainEvent.OverloadStarted], once per such turn. */
    fun announceStart(state: CombatState, eventsOut: MutableList<CombatDomainEvent>, config: RulesetConfig) {
        val rule = ruleOf(config) ?: return
        if (state.overloadThisTurn) {
            eventsOut.add(
                CombatDomainEvent.OverloadStarted(
                    turnNumber = state.turnNumber,
                    attackBonusPct = rule.attackBonusPct,
                    guardLossDivisor = rule.guardLossDivisor
                )
            )
        }
    }
}
