package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * L1-6 (rodada 2), criterion of the reviewer: the forecast read in turn T equals the reveal of T+1, for 12 turns, for every cycle
 * profile (5.0-J.5 included: Lobo Alfa, Chamado da Matilha, Sentinela), with and without control. With a control (or a Carga cut, or the
 * calling Alfa felled) the reveal must be the alternative the forecast declared for that event, or the forecast itself when it declared
 * none; and the forecast read after the event must equal the reveal. Without interference, [IntentionForecast.turnsUntilCharged] must
 * count down to the charged blow it announced.
 */
class EnemyForecastTest {

    private enum class Disturb { NONE, CONTROL, CHARGE_CUT, CALLER_FALLS }

    private data class Scenario(
        val label: String,
        val base: RulesetConfig,
        val enemies: List<EnemyKind>,
        val eraId: String = EraCatalogue.PRESENTE,
        val openingCharge: Int = 0
    )

    private data class Report(var compared: Int = 0, var charged: Int = 0, var disturbed: Int = 0, var alternativesUsed: Int = 0)

    private val j4 = RulesetCatalogue.rulesetJ4
    private val j5 = RulesetCatalogue.rulesetJ5
    private val j2 = RulesetCatalogue.rulesetJ2

    private val pack = Scenario("J.5 Lobo Alfa + 2 Eco-Lobos", j5, listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
    private val packSentinela = Scenario("J.5 Lobo Alfa + Sentinela de Lasca", j5, listOf(EnemyKind.LOBO_ALFA, EnemyKind.SENTINELA_LASCA))
    private val j5Sentinela = Scenario("J.5 Sentinela de Lasca + Eco-Lobo", j5, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO))
    private val j4Wolves = Scenario("J.4 3 Eco-Lobos", j4, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO))
    private val j4Sentinela = Scenario("J.4 Sentinela de Lasca + Eco-Lobo", j4, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO))
    private val elites = listOf(
        Scenario("J.4 Sentinela Ancestral", j4, listOf(EnemyKind.SENTINELA_ANCESTRAL)),
        Scenario("J.4 Sentinela Ancestral Carga 2", j4, listOf(EnemyKind.SENTINELA_ANCESTRAL), openingCharge = 2),
        Scenario("J.5 Sentinela Ancestral", j5, listOf(EnemyKind.SENTINELA_ANCESTRAL), openingCharge = 1),
        Scenario("J.2 Voltéria Executor Cromo", j2, listOf(EnemyKind.EXECUTOR_CROMO), eraId = EraCatalogue.FUTURO_VOLTERIA)
    )
    private val volteria = Scenario(
        "J.2 Voltéria 2 Drones + Segurança", j2,
        listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA, EnemyKind.SEGURANCA_CROMADO), eraId = EraCatalogue.FUTURO_VOLTERIA
    )
    private val cycleScenarios = listOf(j4Wolves, j4Sentinela, pack, packSentinela, j5Sentinela, volteria)

    /** The fight of [sc] with the real setup, the heroes' Vida raised to cross 12 turns passing and empty hands (as in DuoBreakFixtures). */
    private fun fight(sc: Scenario): CombatState {
        val mods = JourneyBalance.modifiersFor(1, emptyList(), 5000, 4000, eraId = sc.eraId)
        val base = GameEngine.setupCombat("forecast", "a1", 41L, sc.enemies, bossOpeningCharge = sc.openingCharge,
            config = JourneyBalance.deriveConfig(sc.base, mods)).copy(modifiers = mods)
        return base.copy(
            rhen = base.rhen.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
    }

    private fun revealedStep(state: CombatState, enemy: EnemyCombatState) = ForecastStep(
        intentionId = enemy.currentIntention.intentionId,
        titlePt = enemy.currentIntention.titlePt,
        isCharged = enemy.currentIntention.isSpecial || DuoBreakRules.progress(state, enemy.instanceId) != null
    )

    private fun run(sc: Scenario, disturb: Disturb): Report {
        val report = Report()
        var s = fight(sc)
        var previous: Map<String, IntentionForecast> = emptyMap()
        var alphaFelled = false
        for (t in 1..12) {
            assertEquals("${sc.label} T$t", CombatPhase.PLANNING, s.phase)
            val cfg = RulesetCatalogue.configFor(s)
            val forecast = EnemyForecast.forecast(s, cfg).associateBy { it.enemyInstanceId }
            val expectedIds = s.enemies.filter { it.isAlive && EnemySkinCatalogue.profileOf(it.kind) != EnemyKind.KAEL }.map { it.instanceId }
            assertEquals("${sc.label} T$t: um prenúncio por inimigo vivo", expectedIds, forecast.keys.toList())

            // Common profiles: a control or a Carga cut never changes their cycle, so they declare no such caveat.
            for (e in s.enemies.filter { it.isAlive && !it.kind.isBossOrElite }) {
                val caveats = forecast.getValue(e.instanceId).alternatives.map { it.caveat }
                assertTrue("${sc.label} T$t ${e.instanceId}: $caveats", caveats.all { it == ForecastCaveat.CALLER_FALLS })
            }

            // Countdown of the charged blow, read without interference.
            if (disturb == Disturb.NONE) {
                for ((id, f) in forecast) {
                    assertEquals("${sc.label} T$t $id: carregado ⇔ falta 1", f.next.isCharged, f.turnsUntilCharged == 1)
                    val before = previous[id] ?: continue
                    when (val k = before.turnsUntilCharged) {
                        null -> assertTrue("${sc.label} T$t $id", f.turnsUntilCharged == null || f.turnsUntilCharged == EnemyForecast.HORIZON_TURNS)
                        1 -> Unit
                        else -> assertEquals("${sc.label} T$t $id: contagem regressiva", k - 1, f.turnsUntilCharged)
                    }
                }
            }

            // The event of this turn, applied with the engine's own functions to the planning state.
            val happened = mutableMapOf<String, Pair<ForecastCaveat, Int>>()
            var disturbed = s
            val living = s.enemies.filter { it.isAlive }
            when (disturb) {
                Disturb.NONE -> Unit
                Disturb.CONTROL -> {
                    val target = living[t % living.size]
                    val (after, applied) = DamageAndEffectsRules.applyControlToEnemy(
                        s, target.instanceId, ignoreResistance = t % 2 == 0, controlLabelPt = "Congelar", eventsOut = mutableListOf(), config = cfg
                    )
                    if (applied) {
                        disturbed = after
                        happened[target.instanceId] = ForecastCaveat.CONTROL to 0
                    }
                }
                Disturb.CHARGE_CUT -> {
                    val elite = living.firstOrNull { it.kind.isBossOrElite && it.charge > 0 }
                    if (elite != null && t % 3 != 0) {
                        val cut = 1 + t % elite.charge
                        val reduced = DamageAndEffectsRules.reduceBossCharge(elite, cut, "Reescrever Destino", mutableListOf(), cfg)
                        disturbed = s.copy(enemies = s.enemies.map { if (it.instanceId == elite.instanceId) reduced else it })
                        happened[elite.instanceId] = ForecastCaveat.CHARGE_CUT to cut
                    }
                }
                Disturb.CALLER_FALLS -> {
                    val called = forecast.values.filter { it.alternative(ForecastCaveat.CALLER_FALLS) != null }
                    if (!alphaFelled && called.isNotEmpty()) {
                        val alpha = living.first { it.kind == EnemyKind.LOBO_ALFA }
                        disturbed = DamageAndEffectsRules.applyDamageToEnemy(
                            state = s, sourceHeroId = HeroId.RHEN, sourceLabelPt = "Teste", targetEnemyId = alpha.instanceId,
                            baseDamage = 9_999, isAttackCard = false, isBridgeCard = false, removesGuardBeforeHit = true,
                            isFixedReactionOrResonance = true, isReaction = false, isResonance = false, eventsOut = mutableListOf(), config = cfg
                        )
                        check(disturbed.enemies.none { it.instanceId == alpha.instanceId && it.isAlive })
                        called.forEach { happened[it.enemyInstanceId] = ForecastCaveat.CALLER_FALLS to 0 }
                        alphaFelled = true
                    }
                }
            }
            if (happened.isNotEmpty()) report.disturbed++
            val forecastAfter = EnemyForecast.forecast(disturbed, cfg).associateBy { it.enemyInstanceId }

            val next = GameEngine.resolveTurn(
                disturbed, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "forecast_t$t", setOf(HeroId.RHEN, HeroId.ILSA), cfg
            ).nextState

            for ((id, f) in forecast) {
                val enemy = next.enemies.first { it.instanceId == id }
                if (!enemy.isAlive) continue
                val revealed = revealedStep(next, enemy)
                val event = happened[id]
                val alternative = event?.let { (caveat, cut) -> f.alternative(caveat, cut) }
                val expected = alternative?.next ?: f.next
                assertEquals("${sc.label} T$t→T${t + 1} $id ${disturb.name} evento=$event", expected, revealed)
                if (alternative != null) report.alternativesUsed++
                // What the forecast promised for the event is what it says once the event happened.
                val after = forecastAfter.getValue(id)
                assertEquals("${sc.label} T$t $id: prenúncio depois do evento", revealed, after.next)
                if (event != null) assertEquals("${sc.label} T$t $id: contagem depois do evento", alternative?.turnsUntilCharged ?: f.turnsUntilCharged, after.turnsUntilCharged)
                report.compared++
                if (revealed.isCharged) report.charged++
            }
            previous = forecast
            s = next
        }
        return report
    }

    @Test
    fun forecastEqualsNextRevealFor12TurnsWithoutInterference() {
        for (sc in cycleScenarios + elites) {
            val r = run(sc, Disturb.NONE)
            println("EnemyForecastTest NONE ${sc.label}: $r")
            assertTrue("${sc.label}: $r", r.compared >= 12 * sc.enemies.size)
        }
    }

    @Test
    fun forecastEqualsNextRevealFor12TurnsWithControl() {
        for (sc in cycleScenarios + elites) {
            val r = run(sc, Disturb.CONTROL)
            println("EnemyForecastTest CONTROL ${sc.label}: $r")
            assertTrue("${sc.label}: $r", r.disturbed >= 4)
        }
    }

    @Test
    fun eliteForecastDeclaresControlAndChargeCut() {
        for (sc in elites) {
            val control = run(sc, Disturb.CONTROL)
            val cut = run(sc, Disturb.CHARGE_CUT)
            println("EnemyForecastTest CHARGE_CUT ${sc.label}: $cut")
            // The Carga of an elite is changed by those events: the forecast has to have declared it at least once.
            assertTrue("${sc.label}: $control", control.alternativesUsed > 0)
            assertTrue("${sc.label}: $cut", cut.alternativesUsed > 0)
        }
    }

    @Test
    fun packAnswerIsConditionalOnTheCallingAlpha() {
        for (sc in listOf(pack, packSentinela)) {
            val r = run(sc, Disturb.CALLER_FALLS)
            println("EnemyForecastTest CALLER_FALLS ${sc.label}: $r")
            assertTrue("${sc.label}: $r", r.alternativesUsed >= sc.enemies.size - 1)
        }
    }

    @Test
    fun chargedBlowsOfJ5AndElitesAreCounted() {
        for (sc in listOf(pack, packSentinela, j5Sentinela) + elites) {
            val r = run(sc, Disturb.NONE)
            assertTrue("${sc.label}: nenhum golpe carregado em 12 turnos ($r)", r.charged >= 2)
        }
        // The Alfa calls at T+1 when its forecast says so; the pack answers at the same turn.
        val s = fight(pack)
        val f = EnemyForecast.forecast(s).associateBy { it.enemyInstanceId }
        val alpha = s.enemies.first { it.kind == EnemyKind.LOBO_ALFA }
        assertEquals(DuoBreakRules.ALPHA_CALL, f.getValue(alpha.instanceId).next.intentionId)
        assertEquals("Chamado da Matilha", f.getValue(alpha.instanceId).next.titlePt)
        for (wolf in s.enemies.filter { it.kind == EnemyKind.ECO_LOBO }) {
            val wf = f.getValue(wolf.instanceId)
            assertEquals(DuoBreakRules.PACK_RESPONSE, wf.next.intentionId)
            assertTrue(wf.alternative(ForecastCaveat.CALLER_FALLS) != null)
        }
    }

    @Test
    fun kaelIsLeftOut() {
        val s = fight(Scenario("J.4 Kael", j4, listOf(EnemyKind.KAEL)))
        assertTrue(EnemyForecast.forecast(s).isEmpty())
    }

    @Test
    fun forecastReadsNoRngAndChangesNothing() {
        for (sc in cycleScenarios + elites + Scenario("J.4 Kael", j4, listOf(EnemyKind.KAEL))) {
            var s = fight(sc)
            repeat(4) {
                val copy = s.copy()
                EnemyForecast.forecast(s)
                assertEquals(sc.label, copy, s)
                val plain = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "p$it", setOf(HeroId.RHEN, HeroId.ILSA))
                EnemyForecast.forecast(s)
                val again = GameEngine.resolveTurn(s, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "p$it", setOf(HeroId.RHEN, HeroId.ILSA))
                assertEquals(sc.label, plain.nextState, again.nextState)
                assertEquals(sc.label, plain.events, again.events)
                s = plain.nextState
            }
        }
    }
}
