package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DeterministicRng
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 5.0-T.3-cand (D1 "T.3-mínimo" M1-M8): a candidate under measurement, registered only in candidateRulesets.
 * The new knobs default to the T.1/T.2 behaviour, the candidate resolves for the engine but never as supported/default, and the
 * Kael opening (route Carga + campfire sparks) comes from one helper used by the first fight and by every retry.
 */
class RulesetT3CandidateTest {
    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private val t3 = RulesetCatalogue.rulesetT3Cand

    @Test fun candidateIsRegisteredButNeverSupportedNorDefault() {
        assertEquals("5.0-T.3-cand", t3.rulesetVersion)
        assertSame(t3, RulesetCatalogue.configForVersion("5.0-T.3-cand"))
        assertSame(t3, RulesetCatalogue.candidateRulesets.getValue("5.0-T.3-cand"))
        assertNull(RulesetCatalogue.rulesetFor("5.0-T.3-cand"))
        assertFalse(RulesetCatalogue.isSupported("5.0-T.3-cand", t3.contentVersion))
        assertFalse("5.0-T.3-cand" in RulesetCatalogue.supportedRulesets.keys)
        assertSame(t2, RulesetCatalogue.defaultRuleset)
        assertEquals(t2.contentVersion, t3.contentVersion) // no card or Supremo change: content stays 0.2.0
        assertTrue(t3.cardOverrides.isEmpty() && t3.ultimateOverrides.isEmpty())
        val adv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, config = t3)
        assertSame(t3, RulesetCatalogue.configFor(adv))
        val combat = GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.KAEL), config = t3)
        assertSame(t3, RulesetCatalogue.configFor(combat))
    }

    @Test fun newKnobsDefaultToTheT1T2Behaviour() {
        for (c in listOf(t1, t2)) {
            assertEquals(0, c.ecoLoboSecondWolfCycleOffset)
            assertEquals(IntentionTargetRule.HIGHEST_HP, c.kaelBladeTargetRulePhase2)
            assertEquals(IntentionTargetRule.HIGHEST_HP, c.sentinelaSecondStrikeTargetRule)
            assertEquals(0, c.kaelOpeningChargeRastros); assertEquals(0, c.kaelOpeningChargeVila)
            assertEquals(0, c.campfireRestOpeningSparks)
        }
    }

    @Test fun candidateNumbersAreD1Table() {
        assertEquals(65, t3.ecoLoboMaxHp); assertEquals(1, t3.ecoLoboSecondWolfCycleOffset)
        assertEquals(32 to 37, t3.kaelJudgmentPrimaryDamage to t3.kaelJudgmentPrimaryDamagePhase2)
        assertEquals(14 to 19, t3.kaelJudgmentSecondaryDamage to t3.kaelJudgmentSecondaryDamagePhase2)
        assertEquals(21 to 26, t3.kaelBladeDamage to t3.kaelBladeDamagePhase2)
        assertEquals(12 to 18, t3.kaelSweepDamage to t3.kaelSweepDamagePhase2)
        assertEquals(11 to 16, t3.kaelColdEmberDamage to t3.kaelColdEmberDamagePhase2)
        assertEquals(9 to 14, t3.kaelDoubleChargeDamage to t3.kaelDoubleChargeDamagePhase2)
        assertEquals(7, t3.kaelWallDamagePhase2); assertEquals(7, t3.furiaDamagePerTurn); assertEquals(7, t3.furiaStartTurn)
        assertEquals(130, t3.resonanceFixedDamage); assertEquals(3, t3.resistanceFutureTurnsAfterApplication)
        assertEquals(IntentionTargetRule.LOWEST_HP, t3.kaelBladeTargetRulePhase2)
        assertEquals(IntentionTargetRule.LOWEST_HP, t3.sentinelaSecondStrikeTargetRule)
        assertEquals(1 to 0, t3.kaelOpeningChargeRastros to t3.kaelOpeningChargeVila)
        assertEquals(10, t3.campfirePrepareHealAmount); assertEquals(2, t3.campfirePrepareBridgeBonusFixed); assertEquals(1, t3.campfireRestOpeningSparks)
        // Nothing else moved against T.2.
        val unchanged = t3.copy(
            rulesetVersion = t2.rulesetVersion, ecoLoboMaxHp = t2.ecoLoboMaxHp, ecoLoboSecondWolfCycleOffset = 0,
            kaelJudgmentPrimaryDamage = t2.kaelJudgmentPrimaryDamage, kaelJudgmentPrimaryDamagePhase2 = t2.kaelJudgmentPrimaryDamagePhase2,
            kaelJudgmentSecondaryDamage = t2.kaelJudgmentSecondaryDamage, kaelJudgmentSecondaryDamagePhase2 = t2.kaelJudgmentSecondaryDamagePhase2,
            kaelBladeDamage = t2.kaelBladeDamage, kaelBladeDamagePhase2 = t2.kaelBladeDamagePhase2,
            kaelSweepDamage = t2.kaelSweepDamage, kaelSweepDamagePhase2 = t2.kaelSweepDamagePhase2,
            kaelColdEmberDamage = t2.kaelColdEmberDamage, kaelColdEmberDamagePhase2 = t2.kaelColdEmberDamagePhase2,
            kaelDoubleChargeDamage = t2.kaelDoubleChargeDamage, kaelDoubleChargeDamagePhase2 = t2.kaelDoubleChargeDamagePhase2,
            kaelWallDamagePhase2 = t2.kaelWallDamagePhase2, furiaDamagePerTurn = t2.furiaDamagePerTurn, furiaStartTurn = t2.furiaStartTurn,
            resonanceFixedDamage = t2.resonanceFixedDamage, resistanceFutureTurnsAfterApplication = t2.resistanceFutureTurnsAfterApplication,
            kaelBladeTargetRulePhase2 = t2.kaelBladeTargetRulePhase2, sentinelaSecondStrikeTargetRule = t2.sentinelaSecondStrikeTargetRule,
            kaelOpeningChargeRastros = 0, campfirePrepareHealAmount = t2.campfirePrepareHealAmount,
            campfirePrepareBridgeBonusFixed = t2.campfirePrepareBridgeBonusFixed, campfireRestOpeningSparks = 0)
        assertEquals(t2, unchanged)
    }

    /** Announced damage of both wolves in turns 1..4 (they never die in this scripted sequence). */
    private fun packDamageByTurn(config: RulesetConfig): List<Int> {
        var s = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = config)
        val out = mutableListOf<Int>()
        var enemies = s.enemies
        repeat(4) { turn ->
            out += enemies.sumOf { e -> e.currentIntention.damageComponents.sumOf { it.basePlusFuriaDamage } }
            // Apply the Uivo buff exactly as the resolution does, then reveal the next intention.
            enemies = enemies.map { e ->
                val buffed = e.copy(permanentAttackBonus = e.permanentAttackBonus + e.currentIntention.permanentAttackBuffGain)
                EnemyRules.revealNextIntention(buffed, s.rhen, s.ilsa, s.initiative, turn + 2, s.rng, config).first
            }
        }
        return out
    }

    @Test fun packOffsetDesynchronisesTheWolvesOnlyInTheCandidate() {
        // T.2 lockstep: 24, 24, 0 (both howl), 34 (17+17). Candidate: 24, 12, 17, 34 (D1 §3, M1b).
        assertEquals(listOf(24, 24, 0, 34), packDamageByTurn(t2))
        assertEquals(listOf(24, 12, 17, 34), packDamageByTurn(t3.copy(ecoLoboMaxHp = t2.ecoLoboMaxHp, ecoLoboBiteDamage = t2.ecoLoboBiteDamage)))
        // The offset moves only the second wolf (odd ordinal); a single wolf and the Sentinela are untouched.
        val solo = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.ECO_LOBO), config = t3)
        assertEquals(1, solo.enemies.single().cycleStep) // already advanced by the turn-1 reveal (0 -> 1)
        val sentinelaPack = GameEngine.setupCombat("c", "a", 7L, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), config = t3)
        assertEquals(1, sentinelaPack.enemies[0].cycleStep); assertEquals(1, sentinelaPack.enemies[1].cycleStep)
    }

    private fun hero(id: HeroId, hp: Int) = HeroCombatState(heroId = id, maxHp = if (id == HeroId.RHEN) 80 else 60, hp = hp)

    @Test fun configurableTargetsOnlyChangeInTheCandidate() {
        val rhen = hero(HeroId.RHEN, 70); val ilsa = hero(HeroId.ILSA, 40)
        // Kael Lâmina, phase 2: scan the rng until the Lâmina is rolled.
        val kaelP2 = EnemyCombatState(instanceId = "kael_1", kind = EnemyKind.KAEL, maxHp = 540, hp = 200, positionIndex = 0, currentIntention = EnemyIntention("init", ""))
        fun blade(config: RulesetConfig): EnemyIntention {
            for (seed in 1L..200L) {
                val i = EnemyRules.revealNextIntention(kaelP2, rhen, ilsa, HeroId.ILSA, 2, DeterministicRng.create(seed), config).first.currentIntention
                if (i.intentionId == "kael_lamina_cinzenta") return i
            }
            error("sem Lâmina")
        }
        assertEquals(HeroId.RHEN to IntentionTargetRule.HIGHEST_HP, blade(t2).let { it.damageComponents.single().targetHeroId to it.targetRule })
        assertEquals(HeroId.ILSA to IntentionTargetRule.LOWEST_HP, blade(t3).let { it.damageComponents.single().targetHeroId to it.targetRule })
        // Phase 1 Lâmina stays on the highest Vida in the candidate.
        val kaelP1 = kaelP2.copy(hp = 540)
        for (seed in 1L..200L) {
            val i = EnemyRules.revealNextIntention(kaelP1, rhen, ilsa, HeroId.ILSA, 2, DeterministicRng.create(seed), t3).first.currentIntention
            if (i.intentionId == "kael_lamina_cinzenta") { assertEquals(HeroId.RHEN, i.damageComponents.single().targetHeroId); break }
        }
        // Sentinela: only the second Golpe (cycle step 2) changes.
        fun strike(config: RulesetConfig, step: Int) = EnemyRules.revealNextIntention(
            EnemyCombatState(instanceId = "sentinela_1", kind = EnemyKind.SENTINELA_LASCA, maxHp = 70, hp = 70, positionIndex = 0, cycleStep = step, currentIntention = EnemyIntention("init", "")),
            rhen, ilsa, HeroId.ILSA, 2, DeterministicRng.create(1L), config).first.currentIntention
        assertEquals(HeroId.RHEN, strike(t3, 1).damageComponents.single().targetHeroId)
        assertEquals(HeroId.RHEN, strike(t2, 2).damageComponents.single().targetHeroId)
        assertEquals(HeroId.ILSA, strike(t3, 2).damageComponents.single().targetHeroId)
        assertEquals(IntentionTargetRule.LOWEST_HP, strike(t3, 2).targetRule)
    }

    private fun toKael(config: RulesetConfig, route: String, camp: String): AdventureState {
        var adv = AdventureEngine.createNewAdventure("a", "s", 5L, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        val enc = adv.activeCombat!!
        // Win the encounter by fiat (the opening helper only reads the route and campfire choices).
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = enc.copy(phase = CombatPhase.VICTORY)), "win_enc", config)
        adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
        return AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
    }

    @Test fun kaelOpeningComesFromOneHelperUsedByTheFirstFightAndByEveryRetry() {
        // (route, campfire) -> (Carga, sparks per hero) in the candidate
        val expected = mapOf(
            ("rastros" to "descansar") to (1 to 1), ("rastros" to "ponte") to (1 to 0),
            ("vila" to "descansar") to (0 to 1), ("vila" to "ponte") to (0 to 0)
        )
        for ((key, want) in expected) {
            var adv = toKael(t3, key.first, key.second)
            assertEquals(want, AdventureEngine.kaelOpeningFor(adv, t3).let { it.bossCharge to it.heroSparks })
            fun check(a: AdventureState) {
                val c = a.activeCombat!!
                assertEquals("$key Carga", want.first, c.enemies.single().charge)
                assertEquals("$key Centelhas Rhen", want.second, c.rhen.sparks)
                assertEquals("$key Centelhas Ilsa", want.second, c.ilsa.sparks)
            }
            check(adv)
            // The retry (also after a defeat) reopens the fight exactly as the first one.
            repeat(2) { n ->
                adv = AdventureEngine.retryCurrentCombatWithFullHp(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.DEFEAT)), "retry_$n", t3)
                check(adv)
            }
        }
    }

    @Test fun t2AndT1KaelOpeningStaysEmpty() {
        for (c in listOf(t1, t2)) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte")) {
            var adv = toKael(c, route, camp)
            val k = adv.activeCombat!!
            assertEquals(0, k.enemies.single().charge); assertEquals(0, k.rhen.sparks); assertEquals(0, k.ilsa.sparks)
            adv = AdventureEngine.retryCurrentCombatWithFullHp(adv.copy(activeCombat = k.copy(phase = CombatPhase.DEFEAT)), "retry", c)
            assertEquals(0, adv.activeCombat!!.enemies.single().charge)
            assertEquals(0, adv.activeCombat!!.rhen.sparks)
        }
    }

    @Test fun openingCargaBringsJudgmentOneTurnEarlier() {
        // Charge 1 at the start: +1 at each turn end, so Juízo is announced when charge reaches 3 (turn 3 instead of turn 4).
        val withCharge = GameEngine.setupCombat("c", "a", 3L, listOf(EnemyKind.KAEL), bossOpeningCharge = 1, config = t3)
        assertEquals(1, withCharge.enemies.single().charge)
        fun announcedJudgmentTurn(charge: Int): Int {
            var e = withCharge.enemies.single().copy(charge = charge)
            var rng = withCharge.rng
            for (turn in 1..6) {
                val (r, n) = EnemyRules.revealNextIntention(e, withCharge.rhen, withCharge.ilsa, HeroId.ILSA, turn, rng, t3)
                if (r.currentIntention.intentionId == "kael_juizo") return turn
                e = r.copy(charge = minOf(3, r.charge + 1)); rng = n
            }
            return -1
        }
        assertEquals(3, announcedJudgmentTurn(1)); assertEquals(4, announcedJudgmentTurn(0))
    }

    @Test fun candidateAdventureIsDeterministicAndKeepsItsVersion() {
        fun run(): List<String> {
            var adv = toKael(t3, "rastros", "descansar")
            assertEquals("5.0-T.3-cand", adv.rulesetVersion)
            assertEquals("5.0-T.3-cand", adv.activeCombat!!.rulesetVersion)
            return listOf(adv.activeCombat!!.enemies.single().currentIntention.intentionId, adv.activeCombat!!.rng.initialSeed.toString(),
                adv.activeCombat!!.rhen.drawPile.take(3).joinToString { it.id })
        }
        assertEquals(run(), run())
        assertNotNull(RulesetCatalogue.configFor(toKael(t3, "vila", "ponte")))
    }
}
