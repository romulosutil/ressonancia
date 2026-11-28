package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

/** [rules] = the ruleset of the combat being shown. */
internal fun ultimateStatusPt(hero: HeroCombatState, rules: RulesetConfig): String {
    return when {
        hero.ultimateState == UltimateState.READY -> "Supremo pronto · ${hero.ultimateTurnsRemaining} turno(s) para usar. Se expirar, volta a ${rules.ultimateExpiredResetSparks} Centelhas."
        hero.sparks >= rules.sparkMeterMax -> "${hero.sparks}/${rules.sparkMeterMax} Centelhas · Medidor completo. Supremo libera no próximo turno."
        else -> "${hero.sparks}/${rules.sparkMeterMax} Centelhas · Faltam ${(rules.sparkMeterMax - hero.sparks).coerceAtLeast(0)}."
    }
}

/** Summarizes committed outcomes, without simulating damage or repeating shared damage. */
internal fun confirmedClimaxSummaryPt(result: TurnResolutionResult): String? {
    val resonance = result.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().firstOrNull()
    if (resonance != null) {
        val hits = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.isResonance }
        val control = if (resonance.stunned) "Intenção de ${resonance.targetNamePt} cancelada." else ""
        return "Ressonância: ${hits.sumOf { it.hpLost }} em Vida · ${hits.sumOf { it.absorbedByGuard }} na Guarda. $control".trim()
    }
    if (result.events.any { it is CombatDomainEvent.ActionExecuted && it.verb == ActionVerb.ULTIMATE }) {
        return "Supremo executado. Dano, proteção e controle estão no histórico confirmado."
    }
    return null
}
