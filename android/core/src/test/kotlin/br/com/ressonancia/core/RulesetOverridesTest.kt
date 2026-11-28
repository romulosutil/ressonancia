package br.com.ressonancia.core

import br.com.ressonancia.core.content.*
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A1-02: cards and Supremos come from the ruleset (cardDefinition/ultimateDefinition with config). A synthetic config that
 * overrides one card and Ilsa's Supremo changes only those results; T.1/T.2 read exactly the same tables as always.
 */
class RulesetOverridesTest {
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2

    private val impactoOverride = RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, t2).let { def ->
        def.copy(ranks = def.ranks + (CardRank.BRONZE to def.spec(CardRank.BRONZE).copy(
            baseDamage = 20, effectTextPt = "Cause 20 de dano a um inimigo."
        )))
    }
    private val synthetic = t2.copy(
        cardOverrides = mapOf(CardAbilityId.IMPACTO_ALVORECER to impactoOverride),
        ilsaUltimateDamage = 45, ilsaUltimateBossChargeReduction = 1, ilsaUltimateGuardGain = 10
    )

    @Test fun shippedRulesetsReadTheSameBaseTablesWithNoOverrides() {
        assertTrue(t1.cardOverrides.isEmpty() && t2.cardOverrides.isEmpty())
        assertTrue(t1.ultimateOverrides.isEmpty() && t2.ultimateOverrides.isEmpty())
        assertSame(RulesetCatalogue.cardsFor(t1), RulesetCatalogue.cardsFor(t2))
        for (id in CardAbilityId.entries) assertSame(RulesetCatalogue.cardDefinition(id, t1), RulesetCatalogue.cardDefinition(id, t2))
        // Rhen's Supremo reads rhenUltimateDamage (60 in T.1 and T.2); Ilsa's literals now live in the config with the same values.
        assertEquals(RulesetCatalogue.ultimatesFor(t1), RulesetCatalogue.ultimatesFor(t2))
        val ilsa = RulesetCatalogue.ultimateDefinition(HeroId.ILSA, t2)
        assertEquals(Triple(30, 2, 15), Triple(ilsa.baseDamage, ilsa.bossChargeReduction, ilsa.allHeroesGuardGain))
        assertEquals("Cause 30 de dano a todos os inimigos. Reduza em 2 a Carga de cada chefe ou elite e conceda 15 de Guarda aos dois heróis.", ilsa.effectTextPt)
        assertEquals("Remova a Guarda de um inimigo antes do golpe. Cause 60 de dano.", RulesetCatalogue.ultimateDefinition(HeroId.RHEN, t2).effectTextPt)
    }

    @Test fun keywordTextsFollowTheRulesetNumbers() {
        val k = RulesetCatalogue.keywordExplanationsPt(t2.copy(scorchPctPerStack = 15, shatterBonusPct = 70))
        assertTrue(k.getValue("Chamuscar").contains("15% mais dano por acúmulo"))
        assertTrue(k.getValue("Estilhaçar").contains("70% mais dano"))
        assertTrue(RulesetCatalogue.keywordExplanationsPt(t2).getValue("Chamuscar").contains("10% mais dano por acúmulo"))
        assertTrue(RulesetCatalogue.keywordExplanationsPt(t2).getValue("Estilhaçar").contains("50% mais dano"))
    }

    @Test fun overrideChangesOnlyTheOverriddenCardAndSupremo() {
        assertEquals(20, RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, synthetic).spec(CardRank.BRONZE).baseDamage)
        assertEquals(12, RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, t2).spec(CardRank.BRONZE).baseDamage)
        for (id in CardAbilityId.entries.filter { it != CardAbilityId.IMPACTO_ALVORECER })
            assertSame(RulesetCatalogue.cardDefinition(id, t2), RulesetCatalogue.cardDefinition(id, synthetic))
        assertEquals(RulesetCatalogue.ultimateDefinition(HeroId.RHEN, t2), RulesetCatalogue.ultimateDefinition(HeroId.RHEN, synthetic))
        val ilsa = RulesetCatalogue.ultimateDefinition(HeroId.ILSA, synthetic)
        assertEquals(Triple(45, 1, 10), Triple(ilsa.baseDamage, ilsa.bossChargeReduction, ilsa.allHeroesGuardGain))
        assertTrue(ilsa.effectTextPt.contains("45 de dano") && ilsa.effectTextPt.contains("Reduza em 1") && ilsa.effectTextPt.contains("10 de Guarda"))
        // Physical decks (IDs and owners) depend only on which cards exist, so the override doesn't touch them.
        for (hero in HeroId.entries) assertEquals(RulesetCatalogue.buildInitialDeckFor(hero, t2), RulesetCatalogue.buildInitialDeckFor(hero, synthetic))
    }

    @Test fun overrideMustDescribeItsOwnKey() {
        assertThrows(IllegalArgumentException::class.java) {
            t2.copy(cardOverrides = mapOf(CardAbilityId.CORTE_SOLAR to impactoOverride))
        }
        assertThrows(IllegalArgumentException::class.java) {
            t2.copy(ultimateOverrides = mapOf(HeroId.RHEN to RulesetCatalogue.ultimateDefinition(HeroId.ILSA, t2)))
        }
    }

    private fun impactoTurn(config: RulesetConfig, expectedPreview: Int): TurnResolutionResult {
        val base = GameEngine.setupCombat("ovr", "a", 20261023L, listOf(EnemyKind.KAEL), isReferenceScenario = true, config = config)
        val card = PhysicalCard("impact-physical", HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK)
        val state = base.copy(
            rhen = base.rhen.copy(hand = listOf(HandStack(card.abilityId, card.cardType, CardRank.BRONZE, listOf(card))), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, "impact-physical", ActionTarget.EnemyTarget(state.enemies.first().instanceId))))
        assertEquals(expectedPreview, GameEngine.preview(state, plan, config).actionPreviews.first().predictedDamage)
        return GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "r", config = config)
    }

    private fun supremoTurn(config: RulesetConfig): TurnResolutionResult {
        val base = GameEngine.setupCombat("ovr-u", "a", 77L, listOf(EnemyKind.KAEL), config = config)
        val state = base.copy(ilsa = base.ilsa.copy(ultimateState = UltimateState.READY, sparks = config.sparkMeterMax),
            enemies = listOf(base.enemies.first().copy(charge = 2)))
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE)))
        return GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), plan, "u", config = config)
    }

    private fun hits(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().map { it.hpLost }

    @Test fun overriddenCardChangesOnlyItsDamageInTheEngineAndPreview() {
        val normal = impactoTurn(t2, expectedPreview = 12)
        val changed = impactoTurn(synthetic, expectedPreview = 20)
        assertEquals(12, hits(normal).first())
        assertEquals(20, hits(changed).first())
        // Same seed and intentions: the enemy side of the turn is untouched.
        assertEquals(normal.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>(),
            changed.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>())
    }

    @Test fun overriddenIlsaSupremoChangesDamageChargeAndGuardOnly() {
        val normal = supremoTurn(t2)
        val changed = supremoTurn(synthetic)
        assertEquals(30, hits(normal).first())
        assertEquals(45, hits(changed).first())
        assertEquals(15, normal.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().maxOf { it.amount })
        assertEquals(10, changed.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().maxOf { it.amount })
        val chargeNormal = normal.events.filterIsInstance<CombatDomainEvent.BossChargeChanged>().first()
        val chargeChanged = changed.events.filterIsInstance<CombatDomainEvent.BossChargeChanged>().first()
        assertEquals(0, chargeNormal.newCharge)
        assertEquals(1, chargeChanged.newCharge)
    }
}
