package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** A2-01: the Taverna consequence text must quote the Vida the combat really starts with, per ruleset. */
class TavernaConsequenceTextTest {
    private fun consequence(config: br.com.ressonancia.core.content.RulesetConfig, optionId: String): String {
        val adv = AdventureEngine.createNewAdventure("tx", "tx", 3L, GameMode.SOLO_BOT, HeroId.ILSA, config)
        return AdventureEngine.currentValidatedScene(adv, config).options.single { it.optionId == optionId }.mechanicalConsequencePt
    }

    @Test
    fun consequenceTextMatchesTheCombatHpOfEverySupportedRuleset() {
        for (config in RulesetCatalogue.supportedRulesets.values) {
            val v = consequence(config, "opt_rota_vila")
            val r = consequence(config, "opt_rota_rastros")
            assertEquals(config.rulesetVersion, "Define rota=vila · Encontro contra 2 Eco-Lobos (${config.ecoLoboMaxHp} de Vida cada).", v)
            assertEquals(config.rulesetVersion, "Define rota=rastros · Encontro contra Sentinela de Lasca (${config.sentinelaMaxHp} de Vida) + Eco-Lobo (${config.ecoLoboMaxHp} de Vida), nessa ordem.", r)
            for ((route, kinds) in mapOf("vila" to listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), "rastros" to listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO))) {
                val adv = AdventureEngine.createNewAdventure("tx", "tx", 3L, GameMode.SOLO_BOT, HeroId.ILSA, config)
                val combat = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config).activeCombat!!
                assertEquals(kinds, combat.enemies.map { it.kind })
                for (e in combat.enemies) assertEquals("${config.rulesetVersion} $route ${e.kind}", when (e.kind) {
                    EnemyKind.ECO_LOBO -> config.ecoLoboMaxHp
                    EnemyKind.SENTINELA_LASCA -> config.sentinelaMaxHp
                    else -> error("inimigo inesperado")
                }, e.maxHp)
            }
        }
    }

    @Test
    fun t1TextStaysByteIdenticalToTheShippedLiteral() {
        val t1 = RulesetCatalogue.rulesetT1
        assertEquals("Define rota=vila · Encontro contra 2 Eco-Lobos (35 de Vida cada).", consequence(t1, "opt_rota_vila"))
        assertEquals("Define rota=rastros · Encontro contra Sentinela de Lasca (45 de Vida) + Eco-Lobo (35 de Vida), nessa ordem.", consequence(t1, "opt_rota_rastros"))
        val t2 = RulesetCatalogue.rulesetT2
        assertEquals("Define rota=vila · Encontro contra 2 Eco-Lobos (55 de Vida cada).", consequence(t2, "opt_rota_vila"))
        assertEquals("Define rota=rastros · Encontro contra Sentinela de Lasca (70 de Vida) + Eco-Lobo (55 de Vida), nessa ordem.", consequence(t2, "opt_rota_rastros"))
    }
}
