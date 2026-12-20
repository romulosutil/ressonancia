package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RhenImpetoMode
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 5.0-T.3-cand3 ("T.3-cand v3"): candidate registered only in candidateRulesets. v3 = v2 without the Ímpeto (E1) and without the new
 * Investida (E3), keeping the Elo (E2), with Kael 570 (Fase 2 at 285) and Eco-Lobo 70. T.1, T.2, the v1 and the v2 stay as measured.
 */
class RulesetT3Cand3Test {
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private val v1 = RulesetCatalogue.rulesetT3Cand
    private val v2 = RulesetCatalogue.rulesetT3Cand2
    private val v3 = RulesetCatalogue.rulesetT3Cand3
    private val elo = CardAbilityId.ELO_INSPIRACAO
    private val investida = CardAbilityId.INVESTIDA_RUBRA

    @Test fun v3IsRegisteredOnlyAsACandidateAndNeverSupportedNorDefault() {
        assertEquals("5.0-T.3-cand3", v3.rulesetVersion)
        assertEquals("0.3.0-cand3", v3.contentVersion)
        assertSame(v3, RulesetCatalogue.configForVersion("5.0-T.3-cand3"))
        assertSame(v3, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand3"))
        assertSame(v2, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand2"))
        assertSame(v1, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand"))
        assertEquals(setOf("5.0-T.3-cand", "5.0-T.3-cand2", "5.0-T.3-cand3", "5.0-T.3-cand4", "5.0-J.5"), RulesetCatalogue.candidateRulesets.keys)
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand3"))
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand3", v3.contentVersion))
        assertFalse(RulesetCatalogue.isSupported("5.0-T.3-cand3", v3.contentVersion))
        assertFalse("5.0-T.3-cand3" in RulesetCatalogue.supportedRulesets.keys)
        assertEquals(listOf("5.0-T.1", "5.0-T.2", "5.0-J.1", "5.0-J.2", "5.0-J.4"), RulesetCatalogue.supportedRulesets.keys.toList())
        assertSame(t2, RulesetCatalogue.defaultRuleset)
        assertNotEquals(v2.contentVersion, v3.contentVersion)
        val adv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, config = v3)
        assertSame(v3, RulesetCatalogue.configFor(adv))
        assertSame(v3, RulesetCatalogue.configFor(GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.KAEL), config = v3)))
    }

    @Test fun v3NumbersAreV2WithoutImpetoAndInvestidaPlusKaelVidaAndEcoLobo() {
        assertEquals(70, v3.ecoLoboMaxHp)
        assertEquals(570 to 285, v3.kaelMaxHp to v3.kaelPhase2ThresholdHp)
        assertEquals(RhenImpetoMode.OFF, v3.rhenImpetoMode)
        assertEquals(setOf(elo), v3.cardOverrides.keys)
        assertTrue(v3.ultimateOverrides.isEmpty())
        // Everything else is the v2, field by field (the v2 as measured: 65, 540/270, Ímpeto every other turn, Elo + Investida).
        assertEquals(v2, v3.copy(rulesetVersion = v2.rulesetVersion, contentVersion = v2.contentVersion, ecoLoboMaxHp = 65,
            kaelMaxHp = 540, kaelPhase2ThresholdHp = 270, rhenImpetoMode = RhenImpetoMode.EVERY_OTHER_TURN, cardOverrides = v2.cardOverrides))
        // Items the v3 inherits from the v2 (spelled out so a change in either shows up here).
        assertEquals(32 to 37, v3.kaelJudgmentPrimaryDamage to v3.kaelJudgmentPrimaryDamagePhase2) // Kael x1,75
        assertEquals(21 to 26, v3.kaelBladeDamage to v3.kaelBladeDamagePhase2)
        assertEquals(8, v3.furiaStartTurn)
        assertEquals(130, v3.resonanceFixedDamage)
        assertEquals(3, v3.resistanceFutureTurnsAfterApplication)
        assertEquals(IntentionTargetRule.HIGHEST_HP, v3.kaelBladeTargetRulePhase2)
        assertEquals(2 to 0, v3.kaelOpeningChargeRastros to v3.kaelOpeningChargeVila)
        assertEquals(1, v3.campfireRestOpeningSparks)
        assertEquals(10 to 4, v3.campfirePrepareHealAmount to v3.campfirePrepareBridgeBonusFixed)
        assertTrue(v3.retryVariesSeed)
        // Against T.2 only the intended items moved.
        val unchanged = v3.copy(
            rulesetVersion = t2.rulesetVersion, contentVersion = t2.contentVersion, ecoLoboMaxHp = t2.ecoLoboMaxHp,
            kaelMaxHp = t2.kaelMaxHp, kaelPhase2ThresholdHp = t2.kaelPhase2ThresholdHp,
            kaelJudgmentPrimaryDamage = t2.kaelJudgmentPrimaryDamage, kaelJudgmentPrimaryDamagePhase2 = t2.kaelJudgmentPrimaryDamagePhase2,
            kaelJudgmentSecondaryDamage = t2.kaelJudgmentSecondaryDamage, kaelJudgmentSecondaryDamagePhase2 = t2.kaelJudgmentSecondaryDamagePhase2,
            kaelBladeDamage = t2.kaelBladeDamage, kaelBladeDamagePhase2 = t2.kaelBladeDamagePhase2,
            kaelSweepDamage = t2.kaelSweepDamage, kaelSweepDamagePhase2 = t2.kaelSweepDamagePhase2,
            kaelColdEmberDamage = t2.kaelColdEmberDamage, kaelColdEmberDamagePhase2 = t2.kaelColdEmberDamagePhase2,
            kaelDoubleChargeDamage = t2.kaelDoubleChargeDamage, kaelDoubleChargeDamagePhase2 = t2.kaelDoubleChargeDamagePhase2,
            kaelWallDamagePhase2 = t2.kaelWallDamagePhase2, furiaDamagePerTurn = t2.furiaDamagePerTurn, furiaStartTurn = t2.furiaStartTurn,
            resonanceFixedDamage = t2.resonanceFixedDamage, resistanceFutureTurnsAfterApplication = t2.resistanceFutureTurnsAfterApplication,
            kaelOpeningChargeRastros = 0, campfirePrepareHealAmount = t2.campfirePrepareHealAmount, campfireRestOpeningSparks = 0,
            retryVariesSeed = false, cardOverrides = emptyMap())
        assertEquals(t2, unchanged)
    }

