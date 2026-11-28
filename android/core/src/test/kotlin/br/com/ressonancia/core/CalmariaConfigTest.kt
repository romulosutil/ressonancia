package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A1-01: Calmaria's Spark count comes from RulesetConfig.ilsaCalmariaSparks (1 in every shipped ruleset). */
class CalmariaConfigTest {
    private fun afterQuietTurn(config: RulesetConfig): TurnResolutionResult {
        val base = GameEngine.setupCombat("calmaria_cfg", "a", 42L, listOf(EnemyKind.KAEL), config = config)
        val state = base.copy(enemies = listOf(base.enemies.first().copy(currentIntention = EnemyIntention("wait", "Espera"))))
        return GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1", config = config)
    }

    @Test
    fun shippedRulesetsGiveOneSpark() {
        for (config in RulesetCatalogue.supportedRulesets.values) {
            assertEquals(1, config.ilsaCalmariaSparks)
            val r = afterQuietTurn(config)
            assertEquals(config.rulesetVersion, 1, r.nextState.ilsa.sparks)
            assertTrue(r.headlineSummariesPt.contains("Calmaria concedeu +1 Centelha a Ilsa."))
        }
    }

    @Test
    fun aConfiguredValueIsHonouredUpToTheTurnCap() {
        val t2 = RulesetCatalogue.rulesetT2
        val two = afterQuietTurn(t2.copy(ilsaCalmariaSparks = 2))
        assertEquals(2, two.nextState.ilsa.sparks)
        assertTrue(two.headlineSummariesPt.contains("Calmaria concedeu +2 Centelha a Ilsa."))
        // sparkTurnCapPerHero = 2: a third Spark is refused by the cap, not granted.
        assertEquals(2, afterQuietTurn(t2.copy(ilsaCalmariaSparks = 3)).nextState.ilsa.sparks)
        assertEquals(0, afterQuietTurn(t2.copy(ilsaCalmariaSparks = 0)).nextState.ilsa.sparks)
    }
}
