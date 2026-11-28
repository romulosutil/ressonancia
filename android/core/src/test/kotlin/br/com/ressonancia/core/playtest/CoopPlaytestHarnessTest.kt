package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.RulesetCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * PT3 harness (D1 §7 P0.1). Two tests:
 *  - [harnessSmokeRunsT2AndTheCandidate]: always on, tiny (3 seeds, one pair); proves the harness runs the real T.2 and the
 *    5.0-T.3-cand with the resolved config (the harness itself asserts adventure version and configFor(state)).
 *  - [fullRunFromEnvironment]: opt-in with PT3_PLAYTEST=1 (PT3_OUT, PT3_VARIANTS, PT3_SEEDS, PT3_SEED_START, PT3_PAIRS, PT3_CAMPS, PT3_NOISE,
 *    PT3_THREADS). The usual way is the Gradle task :core:pt3Playtest, which runs the same code outside :core:test.
 */
class CoopPlaytestHarnessTest {
    @Test fun harnessSmokeRunsT2AndTheCandidate() {
        val dir = Files.createTempDirectory("pt3-smoke").toFile()
        try {
            CoopPlaytestHarness.run(dir, listOf("T2", "T3-MIN"), seeds = 3, seedStart = 1L,
                pairs = listOf(Profile.BOT to Profile.BOT, Profile.COOP to Profile.EGO), camps = listOf("descansar", "ponte"), noise = null, threads = 2)
            for (v in listOf("T2", "T3-MIN")) {
                val adv = File(dir, "adventures_$v.csv").readLines()
                assertEquals(1 + 2 * 3 * 2 * 2, adv.size) // header + pairs x seeds x routes x camps
                val combats = File(dir, "combats_$v.csv").readLines()
                assertTrue(combats.first().endsWith("tgtRepeat,tgtPairs,impetoR,promoFromSilver,guardRemoved,investidaPlayed"))
                assertTrue(combats.drop(1).all { it.split(',').size == combats.first().split(',').size })
            }
            assertEquals("5.0-T.3-cand", RulesetCatalogue.rulesetT3Cand.rulesetVersion)
        } finally { dir.deleteRecursively() }
    }

    /** Every T.3-cand2 arm and the coopni ablation run, with the attempt column present and no adventure dropped (A7 counts unfinished ones). */
    @Test fun harnessSmokeRunsTheCand2ArmsAndTheCoopniProfile() {
        val dir = Files.createTempDirectory("pt3-smoke-v2").toFile()
        val arms = listOf("T3V2", "V2-noR1", "V2-noE1", "V2-E1strong", "V2-noE2", "V2-noE3", "V2-noE", "V2-F7", "V2-C1", "V2-M8b", "V2-R140")
        try {
            val pairs = listOf(Profile.BOT to Profile.BOT, Profile.NOVATO to Profile.NOVATO, Profile.COOP_NI to Profile.COOP_NI, Profile.COOP to Profile.COOP)
            CoopPlaytestHarness.run(dir, arms, seeds = 3, seedStart = 1L, pairs = pairs, camps = listOf("descansar", "ponte"), noise = null, threads = 2)
            fun rows(arm: String) = File(dir, "combats_$arm.csv").readLines().let { l -> val h = l.first().split(','); l.drop(1).map { r -> h.zip(r.split(',')).toMap() } }
            for (arm in arms) {
                val adv = File(dir, "adventures_$arm.csv").readLines()
                assertEquals(arm, 1 + pairs.size * 3 * 2 * 2, adv.size) // nothing dropped, finished or not
                assertTrue(adv.first().contains("completed")); assertTrue(adv.drop(1).all { it.split(',')[4] in setOf("true", "false") })
                val combats = rows(arm)
                assertTrue(combats.isNotEmpty() && combats.all { it.containsKey("attempt") && it.getValue("attempt").toInt() >= 1 })
                // coopni: the Rhen of that pair never plays the Investida.
                assertEquals(arm, 0, combats.filter { it.getValue("pair") == "coopni+coopni" }.sumOf { it.getValue("investidaPlayed").toInt() })
            }
            // E1 only exists in arms that keep the Ímpeto; E2 (Prata -> Ouro) only with the v2 Elo.
            val impeto = { arm: String -> rows(arm).sumOf { it.getValue("impetoR").toInt() } }
            assertTrue(impeto("T3V2") > 0 && impeto("V2-E1strong") > impeto("T3V2"))
            assertEquals(0, impeto("V2-noE1")); assertEquals(0, impeto("V2-noE"))
            assertTrue(rows("T3V2").sumOf { it.getValue("promoFromSilver").toInt() } > 0)
            for (arm in listOf("V2-noE2", "V2-noE")) assertEquals(arm, 0, rows(arm).sumOf { it.getValue("promoFromSilver").toInt() })
        } finally { dir.deleteRecursively() }
    }

