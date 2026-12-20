package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.DuoBreakMeasure.COOP
import br.com.ressonancia.core.playtest.DuoBreakMeasure.duos
import br.com.ressonancia.core.playtest.DuoBreakMeasure.fights
import br.com.ressonancia.core.playtest.DuoBreakMeasure.j4
import br.com.ressonancia.core.playtest.DuoBreakMeasure.j5
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** O que torna o [DuoBreakTuningHarness] confiável: a luta inteira usa o config recebido, e sem ajuste nada muda. */
class DuoBreakTuningTest {
    private val seeds = 1L..3L
    private val everything = BreakTuning(BreakTuning.FIELDS.associateWith { if (it in listOf("alphaBreak", "sentinelaBreak", "marco", "juizo")) 4 else 25 } + ("alphaHp" to 137))

    /** Com uma versão de regras que não existe, reler o catálogo lança erro: só passa se resolução, bot e perfis usam o config passado. */
    @Test
    fun wholeFightUsesTheGivenConfigAndNeverRereadsTheCatalogue() {
        for (spec in fights) for ((_, pair) in duos) for (seed in seeds) for (t in listOf(BreakTuning.NONE, everything)) {
            val normal = DuoBreakMeasure.play(spec, pair, seed, j5, tuning = t)
            assertEquals(normal, DuoBreakMeasure.play(spec, pair, seed, j5, tuning = t, prepare = { it.copy(rulesetVersion = "versao-inexistente") }))
        }
    }

    @Test
    fun aHugeThresholdDropsTheBreakRateToZero() {
        val huge = BreakTuning(listOf("alphaBreak", "sentinelaBreak", "marco", "juizo").associateWith { 99 })
        fun broken(t: BreakTuning) = fights.sumOf { spec -> duos.values.sumOf { pair -> seeds.sumOf { DuoBreakMeasure.play(spec, pair, it, j5, tuning = t).broken } } }
        assertTrue(broken(BreakTuning.NONE) > 0)
        assertEquals(0, broken(huge))
    }

    /** Reabrir o turno 1 com os números do próprio catálogo não muda a luta nem a jornada. */
    @Test
    fun catalogueNumbersAreNeutral() {
        for (spec in fights) for (seed in seeds) {
            val (state, config) = DuoBreakMeasure.start(spec, seed, j5)
            assertEquals(state, BreakTuning.NONE.reopen(state, config))
        }
        val scenario = JourneyPlaytestHarness.Scenario(duos.getValue(COOP), GameMode.LOCAL_DUO, JourneyPlaytestHarness.DeckPolicy.DEFAULT,
            JourneyPlaytestHarness.OwnedPolicy.BASE, deckOverride = DeckSelection.defaultFor(j5))
        fun shas(t: LevelTuning?) = JourneyPlaytestHarness.runJourney(5L, scenario, config = j5, fightSetup = t?.let { it::setup }).combats.map { it.toString() }
        assertEquals(shas(null), shas(LevelTuning(emptyMap())))
    }

    /** No 5.0-J.4 não há quebra para tentar: desligar a tentativa não muda nada. */
    @Test
    fun breakSwitchIsNeutralWithoutTheRule() {
        val pair = duos.getValue(COOP)
        for (spec in fights) for (seed in seeds) assertEquals(
            DuoBreakMeasure.play(spec, pair, seed, j4),
            DuoBreakMeasure.play(spec, pair, seed, j4, planner = { s, c, r -> CoopPlaytestHarness.planTurn(s, pair, c, r, coopBreaks = false) })
        )
    }

    /** 12 turnos sem ninguém agir, nas duas ordens da Sentinela: nunca dois golpes carregados juntos. Diagnóstico, não a regra aprovada. */
    @Test
    fun neverTwoChargedBlowsInTwelveTurns() {
        val expected = mapOf(
            ("rastros" to false) to listOf(3, 6, 9, 12), ("rastros" to true) to listOf(2, 5, 8, 11),
            ("ravinas" to false) to null, ("ravinas" to true) to null
        )
        for ((case, turns) in expected) {
            val (key, opensAtStrike) = case
            val (initial, config) = DuoBreakMeasure.start(fights.first { it.key == key }, 1L, j5, BreakTuning(sentinelaOpensAtStrike = opensAtStrike))
            var state = initial.copy(rhen = initial.rhen.copy(hp = 100_000, maxHp = 100_000), ilsa = initial.ilsa.copy(hp = 100_000, maxHp = 100_000))
            val schedule = sortedMapOf<Int, List<String>>()
            repeat(12) {
                schedule[state.turnNumber] = state.enemies.filter { it.isAlive && it.instanceId in state.duoBreak.breakThresholds }.map { it.currentIntention.titlePt }
                state = GameEngine.resolveTurn(state, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA), "t$it", config = config).nextState
            }
            println("$key opensAtStrike=$opensAtStrike: ${schedule.filterValues { it.isNotEmpty() }}")
            assertEquals(12, schedule.size)
            assertTrue("$case: $schedule", schedule.values.all { it.size <= 1 })
            if (turns != null) assertEquals(turns, schedule.filterValues { it.isNotEmpty() }.keys.toList())
            else assertEquals(listOf(2, 5, 8, 11), schedule.filterValues { it == listOf("Chamado da Matilha") }.keys.toList())
        }
    }
}
