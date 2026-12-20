package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import org.junit.Assert.assertEquals
import org.junit.Test
import java.security.MessageDigest

/**
 * L1-2 (rodada 2): [GameEngine.preview] and [GameEngine.stateBeforePaidSlot] did not change when the walk of the own plan was extracted
 * to serve [GameEngine.planOutcome] too. The digests below were recorded with the code of 9657b15, before the extraction, over the
 * same generated cases ([PlanOutcomeFixtures]); the whole [PlanPreview] (texts, numbers, hand after the plan, Centelhas) and every
 * partial simulated state enter the digest.
 */
class PlanPreviewGoldenTest {

    private fun sha256(lines: Sequence<String>): String {
        val md = MessageDigest.getInstance("SHA-256")
        for (line in lines) {
            md.update(line.toByteArray(Charsets.UTF_8))
            md.update('\n'.code.toByte())
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun previewDigest(config: RulesetConfig, seeds: LongRange): String = sha256(seeds.asSequence().map { seed ->
        val c = PlanOutcomeFixtures.case(seed, config)
        "${c.label}|${GameEngine.preview(c.state, c.plan, c.config)}"
    })

    private fun partialStatesDigest(config: RulesetConfig, seeds: LongRange): String = sha256(seeds.asSequence().map { seed ->
        val c = PlanOutcomeFixtures.case(seed, config)
        c.label + (0..3).joinToString("") { k -> "|$k:${GameEngine.stateBeforePaidSlot(c.state, c.plan, k, c.config)}" }
    })

    @Test
    fun previewIsByteIdenticalToTheRecordedOne() {
        val actual = linkedMapOf(
            "5.0-T.1" to previewDigest(RulesetCatalogue.rulesetT1, 1L..150L),
            "5.0-J.2" to previewDigest(RulesetCatalogue.rulesetJ2, 1L..150L),
            "5.0-J.4" to previewDigest(RulesetCatalogue.rulesetJ4, 1L..400L),
            "5.0-J.5" to previewDigest(RulesetCatalogue.rulesetJ5, 1L..250L)
        )
        println("PlanPreviewGoldenTest preview: $actual")
        assertEquals(EXPECTED_PREVIEW, actual)
    }

    @Test
    fun partialSimulatedStatesAreByteIdenticalToTheRecordedOnes() {
        val actual = linkedMapOf(
            "5.0-J.4" to partialStatesDigest(RulesetCatalogue.rulesetJ4, 1L..150L),
            "5.0-J.5" to partialStatesDigest(RulesetCatalogue.rulesetJ5, 1L..100L)
        )
        println("PlanPreviewGoldenTest partial: $actual")
        assertEquals(EXPECTED_PARTIAL, actual)
    }

    private companion object {
        val EXPECTED_PREVIEW: Map<String, String> = linkedMapOf(
            "5.0-T.1" to "fc4c22f8601744a1f8940a165d8deabfe033e523cce716edaf30c4482a0a0dee",
            "5.0-J.2" to "9a7fc9ffde5068ed117675ca5edfba2d6d123dfecefa7d476ee8f4376172c418",
            "5.0-J.4" to "5e93caf9b86e55fdf6cc0eaf9e8052f2d0d71fdc1d9ea5809d0b2a963c18456c",
            "5.0-J.5" to "b179a7083ae26fb201aaee7e7dd3f9d2004a135cd7a5c01f44f44e39bf1e1714"
        )
        val EXPECTED_PARTIAL: Map<String, String> = linkedMapOf(
            "5.0-J.4" to "faf51386e7fea4aac6aedc3e789e6e5872aa56568337da6cdc8327e517cbfd69",
            "5.0-J.5" to "f7aabed5c163943400837974695b217970fbf6e80ea48cc680811908a6459c4b"
        )
    }
}
