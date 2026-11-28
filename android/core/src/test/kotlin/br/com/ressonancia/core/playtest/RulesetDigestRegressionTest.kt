package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Byte-for-byte state digests of 200 complete LOCAL_DUO adventures (PT2 harness, seeds 1..200) per ruleset.
 * T.1: reference produced by the 0.2.3 code before 5.0-T.2 existed; a T.1 save/room must keep playing exactly so.
 * T.2: reference generated when T.2 was introduced (0.2.4), for future regressions.
 * Env PT2_DIGEST_WRITE=1 rewrites build/reports/pt2/digests-<ruleset>-1-200.txt without comparing.
 */
class RulesetDigestRegressionTest {
    private fun digests(ruleset: RulesetConfig, seeds: Int): List<String> {
        val stats = PlaytestStats()
        val lines = (0 until seeds).map { i ->
            val r = DuoPlaytestRun(pt2RunConfig(1L, i), stats, ruleset).run()
            "${r.config.seed} ${r.outcome} ${r.digest}"
        }
        assertTrue("violações ${ruleset.rulesetVersion}: ${stats.violations.take(3)}", stats.violations.isEmpty())
        return lines
    }

    private fun reference(name: String): List<String> =
        javaClass.getResourceAsStream("/digests/$name")!!.bufferedReader().readLines().map { it.trimEnd('\r') }.filter { it.isNotBlank() }

    private fun check(ruleset: RulesetConfig, resource: String) {
        val actual = digests(ruleset, 200)
        File("build/reports/pt2").apply { mkdirs() }.resolve("digests-${ruleset.rulesetVersion}-1-200.txt")
            .writeText(actual.joinToString("\n"))
        if (System.getenv("PT2_DIGEST_WRITE") == "1") return
        val expected = reference(resource)
        assertEquals(200, expected.size)
        val diverging = expected.indices.filter { expected[it] != actual[it] }
        assertTrue("${ruleset.rulesetVersion}: ${diverging.size} digests divergem; 1ª: ${diverging.firstOrNull()?.let { "${expected[it]} -> ${actual[it]}" }}",
            diverging.isEmpty())
    }

    @Test
    fun t1AdventuresKeepTheExactPre024Digests() = check(RulesetCatalogue.rulesetT1, "duo-5.0-T.1-seeds-1-200.txt")

    @Test
    fun t2AdventuresMatchTheirRecordedDigests() = check(RulesetCatalogue.rulesetT2, "duo-5.0-T.2-seeds-1-200.txt")
}