    @Test fun earlierRulesetsAreUntouchedByTheV3() {
        assertEquals(listOf(80, 60, 540, 270), listOf(t2.rhenMaxHp, t2.ilsaMaxHp, t2.kaelMaxHp, t2.kaelPhase2ThresholdHp))
        assertEquals(listOf(55, 100, 540, 270), listOf(t2.ecoLoboMaxHp, t2.resonanceFixedDamage, t1.kaelMaxHp, t1.kaelPhase2ThresholdHp))
        assertEquals(35, t1.ecoLoboMaxHp); assertEquals("0.2.0", t1.contentVersion); assertEquals("0.2.0", t2.contentVersion)
        for (c in listOf(t1, t2)) assertTrue(c.rulesetVersion, c.cardOverrides.isEmpty() && c.rhenImpetoMode == RhenImpetoMode.OFF && !c.retryVariesSeed)
        // v1 as measured.
        assertEquals("5.0-T.3-cand", v1.rulesetVersion); assertEquals(65, v1.ecoLoboMaxHp); assertEquals(540 to 270, v1.kaelMaxHp to v1.kaelPhase2ThresholdHp)
        assertEquals(1, v1.ecoLoboSecondWolfCycleOffset); assertEquals(7, v1.furiaStartTurn)
        // v2 as measured: still the Ímpeto every other turn, 65 / 540 / 270, and both card overrides.
        assertEquals("5.0-T.3-cand2", v2.rulesetVersion); assertEquals("0.3.0-cand2", v2.contentVersion)
        assertEquals(RhenImpetoMode.EVERY_OTHER_TURN, v2.rhenImpetoMode)
        assertEquals(65, v2.ecoLoboMaxHp); assertEquals(540 to 270, v2.kaelMaxHp to v2.kaelPhase2ThresholdHp)
        assertEquals(setOf(elo, investida), v2.cardOverrides.keys)
    }

