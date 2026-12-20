package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.adventure.PreparedAdventureDirector
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.ThreatCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DuoBreakFixtures
import br.com.ressonancia.core.rules.DuoBreakFixtures.alpha
import br.com.ressonancia.core.rules.DuoBreakFixtures.breaks
import br.com.ressonancia.core.rules.DuoBreakFixtures.hits
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.availableIn
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** 5.0-J.5 fora da luta: save, rulesets antigos, sinal "Quebrar", encontros da jornada e alcance do ruleset. */
class DuoBreakJourneyTest {
    private val f = DuoBreakFixtures
    private val j4 = RulesetCatalogue.rulesetJ4
    private val j5 = RulesetCatalogue.rulesetJ5
    private val saveFormat = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val leanFormat = Json { encodeDefaults = false; ignoreUnknownKeys = false }
    private val newFields = listOf("duoBreak", "breakThresholds", "calledByEnemyId", "guardTargetEnemyId")
    private var n = 0
    private fun cid() = "db_${n++}"

    @Test
    fun saveMidTurnRoundTripsAndResolvesEqual() {
        val called = f.calling()
        val alpha = called.alpha().instanceId
        val rhenCard = f.forja(); val ilsaCard = f.agulha()
        fun plan(h: HeroId, c: HandStack) = HeroTurnPlan(h, pings = listOf(PingType.BREAK),
            paidActions = listOf(PlannedAction(ActionVerb.PLAY, c.primaryPhysicalId, ActionTarget.EnemyTarget(alpha))))
        val planRhen = plan(HeroId.RHEN, rhenCard); val planIlsa = plan(HeroId.ILSA, ilsaCard)
        fun armed(s: CombatState) = s.copy(rhen = s.rhen.copy(hand = listOf(rhenCard)), ilsa = s.ilsa.copy(hand = listOf(ilsaCard)),
            planRhen = planRhen.copy(isConfirmed = true))

        // O golpe anunciado com um plano já confirmado; e uma contagem já começada por Ilsa, com o Alfa protegido pelo Cobrir.
        val cover = f.fight(f.encounter("ravinas"), 4)
        for (state in listOf(armed(called), armed(called.hits(alpha, 0, 1).state), cover)) for (json in listOf(saveFormat, leanFormat)) {
            val text = json.encodeToString(CombatState.serializer(), state)
            val loaded = json.decodeFromString(CombatState.serializer(), text)
            assertEquals(state, loaded)
            assertEquals(GameEngine.resolveTurn(state, planRhen, planIlsa, "r"), GameEngine.resolveTurn(loaded, planRhen, planIlsa, "r"))
        }
        assertEquals(1, GameEngine.resolveTurn(armed(called), planRhen, planIlsa, "r").events.breaks().size)
    }

    /** App fechado na pausa de descarte obrigatório, com o golpe já quebrado: ao voltar, nada conta nem quebra de novo. */
    @Test
    fun saveAtExcessDiscardAfterABreakResumesWithoutRepeatingIt() {
        val called = f.calling()
        val alpha = called.alpha().instanceId
        val rhenCard = f.forja(); val ilsaCard = f.agulha()
        val others = listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.VEU_ESPELHADO, CardAbilityId.LANCA_DE_CRISTAL,
            CardAbilityId.NEVASCA_FINA, CardAbilityId.GEADA_PROTETORA, CardAbilityId.RUNA_DA_FISSURA).map { f.stack(HeroId.ILSA, it) }
        val state = called.copy(rhen = called.rhen.copy(hand = listOf(rhenCard)), ilsa = called.ilsa.copy(hand = listOf(ilsaCard) + others))
        fun plan(h: HeroId, c: HandStack) = HeroTurnPlan(h,
            paidActions = listOf(PlannedAction(ActionVerb.PLAY, c.primaryPhysicalId, ActionTarget.EnemyTarget(alpha))))

