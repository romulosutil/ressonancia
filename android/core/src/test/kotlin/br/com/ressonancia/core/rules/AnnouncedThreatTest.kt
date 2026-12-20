package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * L1-2 / DS-1 (rodada 2): [PlanOutcomeRules.announcedThreatOn] is the sum of the blows the engine announced, as announced: it equals the
 * raw damage the resolution then deals to each hero (no Guarda, Postura or mitigation in play), skips a cancelled intention and follows
 * the engine's own redirection (Provocar, Caído).
 */
class AnnouncedThreatTest {

    private fun fight(config: RulesetConfig, enemies: List<EnemyKind>, charge: Int = 0): CombatState {
        val mods = JourneyBalance.modifiersFor(1, emptyList(), 5000, 4000, eraId = EraCatalogue.PRESENTE)
        val base = GameEngine.setupCombat("threat", "a1", 9L, enemies, bossOpeningCharge = charge,
            config = JourneyBalance.deriveConfig(config, mods)).copy(modifiers = mods)
        return base.copy(
            rhen = base.rhen.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
    }

    @Test
    fun threatEqualsTheRawBlowsOfTheResolutionFor12Turns() {
        val fights = listOf(
            fight(RulesetCatalogue.rulesetJ4, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)),
            fight(RulesetCatalogue.rulesetJ4, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)),
            fight(RulesetCatalogue.rulesetJ4, listOf(EnemyKind.SENTINELA_ANCESTRAL), charge = 1),
            fight(RulesetCatalogue.rulesetJ4, listOf(EnemyKind.KAEL), charge = 1),
            fight(RulesetCatalogue.rulesetJ5, listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)),
            fight(RulesetCatalogue.rulesetJ5, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO))
        )
        var blows = 0
        for (start in fights) {
            var s = start
            repeat(12) { t ->
                val threat = HeroId.entries.associateWith { PlanOutcomeRules.announcedThreatOn(s, it) }
                val r = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "threat_$t", setOf(HeroId.RHEN, HeroId.ILSA))
                val hits = r.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
                for (h in HeroId.entries) {
                    assertEquals("${s.enemies.map { it.kind }} T${s.turnNumber} ${h.name}", hits.filter { it.targetHeroId == h }.sumOf { it.rawDamage }, threat.getValue(h).total)
                    assertEquals(hits.filter { it.targetHeroId == h }.map { it.sourceEnemyId }.distinct().size, threat.getValue(h).enemyCount)
                }
                blows += hits.size
                s = r.nextState
            }
        }
        assertTrue("golpes comparados: $blows", blows >= 100)
    }

    @Test
    fun cancelledIntentionsProvokeAndFallenHeroes() {
        val s = fight(RulesetCatalogue.rulesetJ4, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
        val total = HeroId.entries.sumOf { PlanOutcomeRules.announcedThreatOn(s, it).total }
        assertEquals(s.enemies.flatMap { it.currentIntention.damageComponents }.sumOf { it.basePlusFuriaDamage }, total)

        val first = s.enemies.first { it.currentIntention.damageComponents.isNotEmpty() }
        val (controlled, applied) = DamageAndEffectsRules.applyControlToEnemy(s, first.instanceId, true, "Congelar", mutableListOf())
        assertTrue(applied)
        assertEquals(total - first.currentIntention.damageComponents.sumOf { it.basePlusFuriaDamage },
            HeroId.entries.sumOf { PlanOutcomeRules.announcedThreatOn(controlled, it).total })
        assertTrue(HeroId.entries.all { h -> PlanOutcomeRules.announcedThreatOn(controlled, h).sources.none { it.enemyInstanceId == first.instanceId } })

        val provoking = s.updateHero(HeroId.RHEN) { it.copy(hasProvoke = true) }
        assertEquals(total, PlanOutcomeRules.announcedThreatOn(provoking, HeroId.RHEN).total)
        assertEquals(0, PlanOutcomeRules.announcedThreatOn(provoking, HeroId.ILSA).total)

        val ilsaDown = s.updateHero(HeroId.ILSA) { it.copy(hp = 0) }
        assertEquals(total, PlanOutcomeRules.announcedThreatOn(ilsaDown, HeroId.RHEN).total)
        assertEquals(0, PlanOutcomeRules.announcedThreatOn(ilsaDown, HeroId.ILSA).total)
    }
}
