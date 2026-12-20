package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.PreparedAdventureDirector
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
 * 5.0-T.3-cand4 ("T.3-cand v4"): candidate registered only in candidateRulesets. v4 = v3 with Kael opening the fight with Carga 3
 * after the rastros route (v3: 2; vila stays 0) and Ressonância Dupla 140 (v3: 130). Nothing else differs from the v3.
 */
class RulesetT3Cand4Test {
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private val v2 = RulesetCatalogue.rulesetT3Cand2
    private val v3 = RulesetCatalogue.rulesetT3Cand3
    private val v4 = RulesetCatalogue.rulesetT3Cand4

    @Test fun v4IsRegisteredOnlyAsACandidateAndNeverSupportedNorDefault() {
        assertEquals("5.0-T.3-cand4", v4.rulesetVersion)
        assertEquals("0.3.0-cand4", v4.contentVersion)
        assertSame(v4, RulesetCatalogue.configForVersion("5.0-T.3-cand4"))
        assertSame(v4, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand4"))
        assertSame(v3, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand3"))
        assertSame(v2, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand2"))
        assertEquals(setOf("5.0-T.3-cand", "5.0-T.3-cand2", "5.0-T.3-cand3", "5.0-T.3-cand4", "5.0-J.5"), RulesetCatalogue.candidateRulesets.keys)
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand4"))
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand4", v4.contentVersion))
        assertFalse(RulesetCatalogue.isSupported("5.0-T.3-cand4", v4.contentVersion))
        assertFalse("5.0-T.3-cand4" in RulesetCatalogue.supportedRulesets.keys)
        assertEquals(listOf("5.0-T.1", "5.0-T.2", "5.0-J.1", "5.0-J.2", "5.0-J.4"), RulesetCatalogue.supportedRulesets.keys.toList())
        assertSame(t2, RulesetCatalogue.defaultRuleset)
        assertNotEquals(v3.contentVersion, v4.contentVersion)
        val adv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, config = v4)
        assertSame(v4, RulesetCatalogue.configFor(adv))
        assertSame(v4, RulesetCatalogue.configFor(GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.KAEL), config = v4)))
    }

    @Test fun v4IsV3WithCarga3OnTheRastrosAndResonance140() {
        assertEquals(3 to 0, v4.kaelOpeningChargeRastros to v4.kaelOpeningChargeVila)
        assertEquals(140, v4.resonanceFixedDamage)
        // Everything else is the v3, field by field.
        assertEquals(v3, v4.copy(rulesetVersion = v3.rulesetVersion, contentVersion = v3.contentVersion, kaelOpeningChargeRastros = 2, resonanceFixedDamage = 130))
        assertSame(v3.cardOverrides, v4.cardOverrides)
        assertEquals(570 to 285, v4.kaelMaxHp to v4.kaelPhase2ThresholdHp)
        assertEquals(70, v4.ecoLoboMaxHp)
        assertEquals(1, v4.campfireRestOpeningSparks)
        assertTrue(v4.retryVariesSeed)
        // The previous rulesets are as they were measured.
        assertEquals(2 to 0, v3.kaelOpeningChargeRastros to v3.kaelOpeningChargeVila); assertEquals(130, v3.resonanceFixedDamage)
        assertEquals(2 to 0, v2.kaelOpeningChargeRastros to v2.kaelOpeningChargeVila); assertEquals(130, v2.resonanceFixedDamage)
        assertEquals("5.0-T.3-cand3", v3.rulesetVersion); assertEquals("0.3.0-cand3", v3.contentVersion)
        assertEquals(0 to 0, t2.kaelOpeningChargeRastros to t2.kaelOpeningChargeVila); assertEquals(100, t2.resonanceFixedDamage)
        assertEquals(50, t1.resonanceFixedDamage); assertEquals("0.2.0", t2.contentVersion)
    }

    @Test fun resonanceHelpTextQuotesTheCatalogue140() {
        val text = br.com.ressonancia.core.rules.ContextualHelpTopic.SLOT_U.tacticalTipPt(v4)
        assertTrue(text, "+140 de dano fixo" in text)
        assertTrue(br.com.ressonancia.core.rules.ContextualHelpTopic.SLOT_U.tacticalTipPt(v3).contains("+130 de dano fixo"))
    }

    // ---------------------------------------------------------------- scene text and opening