    @Test fun kaelHas570VidaAndPhase2At285InTheEngineAndInTheEventAndEcoLoboHas70() {
        val kael = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.KAEL), config = v3).enemies.single()
        assertEquals(570 to 570, kael.hp to kael.maxHp)
        // The engine decides Fase 2 from maxHp / 2; the explicit config threshold must agree with it, or the text would lie.
        assertEquals(v3.kaelMaxHp / 2, v3.kaelPhase2ThresholdHp)
        assertTrue(kael.copy(hp = v3.kaelPhase2ThresholdHp).isPhase2)
        assertFalse(kael.copy(hp = v3.kaelPhase2ThresholdHp + 1).isPhase2)
        // The same holds for the v2 and T.2 (540 / 270), and a plain copy() would NOT have recomputed the default threshold.
        assertEquals(270, v2.kaelPhase2ThresholdHp)
        assertEquals(270, v2.copy(kaelMaxHp = 570).kaelPhase2ThresholdHp)
        // Wolves of the encounter come from the catalogue number.
        val wolves = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = v3).enemies
        assertEquals(listOf(70, 70), wolves.map { it.hp })
        // The Fase 2 event reports the threshold of the config (285), when Kael is hit across it.
        var s = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.KAEL), isReferenceScenario = true, config = v3)
        s = s.copy(enemies = s.enemies.map { it.copy(hp = v3.kaelPhase2ThresholdHp + 5) })
        s = s.copy(rhen = s.rhen.copy(hand = listOf(strike()), drawPile = emptyList(), discardPile = emptyList()))
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies.single().instanceId)), PlannedAction.pass(), PlannedAction.pass()))
        val r = GameEngine.resolveTurn(s, plan, HeroTurnPlan(HeroId.ILSA), "p2", config = v3)
        val entered = r.events.filterIsInstance<CombatDomainEvent.BossPhase2Entered>()
        assertEquals(listOf(285), entered.map { it.thresholdHp })
        assertTrue(r.nextState.enemies.single().isPhase2)
    }

    private fun strike() = HandStack(CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.GOLD,
        List(CardRank.GOLD.stars) { PhysicalCard("rhen_impacto_$it", HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK) })

    @Test fun adventureFlowUsesTheCatalogueNumbers() {
        var adv = AdventureEngine.createNewAdventure("a", "s", 5L, GameMode.SOLO_BOT, HeroId.ILSA, v3)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_vila", "route", config = v3)
        assertEquals(listOf(70, 70), adv.activeCombat!!.enemies.map { it.hp })
        val enc = adv.activeCombat!!
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = enc.copy(phase = CombatPhase.VICTORY)), "win", v3)
        adv = AdventureEngine.commitChoice(adv, "opt_fogueira_descansar", "camp", config = v3)
        adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = v3)
        val kael = adv.activeCombat!!.enemies.single()
        assertEquals(570, kael.hp); assertEquals(570, kael.maxHp)
        assertEquals("5.0-T.3-cand3", adv.activeCombat!!.rulesetVersion)
        // R1 and the Descansar opening are inherited from the v2.
        assertEquals(1, adv.activeCombat!!.rhen.sparks)
        assertEquals(0, kael.charge) // vila: Carga 0
        val r1 = AdventureEngine.retryCurrentCombatWithFullHp(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "r1", v3)
        assertNotEquals(adv.activeCombat!!.rng.initialSeed, r1.activeCombat!!.rng.initialSeed)
        assertEquals(570, r1.activeCombat!!.enemies.single().hp)
    }

    // ---------------------------------------------------------------- scenario helpers

    private fun card(hero: HeroId, ability: CardAbilityId, n: Int, type: CardType) = PhysicalCard("${hero.name.lowercase()}_${ability.code}_$n", hero, ability, type)

    private fun stack(hero: HeroId, ability: CardAbilityId, type: CardType, rank: CardRank, n: Int = 1) =
        HandStack(ability, type, rank, List(rank.stars) { card(hero, ability, n * 10 + it, type) })

    private fun base(config: RulesetConfig, enemies: List<EnemyKind> = listOf(EnemyKind.KAEL)) =
        GameEngine.setupCombat("t", "a", 20261027L, enemies, isReferenceScenario = true, config = config)

    private fun withHands(s: CombatState, rhen: List<HandStack>, ilsa: List<HandStack>) = s.copy(
        rhen = s.rhen.copy(hand = rhen, drawPile = emptyList(), discardPile = emptyList()),
        ilsa = s.ilsa.copy(hand = ilsa, drawPile = emptyList(), discardPile = emptyList()))

    private fun hits(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()

    // ---------------------------------------------------------------- E1 off

    @Test fun noImpetoEvenWhenRhenHitsEveryTurn() {
        var state = base(v3).let { it.copy(rhen = it.rhen.copy(hp = 900, maxHp = 900), ilsa = it.ilsa.copy(hp = 900, maxHp = 900)) }
        var impetos = 0
        for (turn in 1..4) {
            val atk = state.rhen.hand.first { st -> !st.inTransit && RulesetCatalogue.cardDefinition(st.abilityId, v3).spec(st.rank).baseDamage > 0 }
            val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, atk.primaryPhysicalId, ActionTarget.EnemyTarget(state.enemies.first().instanceId)), PlannedAction.pass(), PlannedAction.pass()))
            val r = GameEngine.resolveTurn(state, pr, HeroTurnPlan(HeroId.ILSA), "r$turn", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = v3)
            impetos += r.events.filterIsInstance<CombatDomainEvent.SparkGained>().count { it.heroId == HeroId.RHEN && it.sourcePt == "Ímpeto" }
            assertTrue(hits(r).any { it.sourceHeroId == HeroId.RHEN })
            state = r.nextState
            assertFalse(state.rhenDealtDamageThisTurn); assertEquals(0, state.rhenImpetoLastGrantTurn)
        }
        assertEquals(0, impetos)
    }

    // ---------------------------------------------------------------- E3 dropped: Investida is the base card

    @Test fun investidaIsTheBaseCardAndDoesNotRemoveGuard() {
        for (r in CardRank.entries) assertSame(RulesetCatalogue.cardDefinition(investida, t2).spec(r), RulesetCatalogue.cardDefinition(investida, v3).spec(r))
        assertSame(RulesetCatalogue.cardDefinition(investida, t2), RulesetCatalogue.cardDefinition(investida, v3))
        var s = withHands(base(v3), listOf(stack(HeroId.RHEN, investida, CardType.ATTACK, CardRank.SILVER)), emptyList())
        s = s.copy(enemies = s.enemies.map { it.copy(guard = 15) })
        val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies[0].instanceId)), PlannedAction.pass(), PlannedAction.pass()))
        val res = GameEngine.resolveTurn(s, pr, HeroTurnPlan(HeroId.ILSA), "inv", config = v3)
        assertTrue(res.events.none { it is CombatDomainEvent.GuardRemovedBeforeHit })
        val hit = hits(res).first { it.sourceHeroId == HeroId.RHEN }
        assertEquals(12 to 0, hit.absorbedByGuard to hit.hpLost) // 12 absorbed by the Guarda, nothing reaches the Vida (T.2 behaviour)
    }

    // ---------------------------------------------------------------- E2 kept: Elo = the v2 override

    @Test fun eloIsExactlyTheV2Override() {
        assertSame(v2.cardOverrides.getValue(elo), v3.cardOverrides.getValue(elo))
        val def = RulesetCatalogue.cardDefinition(elo, v3)
        assertEquals(8, def.spec(CardRank.BRONZE).rhenNextAttackBonusFixed)
        assertEquals("A próxima carta de Ataque de Rhen jogada neste turno causa +8 de dano.", def.spec(CardRank.BRONZE).effectTextPt)
        assertFalse(def.spec(CardRank.SILVER).promotionOnlyBronzeTargets)
        assertEquals("Promova 1 carta de Rhen em 1 rank, até Ouro.", def.spec(CardRank.SILVER).effectTextPt)
        assertEquals(RulesetCatalogue.cardDefinition(elo, t2).spec(CardRank.GOLD), def.spec(CardRank.GOLD))
        // Every other card is the base instance.
        for (id in CardAbilityId.entries.filter { it != elo }) assertSame(RulesetCatalogue.cardDefinition(id, t2), RulesetCatalogue.cardDefinition(id, v3))
        // Engine: Bronze gives +8; Silver promotes a Silver card to Ouro, keeping physical ids and owner.
        val s = withHands(base(v3),
            rhen = listOf(stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.BRONZE)),
            ilsa = listOf(stack(HeroId.ILSA, elo, CardType.INSPIRATION, CardRank.BRONZE)))
        val pi = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.ilsa.hand[0].primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)), PlannedAction.pass(), PlannedAction.pass()))
        val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies.single().instanceId)), PlannedAction.pass(), PlannedAction.pass()))
        assertEquals(12 + 8, hits(GameEngine.resolveTurn(s, pr, pi, "elo-b", config = v3)).first { it.sourceHeroId == HeroId.RHEN }.hpLost)
        val silver = withHands(base(v3),
            rhen = listOf(stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.SILVER, 1)),
            ilsa = listOf(stack(HeroId.ILSA, elo, CardType.INSPIRATION, CardRank.SILVER)))
        val target = silver.rhen.hand[0].primaryPhysicalId
        val ps = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, silver.ilsa.hand[0].primaryPhysicalId, ActionTarget.PromotionTargets(listOf(target))), PlannedAction.pass(), PlannedAction.pass()))
        val r = GameEngine.resolveTurn(silver, HeroTurnPlan(HeroId.RHEN), ps, "elo-s", config = v3)
        assertEquals(listOf(CardRank.SILVER to CardRank.GOLD), r.events.filterIsInstance<CombatDomainEvent.CardPromoted>().map { it.fromRank to it.toRank })
        assertEquals(target, r.nextState.rhen.hand[0].primaryPhysicalId)
        assertEquals(HeroId.RHEN, r.nextState.rhen.hand[0].members.first().owner)
        // T.2 still refuses the same promotion.
        val t2s = withHands(base(t2), silver.rhen.hand, silver.ilsa.hand)
        assertFalse(GameEngine.validatePlannedAction(t2s, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), 0, ps.paidActions[0], t2).isValid)
    }
}
