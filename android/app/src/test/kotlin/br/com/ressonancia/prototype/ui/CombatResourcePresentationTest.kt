package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Test

class CombatResourcePresentationTest {
    @Test fun `full meter explains next turn without promising immediately available ultimate`() {
        val hero = GameEngine.setupCombat("resource", "attempt", 1, listOf(EnemyKind.KAEL)).rhen
            .copy(sparks = RulesetCatalogue.defaultRuleset.sparkMeterMax, ultimateState = UltimateState.INACTIVE)
        assertTrue(ultimateStatusPt(hero, RulesetCatalogue.defaultRuleset).contains("próximo turno"))
        assertFalse(ultimateStatusPt(hero, RulesetCatalogue.defaultRuleset).contains("Supremo pronto"))
        assertTrue(ultimateStatusPt(hero.copy(ultimateState = UltimateState.READY, ultimateTurnsRemaining = 1), RulesetCatalogue.defaultRuleset).contains("1 turno"))
    }

    @Test fun `resonance outcome uses effective shared damage once and confirmed control`() {
        val start = ReferenceScenarios.createDoubleResonanceReadyScenario(20261019)
        val target = start.enemies.single().instanceId
        fun plan(hero: HeroId) = HeroTurnPlan(hero, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE,
            target = ActionTarget.EnemyTarget(target))))
        val result = GameEngine.resolveTurn(start, plan(HeroId.RHEN), plan(HeroId.ILSA))
        val summary = confirmedClimaxSummaryPt(result)!!
        val effective = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.isResonance }.sumOf { it.hpLost }
        assertTrue(summary.contains("$effective em Vida"))
        assertTrue(summary.contains("cancelada"))
        assertEquals(summary, confirmedClimaxSummaryPt(result))
    }
}
