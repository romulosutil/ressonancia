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

    @Test fun `victory subtitle summarizes resonance, boss, duo and singular turn count`() {
        val base = GameEngine.setupCombat("duo-sub", "a1", 1L, listOf(EnemyKind.ECO_LOBO))
        val target = base.enemies.single()
        val atk = base.rhen.hand.first { it.cardType == CardType.ATTACK }
        val duoTurn = GameEngine.resolveTurn(
            base.copy(enemies = listOf(target.copy(hp = 1, guard = 0))),
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, atk.primaryPhysicalId, ActionTarget.EnemyTarget(target.instanceId))
            )),
            HeroTurnPlan(HeroId.ILSA)
        )
        assertEquals(CombatPhase.VICTORY, duoTurn.nextState.phase)
        assertEquals("A dupla prevaleceu · 1 turno", victorySubtitlePt(duoTurn))
        assertEquals("A dupla prevaleceu · 3 turnos", victorySubtitlePt(duoTurn.copy(turnNumber = 3)))

        val soloSurvivor = duoTurn.copy(nextState = duoTurn.nextState.copy(ilsa = duoTurn.nextState.ilsa.copy(hp = 0)))
        assertEquals("Batalha vencida · 1 turno", victorySubtitlePt(soloSurvivor))

        val kael = GameEngine.setupCombat("boss-sub", "a1", 1L, listOf(EnemyKind.KAEL))
        val kaelTarget = kael.enemies.single()
        val kaelAtk = kael.rhen.hand.first { it.cardType == CardType.ATTACK }
        val kaelVictory = GameEngine.resolveTurn(
            kael.copy(enemies = listOf(kaelTarget.copy(hp = 1, guard = 0))),
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, kaelAtk.primaryPhysicalId, ActionTarget.EnemyTarget(kaelTarget.instanceId))
            )),
            HeroTurnPlan(HeroId.ILSA)
        )
        assertEquals(CombatPhase.VICTORY, kaelVictory.nextState.phase)
        assertEquals("Chefe vencido · 1 turno", victorySubtitlePt(kaelVictory))

        val auroraVictory = kaelVictory.copy(
            nextState = kaelVictory.nextState.copy(enemies = listOf(kaelTarget.copy(kind = EnemyKind.AURORA_PERPETUA, hp = 0)))
        )
        assertEquals("Chefe vencido · 1 turno", victorySubtitlePt(auroraVictory))

        val resReady = ReferenceScenarios.createDoubleResonanceReadyScenario(20261019)
        val resTarget = resReady.enemies.single()
        val resVictory = GameEngine.resolveTurn(
            resReady.copy(enemies = listOf(resTarget.copy(hp = 100, guard = 0))),
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(resTarget.instanceId)))),
            HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(resTarget.instanceId))))
        )
        assertEquals(CombatPhase.VICTORY, resVictory.nextState.phase)
        assertTrue(resVictory.events.any { it is CombatDomainEvent.DoubleResonanceTriggered })
        assertEquals("Ressonância decisiva · 1 turno", victorySubtitlePt(resVictory))
    }
}