        val res = GameEngine.resolveTurn(state, plan(HeroId.RHEN, rhenCard), plan(HeroId.ILSA, ilsaCard), "r", emptySet())
        assertEquals(CombatPhase.AWAITING_EXCESS_DISCARD, res.nextState.phase)
        assertEquals(1, res.events.breaks().size)
        for (json in listOf(saveFormat, leanFormat)) {
            val loaded = json.decodeFromString(CombatState.serializer(), json.encodeToString(CombatState.serializer(), res.nextState))
            assertEquals(res.nextState, loaded)
            val resumed = GameEngine.resolveMandatoryExcessDiscard(loaded, HeroId.ILSA, others.last().primaryPhysicalId, "d1")
            assertEquals(GameEngine.resolveMandatoryExcessDiscard(res.nextState, HeroId.ILSA, others.last().primaryPhysicalId, "d1"), resumed)
            assertEquals(CombatPhase.PLANNING, resumed.nextState.phase)
            assertTrue(resumed.events.breaks().isEmpty())
            assertEquals(res.nextState.enemies.map { it.hp }, resumed.nextState.enemies.map { it.hp })
        }
    }

    @Test
    fun oldRulesetsSerializeWithoutNewFields() {
        for (config in RulesetCatalogue.supportedRulesets.values) {
            val start = GameEngine.setupCombat("old", "a1", 5L, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.KAEL), config = config, bossOpeningCharge = 3)
            val next = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t1", HeroId.entries.toSet()).nextState
            for (state in listOf(start, next)) {
                assertEquals(DuoBreakState(), state.duoBreak)
                val text = saveFormat.encodeToString(CombatState.serializer(), state)
                for (field in newFields) assertFalse("${config.rulesetVersion}: $field", text.contains("\"$field\""))
                assertTrue(state.enemies[0].currentIntention.intentionId in setOf("sentinela_guarda", "sentinela_golpe"))
            }
        }
    }

    @Test
    fun breakPingRefusedOutsideJ5() {
        val plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.ATTACK, PingType.BREAK))
        for (config in RulesetCatalogue.supportedRulesets.values + RulesetCatalogue.candidateRulesets.values) {
            val state = GameEngine.setupCombat("ping", "a1", 5L, listOf(EnemyKind.ECO_LOBO), config = config)
            val allowed = config.rulesetVersion == "5.0-J.5"
            assertEquals(config.rulesetVersion, allowed, PingType.BREAK in PingType.availableIn(config))
            val v = GameEngine.validatePlan(state, plan)
            assertEquals(config.rulesetVersion, allowed, v.isValid)
            if (!allowed) {
                assertEquals("Sinais inválidos.", v.messagePt)
                assertEquals(PingType.entries - PingType.BREAK, PingType.availableIn(config))
                // Um save de fora que já traga o sinal não derruba a resolução.
                val turn = GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "t1", HeroId.entries.toSet())
                assertTrue(turn.events.breaks().isEmpty())
            }
            assertTrue(GameEngine.validatePlan(state, plan.copy(pings = listOf(PingType.ATTACK))).isValid)
        }
    }

    private fun journey(config: RulesetConfig) =
        AdventureEngine.createNewJourney("db", "db", 3L, GameMode.LOCAL_DUO, config = config, provasEnabled = true)

    private fun toCombat(start: AdventureState, option: String): AdventureState {
        var a = AdventureEngine.commitChoice(start, option, cid())
        while (a.journey!!.phase != JourneyPhase.COMBAT) a = step(a)
        return a
    }

    private fun step(a: AdventureState): AdventureState {
        val j = a.journey!!
        return when (j.phase) {
            JourneyPhase.LOAN_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.LOAN_PREFIX + j.pendingLoanCandidates.first().code, cid())
            JourneyPhase.DECK -> AdventureEngine.commitChoice(a, JourneyDirector.OPT_DECK_CONFIRM, cid())
            JourneyPhase.PERK_PICK -> AdventureEngine.commitChoice(a, JourneyDirector.PERK_PREFIX + j.pendingPerkOffer.first().code, cid())
            JourneyPhase.COMBAT -> AdventureEngine.confirmCombatVictoryAndAdvance(a.copy(activeCombat = a.activeCombat!!.copy(phase = CombatPhase.VICTORY)), cid())
            else -> error("fase inesperada ${j.phase}")
        }
    }

    private fun finishAct(start: AdventureState): AdventureState {
        var a = start
        while (a.journey!!.actIndex == start.journey!!.actIndex) a = step(a)
        return a
    }

    @Test
    fun journeyJ5UsesNewEncountersAndJ4DoesNot() {
        val alpha = EnemyKind.LOBO_ALFA; val wolf = EnemyKind.ECO_LOBO; val lasca = EnemyKind.SENTINELA_LASCA
        fun path(config: RulesetConfig): List<AdventureState> {
            val vila = toCombat(journey(config), "opt_j1_vila")
            val caravana = toCombat(finishAct(vila), "opt_j2_caravana")
            var act4 = AdventureEngine.commitChoice(finishAct(caravana), "opt_j3_descansar", cid())
            while (act4.journey!!.actIndex == 2) act4 = step(act4)
            return listOf(vila, caravana, act4)
        }
        for ((config, kinds) in listOf(
            j5 to listOf(listOf(alpha, wolf), listOf(alpha, wolf, wolf), listOf(alpha, lasca)),
            j4 to listOf(listOf(wolf, wolf), listOf(wolf, wolf, wolf), listOf(wolf, wolf))
        )) {
            val (vila, caravana, act4) = path(config)
            assertEquals(3, act4.journey!!.actIndex)
            val scene = PreparedAdventureDirector.propose(act4)
            val option = scene.options.first { it.optionId == "opt_j4_ravinas" }
            val ravinas = toCombat(act4, "opt_j4_ravinas")
            val title = PreparedAdventureDirector.propose(ravinas).titlePt
            assertEquals(kinds, listOf(vila, caravana, ravinas).map { a -> a.activeCombat!!.enemies.map { it.kind } })
            val isJ5 = config === j5
            assertEquals(!isJ5, title == "Combate — Matilha nas ravinas")
            assertEquals(isJ5, option.toString().contains("Lobo Alfa"))
            val authored = JourneyCatalogue.world1.act(3).options.first { it.optionId == "opt_j4_ravinas" }.narrativePt
            assertEquals(!isJ5, option.toString().contains(authored))
            // Vida do nível: Alfa 120 / 120 / 144.
            if (isJ5) assertEquals(listOf(120, 120, 144), listOf(vila, caravana, ravinas).map { it.activeCombat!!.enemies.first().maxHp })
            // Chaves de luta, recompensas e o resto das opções não mudam; o orçamento de ameaça vale para as lutas novas.
            for (index in JourneyCatalogue.world1.acts.indices) {
                val base = JourneyCatalogue.world1.act(index)
                val act = EchoRules.effectiveAct(act4, index)
                if (!isJ5) assertSame(base, act)
                assertEquals(base.options.map { it.optionId to it.combat?.let { c -> c.combatKey to c.reward } }, act.options.map { it.optionId to it.combat?.let { c -> c.combatKey to c.reward } })
                assertEquals(base.options.map { it.prova?.kind }, act.options.map { it.prova?.kind })
                val ceiling = ThreatCatalogue.ceilingOf(ThreatCatalogue.budgetOf(JourneyCatalogue.WORLD1_ID, index)!!)
                for (fight in act.options.mapNotNull { it.combat }) assertTrue(fight.combatKey, ThreatCatalogue.encounterCost(fight.enemies) <= ceiling)
            }
        }
    }

    @Test
    fun volteriaAndRemoteStayUnchanged() {
        assertSame(RulesetCatalogue.rulesetJ2, RulesetCatalogue.localJourneyRuleset)
        assertSame(RulesetCatalogue.rulesetJ1, RulesetCatalogue.remoteJourneyRuleset)
        assertSame(j4, RulesetCatalogue.closedTestJourneyRuleset)
        val keys = j5.duoBreak!!.encounters.keys
        for (index in JourneyCatalogue.volteria.acts.indices) {
            assertTrue(JourneyCatalogue.volteria.act(index).options.mapNotNull { it.combat?.combatKey }.none { it in keys })
        }
        for (config in RulesetCatalogue.supportedRulesets.values) {
            assertNull(config.rulesetVersion, config.duoBreak)
            for (level in 1..5) assertNull(JourneyBalance.levelConfig(config, level).duoBreak)
        }
        // O nível só troca a Guarda e o Golpe da Sentinela com a Quebra ligada.
        val guard = listOf(14, 15, 16, 18, 20); val strike = listOf(14, 15, 16, 17, 18); val heavy = listOf(20, 21, 23, 25, 26)
        for (level in 1..5) {
            val old = JourneyBalance.levelConfig(j4, level); val new = JourneyBalance.levelConfig(j5, level)
            assertEquals(JourneyBalance.enemyScale(level).sentinelaGuardGain, old.sentinelaGuardGain)
            assertEquals(guard[level - 1], new.sentinelaGuardGain)
            assertEquals(strike[level - 1], new.sentinelaStrikeDamage)
            assertEquals(heavy[level - 1], new.duoBreak!!.sentinelaHeavyStrikeDamage)
        }
    }

    @Test
    fun j5IsLocalCandidateOnly() {
        val v = "5.0-J.5"
        assertEquals(v, j5.rulesetVersion)
        assertSame(j5, RulesetCatalogue.candidateRulesets[v])
        assertSame(j5, RulesetCatalogue.localPlaytestRulesets[v])
        assertFalse(v in RulesetCatalogue.supportedRulesets)
        assertFalse(RulesetCatalogue.isSupported(v, j5.contentVersion))
        assertNull(RulesetCatalogue.rulesetFor(v))
        assertTrue(RulesetCatalogue.isLocallyPlayable(v, j5.contentVersion))
        // Fora da Quebra e da identificação, o J.5 é o J.4.
        assertEquals(j4, j5.copy(rulesetVersion = j4.rulesetVersion, contentVersion = j4.contentVersion, duoBreak = null))
    }
}
