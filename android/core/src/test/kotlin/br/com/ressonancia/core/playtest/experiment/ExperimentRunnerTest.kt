package br.com.ressonancia.core.playtest.experiment

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.playtest.DecisionProbe
import br.com.ressonancia.core.playtest.DuoBreakMeasure
import br.com.ressonancia.core.playtest.SidegradeParity
import br.com.ressonancia.core.playtest.experiment.ExperimentRunner.Arm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * BE-4: a bancada reproduz, semente a semente, o harness que gerou a medição r1 da J.5 (`DuoBreakMeasure`) e a sonda de decisões
 * (`DecisionProbe.probeFight`); as médias da r1 (1.000 sementes) só se comparam na rodada opt-in `EXPERIMENT_R1=1`.
 */
class ExperimentRunnerTest {

    /** Poucas sementes: cada luta da bancada é a mesma luta da medição r1 (mesmo estado inicial, mesmas jogadas, mesmos números). */
    @Test
    fun rowsAreTheJ5MeasurementRowsOnFewSeeds() {
        val spec = ExperimentRunner.j5(seeds = 1L..2L, probeSeeds = LongRange.EMPTY)
        var checked = 0
        for (fight in ExperimentRunner.standardFights) {
            val old = DuoBreakMeasure.fights.single { it.key == fight.key }
            for (arm in Arm.entries) {
                val config = ExperimentRunner.configOf(spec, arm)
                assertEquals("composição de ${fight.key}", old.enemies(config), ExperimentRunner.enemiesOf(fight, config, emptyMap()))
                for ((duo, pair) in spec.duos) for (seed in spec.seeds) {
                    val mine = ExperimentRunner.play(spec, arm, fight, duo, seed)
                    val theirs = DuoBreakMeasure.play(old, pair, seed, config)
                    val label = "${arm.label} ${fight.key} $duo #$seed"
                    assertEquals(label, theirs.turns, mine.turns)
                    assertEquals(label, theirs.defeat, mine.defeat)
                    assertEquals(label, theirs.hpLossPct, mine.hpLossPct, 0.0)
                    assertEquals(label, theirs.blows, mine.blows)
                    assertEquals(label, theirs.broken, mine.broken)
                    assertEquals(label, theirs.chargedKilled, mine.chargedKilled)
                    assertEquals(label, theirs.alphaEarly, mine.alphaEarly)
                    assertEquals(label, theirs.ilsaFellTurn2, mine.ilsaFellT2)
                    assertEquals(label, theirs.maxCharged, mine.maxCharged)
                    checked++
                }
            }
        }
        assertEquals(6 * 2 * 8 * 2, checked)
    }

    /** A sonda por composição: os pontos da bancada são os de `DecisionProbe.probeFight` nos mesmos estados. */
    @Test
    fun probeIsTheDecisionProbeOnTheSameStates() {
        val spec = ExperimentRunner.j5(seeds = 1L..2L, probeSeeds = 1L..2L)
        for (key in listOf("caravana", "kael")) for (arm in Arm.entries) for (seed in 1L..2L) {
            val fight = ExperimentRunner.standardFights.single { it.key == key }
            val row = ExperimentRunner.play(spec, arm, fight, ExperimentRunner.BOT_BOT, seed)
            val expected = DecisionProbe.probeFight(DecisionProbe.spec(key), seed, ExperimentRunner.configOf(spec, arm))
            assertEquals("${arm.label} $key #$seed", expected, row.probePoints)
        }
        // Other duos are not probed.
        val coop = ExperimentRunner.play(spec, Arm.BASE, ExperimentRunner.standardFights.first(), "coop+coop", 1L)
        assertEquals(null, coop.probePoints)
    }

