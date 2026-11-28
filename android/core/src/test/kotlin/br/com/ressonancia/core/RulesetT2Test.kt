package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.*
import org.junit.Test

/** 5.0-T.2 (PT3 "pacote A") is the default for new adventures; 5.0-T.1 keeps playing unchanged where it was recorded. */
class RulesetT2Test {
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2

    private fun enemyDamageNumbers(c: RulesetConfig) = listOf(
        c.ecoLoboBiteDamage, c.ecoLoboHowlBuff, c.sentinelaStrikeDamage, c.furiaDamagePerTurn,
        c.kaelJudgmentPrimaryDamage, c.kaelJudgmentPrimaryDamagePhase2, c.kaelJudgmentSecondaryDamage,
        c.kaelJudgmentSecondaryDamagePhase2, c.kaelBladeDamage, c.kaelBladeDamagePhase2, c.kaelSweepDamage,
        c.kaelSweepDamagePhase2, c.kaelWallDamagePhase2, c.kaelColdEmberDamage, c.kaelColdEmberDamagePhase2,
        c.kaelDoubleChargeDamage, c.kaelDoubleChargeDamagePhase2)

    @Test fun t2IsTheNewAdventureDefaultWithExactlyThePt3PackageANumbers() {
        assertSame(t2, RulesetCatalogue.defaultRuleset)
        assertEquals("5.0-T.2", t2.rulesetVersion)
        assertEquals("0.2.0", t2.contentVersion)
        assertEquals(listOf(55, 70, 100), listOf(t2.ecoLoboMaxHp, t2.sentinelaMaxHp, t2.resonanceFixedDamage))
        assertEquals(listOf(12, 5, 12, 6, 27, 32, 12, 17, 18, 23, 11, 15, 6, 9, 14, 8, 12), enemyDamageNumbers(t2))
        // Every enemy/Kael damage number is the T.1 one x1.5 rounded half-up, as the PT3 harness measured.
        assertEquals(enemyDamageNumbers(t1).map { Math.round(it * 1.5).toInt() }, enemyDamageNumbers(t2))
        // Nothing else moved: heroes, Kael HP/phase, guards, cards, Supremos.
        assertEquals(t1.copy(rulesetVersion = "5.0-T.2", ecoLoboMaxHp = 55, sentinelaMaxHp = 70, resonanceFixedDamage = 100,
            furiaDamagePerTurn = 6, ecoLoboBiteDamage = 12, ecoLoboHowlBuff = 5, sentinelaStrikeDamage = 12,
            kaelJudgmentPrimaryDamage = 27, kaelJudgmentPrimaryDamagePhase2 = 32, kaelJudgmentSecondaryDamage = 12,
            kaelJudgmentSecondaryDamagePhase2 = 17, kaelBladeDamage = 18, kaelBladeDamagePhase2 = 23, kaelSweepDamage = 11,
            kaelSweepDamagePhase2 = 15, kaelWallDamagePhase2 = 6, kaelColdEmberDamage = 9, kaelColdEmberDamagePhase2 = 14,
            kaelDoubleChargeDamage = 8, kaelDoubleChargeDamagePhase2 = 12), t2)
        assertEquals(listOf(80, 60, 540, 270, 10, 15, 20, 60), listOf(t2.rhenMaxHp, t2.ilsaMaxHp, t2.kaelMaxHp,
            t2.kaelPhase2ThresholdHp, t2.sentinelaGuardGain, t2.kaelWallGuard, t2.kaelWallGuardPhase2, t2.rhenUltimateDamage))

        val adventure = AdventureEngine.createNewAdventure("new", "s", 3L, GameMode.SOLO_BOT)
        assertEquals("5.0-T.2", adventure.rulesetVersion)
        val combat = AdventureEngine.commitChoice(adventure, "opt_rota_rastros", "route").activeCombat!!
        assertEquals("5.0-T.2", combat.rulesetVersion)
        assertEquals(listOf(70, 55), combat.enemies.map { it.maxHp })
    }

    @Test fun t1StaysFrozenAndTheRegistryOnlyKnowsSupportedRulesets() {
        assertEquals(RulesetConfig(rulesetVersion = "5.0-T.1", contentVersion = "0.2.0",
            rhenAttackAbility = CardAbilityId.IMPACTO_ALVORECER), t1)
        assertEquals(listOf(35, 45, 50, 4), listOf(t1.ecoLoboMaxHp, t1.sentinelaMaxHp, t1.resonanceFixedDamage, t1.furiaDamagePerTurn))
        assertEquals(setOf("5.0-T.1", "5.0-T.2", "5.0-J.1", "5.0-J.2", "5.0-J.4"), RulesetCatalogue.supportedRulesets.keys)
        assertSame(t1, RulesetCatalogue.rulesetFor("5.0-T.1", "0.2.0"))
        assertSame(t2, RulesetCatalogue.rulesetFor("5.0-T.2"))
        assertNull(RulesetCatalogue.rulesetFor("5.0-B.3"))
        assertFalse(RulesetCatalogue.isSupported("5.0-T.1", "0.1.0"))
        assertFalse(RulesetCatalogue.isSupported("5.0-T.9", "0.2.0"))
        // Release order comes from the registry, not from parsing the names.
        assertTrue(RulesetCatalogue.compareRulesetVersions("5.0-T.1", "5.0-T.2")!! < 0)
        assertTrue(RulesetCatalogue.compareRulesetVersions("5.0-T.2", "5.0-T.1")!! > 0)
        assertEquals(0, RulesetCatalogue.compareRulesetVersions("5.0-T.2", "5.0-T.2"))
        assertNull(RulesetCatalogue.compareRulesetVersions("5.0-T.9", "5.0-T.1"))
    }