    private fun toPortao(config: RulesetConfig, route: String, camp: String): AdventureState {
        var adv = AdventureEngine.createNewAdventure("a", "s", 5L, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        val enc = adv.activeCombat!!
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = enc.copy(phase = CombatPhase.VICTORY)), "win_enc", config)
        return AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
    }

    private fun toKael(config: RulesetConfig, route: String, camp: String): AdventureState =
        AdventureEngine.commitChoice(toPortao(config, route, camp), "opt_iniciar_kael", "kael", config = config)

    @Test fun portaoSceneShowsTheCatalogueCarga3OnTheRastrosAndNothingOnTheVila() {
        for (camp in listOf("descansar", "ponte")) {
            val rastros = PreparedAdventureDirector.propose(toPortao(v4, "rastros", camp), v4)
            val txt = rastros.options.single { it.optionId == "opt_iniciar_kael" }.mechanicalConsequencePt
            assertTrue(txt, "Kael abre o combate com Carga 3." in txt)
            assertTrue(txt, "570 de Vida; Fase 2 aos 285" in txt)
            val vila = PreparedAdventureDirector.propose(toPortao(v4, "vila", camp), v4)
            assertFalse(vila.options.single { it.optionId == "opt_iniciar_kael" }.mechanicalConsequencePt.contains("Carga"))
        }
        // The v3 scene keeps saying 2 (the number comes from the config, not from the scene).
        val v3txt = PreparedAdventureDirector.propose(toPortao(v3, "rastros", "ponte"), v3).options.single { it.optionId == "opt_iniciar_kael" }.mechanicalConsequencePt
        assertTrue(v3txt, "Kael abre o combate com Carga 2." in v3txt)
    }

    @Test fun kaelOpensWithCarga3OnTheRastrosInTheFirstFightAndInEveryRetry() {
        for (camp in listOf("descansar", "ponte")) {
            val adv0 = toKael(v4, "rastros", camp)
            assertEquals(3, AdventureEngine.kaelOpeningFor(toPortao(v4, "rastros", camp), v4).bossCharge)
            assertEquals(3, adv0.activeCombat!!.enemies.single().charge)
            assertEquals("kael_juizo", adv0.activeCombat!!.enemies.single().currentIntention.intentionId) // announced at once
            assertEquals("5.0-T.3-cand4", adv0.activeCombat!!.rulesetVersion)
            var adv = adv0
            repeat(3) { n ->
                adv = AdventureEngine.retryCurrentCombatWithFullHp(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "retry_$n", v4)
                val kael = adv.activeCombat!!.enemies.single()
                assertEquals("$camp retry $n", 3, kael.charge)
                assertEquals("$camp retry $n", "kael_juizo", kael.currentIntention.intentionId)
                assertEquals(570, kael.hp)
            }
            // Vila: Carga 0 as before, also on retries.
            var vila = toKael(v4, "vila", camp)
            assertEquals(0, vila.activeCombat!!.enemies.single().charge)
            vila = AdventureEngine.retryCurrentCombatWithFullHp(vila.copy(activeCombat = vila.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "retry", v4)
            assertEquals(0, vila.activeCombat!!.enemies.single().charge)
        }
        // The v3 still opens with 2 (no announced Juízo at turn 1).
        val k3 = toKael(v3, "rastros", "ponte").activeCombat!!.enemies.single()
        assertEquals(2, k3.charge); assertNotEquals("kael_juizo", k3.currentIntention.intentionId)
    }

    /** Turns (1-based) at which Kael's announced intention is the Juízo while the heroes pass every turn (nothing cancels it). */
    private fun judgmentTurns(config: RulesetConfig, openingCharge: Int, turns: Int, seed: Long): List<Int> {
        var state = GameEngine.setupCombat("c", "a", seed, listOf(EnemyKind.KAEL), bossOpeningCharge = openingCharge, config = config)
        state = state.copy(rhen = state.rhen.copy(hp = 9000, maxHp = 9000), ilsa = state.ilsa.copy(hp = 9000, maxHp = 9000))
        val out = mutableListOf<Int>()
        for (t in 1..turns) {
            if (state.enemies.single().currentIntention.intentionId == "kael_juizo") out += t
            val r = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "p$t", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
            state = r.nextState
        }
        return out
    }

    @Test fun carga3MakesTheFirstJudgmentArriveAtTurn1AndCarga2AtTurn2WhateverTheSeed() {
        // Carga 3 (v4 rastros): Juízo announced (and executed) at T1. Carga 2 (v3 rastros): normal intention at T1, Juízo at T2
        // (even a Carga Dobrada at T1 only caps at 3). The Carga 0 of the vila can be brought forward by a Carga Dobrada (T2..T4).
        for (seed in 1L..40L) {
            assertEquals("seed $seed v4", 1, judgmentTurns(v4, 3, 4, seed).first())
            assertEquals("seed $seed v3", 2, judgmentTurns(v3, 2, 4, seed).first())
            assertTrue("seed $seed vila", judgmentTurns(v4, 0, 5, seed).first() in 2..4)
        }
        // With a seed where Kael does not play a Carga Dobrada, the Juízo then comes back every third turn.
        val spaced = (1L..40L).filter { judgmentTurns(v4, 3, 7, it) == listOf(1, 4, 7) }
        assertTrue(spaced.isNotEmpty())
    }

    @Test fun carga3JudgmentIsExecutedAtTurn1AndCargaResets() {
        var s = GameEngine.setupCombat("c", "a", 11L, listOf(EnemyKind.KAEL), bossOpeningCharge = 3, config = v4)
        s = s.copy(rhen = s.rhen.copy(hp = 9000, maxHp = 9000), ilsa = s.ilsa.copy(hp = 9000, maxHp = 9000))
        val before = s.rhen.hp + s.ilsa.hp
        val r = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1", autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = v4)
        val lost = before - (r.nextState.rhen.hp + r.nextState.ilsa.hp)
        // Juízo (Fase 1): 32 + 18 = ... read from the catalogue, never fixed here.
        assertEquals(v4.kaelJudgmentPrimaryDamage + v4.kaelJudgmentSecondaryDamage, lost)
        assertEquals(1, r.nextState.enemies.single().charge) // 0 after the Special, +1 at the turn end
    }
}
