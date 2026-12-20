package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.2.5: 5.0-T.3-cand4 can be chosen on purpose for LOCAL play (solo with bot, pair on one device). Everything the server and the
 * remote client rely on (isSupported / rulesetFor / supportedRulesets / defaultRuleset) stays exactly as before.
 */
class LocalPlaytestRulesetsTest {
    private val cand4 = RulesetCatalogue.rulesetT3Cand4
    private val j4 = RulesetCatalogue.rulesetJ4

    @Test fun onlyCand4AndJ5AreLocallyPlayableBesidesTheSupportedOnes() {
        assertEquals(setOf("5.0-T.3-cand4", "5.0-J.5"), RulesetCatalogue.localPlaytestRulesets.keys)
        assertSame(cand4, RulesetCatalogue.localPlaytestRulesets.getValue("5.0-T.3-cand4"))
        assertTrue(RulesetCatalogue.isLocallyPlayable(cand4.rulesetVersion, cand4.contentVersion))
        assertTrue(RulesetCatalogue.isLocallyPlayable(j4.rulesetVersion, j4.contentVersion))
        for (supported in RulesetCatalogue.supportedRulesets.values) {
            assertTrue(RulesetCatalogue.isLocallyPlayable(supported.rulesetVersion, supported.contentVersion))
            assertFalse(RulesetCatalogue.isLocalPlaytestRuleset(supported.rulesetVersion))
        }
        assertTrue(RulesetCatalogue.isLocalPlaytestRuleset(cand4.rulesetVersion))
        assertFalse(RulesetCatalogue.isLocalPlaytestRuleset(j4.rulesetVersion))
    }

    @Test fun otherCandidatesAndUnknownVersionsAreNotLocallyPlayable() {
        for (other in listOf("5.0-T.3-cand", "5.0-T.3-cand2", "5.0-T.3-cand3")) {
            val cfg = RulesetCatalogue.candidateRulesets.getValue(other)
            assertFalse(RulesetCatalogue.isLocallyPlayable(other, cfg.contentVersion))
        }
        assertFalse(RulesetCatalogue.isLocallyPlayable("5.0-T.9", "0.2.0"))
        assertFalse(RulesetCatalogue.isLocallyPlayable("5.0-B.3", "0.1.0"))
        // Right ruleset, wrong content version.
        assertFalse(RulesetCatalogue.isLocallyPlayable(cand4.rulesetVersion, "0.2.0"))
        assertFalse(RulesetCatalogue.isLocallyPlayable(cand4.rulesetVersion, "0.3.0-cand3"))
    }

    @Test fun serverAndRemoteGatesDoNotSeeTheCandidate() {
        assertFalse(RulesetCatalogue.isSupported(cand4.rulesetVersion, cand4.contentVersion))
        assertNull(RulesetCatalogue.rulesetFor(cand4.rulesetVersion))
        assertNull(RulesetCatalogue.rulesetFor(cand4.rulesetVersion, cand4.contentVersion))
        assertEquals(setOf("5.0-T.1", "5.0-T.2", "5.0-J.1", "5.0-J.2", "5.0-J.4"), RulesetCatalogue.supportedRulesets.keys)
        assertSame(RulesetCatalogue.rulesetT2, RulesetCatalogue.defaultRuleset)
        // The engine still resolves it by version, so a local adventure keeps playing under it.
        assertSame(cand4, RulesetCatalogue.configForVersion(cand4.rulesetVersion))
    }
}

/** The remote entry points still default to the supported ruleset: nothing local can ask a room for the candidate. */
class RemoteRegistrationDefaultsTest {
    @Test fun roomRegistrationDefaultsToTheDefaultRulesetNeverTheCandidate() {
        val reg = br.com.ressonancia.core.remote.RoomRegistration(requestId = "r1")
        assertEquals(RulesetCatalogue.defaultRuleset.rulesetVersion, reg.rulesetVersion)
        assertEquals("5.0-T.2", reg.rulesetVersion)
        assertTrue(RulesetCatalogue.isSupported(reg.rulesetVersion, reg.contentVersion))
    }
}