    /** Every T.3-cand3 arm runs; no Ímpeto in any of them; only the Elo override is left (promoFromSilver > 0 except without E2). */
    @Test fun harnessSmokeRunsTheCand3Arms() {
        val dir = Files.createTempDirectory("pt3-smoke-v3").toFile()
        val arms = listOf("T3V3", "V3-K567", "V3-K583", "V3-th270", "V3-L65", "V3-noE2", "V3-R140", "V3-F7")
        try {
            val pairs = listOf(Profile.BOT to Profile.BOT, Profile.NOVATO to Profile.NOVATO, Profile.COOP to Profile.COOP, Profile.COOP_NE to Profile.COOP_NE)
            CoopPlaytestHarness.run(dir, arms, seeds = 3, seedStart = 1L, pairs = pairs, camps = listOf("descansar", "ponte"), noise = null, threads = 2)
            fun rows(arm: String) = File(dir, "combats_$arm.csv").readLines().let { l -> val h = l.first().split(','); l.drop(1).map { r -> h.zip(r.split(',')).toMap() } }
            for (arm in arms) {
                assertEquals(arm, 1 + pairs.size * 3 * 2 * 2, File(dir, "adventures_$arm.csv").readLines().size)
                val combats = rows(arm)
                assertTrue(combats.isNotEmpty())
                assertEquals(arm, 0, combats.sumOf { it.getValue("impetoR").toInt() })
            }
            assertTrue(rows("T3V3").sumOf { it.getValue("promoFromSilver").toInt() } > 0)
            assertEquals(0, rows("V3-noE2").sumOf { it.getValue("promoFromSilver").toInt() })
            // The Fase 2 limiar field is text-only: V3-th270 plays exactly like T3V3.
            assertEquals(File(dir, "combats_T3V3.csv").readText(), File(dir, "combats_V3-th270.csv").readText())
        } finally { dir.deleteRecursively() }
    }

    /** The v4 arms run; T3V4 is the registered ruleset (its config is what the engine resolves); V4-onlyR140 plays exactly like V3-R140. */
    @Test fun harnessSmokeRunsTheCand4Arms() {
        val dir = Files.createTempDirectory("pt3-smoke-v4").toFile()
        val arms = listOf("T3V4", "V4-onlyC3", "V4-onlyR140", "V3-R140")
        try {
            val pairs = listOf(Profile.BOT to Profile.BOT, Profile.NOVATO to Profile.NOVATO, Profile.COOP to Profile.COOP)
            CoopPlaytestHarness.run(dir, arms, seeds = 3, seedStart = 1L, pairs = pairs, camps = listOf("descansar", "ponte"), noise = null, threads = 2)
            for (arm in arms) {
                assertEquals(arm, 1 + pairs.size * 3 * 2 * 2, File(dir, "adventures_$arm.csv").readLines().size)
                assertTrue(arm, File(dir, "combats_$arm.csv").readLines().size > 1)
            }
            assertEquals(File(dir, "combats_V3-R140.csv").readText(), File(dir, "combats_V4-onlyR140.csv").readText())
            assertEquals(RulesetCatalogue.rulesetT3Cand4, CoopPlaytestHarness.allVariants.getValue("T3V4").config)
            assertEquals(RulesetCatalogue.rulesetT3Cand3.copy(kaelOpeningChargeRastros = 3), CoopPlaytestHarness.allVariants.getValue("V4-onlyC3").config)
        } finally { dir.deleteRecursively() }
    }

    @Test fun fullRunFromEnvironment() {
        assumeTrue("defina PT3_PLAYTEST=1 para rodar o harness completo", System.getenv("PT3_PLAYTEST") == "1")
        val pairs = (System.getenv("PT3_PAIRS") ?: "bot+bot,nov+nov,nov+bot,bot+nov,coop+coop,ego+ego,coop+ego,ego+coop,caut+caut,coop+bot,bot+coop,nov+coop,caut+nov,ego+bot")
            .split(',').map { p -> p.split('+').let { Profile.of(it[0]) to Profile.of(it[1]) } }
        CoopPlaytestHarness.run(
            File(System.getenv("PT3_OUT") ?: "build/reports/pt3"),
            (System.getenv("PT3_VARIANTS") ?: "T2").split(','),
            (System.getenv("PT3_SEEDS") ?: "150").toInt(),
            (System.getenv("PT3_SEED_START") ?: "1").toLong(),
            pairs, (System.getenv("PT3_CAMPS") ?: "descansar,ponte").split(','),
            System.getenv("PT3_NOISE")?.takeIf { it != "default" }?.toDouble(),
            (System.getenv("PT3_THREADS") ?: Runtime.getRuntime().availableProcessors().toString()).toInt())
    }
}
