package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** FE-5 (1): o corte do Especial sai do core, a partir do catálogo; a UI só formata. */
class SpecialMitigationPctTest {
    private fun enemy(config: RulesetConfig, special: Boolean, points: Int): EnemyCombatState {
        val base = GameEngine.setupCombat("mitigation", "a", 7L, listOf(EnemyKind.SENTINELA_ANCESTRAL), config = config).enemies.single()
        return base.copy(currentIntention = base.currentIntention.copy(isSpecial = special), specialMitigationPoints = points)
    }

    @Test fun cutIsPointsTimesPercentCappedByTheCatalogue() {
        for (config in listOf(RulesetCatalogue.defaultRuleset, RulesetCatalogue.rulesetJ4, RulesetCatalogue.rulesetJ5)) {
            for (points in 0..config.specialMitigationMaxPoints + 2) {
                val expected = minOf(config.specialMitigationMaxPoints, points) * config.specialMitigationPctPerChargeRemoved
                assertEquals("${config.rulesetVersion} com $points pontos", expected, EnemyRules.specialMitigationPct(enemy(config, true, points), config))
            }
            assertEquals(config.specialMitigationMaxPoints * config.specialMitigationPctPerChargeRemoved, EnemyRules.maxSpecialMitigationPct(config))
        }
    }

    @Test fun noCutOutsideAnAnnouncedSpecial() {
        val config = RulesetCatalogue.rulesetJ5
        assertEquals(0, EnemyRules.specialMitigationPct(enemy(config, special = false, points = 2), config))
        assertEquals(0, EnemyRules.specialMitigationPct(enemy(config, special = true, points = -1), config))
    }

    /**
     * R-1: the reduction the engine applies when the Especial resolves is [EnemyRules.specialMitigationPct] (0, 1 and 2 points, no
     * Postura, no Guarda): receivedDamage = rawDamage × (100 − corte) / 100.
     */
    @Test fun resolvedEspecialAppliesExactlyTheCoreCut() {
        val config = RulesetCatalogue.rulesetJ4
        val opening = (0..4).map { charge ->
            GameEngine.setupCombat("mitigation_res", "a", 11L, listOf(EnemyKind.SENTINELA_ANCESTRAL), bossOpeningCharge = charge, config = config)
        }.firstOrNull { it.enemies.single().currentIntention.isSpecial }
        requireNotNull(opening) { "A Sentinela Ancestral precisa anunciar o Especial com alguma Carga inicial" }
        val received = mutableMapOf<Int, Int>()
        for (points in 0..config.specialMitigationMaxPoints) {
            val boss = opening.enemies.single().copy(specialMitigationPoints = points)
            val start = opening.copy(enemies = listOf(boss))
                .updateHero(HeroId.RHEN) { it.copy(guard = 0) }.updateHero(HeroId.ILSA) { it.copy(guard = 0) }
            val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "mitigation_$points", config = config)
            val hits = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.sourceEnemyId == boss.instanceId }
            assertTrue("O Especial precisa acertar alguém", hits.isNotEmpty())
            val cut = EnemyRules.specialMitigationPct(boss, config)
            assertEquals(minOf(config.specialMitigationMaxPoints, points) * config.specialMitigationPctPerChargeRemoved, cut)
            for (hit in hits) {
                val expected = DamageAndEffectsRules.computeHitNumbers(baseDamage = hit.rawDamage, defenderReductionPctSum = cut, config = config).receivedDamage
                assertEquals("$points pontos", expected, hit.receivedDamage)
            }
            received[points] = hits.sumOf { it.receivedDamage }
        }
        assertTrue("O corte reduz o golpe: $received", received.getValue(config.specialMitigationMaxPoints) < received.getValue(0))
    }

    /** The Quebra em Dupla gives the Especial the full cut: the number the J.5 replay prints ("-40%"). */
    @Test fun brokenSpecialInJ5IsFortyPercent() {
        val config = RulesetCatalogue.rulesetJ5
        assertEquals(40, EnemyRules.specialMitigationPct(enemy(config, true, config.specialMitigationMaxPoints), config))
        assertEquals(40, EnemyRules.maxSpecialMitigationPct(config))
    }
}
