package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

/** One announcement as the next reveal will make it: the intention id, its name on screen (skin included) and whether it is charged. */
data class ForecastStep(
    val intentionId: String,
    val titlePt: String,
    /** An Especial or a golpe carregado of the Quebra em Dupla (Chamado da Matilha, Golpe Pesado, Marco Ancestral). */
    val isCharged: Boolean
)

/** Something the heroes can still do this turn that changes the forecast. */
enum class ForecastCaveat {
    /** The enemy's intention of this turn is cancelled by a control (Congelar, Atordoar): an elite keeps at most 2 of Carga. */
    CONTROL,

    /** Carga removed from the enemy this turn (Supremo of Ilsa, Gaiola de Prismas); [ForecastAlternative.chargeCut] says how much. */
    CHARGE_CUT,

    /** The Lobo Alfa that will call this enemy next turn falls before the reveal: the enemy then follows its own cycle. */
    CALLER_FALLS
}

/** What the next reveal is if [caveat] happens this turn (and nothing else changes). */
data class ForecastAlternative(
    val caveat: ForecastCaveat,
    /** For [ForecastCaveat.CHARGE_CUT], the Carga removed this turn; 0 for the other caveats. */
    val chargeCut: Int,
    val next: ForecastStep,
    val turnsUntilCharged: Int?
)

/**
 * L1-6 "Prenúncio do ciclo" (rodada 2, CG-3): the next step of one enemy, read during the planning of turn T for the reveal of T+1.
 *
 * - [next]: what the reveal of T+1 announces if the enemy is alive then and none of [alternatives] happens.
 * - [turnsUntilCharged]: in how many turns its next charged blow is announced (1 = at T+1), under the same condition; null when its
 *   cycle has none within [EnemyForecast.HORIZON_TURNS] turns (Eco-Lobo, Sentinela outside 5.0-J.5).
 * - [alternatives]: every single event of this turn that changes [next] or [turnsUntilCharged], with the result. Empty = certain (no
 *   hero action can change it). A combination of two of them is not listed; the forecast then is not certain anyway.
 */
data class IntentionForecast(
    val enemyInstanceId: String,
    val next: ForecastStep,
    val turnsUntilCharged: Int?,
    val alternatives: List<ForecastAlternative>
) {
    val isCertain: Boolean get() = alternatives.isEmpty()
    fun alternative(caveat: ForecastCaveat, chargeCut: Int = 0): ForecastAlternative? =
        alternatives.firstOrNull { it.caveat == caveat && it.chargeCut == chargeCut }
}

/**
 * Pure forecast of the enemies' next announcement. It never has a table of its own: it runs, on a copy of the state, the enemy phase of
 * [EnemyRules.resolveEnemyActions] (with the announced blows left out, so no hero is touched) and the reveal of the next turn
 * ([EnemyRules.chargeAndRevealForNewTurn]: +1 Carga, [EnemyRules.revealNextIntention], [DuoBreakRules.announce]), the same code the turn
 * transition runs. It reads no RNG of the state and changes nothing: Kael, whose normal intention is a d6, is left out (CG-3).
 * Values and targets of the next blow are out of scope (they depend on Vida and Fúria at the reveal).
 */
object EnemyForecast {
    /** How far [IntentionForecast.turnsUntilCharged] looks: longer than any cycle (3 steps) plus a full Carga (3). Not a balance number. */
    const val HORIZON_TURNS = 6

    private const val PROBE_LABEL_PT = "Prenúncio"

    /** The forecast of every living enemy of [state] except Kael's profile, in arena order; empty outside planning. */
    fun forecast(state: CombatState, config: RulesetConfig = RulesetCatalogue.configFor(state)): List<IntentionForecast> {
        if (state.phase != CombatPhase.PLANNING) return emptyList()
        val baseline = projectNextTurn(state, config)
        return state.enemies
            .filter { it.isAlive && EnemySkinCatalogue.profileOf(it.kind) != EnemyKind.KAEL }
            .mapNotNull { forecastOf(state, baseline, it, config) }
    }

