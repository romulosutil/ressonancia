package br.com.ressonancia.core.rules

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.RemoteProtocol
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * UX-4 (rodada 3, Lote 2), parte do core: [TurnSummary] read from the confirmed events, over the generated states of L1-2
 * ([PlanOutcomeFixtures]) with a whole turn resolved: the partner passes in odd seeds (then the summary must agree with
 * [GameEngine.planOutcome] enemy by enemy) and plays the bridge-7 in even seeds.
 */
class TurnSummaryTest {

    private data class Tally(var turns: Int = 0, var avoided: Int = 0, val byReason: MutableMap<AvoidedBlowReason, Int> = sortedMapOf(), var dealt: Long = 0, var guard: Long = 0)

    private fun partnerPlan(seed: Long, c: PlanOutcomeFixtures.Case): HeroTurnPlan {
        val partner = c.plan.heroId.partner()
        return if (seed % 2 == 1L || c.state.hero(partner).isFallen) HeroTurnPlan(partner)
        else BotPolicies.plan(BotPolicyId.BRIDGE_7, c.state, partner, config = c.config)
    }

    /** The heuristic of the J.5 measurement (`DuoBreakMeasure.alphaKilledByHeroes`), used as an independent oracle of "fell before acting". */
    private fun defeatedBeforeEnemyPhase(id: String, events: List<CombatDomainEvent>): Boolean {
        val dead = events.indexOfFirst { it is CombatDomainEvent.EnemyDefeated && it.enemyId == id }
        val afterHeroes = events.indexOfFirst {
            it is CombatDomainEvent.DamageDealtToHero || it is CombatDomainEvent.GuardGainedByEnemy || it is CombatDomainEvent.DelayedStrikeDetonated ||
                (it is CombatDomainEvent.DamageDealtToEnemy && it.isReaction)
        }
        return dead >= 0 && (afterHeroes < 0 || dead < afterHeroes)
    }

