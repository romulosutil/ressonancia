package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RhenImpetoMode
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DeterministicRng
import br.com.ressonancia.core.rules.EloPromotionRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 5.0-T.3-cand2 ("T.3-cand v2"): candidate registered only in candidateRulesets. Numbers, the new knobs and their defaults in
 * T.1/T.2/T.3-cand, R1 (retry seed), E1 (Ímpeto), E2 (Elo) and E3 (Investida), and that the bot and the preview read the same
 * promotion rule as the engine.
 */
class RulesetT3Cand2Test {
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private val t3 = RulesetCatalogue.rulesetT3Cand
    private val v2 = RulesetCatalogue.rulesetT3Cand2
    private val elo = CardAbilityId.ELO_INSPIRACAO
    private val investida = CardAbilityId.INVESTIDA_RUBRA

    // ---------------------------------------------------------------- registry

    @Test fun v2IsRegisteredOnlyAsACandidateAndNeverSupportedNorDefault() {
        assertEquals("5.0-T.3-cand2", v2.rulesetVersion)
        assertSame(v2, RulesetCatalogue.configForVersion("5.0-T.3-cand2"))
        assertSame(v2, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand2"))
        assertSame(t3, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand")) // v1 is still there, untouched
        assertEquals(setOf("5.0-T.3-cand", "5.0-T.3-cand2", "5.0-T.3-cand3", "5.0-T.3-cand4", "5.0-J.5"), RulesetCatalogue.candidateRulesets.keys)
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand2"))
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand2", v2.contentVersion))
        assertFalse(RulesetCatalogue.isSupported("5.0-T.3-cand2", v2.contentVersion))
        assertFalse("5.0-T.3-cand2" in RulesetCatalogue.supportedRulesets.keys)
        assertEquals(listOf("5.0-T.1", "5.0-T.2", "5.0-J.1", "5.0-J.2", "5.0-J.4"), RulesetCatalogue.supportedRulesets.keys.toList())
        assertSame(t2, RulesetCatalogue.defaultRuleset)
        // Cards changed, so the content version is new; T.1/T.2/T.3-cand keep 0.2.0.
        assertEquals("0.3.0-cand2", v2.contentVersion)
        assertNotEquals("0.2.0", v2.contentVersion)
        for (c in listOf(t1, t2, t3)) assertEquals("0.2.0", c.contentVersion)
        val adv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, config = v2)
        assertSame(v2, RulesetCatalogue.configFor(adv))
        assertSame(v2, RulesetCatalogue.configFor(GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.KAEL), config = v2)))
    }

    @Test fun newKnobsAndCardOverridesDefaultToTheT2BehaviourInT1T2AndTheFirstCandidate() {
        for (c in listOf(t1, t2, t3)) {
            assertFalse(c.rulesetVersion, c.retryVariesSeed)
            assertEquals(c.rulesetVersion, RhenImpetoMode.OFF, c.rhenImpetoMode)
            assertTrue(c.rulesetVersion, c.cardOverrides.isEmpty() && c.ultimateOverrides.isEmpty())
            // Elo and Investida read the base table itself: same instances in T.1, T.2 and the first candidate.
            assertSame(RulesetCatalogue.cardDefinition(elo, t1), RulesetCatalogue.cardDefinition(elo, c))
            assertSame(RulesetCatalogue.cardDefinition(investida, t1), RulesetCatalogue.cardDefinition(investida, c))
        }
        assertEquals(4, RulesetCatalogue.cardDefinition(elo, t2).spec(CardRank.BRONZE).rhenNextAttackBonusFixed)
        assertTrue(RulesetCatalogue.cardDefinition(elo, t2).spec(CardRank.SILVER).promotionOnlyBronzeTargets)
        assertFalse(RulesetCatalogue.cardDefinition(investida, t2).spec(CardRank.SILVER).removesGuardBeforeHit)
        assertFalse(RulesetCatalogue.cardDefinition(investida, t2).spec(CardRank.GOLD).removesGuardBeforeHit)
        // The first candidate stayed as it was measured.
        assertEquals("5.0-T.3-cand", t3.rulesetVersion)
        assertEquals(1, t3.ecoLoboSecondWolfCycleOffset); assertEquals(7, t3.furiaStartTurn)
        assertEquals(IntentionTargetRule.LOWEST_HP, t3.kaelBladeTargetRulePhase2)
        assertEquals(1 to 0, t3.kaelOpeningChargeRastros to t3.kaelOpeningChargeVila)
        assertEquals(10 to 2, t3.campfirePrepareHealAmount to t3.campfirePrepareBridgeBonusFixed)
    }

    @Test fun v2NumbersAreTheRecommendationToTheAuthor() {
        assertEquals(65, v2.ecoLoboMaxHp); assertEquals(0, v2.ecoLoboSecondWolfCycleOffset) // M1a, no M1b
        assertEquals(32 to 37, v2.kaelJudgmentPrimaryDamage to v2.kaelJudgmentPrimaryDamagePhase2) // M2 (same as T.3-cand)
        assertEquals(14 to 19, v2.kaelJudgmentSecondaryDamage to v2.kaelJudgmentSecondaryDamagePhase2)
        assertEquals(21 to 26, v2.kaelBladeDamage to v2.kaelBladeDamagePhase2)
        assertEquals(12 to 18, v2.kaelSweepDamage to v2.kaelSweepDamagePhase2)
        assertEquals(11 to 16, v2.kaelColdEmberDamage to v2.kaelColdEmberDamagePhase2)
        assertEquals(9 to 14, v2.kaelDoubleChargeDamage to v2.kaelDoubleChargeDamagePhase2)
        assertEquals(7, v2.kaelWallDamagePhase2); assertEquals(7, v2.furiaDamagePerTurn)
        assertEquals(8, v2.furiaStartTurn) // M3 adjusted
        assertEquals(130, v2.resonanceFixedDamage) // M4
        assertEquals(3, v2.resistanceFutureTurnsAfterApplication) // M5
        assertEquals(IntentionTargetRule.HIGHEST_HP, v2.kaelBladeTargetRulePhase2) // no M6
        assertEquals(IntentionTargetRule.HIGHEST_HP, v2.sentinelaSecondStrikeTargetRule)
        assertEquals(2 to 0, v2.kaelOpeningChargeRastros to v2.kaelOpeningChargeVila) // M7 adjusted
        assertEquals(1, v2.campfireRestOpeningSparks) // M8c
        assertEquals(10, v2.campfirePrepareHealAmount) // Ponte heals 10
        assertEquals(4, v2.campfirePrepareBridgeBonusFixed) // and keeps its +4
        assertTrue(v2.retryVariesSeed) // R1
        assertEquals(RhenImpetoMode.EVERY_OTHER_TURN, v2.rhenImpetoMode) // E1, the weak mode
        assertEquals(setOf(elo, investida), v2.cardOverrides.keys) // E2, E3
        assertTrue(v2.ultimateOverrides.isEmpty())
        // Nothing else moved against T.2.
        val unchanged = v2.copy(
            rulesetVersion = t2.rulesetVersion, contentVersion = t2.contentVersion, ecoLoboMaxHp = t2.ecoLoboMaxHp,
            kaelJudgmentPrimaryDamage = t2.kaelJudgmentPrimaryDamage, kaelJudgmentPrimaryDamagePhase2 = t2.kaelJudgmentPrimaryDamagePhase2,
            kaelJudgmentSecondaryDamage = t2.kaelJudgmentSecondaryDamage, kaelJudgmentSecondaryDamagePhase2 = t2.kaelJudgmentSecondaryDamagePhase2,
            kaelBladeDamage = t2.kaelBladeDamage, kaelBladeDamagePhase2 = t2.kaelBladeDamagePhase2,
            kaelSweepDamage = t2.kaelSweepDamage, kaelSweepDamagePhase2 = t2.kaelSweepDamagePhase2,
            kaelColdEmberDamage = t2.kaelColdEmberDamage, kaelColdEmberDamagePhase2 = t2.kaelColdEmberDamagePhase2,
            kaelDoubleChargeDamage = t2.kaelDoubleChargeDamage, kaelDoubleChargeDamagePhase2 = t2.kaelDoubleChargeDamagePhase2,
            kaelWallDamagePhase2 = t2.kaelWallDamagePhase2, furiaDamagePerTurn = t2.furiaDamagePerTurn, furiaStartTurn = t2.furiaStartTurn,
            resonanceFixedDamage = t2.resonanceFixedDamage, resistanceFutureTurnsAfterApplication = t2.resistanceFutureTurnsAfterApplication,
            kaelOpeningChargeRastros = 0, campfirePrepareHealAmount = t2.campfirePrepareHealAmount, campfireRestOpeningSparks = 0,
            retryVariesSeed = false, rhenImpetoMode = RhenImpetoMode.OFF, cardOverrides = emptyMap())
        assertEquals(t2, unchanged)
    }

    // ---------------------------------------------------------------- Resistência text from the config (D1 §8.5)

    @Test fun resistenciaKeywordTextComesFromTheConfig() {
        // T.1/T.2: byte for byte what the catalogue wrote before the text became config-driven.
        val oldCongelar = "Cancela uma intenção do inimigo. Ele já fica resistente a novo controle comum até o fim dos dois turnos seguintes. A Ressonância ignora essa resistência."
        val oldAtordoar = "Cancela uma intenção do inimigo e concede Resistência até o fim dos dois turnos seguintes. Não acumula cancelamentos com Congelar e respeita a mesma Resistência."
        for (c in listOf(t1, t2)) {
            val k = RulesetCatalogue.keywordExplanationsPt(c)
            assertEquals(oldCongelar, k.getValue("Congelar")); assertEquals(oldAtordoar, k.getValue("Atordoar"))
        }
        for (c in listOf(t3, v2)) {
            val k = RulesetCatalogue.keywordExplanationsPt(c)
            assertTrue(k.getValue("Congelar").contains("até o fim dos três turnos seguintes"))
            assertTrue(k.getValue("Atordoar").contains("até o fim dos três turnos seguintes"))
            assertFalse(k.getValue("Congelar").contains("dois")); assertFalse(k.getValue("Atordoar").contains("dois"))
        }
        // The help tip quotes the same number (T.2: T+2/T+3 as always; candidates: T+3/T+4).
        assertTrue(ContextualTip.estados(t2).contains("até o fim do turno T+2 (impedindo novo Congelar comum até T+3)"))
        assertTrue(ContextualTip.estados(v2).contains("até o fim do turno T+3 (impedindo novo Congelar comum até T+4)"))
    }

    private object ContextualTip {
        fun estados(c: RulesetConfig) = br.com.ressonancia.core.rules.ContextualHelpTopic.ESTADOS.tacticalTipPt(c)
    }

    // ---------------------------------------------------------------- R1: retry seed

    private fun toKael(config: RulesetConfig, route: String = "rastros", camp: String = "descansar"): AdventureState {
        var adv = AdventureEngine.createNewAdventure("a", "s", 5L, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        val enc = adv.activeCombat!!
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = enc.copy(phase = CombatPhase.VICTORY)), "win_enc", config)
        adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
        return AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
    }

    private fun retries(config: RulesetConfig, count: Int): List<AdventureState> {
        var adv = toKael(config)
        val out = mutableListOf(adv)
        repeat(count) { n ->
            adv = AdventureEngine.retryCurrentCombatWithFullHp(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "retry_$n", config)
            out += adv
        }
        return out
    }

    @Test fun withR1EachRetryGetsADerivedDeterministicSeedAndANewAttemptId() {
        val runs = retries(v2, 3)
        val seeds = runs.map { it.activeCombat!!.rng.initialSeed }
        val nodeSeed = AdventureEngine.combatSeedForNode(runs[0].seed, AdventureNodeId.COMBATE_KAEL)
        assertEquals(nodeSeed, seeds[0])
        assertEquals("seeds de tentativas distintas", 4, seeds.toSet().size)
        // Attempt N derives from the node seed and the attempt number only (not chained on the previous derived seed).
        for (n in 1..3) assertEquals(AdventureEngine.retrySeedFor(nodeSeed, runs[0].attemptCounter + n), seeds[n])
        // The new seed really drives the fight: the opening state (draw order) differs from the first attempt.
        assertNotEquals(runs[0].activeCombat!!.rhen.drawPile.map { it.id }, runs[1].activeCombat!!.rhen.drawPile.map { it.id })
        // Deterministic: same adventure + same commands = same seeds, hands and intentions.
        val again = retries(v2, 3)
        assertEquals(seeds, again.map { it.activeCombat!!.rng.initialSeed })
        for (i in runs.indices) {
            assertEquals(runs[i].activeCombat!!.rhen.hand.map { it.primaryPhysicalId }, again[i].activeCombat!!.rhen.hand.map { it.primaryPhysicalId })
            assertEquals(runs[i].activeCombat!!.enemies.map { it.currentIntention }, again[i].activeCombat!!.enemies.map { it.currentIntention })
        }
        // Every attempt has its own attemptId; the combatId stays; HP is full and the choices are kept.
        val attemptIds = runs.map { it.activeCombat!!.attemptId }
        assertEquals(4, attemptIds.toSet().size)
        assertEquals(1, runs.map { it.activeCombat!!.combatId }.toSet().size)
        for (r in runs.drop(1)) { assertEquals(r.rhenMaxHp, r.rhenHp); assertEquals(RouteChoice.RASTROS, r.chosenRoute); assertEquals(CampfireChoice.DESCANSAR, r.chosenCampfire) }
        // The Kael opening (Carga 2 on the rastros, 1 Centelha after Descansar) is applied to every attempt.
        for (r in runs) {
            val c = r.activeCombat!!
            assertEquals(2, c.enemies.single().charge); assertEquals(1, c.rhen.sparks); assertEquals(1, c.ilsa.sparks)
            assertEquals("5.0-T.3-cand2", c.rulesetVersion)
        }
    }

    @Test fun withR1TheEncounterRetryAlsoVariesFromItsNodeSeed() {
        var adv = AdventureEngine.createNewAdventure("a", "s", 9L, GameMode.SOLO_BOT, HeroId.ILSA, v2)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_vila", "route", config = v2)
        val first = adv.activeCombat!!.rng.initialSeed
        assertEquals(AdventureEngine.combatSeedForNode(adv.seed, AdventureNodeId.ENCONTRO_ROTA), first)
        val r1 = AdventureEngine.retryCurrentCombatWithFullHp(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "r1", v2)
        val r2 = AdventureEngine.retryCurrentCombatWithFullHp(r1.copy(activeCombat = r1.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "r2", v2)
        assertEquals(AdventureEngine.retrySeedFor(first, adv.attemptCounter + 1), r1.activeCombat!!.rng.initialSeed)
        assertEquals(AdventureEngine.retrySeedFor(first, adv.attemptCounter + 2), r2.activeCombat!!.rng.initialSeed)
        assertEquals(3, setOf(first, r1.activeCombat!!.rng.initialSeed, r2.activeCombat!!.rng.initialSeed).size)
    }

    @Test fun withoutR1TheRetryKeepsTheSameSeedExactlyAsBefore() {
        for (c in listOf(t1, t2, t3, v2.copy(retryVariesSeed = false))) {
            val runs = retries(c, 3)
            val seeds = runs.map { it.activeCombat!!.rng.initialSeed }
            assertEquals(c.rulesetVersion, 1, seeds.toSet().size)
            assertEquals(c.rulesetVersion, AdventureEngine.combatSeedForNode(runs[0].seed, AdventureNodeId.COMBATE_KAEL), seeds[0])
            // Same seed, so the same shuffle: the first hand repeats (the Kael opening is the same helper in every attempt).
            val hands = runs.map { it.activeCombat!!.rhen.hand.map { s -> s.primaryPhysicalId } }
            assertEquals(c.rulesetVersion, 1, hands.toSet().size)
            assertEquals(4, runs.map { it.activeCombat!!.attemptId }.toSet().size)
        }
    }

    // ---------------------------------------------------------------- scenario helpers

    private fun card(hero: HeroId, ability: CardAbilityId, n: Int, type: CardType) =
        PhysicalCard("${hero.name.lowercase()}_${ability.code}_$n", hero, ability, type)

    private fun stack(hero: HeroId, ability: CardAbilityId, type: CardType, rank: CardRank, n: Int = 1) =
        HandStack(ability, type, rank, List(rank.stars) { card(hero, ability, n * 10 + it, type) })

    private fun base(config: RulesetConfig, enemies: List<EnemyKind> = listOf(EnemyKind.KAEL), seed: Long = 20261027L) =
        GameEngine.setupCombat("t", "a", seed, enemies, isReferenceScenario = true, config = config)

    private fun withHands(s: CombatState, rhen: List<HandStack>, ilsa: List<HandStack>) = s.copy(
        rhen = s.rhen.copy(hand = rhen, drawPile = emptyList(), discardPile = emptyList()),
        ilsa = s.ilsa.copy(hand = ilsa, drawPile = emptyList(), discardPile = emptyList())
    )

    private fun hits(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()

    // ---------------------------------------------------------------- E1: Ímpeto

    /** Plays a Kael fight where Rhen (always, or only on [rhenHits] turns) and optionally Ilsa deal damage; returns each turn's result. */
    private fun scriptedFight(config: RulesetConfig, turns: Int, rhenHits: (Int) -> Boolean, ilsaHits: (Int) -> Boolean = { false },
                              customize: (CombatState) -> CombatState = { it }): List<TurnResolutionResult> {
        var state = customize(base(config).let { it.copy(rhen = it.rhen.copy(hp = 900, maxHp = 900), ilsa = it.ilsa.copy(hp = 900, maxHp = 900)) })
        val out = mutableListOf<TurnResolutionResult>()
        for (turn in 1..turns) {
            fun attackOf(h: HeroId): PlannedAction {
                val s = state.hero(h).hand.first { st -> !st.inTransit &&
                    RulesetCatalogue.cardDefinition(st.abilityId, config).spec(st.rank).baseDamage > 0 }
                return PlannedAction(ActionVerb.PLAY, s.primaryPhysicalId, ActionTarget.EnemyTarget(state.enemies.first().instanceId))
            }
            val pr = if (rhenHits(turn)) HeroTurnPlan(HeroId.RHEN, paidActions = listOf(attackOf(HeroId.RHEN), PlannedAction.pass(), PlannedAction.pass())) else HeroTurnPlan(HeroId.RHEN)
            val pi = if (ilsaHits(turn)) HeroTurnPlan(HeroId.ILSA, paidActions = listOf(attackOf(HeroId.ILSA), PlannedAction.pass(), PlannedAction.pass())) else HeroTurnPlan(HeroId.ILSA)
            val r = GameEngine.resolveTurn(state, pr, pi, "r$turn", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
            out += r; state = r.nextState
            assertEquals(CombatPhase.PLANNING, state.phase)
        }
        return out
    }

    private fun impetos(r: TurnResolutionResult) = r.events.filterIsInstance<CombatDomainEvent.SparkGained>().filter { it.heroId == HeroId.RHEN && it.sourcePt == "Ímpeto" }

    @Test fun impetoEveryTurnGivesRhenASparkAfterEachTurnInWhichHeDealtDamage() {
        val cfg = v2.copy(rhenImpetoMode = RhenImpetoMode.EVERY_TURN)
        val fight = scriptedFight(cfg, turns = 4, rhenHits = { true })
        // Result of turn N contains the opening of turn N+1: Ímpeto in each of them.
        assertEquals(listOf(1, 1, 1, 1), fight.map { impetos(it).size })
        val s = fight[1].nextState
        // It counts in the 2-per-turn cap and in the Brasa Crescente (careerSparksGained), like any gained Centelha.
        assertTrue(s.rhen.sparksGainedThisTurn >= 1)
        assertTrue(s.rhen.careerSparksGained >= 2)
        assertEquals(minOf(cfg.rhenBrasaMaxPct, s.rhen.careerSparksGained * cfg.rhenBrasaPctPerSpark), s.rhen.brasaBonusPct(cfg))
    }

    @Test fun impetoGivesNothingWithoutDamageFromRhenAndInT2() {
        val cfg = v2.copy(rhenImpetoMode = RhenImpetoMode.EVERY_TURN)
        // Rhen passes: no Ímpeto, even though Ilsa dealt damage.
        assertEquals(listOf(0, 0, 0), scriptedFight(cfg, 3, rhenHits = { false }, ilsaHits = { true }).map { impetos(it).size })
        // Damage only in turn 2: only the opening of turn 3 gets it.
        assertEquals(listOf(0, 1, 0, 0), scriptedFight(cfg, 4, rhenHits = { it == 2 }).map { impetos(it).size })
        // T.2 and the first candidate (OFF): never, and the turn-end state keeps the new fields at their defaults.
        for (c in listOf(t2, t3, v2.copy(rhenImpetoMode = RhenImpetoMode.OFF))) {
            val fight = scriptedFight(c, 3, rhenHits = { true })
            assertEquals(c.rulesetVersion, listOf(0, 0, 0), fight.map { impetos(it).size })
            assertFalse(fight.last().nextState.rhenDealtDamageThisTurn); assertEquals(0, fight.last().nextState.rhenImpetoLastGrantTurn)
        }
    }

    @Test fun impetoEveryOtherTurnIsAtMostOnceEveryTwoTurns() {
        val cfg = v2.copy(rhenImpetoMode = RhenImpetoMode.EVERY_OTHER_TURN)
        // Hits every turn: granted at the start of T2, not T3, again at T4, not T5, T6.
        assertEquals(listOf(1, 0, 1, 0, 1), scriptedFight(cfg, 5, rhenHits = { true }).map { impetos(it).size })
        // The turn after a grant is blocked even if Rhen hits; a hit on turn 3 only (no grant at T3's opening was due) gets T4.
        assertEquals(listOf(0, 0, 1, 0), scriptedFight(cfg, 4, rhenHits = { it == 3 }).map { impetos(it).size })
        // Hit in T1 (grant opens T2); hits in T2 and T4 only: T3 opening blocked (cooldown), T5 free.
        assertEquals(listOf(1, 0, 0, 1), scriptedFight(cfg, 4, rhenHits = { it == 1 || it == 2 || it == 4 }).map { impetos(it).size })
    }

    @Test fun impetoIgnoresResonanceAndReactionDamageAndFallenRhenAndAReadySupremo() {
        val cfg = v2.copy(rhenImpetoMode = RhenImpetoMode.EVERY_TURN)
        // Rhen deals damage and Kael (announced 500 on Rhen) makes him Caído in the same turn: no Ímpeto at the next opening.
        val fatal = scriptedFight(cfg, 2, rhenHits = { it == 1 }, customize = { s ->
            s.copy(rhen = s.rhen.copy(hp = 10, maxHp = 80), enemies = s.enemies.map {
                it.copy(currentIntention = EnemyIntention("fatal", "Teste", damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 500))))
            })
        })
        assertTrue(fatal[0].nextState.rhen.isFallen)
        assertTrue(hits(fatal[0]).any { it.sourceHeroId == HeroId.RHEN })
        assertEquals(0, impetos(fatal[0]).size)
        assertEquals(0, impetos(fatal[1]).size)
        // A ready Supremo gets no extra Centelha and no refusal event (one turn: the Supremo window has not expired yet).
        val ready = scriptedFight(cfg, 1, rhenHits = { true }, customize = { s ->
            s.copy(rhen = s.rhen.copy(sparks = cfg.sparkMeterMax, ultimateState = UltimateState.READY, ultimateTurnsRemaining = 2))
        })
        assertEquals(0, ready.sumOf { impetos(it).size })
        assertTrue(ready.none { r -> r.events.any { it is CombatDomainEvent.SparkGainRefused && it.heroId == HeroId.RHEN && it.sourcePt == "Ímpeto" } })
        // Counter-damage of a reaction (Postura Prata) is not "dealing damage": Rhen only defends, Kael hits him, the counter-attack
        // lands, and there is no Ímpeto.
        var s = withHands(base(cfg), listOf(stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.SILVER)), emptyList())
        s = s.copy(rhen = s.rhen.copy(hp = 900, maxHp = 900), enemies = s.enemies.map {
            it.copy(currentIntention = EnemyIntention("hit", "Teste", damageComponents = listOf(AnnouncedDamageComponent(HeroId.RHEN, 20))))
        })
        val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)), PlannedAction.pass(), PlannedAction.pass()))
        val r = GameEngine.resolveTurn(s, pr, HeroTurnPlan(HeroId.ILSA), "posture", config = cfg)
        assertTrue(hits(r).any { it.isReaction && it.sourceHeroId == HeroId.RHEN })
        assertEquals(0, impetos(r).size)
    }

    @Test fun impetoBookkeepingNeverReachesT1T2SerializedStates() {
        val json = Json { encodeDefaults = true; prettyPrint = true } // same flags as SaveRepository / the wire
        for (c in listOf(t1, t2)) {
            val fight = scriptedFight(c, 3, rhenHits = { true })
            val text = json.encodeToString(CombatState.serializer(), fight.last().nextState)
            assertFalse(c.rulesetVersion, text.contains("rhenDealtDamageThisTurn") || text.contains("rhenImpetoLastGrantTurn"))
            assertEquals(fight.last().nextState, json.decodeFromString(CombatState.serializer(), text))
        }
        // In the candidate the grant marker is a real value, and a state with it round-trips.
        val v2Fight = scriptedFight(v2, 2, rhenHits = { true })
        val text = json.encodeToString(CombatState.serializer(), v2Fight.last().nextState)
        assertTrue(text.contains("rhenImpetoLastGrantTurn"))
        assertEquals(v2Fight.last().nextState, json.decodeFromString(CombatState.serializer(), text))
    }

    // ---------------------------------------------------------------- E2: Elo

    private fun eloBronzeTurn(config: RulesetConfig): TurnResolutionResult {
        val s = withHands(base(config),
            rhen = listOf(stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.BRONZE)),
            ilsa = listOf(stack(HeroId.ILSA, elo, CardType.INSPIRATION, CardRank.BRONZE)))
        val pi = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.ilsa.hand[0].primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)), PlannedAction.pass(), PlannedAction.pass()))
        val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies.single().instanceId)), PlannedAction.pass(), PlannedAction.pass()))
        return GameEngine.resolveTurn(s, pr, pi, "elo-b", config = config)
    }

    @Test fun eloBronzeGivesPlusEightInV2AndPlusFourInT2() {
        assertEquals(12 + 8, hits(eloBronzeTurn(v2)).first { it.sourceHeroId == HeroId.RHEN }.hpLost)
        assertEquals(12 + 4, hits(eloBronzeTurn(t2)).first { it.sourceHeroId == HeroId.RHEN }.hpLost)
        assertEquals(12 + 4, hits(eloBronzeTurn(t3)).first { it.sourceHeroId == HeroId.RHEN }.hpLost)
        val def = RulesetCatalogue.cardDefinition(elo, v2)
        assertEquals("A próxima carta de Ataque de Rhen jogada neste turno causa +8 de dano.", def.spec(CardRank.BRONZE).effectTextPt)
        assertEquals("Promova 1 carta de Rhen em 1 rank, até Ouro.", def.spec(CardRank.SILVER).effectTextPt)
        // Elo Ouro is untouched.
        assertEquals(RulesetCatalogue.cardDefinition(elo, t2).spec(CardRank.GOLD), def.spec(CardRank.GOLD))
        // Every other card is the same instance as in T.2.
        for (id in CardAbilityId.entries.filter { it != elo && it != investida }) assertSame(RulesetCatalogue.cardDefinition(id, t2), RulesetCatalogue.cardDefinition(id, v2))
    }

    /** Rhen: [Impacto Prata, Impacto Bronze fora de fusão não existe -> Postura Bronze, Investida Bronze, Ponte Ouro]; Ilsa: [Elo Prata]. */
    private fun silverEloState(config: RulesetConfig) = withHands(base(config),
        rhen = listOf(
            stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.SILVER, 1),
            stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, 2),
            stack(HeroId.RHEN, investida, CardType.ATTACK, CardRank.BRONZE, 3),
            stack(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.GOLD, 4)),
        ilsa = listOf(stack(HeroId.ILSA, elo, CardType.INSPIRATION, CardRank.SILVER)))

    private fun validateElo(state: CombatState, config: RulesetConfig, targetId: String) = GameEngine.validatePlannedAction(
        state, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), 0,
        PlannedAction(ActionVerb.PLAY, state.ilsa.hand[0].primaryPhysicalId, ActionTarget.PromotionTargets(listOf(targetId))), config)

    @Test fun eloPrataPromotesPrataToOuroInV2AndIsRefusedInT2() {
        for ((config, accepts) in listOf(v2 to true, t2 to false)) {
            val s = silverEloState(config)
            val silverImpacto = s.rhen.hand[0].primaryPhysicalId
            // Validation (what the planning UI / server run).
            val v = validateElo(s, config, silverImpacto)
            assertEquals(config.rulesetVersion, accepts, v.isValid)
            if (!accepts) assertEquals(ActionFailureReason.PROMOTION_TARGET_RANK_INCOMPATIBLE, v.failureReason)
            // Resolution.
            val pi = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, s.ilsa.hand[0].primaryPhysicalId, ActionTarget.PromotionTargets(listOf(silverImpacto))), PlannedAction.pass(), PlannedAction.pass()))
            val r = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN), pi, "elo-s", config = config)
            val promoted = r.events.filterIsInstance<CombatDomainEvent.CardPromoted>()
            if (accepts) {
                assertEquals(listOf(CardRank.SILVER to CardRank.GOLD), promoted.map { it.fromRank to it.toRank })
                assertEquals(CardRank.GOLD, r.nextState.rhen.hand[0].rank)
                assertEquals(silverImpacto, r.nextState.rhen.hand[0].primaryPhysicalId) // physical ids and owner kept
                assertEquals(HeroId.RHEN, r.nextState.rhen.hand[0].members.first().owner)
                assertTrue(r.events.none { it is CombatDomainEvent.PromotionInvalid })
            } else {
                assertTrue(promoted.isEmpty())
                assertTrue(r.events.any { it is CombatDomainEvent.PromotionInvalid && it.reason == ActionFailureReason.PROMOTION_TARGET_RANK_INCOMPATIBLE })
            }
            // Bronze targets stay promotable in both; Ouro never.
            assertTrue(validateElo(s, config, s.rhen.hand[2].primaryPhysicalId).isValid)
            assertFalse(validateElo(s, config, s.rhen.hand[3].primaryPhysicalId).isValid)
        }
    }

    @Test fun previewAndBotUseTheSameEloRuleAsTheEngine() {
        // Rhen hands over every combination of ranks (never adjacent equal abilities, so nothing fuses); Ilsa holds an Elo Prata.
        val abilities = listOf(
            Triple(CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, 1), Triple(CardAbilityId.POSTURA_LEAO, CardType.POSTURE, 2),
            Triple(investida, CardType.ATTACK, 3), Triple(CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, 4))
        val ranks = CardRank.entries
        var checked = 0
        for (config in listOf(t2, v2, v2.copy(cardOverrides = emptyMap()))) for (r0 in ranks) for (r1 in ranks) for (r2 in ranks) {
            val hand = listOf(r0, r1, r2, CardRank.BRONZE).mapIndexed { i, rk -> abilities[i].let { (a, t, n) -> stack(HeroId.RHEN, a, t, rk, n) } }
            val s = withHands(base(config), hand, listOf(stack(HeroId.ILSA, elo, CardType.INSPIRATION, CardRank.SILVER)))
            val spec = RulesetCatalogue.cardDefinition(elo, config).spec(CardRank.SILVER)
            val eloStack = s.ilsa.hand[0]
            val preview = PlanAssistanceRules.evaluateCardOptions(s, HeroId.ILSA, HeroTurnPlan(HeroId.ILSA), eloStack, config).promotionTargetPreviews.associateBy { it.physicalCardId }
            for (target in s.rhen.hand) {
                val id = target.primaryPhysicalId
                val engineAccepts = validateElo(s, config, id).isValid
                assertEquals("${config.rulesetVersion} $id ${target.rank}: engine x rule", EloPromotionRules.rankPromotable(spec, target.rank), engineAccepts)
                assertEquals("${config.rulesetVersion} $id ${target.rank}: preview x engine", engineAccepts, preview.getValue(id).isEligible)
                assertEquals(engineAccepts, preview.getValue(id).promotedRank == target.rank.promoteByOne())
            }
            // The bot only proposes promotions the engine accepts, and resolves them with a CardPromoted and no PromotionInvalid.
            val plan = BotPlanner.plan(s, HeroId.ILSA, config = config)
            for (act in plan.paidActions) {
                val t = act.target as? ActionTarget.PromotionTargets ?: continue
                for (id in t.targetPhysicalCardIds) assertTrue("${config.rulesetVersion} bot propôs $id (${s.rhen.findStackByPhysicalId(id)?.rank})", validateElo(s, config, id).isValid)
                val resolved = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN), plan, "bot-elo", config = config)
                assertTrue(resolved.events.any { it is CombatDomainEvent.CardPromoted })
                assertTrue(resolved.events.none { it is CombatDomainEvent.PromotionInvalid })
                checked++
            }
        }
        assertTrue("o bot deve ter jogado o Elo em vários cenários (jogou $checked)", checked > 20)
    }

    @Test fun botPromotesASilverAttackInV2AndOnlyBronzeInT2() {
        // Rhen: Impacto Prata (Ataque), Postura Bronze, Ponte Bronze; Ilsa: Elo Prata. No other Ataque, so nothing can fuse with the Impacto.
        fun state(config: RulesetConfig) = withHands(base(config),
            rhen = listOf(
                stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.SILVER, 1),
                stack(HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE, CardRank.BRONZE, 2),
                stack(HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE, CardRank.BRONZE, 3)),
            ilsa = listOf(stack(HeroId.ILSA, elo, CardType.INSPIRATION, CardRank.SILVER)))
        fun targetOf(config: RulesetConfig, s: CombatState): String? =
            BotPlanner.plan(s, HeroId.ILSA, config = config).paidActions.mapNotNull { (it.target as? ActionTarget.PromotionTargets)?.targetPhysicalCardIds?.singleOrNull() }.firstOrNull()
        val s2 = state(t2); val sv = state(v2)
        // T.2: only a Bronze card can be promoted (the Silver Impacto is refused by the rule), so the bot picks the first Bronze one.
        assertEquals(s2.rhen.hand[1].primaryPhysicalId, targetOf(t2, s2))
        // v2: the Silver Impacto (an Ataque of the highest promotable rank) becomes Ouro.
        assertEquals(sv.rhen.hand[0].primaryPhysicalId, targetOf(v2, sv))
    }

    // ---------------------------------------------------------------- E3: Investida

    private fun guardedEnemy(s: CombatState, guard: Int) = s.copy(enemies = s.enemies.map { it.copy(guard = guard) })

    private fun investidaTurn(config: RulesetConfig, rank: CardRank, enemies: List<EnemyKind>, guards: List<Int>): TurnResolutionResult {
        var s = withHands(base(config, enemies), listOf(stack(HeroId.RHEN, investida, CardType.ATTACK, rank)), emptyList())
        s = s.copy(enemies = s.enemies.mapIndexed { i, e -> e.copy(guard = guards[i]) })
        val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies[0].instanceId)), PlannedAction.pass(), PlannedAction.pass()))
        return GameEngine.resolveTurn(s, pr, HeroTurnPlan(HeroId.ILSA), "inv", config = config)
    }

    @Test fun investidaPrataRemovesGuardBeforeTheHitInV2ButNotInT2() {
        val v = investidaTurn(v2, CardRank.SILVER, listOf(EnemyKind.KAEL), listOf(15))
        val removed = v.events.filterIsInstance<CombatDomainEvent.GuardRemovedBeforeHit>()
        assertEquals(listOf(15), removed.map { it.removedGuard })
        val hitV = hits(v).first { it.sourceHeroId == HeroId.RHEN }
        assertEquals(0 to 12, hitV.absorbedByGuard to hitV.hpLost)
        val t = investidaTurn(t2, CardRank.SILVER, listOf(EnemyKind.KAEL), listOf(15))
        assertTrue(t.events.none { it is CombatDomainEvent.GuardRemovedBeforeHit })
        val hitT = hits(t).first { it.sourceHeroId == HeroId.RHEN }
        assertEquals(12 to 0, hitT.absorbedByGuard to hitT.hpLost)
        // Damage and the Guard the card grants are unchanged (Prata: 12 / +8; Ouro: 18 / +10).
        for ((r, own) in listOf(CardRank.SILVER to 8, CardRank.GOLD to 10)) for (c in listOf(t2, v2)) {
            val res = investidaTurn(c, r, listOf(EnemyKind.KAEL), listOf(0))
            assertEquals(own, res.events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().first { it.heroId == HeroId.RHEN }.amount)
        }
        assertEquals(RulesetCatalogue.cardDefinition(investida, t2).spec(CardRank.SILVER).baseDamage, RulesetCatalogue.cardDefinition(investida, v2).spec(CardRank.SILVER).baseDamage)
        assertEquals(RulesetCatalogue.cardDefinition(investida, t2).spec(CardRank.BRONZE), RulesetCatalogue.cardDefinition(investida, v2).spec(CardRank.BRONZE))
    }

    @Test fun investidaOuroRemovesTheGuardOfEveryEnemyItHitsInV2() {
        val v = investidaTurn(v2, CardRank.GOLD, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), listOf(5, 9))
        assertEquals(listOf(5, 9), v.events.filterIsInstance<CombatDomainEvent.GuardRemovedBeforeHit>().map { it.removedGuard })
        assertEquals(listOf(18, 18), hits(v).filter { it.sourceHeroId == HeroId.RHEN }.map { it.hpLost })
        val t = investidaTurn(t2, CardRank.GOLD, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), listOf(5, 9))
        assertTrue(t.events.none { it is CombatDomainEvent.GuardRemovedBeforeHit })
        assertEquals(listOf(13, 9), hits(t).filter { it.sourceHeroId == HeroId.RHEN }.map { it.hpLost })
        val ouro = RulesetCatalogue.cardDefinition(investida, v2).spec(CardRank.GOLD)
        assertTrue(ouro.effectTextPt.startsWith("Remova a Guarda de todos os inimigos antes do golpe."))
        assertTrue(RulesetCatalogue.cardDefinition(investida, v2).spec(CardRank.SILVER).effectTextPt.startsWith("Remova a Guarda de um inimigo antes do golpe."))
    }

    @Test fun previewShowsTheSameNumbersTheEngineResolves() {
        // The prévia and the bot read previewCardHitAgainstEnemy/computeHeroHitAgainstEnemy with the card spec: no second damage rule.
        for (config in listOf(t2, v2)) {
            var s = withHands(base(config), listOf(stack(HeroId.RHEN, investida, CardType.ATTACK, CardRank.SILVER)), emptyList())
            s = guardedEnemy(s, 15)
            val ev = PlanAssistanceRules.evaluateCardOptions(s, HeroId.RHEN, HeroTurnPlan(HeroId.RHEN), s.rhen.hand[0], config).enemyTargetPreviews.single()
            val pr = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, s.rhen.hand[0].primaryPhysicalId, ActionTarget.EnemyTarget(s.enemies[0].instanceId)), PlannedAction.pass(), PlannedAction.pass()))
            val hit = hits(GameEngine.resolveTurn(s, pr, HeroTurnPlan(HeroId.ILSA), "p", config = config)).first { it.sourceHeroId == HeroId.RHEN }
            assertEquals(config.rulesetVersion, config === v2, ev.removesGuardBeforeHit)
            assertEquals(config.rulesetVersion, hit.hpLost, ev.predictedHpLost)
            assertEquals(config.rulesetVersion, hit.absorbedByGuard, ev.predictedGuardAbsorbed)
        }
    }

    // ---------------------------------------------------------------- misc

    @Test fun v2KeepsDeterminismAndPhysicalCardIdsAndOwners() {
        fun fingerprint(): List<String> {
            val fight = scriptedFight(v2, 4, rhenHits = { true }, ilsaHits = { true })
            return fight.map { r -> r.nextState.let { s -> s.rhen.hand.joinToString { c -> c.primaryPhysicalId } + "|" + s.ilsa.hand.joinToString { c -> c.primaryPhysicalId } + "|" + s.rhen.sparks + "|" + s.rng.currentState } }
        }
        assertEquals(fingerprint(), fingerprint())
        val s = scriptedFight(v2, 3, rhenHits = { true }, ilsaHits = { true }).last().nextState
        for (c in s.rhen.hand.flatMap { it.members } + s.rhen.drawPile + s.rhen.discardPile) assertEquals(HeroId.RHEN, c.owner)
        for (c in s.ilsa.hand.flatMap { it.members } + s.ilsa.drawPile + s.ilsa.discardPile) assertEquals(HeroId.ILSA, c.owner)
        assertEquals(DeterministicRng.VERSION, s.rng.version)
    }
}