    /** Uma rodada pequena com sobreposição de encontros: forma do CSV e do md, determinismo e o resumo do turno coerente. */
    @Test
    fun smallRunWithAnEncounterOverlayIsDeterministicAndComplete() {
        val fights = ExperimentRunner.standardFights.filter { it.key in setOf("vila", "caravana") }
        val duos = ExperimentRunner.standardDuos.filterKeys { it in setOf("nov+nov", ExperimentRunner.BOT_BOT) }
        val spec = ExperimentRunner.Spec(
            "molde-teste", RulesetCatalogue.rulesetJ4, RulesetCatalogue.rulesetJ5,
            candidateEncounters = mapOf("vila" to listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)),
            fights = fights, duos = duos, seeds = 1L..3L, probeSeeds = 1L..1L
        )
        val a = ExperimentRunner.run(spec)
        val b = ExperimentRunner.run(spec)
        val csv = ExperimentRunner.csv(a)
        assertEquals("determinística", csv, ExperimentRunner.csv(b))
        val lines = csv.trimEnd().lines()
        assertEquals(ExperimentRunner.CSV_HEADER, lines.first())
        assertEquals(2 * 2 * 2 * 3, lines.size - 1)
        assertEquals("a sobreposição vale só no candidato", 3, a.rows.first { it.arm == Arm.CANDIDATE && it.fight == "vila" }.let {
            ExperimentRunner.enemiesOf(fights.first(), spec.candidate, spec.candidateEncounters).size })
        for (r in a.rows) {
            assertTrue("evitado ≤ anunciado: $r", r.avoided <= r.announced)
            assertTrue(r.dealt > 0)
            assertEquals(r.duo == ExperimentRunner.BOT_BOT && r.seed == 1L, r.probePoints != null)
        }
        val md = ExperimentRunner.markdown(a)
        for (needle in listOf("## vila: ", "Lobo Alfa + Eco-Lobo + Eco-Lobo", "## caravana", "Dano evitado por turno", "## Sonda de decisões", "| **todas** |")) {
            assertTrue("md sem \"$needle\"", md.contains(needle))
        }
    }

    /** Bateria opt-in: `EXPERIMENT=1`, `EXPERIMENT_SPEC` (padrão `j5`), `EXPERIMENT_SEEDS` (1000) e `EXPERIMENT_PROBE_SEEDS` (200; 0 = sem sonda). */
    @Test
    fun optInExperiment() {
        assumeTrue("bancada de experimentos é opt-in: defina EXPERIMENT=1", System.getenv("EXPERIMENT") == "1")
        val n = System.getenv("EXPERIMENT_SEEDS")?.toLongOrNull() ?: 1000L
        val p = System.getenv("EXPERIMENT_PROBE_SEEDS")?.toLongOrNull() ?: 200L
        val make = ExperimentRunner.registered.getValue(System.getenv("EXPERIMENT_SPEC") ?: "j5")
        val dir = ExperimentRunner.write(ExperimentRunner.run(make(1L..n, if (p <= 0) LongRange.EMPTY else 1L..p)))
        println("experimento gravado em $dir")
    }

    /**
     * Opt-in `EXPERIMENT_R1=1`: a J.5 com as 1.000 sementes da r1, sem sonda, e as linhas da tabela "Lutas, por dupla" no formato da r1.
     * Cada linha é casada só dentro da seção `### <luta>:` da r1 (uma linha igual em outra luta não conta). Grava `r1-comparacao.md` com
     * as linhas diferentes e falha se alguma das 48 linhas (8 duplas × 6 lutas) não for idêntica.
     */
    @Test
    fun optInReproduceR1() {
        assumeTrue("comparação com a r1 é opt-in: defina EXPERIMENT_R1=1", System.getenv("EXPERIMENT_R1") == "1")
        val result = ExperimentRunner.run(ExperimentRunner.j5(seeds = 1L..1000L, probeSeeds = LongRange.EMPTY))
        val r1 = File(SidegradeParity.projectRoot(), "entregas/evidencias-0.8.0/quebra-em-dupla-medicao-r1.md").readLines().map { it.trimEnd('\r') }
        val mine = ExperimentRunner.standardFights.flatMap { f -> result.spec.duos.keys.map { d -> Triple(f.key, d, ExperimentRunner.r1Line(result, f, d)) } }
        fun section(k: String) = r1.dropWhile { !it.startsWith("### $k:") }.drop(1).takeWhile { !it.startsWith("### ") && !it.startsWith("## ") }
        val sections = ExperimentRunner.standardFights.associate { it.key to section(it.key) }
        fun matches(t: Triple<String, String, String>) = t.third in sections.getValue(t.first)
        val same = mine.count(::matches)
        val report = buildString {
            appendLine("# Bancada × medição r1 da J.5 (1.000 sementes)")
            appendLine()
            appendLine("Linhas idênticas: $same de ${mine.size}. Tempo: ${DuoBreakMeasure.f(result.seconds)} s.")
            appendLine()
            for ((k, d, line) in mine.filterNot(::matches)) {
                val section = sections.getValue(k)
                appendLine("- $k `$d`")
                appendLine("  - bancada: $line")
                appendLine("  - r1:      ${section.firstOrNull { it.startsWith("| `$d` |") } ?: "(sem linha)"}")
            }
        }
        val dir = File(SidegradeParity.projectRoot(), "android/core/build/reports/experiments").apply { mkdirs() }
        File(dir, "r1-comparacao.md").writeText(report)
        println(report)
        assertEquals("linhas da bancada iguais às da r1, na seção da própria luta", mine.size, same)
    }
}
