package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.RulesetCatalogue
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * PT2 harness: many complete LOCAL_DUO adventures with two simulated humans.
 * Default suite: a few seeds, strict (0 invariant violations). The long campaign is opt-in through
 * core/pt2-run.properties or env PT2_SEEDS / PT2_SEED_START / PT2_LABEL / PT2_STRICT (e.g. PT2_SEEDS=400).
 * Writes build/reports/pt2/summary-*.md and digests-*.txt.
 */
class DuoPlaytestHarnessTest {
    @Test
    fun manyLocalDuoAdventuresKeepTheEngineInvariants() {
        val fileProps = java.util.Properties().apply { File("pt2-run.properties").takeIf { it.isFile }?.reader()?.use { load(it) } }
        fun prop(k: String, d: String) = System.getProperty(k)
            ?: System.getenv(k.uppercase().replace('.', '_').replace("SEEDSTART", "SEED_START"))
            ?: fileProps.getProperty(k) ?: d
        val n = prop("pt2.seeds", "25").toInt()
        val start = prop("pt2.seedStart", "1").toLong()
        // configForVersion also resolves candidate rulesets (5.0-T.3-cand), which rulesetFor refuses by design.
        val ruleset = RulesetCatalogue.configForVersion(prop("pt2.ruleset", RulesetCatalogue.defaultRuleset.rulesetVersion))
        val stats = PlaytestStats()
        val results = mutableListOf<RunResult>()
        val t0 = System.currentTimeMillis()
        for (i in 0 until n) {
            val seed = start + i
            val cfg = pt2RunConfig(start, i)
            try {
                results += DuoPlaytestRun(cfg, stats, ruleset).run()
            } catch (e: Throwable) {
                stats.violation("HARNESS_OR_ENGINE_EXCEPTION", seed, "${e::class.simpleName}: ${e.message} @ ${e.stackTrace.take(4).joinToString(" <- ")}")
            }
        }
        val elapsed = System.currentTimeMillis() - t0
        val out = File("build/reports/pt2").apply { mkdirs() }
        val md = buildString {
            appendLine("# PT2 — harness dupla local")
            appendLine()
            appendLine("- seeds: $start..${start + n - 1} ($n aventuras) · regras ${ruleset.rulesetVersion} · tempo ${elapsed / 1000}s")
            appendLine("- resultados: " + results.groupingBy { it.outcome }.eachCount())
            appendLine("- rotas: " + results.groupingBy { it.route }.eachCount() + " · fogueira: " + results.groupingBy { it.campfire }.eachCount())
            appendLine("- turnos resolvidos: ${results.sumOf { it.turns }} · comandos: ${results.sumOf { it.commands }}")
            appendLine()
            appendLine("## Resultados por perfil (Rhen+Ilsa)")
            for ((pair, rs) in results.groupBy { "${it.config.rhen}+${it.config.ilsa}" }.toSortedMap()) {
                appendLine("- $pair: ${rs.groupingBy { it.outcome }.eachCount()} turnos médios ${"%.1f".format(rs.map { it.turns }.average())}")
            }
            appendLine()
            appendLine("## Contadores")
            for ((k2, v) in stats.counters) appendLine("- $k2 = $v")
            appendLine()
            appendLine("## Violações (${stats.violations.size})")
            for ((inv, vs) in stats.violations.groupBy { it.invariant }) {
                appendLine("### $inv (${vs.size}, seeds distintas ${vs.map { it.seed }.distinct().size})")
                vs.take(6).forEach { appendLine("- seed ${it.seed}: ${it.detail}") }
            }
            appendLine()
            appendLine("## Fricções (${stats.frictions.size})")
            for ((kind, vs) in stats.frictions.groupBy { it.invariant }) {
                appendLine("### $kind (${vs.size}, seeds distintas ${vs.map { it.seed }.distinct().size})")
                vs.take(6).forEach { appendLine("- seed ${it.seed}: ${it.detail}") }
            }
        }
        File(out, "summary-${start}-${n}.md").writeText(md)
        File(out, "digests-${start}-${n}-${prop("pt2.label", "run")}.txt").writeText(results.joinToString(System.lineSeparator()) { "${it.config.seed} ${it.outcome} ${it.digest}" })
        println(md.take(4000))
        if (prop("pt2.strict", "true") == "true") assertTrue("violações: ${stats.violations.size}", stats.violations.isEmpty())
    }
}
