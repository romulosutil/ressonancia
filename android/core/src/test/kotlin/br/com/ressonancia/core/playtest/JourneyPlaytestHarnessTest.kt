package br.com.ressonancia.core.playtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** The journey harness (the command-line entry the calibration uses) runs and writes its three files. */
class JourneyPlaytestHarnessTest {
    @Test fun commandLineEntryWritesCombatsJourneysAndSummary() {
        val dir = Files.createTempDirectory("journey-smoke").toFile()
        try {
            JourneyPlaytestHarness.main(arrayOf(dir.absolutePath, "3", "1", "bot+bot,nov+coop", "solo,duo", "default,random", "base,all", "2"))
            val journeys = dir.resolve("journeys.csv").readLines()
            assertEquals(1 + 2 * 2 * 2 * 2 * 3, journeys.size) // pairs x modes x decks x owned x seeds
            assertTrue(journeys.drop(1).all { it.split(',')[2] == "true" })
            val combats = dir.resolve("combats.csv").readLines()
            assertTrue(combats.first().startsWith("scenario,seed,act,combat,attempt,outcome,turns,hpLossRhen,hpLossIlsa"))
            assertTrue(combats.drop(1).all { it.split(',').size == combats.first().split(',').size })
            val summary = dir.resolve("summary.md").readText()
            assertTrue(summary.contains("violações 0"))
            for (combat in listOf("vila", "rastros", "caravana", "sentinela", "ravinas", "kael")) assertTrue(combat, summary.contains("| $combat |"))
        } finally { dir.deleteRecursively() }
    }
}