    /** The forecast of [enemyInstanceId] alone (null for a dead enemy, Kael or outside planning). */
    fun forecastFor(
        state: CombatState,
        enemyInstanceId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): IntentionForecast? = forecast(state, config).firstOrNull { it.enemyInstanceId == enemyInstanceId }

    private fun forecastOf(state: CombatState, baseline: CombatState, enemy: EnemyCombatState, config: RulesetConfig): IntentionForecast? {
        val id = enemy.instanceId
        val next = stepOf(baseline, id) ?: return null
        val until = turnsUntilCharged(baseline, id, config)
        val alternatives = mutableListOf<ForecastAlternative>()

        fun consider(caveat: ForecastCaveat, chargeCut: Int, changed: CombatState) {
            val projected = projectNextTurn(changed, config)
            val altNext = stepOf(projected, id) ?: return
            val altUntil = turnsUntilCharged(projected, id, config)
            if (altNext != next || altUntil != until) alternatives += ForecastAlternative(caveat, chargeCut, altNext, altUntil)
        }

        if (!enemy.isControlledThisTurn && !enemy.currentIntention.isCancelled) {
            val (controlled, applied) = DamageAndEffectsRules.applyControlToEnemy(
                state, id, ignoreResistance = true, controlLabelPt = PROBE_LABEL_PT, eventsOut = mutableListOf(), config = config
            )
            if (applied) consider(ForecastCaveat.CONTROL, 0, controlled)
        }
        for (cut in 1..enemy.charge) {
            val reduced = DamageAndEffectsRules.reduceBossCharge(enemy, cut, PROBE_LABEL_PT, mutableListOf(), config)
            if (reduced != enemy) consider(ForecastCaveat.CHARGE_CUT, cut, state.copy(enemies = state.enemies.map { if (it.instanceId == id) reduced else it }))
        }
        val caller = DuoBreakRules.callerOf(baseline, id)
        if (caller != null) {
            consider(ForecastCaveat.CALLER_FALLS, 0, state.copy(enemies = state.enemies.map { if (it.instanceId == caller) it.copy(hp = 0) else it }))
        }
        return IntentionForecast(id, next, until, alternatives)
    }

    private fun stepOf(state: CombatState, enemyInstanceId: String): ForecastStep? {
        val enemy = state.enemies.firstOrNull { it.instanceId == enemyInstanceId && it.isAlive } ?: return null
        val intention = enemy.currentIntention
        return ForecastStep(
            intentionId = intention.intentionId,
            titlePt = intention.titlePt,
            isCharged = intention.isSpecial || DuoBreakRules.progress(state, enemyInstanceId) != null
        )
    }

    /** [projected] is already turn T+1: 1 if its announcement is charged, else the first later turn whose is, within the horizon. */
    private fun turnsUntilCharged(projected: CombatState, enemyInstanceId: String, config: RulesetConfig): Int? {
        var current = projected
        for (turns in 1..HORIZON_TURNS) {
            val step = stepOf(current, enemyInstanceId) ?: return null
            if (step.isCharged) return turns
            if (turns < HORIZON_TURNS) current = projectNextTurn(current, config)
        }
        return null
    }

    /**
     * The state of the next reveal if nobody else touches the enemies: the enemy phase of [state] with every announced blow left out
     * (Guarda, Uivo, Carga and the end of an Especial still happen; heroes are not hit, so nobody falls and no reaction fires), the turn
     * advanced like the transition does (number + 1, Initiative to the partner) and the reveal of the new turn. Throwaway events.
     */
    private fun projectNextTurn(state: CombatState, config: RulesetConfig): CombatState {
        val scratch = mutableListOf<CombatDomainEvent>()
        val quiet = state.copy(enemies = state.enemies.map {
            if (it.currentIntention.damageComponents.isEmpty()) it
            else it.copy(currentIntention = it.currentIntention.copy(damageComponents = emptyList()))
        })
        val acted = EnemyRules.resolveEnemyActions(quiet, scratch, config)
        val advanced = acted.copy(turnNumber = acted.turnNumber + 1, initiative = acted.initiative.partner())
        return EnemyRules.chargeAndRevealForNewTurn(advanced, nextTurnIsOverload = false, eventsOut = scratch, config = config)
    }
}