    private fun check(config: RulesetConfig, seeds: LongRange): Pair<Tally, List<String>> {
        val tally = Tally()
        val bad = mutableListOf<String>()
        for (seed in seeds) {
            val c = PlanOutcomeFixtures.case(seed, config)
            val partner = partnerPlan(seed, c)
            val planRhen = if (c.plan.heroId == HeroId.RHEN) c.plan else partner
            val planIlsa = if (c.plan.heroId == HeroId.ILSA) c.plan else partner
            val before = c.state
            val result = GameEngine.resolveTurn(c.state, planRhen, planIlsa, "summary_$seed", setOf(HeroId.RHEN, HeroId.ILSA), c.config)
            val s = TurnSummary.of(result, c.config)
            if (s == null) { bad += "${c.label}: resumo nulo"; continue }
            assertEquals("o resumo não muda o estado (${c.label})", before, c.state)
            if (s != TurnSummary.of(c.state, planRhen, planIlsa, result.events, result.turnNumber, c.config)) bad += "${c.label}: as duas entradas diferem"
            if (s != TurnSummary.of(result)) bad += "${c.label}: config padrão diferente do da luta"
            tally.turns++

            // Damage dealt: the contribution summary of the same result, hero by hero; the rest is the Ressonância.
            val contrib = result.contributionSummary
            for (h in HeroId.entries) {
                if (s.damageDealtByHero.getValue(h) != contrib.forHero(h).totalOffensiveOutput) bad += "${c.label}: dano de ${h.name} ≠ contribuição"
                if (s.guardAbsorbedByHero.getValue(h) != contrib.forHero(h).damageAbsorbedByOwnGuard) bad += "${c.label}: Guarda de ${h.name} ≠ contribuição"
            }
            val resonance = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.isResonance }.sumOf { it.hpLost + it.absorbedByGuard }
            if (s.damageDealtWithoutHero != resonance) bad += "${c.label}: dano sem herói ${s.damageDealtWithoutHero} ≠ Ressonância $resonance"
            if (s.damageDealt != s.damageDealtByHero.values.sum() + s.damageDealtWithoutHero) bad += "${c.label}: soma do dano"
            if (s.guardAbsorbed != s.guardAbsorbedByHero.values.sum()) bad += "${c.label}: soma da Guarda"
            val hpLost = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().sumOf { it.hpLost }
            if (s.heroHpLost != hpLost) bad += "${c.label}: Vida perdida"

            // Announced and avoided.
            if (s.announcedDamage != HeroId.entries.sumOf { PlanOutcomeRules.announcedThreatOn(before, it).total }) bad += "${c.label}: anunciado"
            if (s.avoidedDamage > s.announcedDamage) bad += "${c.label}: evitado ${s.avoidedDamage} > anunciado ${s.announcedDamage}"
            for (a in s.avoided) {
                val start = before.enemies.first { it.instanceId == a.enemyInstanceId }
                if (PlanOutcomeRules.announcedComponents(before, start).sumOf { it.basePlusFuriaDamage } != a.announcedDamage) bad += "${c.label} ${a.enemyInstanceId}: dano anunciado"
                if (result.events.any { it is CombatDomainEvent.DamageDealtToHero && it.sourceEnemyId == a.enemyInstanceId }) {
                    bad += "${c.label} ${a.enemyInstanceId}: evitado (${a.reason}) e ainda bateu"
                }
                val fellByOracle = defeatedBeforeEnemyPhase(a.enemyInstanceId, result.events)
                if ((a.reason == AvoidedBlowReason.FELL) != fellByOracle) bad += "${c.label} ${a.enemyInstanceId}: ${a.reason} × oráculo caiu=$fellByOracle"
                tally.avoided++
                tally.byReason.merge(a.reason, 1, Int::plus)
            }
            // Conversely, every enemy that would act and fell before the enemies' turn is in the list as FELL.
            for (e in before.enemies.filter { it.isAlive && PlanOutcomeRules.announcedComponents(before, it).isNotEmpty() }) {
                if (defeatedBeforeEnemyPhase(e.instanceId, result.events) && e.instanceId !in s.fellBeforeActing) bad += "${c.label} ${e.instanceId}: caiu antes e não consta"
            }
            // Partner passing: the summary and the plan's own outcome agree enemy by enemy.
            if (seed % 2 == 1L) {
                val outcome = GameEngine.planOutcome(before, c.plan, c.config)
                val expected = outcome.enemies.filter { it.fallsBeforeActing || it.intentionCancelledByPlan }.associate { it.enemyInstanceId to it.avoidedAnnouncedDamage }
                if (s.avoided.associate { it.enemyInstanceId to it.announcedDamage } != expected) bad += "${c.label}: evitado × planOutcome $expected"
            }
            tally.dealt += s.damageDealt
            tally.guard += s.guardAbsorbed
        }
        return tally to bad
    }

    @Test
    fun summaryAgreesWithTheEventsInManySeedsOfJ4() {
        val (tally, bad) = check(RulesetCatalogue.rulesetJ4, 1L..400L)
        println("TurnSummaryTest 5.0-J.4: $tally divergências=${bad.size}")
        assertEquals(bad.take(10).joinToString("\n"), 0, bad.size)
        assertEquals(400, tally.turns)
        assertTrue("amostra sem inimigo derrubado antes de agir: $tally", (tally.byReason[AvoidedBlowReason.FELL] ?: 0) > 0)
        assertTrue("amostra sem controle: $tally", (tally.byReason[AvoidedBlowReason.CONTROLLED] ?: 0) > 0)
        assertTrue(tally.dealt > 0 && tally.guard > 0)
    }

    @Test
    fun summaryAgreesWithTheEventsInManySeedsOfJ5() {
        val (tally, bad) = check(RulesetCatalogue.rulesetJ5, 1L..300L)
        println("TurnSummaryTest 5.0-J.5: $tally divergências=${bad.size}")
        assertEquals(bad.take(10).joinToString("\n"), 0, bad.size)
        assertTrue("amostra sem inimigo derrubado antes de agir: $tally", (tally.byReason[AvoidedBlowReason.FELL] ?: 0) > 0)
    }

    /** The case of the strip: "evitaram 12 (Lobo 1 caiu antes)". */
    @Test
    fun anEnemyThatFallsBeforeActingCountsAsAvoided() {
        val config = RulesetCatalogue.rulesetJ4
        val setup = GameEngine.setupCombat("summary_fell", "a1", 11L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = config)
        val state = setup.copy(enemies = setup.enemies.mapIndexed { i, e -> if (i == 0) e.copy(hp = 1, guard = 0) else e })
        val wolf = state.enemies[0]
        val announced = PlanOutcomeRules.announcedComponents(state, wolf).sumOf { it.basePlusFuriaDamage }
        assertTrue("o lobo 1 anuncia dano", announced > 0)
        // The first card of Rhen's hand that fells it by itself (the engine decides, through the preview walk).
        val plan = state.rhen.hand.asSequence().map { stack ->
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(wolf.instanceId)), PlannedAction.pass(), PlannedAction.pass()))
        }.first { GameEngine.planOutcome(state, it, config).enemy(wolf.instanceId)!!.fallsBeforeActing }
        val result = GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "summary_fell_1", setOf(HeroId.RHEN, HeroId.ILSA), config)
        val s = TurnSummary.of(result, config)!!

        assertEquals(listOf(wolf.instanceId), s.fellBeforeActing)
        val blow = s.avoided.single()
        assertEquals(AvoidedBlowReason.FELL, blow.reason)
        assertEquals(EnemyKind.ECO_LOBO, blow.enemyKind)
        assertEquals(announced, blow.announcedDamage)
        assertEquals(announced, s.avoidedDamage)
        assertFalse(result.events.any { it is CombatDomainEvent.DamageDealtToHero && it.sourceEnemyId == wolf.instanceId })
        // The other wolf acted: it is not avoided, and its blow is what the heroes took (Guarda + Vida + Postura).
        assertTrue(result.events.any { it is CombatDomainEvent.DamageDealtToHero && it.sourceEnemyId == state.enemies[1].instanceId })
        assertEquals(s.announcedDamage, announced + PlanOutcomeRules.announcedComponents(state, state.enemies[1]).sumOf { it.basePlusFuriaDamage })
        assertTrue(s.damageDealtByHero.getValue(HeroId.RHEN) >= 1)
        assertEquals(0, s.damageDealtByHero.getValue(HeroId.ILSA))
    }

    @Test
    fun resultsWithoutAHeroOrEnemyPhaseHaveNoSummary() {
        val config = RulesetCatalogue.rulesetJ4
        val state = GameEngine.setupCombat("summary_null", "a1", 3L, listOf(EnemyKind.ECO_LOBO), config = config)
        val result = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "r1", config = config)
        assertNotNull(TurnSummary.of(result, config))
        // An old save without the start state, and the replay of an already confirmed turn.
        assertNull(TurnSummary.of(result.copy(presentationStartState = null), config))
        assertNull(TurnSummary.of(GameEngine.resolveTurn(result.nextState, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "r1", config = config), config))
        // Events that are not the ones of this start (another turn's): refused, never a wrong sum.
        val other = GameEngine.resolveTurn(result.nextState, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "r2", config = config)
        val start = result.presentationStartState!!
        val withAction = BotPolicies.plan(BotPolicyId.BRIDGE_7, start, HeroId.RHEN, config = config)
        assertNull(TurnSummary.of(start, withAction, start.planIlsa, other.events, config = config))
        // The continuation of an excess discard starts outside PLANNING.
        assertNull(TurnSummary.of(start.copy(phase = CombatPhase.AWAITING_EXCESS_DISCARD), start.planRhen, start.planIlsa, result.events, config = config))
    }

    @Test
    fun theSummaryIsNotPartOfAnySerializedShape() {
        assertFalse(TurnSummary::class.java.annotations.any { it.annotationClass.simpleName == "Serializable" })
        val config = RulesetCatalogue.rulesetJ4
        val state = GameEngine.setupCombat("summary_json", "a1", 5L, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = config)
        val plan = BotPolicies.plan(BotPolicyId.BRIDGE_7, state, HeroId.RHEN, config = config)
        val result = GameEngine.resolveTurn(state, plan, HeroTurnPlan(HeroId.ILSA), "json_1", config = config)
        val before = RemoteProtocol.json.encodeToString(result)
        TurnSummary.of(result, config)
        assertEquals("ler o resumo não muda o resultado", before, RemoteProtocol.json.encodeToString(result))
        assertFalse(before.contains("avoided"))
    }

    @Test
    fun heroesStandingFollowsHeroEntries() {
        val config = RulesetCatalogue.rulesetJ4
        val state = GameEngine.setupCombat("roster", "a1", 1L, listOf(EnemyKind.ECO_LOBO), config = config)
        assertEquals(HeroId.entries, heroesStanding(state))
        assertTrue(allHeroesStanding(state))
        val ilsaDown = state.updateHero(HeroId.ILSA) { it.copy(hp = 0) }
        assertEquals(listOf(HeroId.RHEN), heroesStanding(ilsaDown))
        assertFalse(allHeroesStanding(ilsaDown))
        // The same condition the Quebra em Dupla uses for "available".
        for (s in listOf(state, ilsaDown)) assertEquals(!s.rhen.isFallen && !s.ilsa.isFallen, allHeroesStanding(s))
    }
}