    @Test fun anExistingT1AdventureKeepsT1NumbersInItsNextCombats() {
        for ((config, wolfHp, sentinelHp, bite) in listOf(Case(t1, 35, 45, 8), Case(t2, 55, 70, 12))) {
            val start = AdventureEngine.createNewAdventure("adv", "s", 11L, GameMode.SOLO_BOT, HeroId.RHEN, config)
            // No config from here on: every step resolves the adventure's own version.
            val vila = AdventureEngine.commitChoice(start, "opt_rota_vila", "route").activeCombat!!
            assertEquals(config.rulesetVersion, vila.rulesetVersion)
            assertEquals(listOf(wolfHp, wolfHp), vila.enemies.map { it.maxHp })
            assertEquals(listOf(bite, bite), vila.enemies.map { it.currentIntention.damageComponents.single().basePlusFuriaDamage })
            val rastros = AdventureEngine.commitChoice(start, "opt_rota_rastros", "route").activeCombat!!
            assertEquals(listOf(sentinelHp, wolfHp), rastros.enemies.map { it.maxHp })
            val retried = AdventureEngine.retryCurrentCombatWithFullHp(
                AdventureEngine.commitChoice(start, "opt_rota_vila", "route"), "retry").activeCombat!!
            assertEquals(config.rulesetVersion, retried.rulesetVersion)
            assertEquals(listOf(wolfHp, wolfHp), retried.enemies.map { it.maxHp })
        }
    }

    @Test fun previewBotAndResolutionReadTheCombatsOwnRuleset() {
        for (config in listOf(t1, t2)) {
            val s = GameEngine.setupCombat("same", "a", 72L, listOf(EnemyKind.ECO_LOBO), config = config)
            val rhen = BotPlanner.plan(s, HeroId.RHEN)
            val ilsa = BotPlanner.plan(s, HeroId.ILSA)
            assertEquals(BotPlanner.plan(s, HeroId.RHEN, config = config), rhen)
            assertEquals(GameEngine.preview(s, rhen, config), GameEngine.preview(s, rhen))
            assertEquals(GameEngine.resolveTurn(s, rhen, ilsa, "r", config = config), GameEngine.resolveTurn(s, rhen, ilsa, "r"))
        }
    }

    @Test fun t2PreviewMatchesResolutionAndEnemiesHitWithTheScaledNumbers() {
        val s = GameEngine.setupCombat("t2", "a", 72L, listOf(EnemyKind.ECO_LOBO))
        val wolf = s.enemies.single()
        assertEquals(12, wolf.currentIntention.damageComponents.single().basePlusFuriaDamage)
        val attack = s.rhen.hand.first { it.cardType == CardType.ATTACK }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(wolf.instanceId)),
            PlannedAction.pass(), PlannedAction.pass()))
        val predicted = GameEngine.preview(s, plan).actionPreviews.first { it.slotLabel == "1" }.predictedDamage
        val result = GameEngine.resolveTurn(s, plan, HeroTurnPlan(HeroId.ILSA), "t2")
        val dealt = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().first { it.sourceHeroId == HeroId.RHEN }
        assertEquals(predicted, dealt.rawDamage)
        val bite = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().single()
        assertEquals(12, bite.rawDamage)
    }

    @Test fun resonanceResolvesWithTheRecordedRulesetAndTextsQuoteIt() {
        for ((config, fixed) in listOf(t1 to 50, t2 to 100)) {
            val state = ReferenceScenarios.createDoubleResonanceReadyScenario(config = config)
            assertEquals(listOf(config.kaelJudgmentPrimaryDamage, config.kaelJudgmentSecondaryDamage),
                state.enemies.single().currentIntention.damageComponents.map { it.basePlusFuriaDamage })
            fun plan(hero: HeroId) = HeroTurnPlan(hero, paidActions = listOf(
                PlannedAction(ActionVerb.ULTIMATE, target = ActionTarget.EnemyTarget(state.enemies.single().instanceId))))
            val result = GameEngine.resolveTurn(state, plan(HeroId.RHEN), plan(HeroId.ILSA), "res")
            assertEquals(fixed, result.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().single().fixedDamage)
            assertTrue(ContextualHelpTopic.SLOT_U.tacticalTipPt(RulesetCatalogue.configFor(state)).contains("+$fixed de dano fixo"))
        }
    }

    private data class Case(val config: RulesetConfig, val wolfHp: Int, val sentinelHp: Int, val bite: Int)
}
