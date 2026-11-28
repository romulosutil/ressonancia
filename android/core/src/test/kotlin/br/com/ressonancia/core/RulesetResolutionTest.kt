package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A5-06: the ruleset of an existing combat/adventure is resolved by its recorded version and an unknown version fails loudly
 * (it used to become T.1 in silence). Candidate rulesets (a future T.3) resolve for the engine but are never "supported".
 */
class RulesetResolutionTest {
    private val candidateVersion = "5.0-T.3-candidato"
    private val candidate = RulesetCatalogue.rulesetT2.copy(rulesetVersion = candidateVersion, ecoLoboBiteDamage = 99)
    private val candidates = mapOf(candidateVersion to candidate)

    @Test fun supportedVersionsResolveToThemselves() {
        assertSame(RulesetCatalogue.rulesetT1, RulesetCatalogue.configForVersion("5.0-T.1"))
        assertSame(RulesetCatalogue.rulesetT2, RulesetCatalogue.configForVersion("5.0-T.2"))
        val adventure = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, config = RulesetCatalogue.rulesetT1)
        assertSame(RulesetCatalogue.rulesetT1, RulesetCatalogue.configFor(adventure))
        val combat = GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.KAEL), config = RulesetCatalogue.rulesetT2)
        assertSame(RulesetCatalogue.rulesetT2, RulesetCatalogue.configFor(combat))
    }

    @Test fun legacyVersionsAreMappedExplicitlyToTheirHistoricNumbers() {
        assertSame(RulesetCatalogue.rulesetT1, RulesetCatalogue.configForVersion("5.0-B.3"))
        assertSame(RulesetCatalogue.rulesetT1, RulesetCatalogue.configForVersion("5.0-B.2"))
        // ...but they are not supported for new play, saves or rooms.
        assertNull(RulesetCatalogue.rulesetFor("5.0-B.3"))
        assertFalse(RulesetCatalogue.isSupported("5.0-B.3", "0.1.0"))
    }

    @Test fun candidateResolvesToItsOwnConfigButIsNeverSupported() {
        assertSame(candidate, RulesetCatalogue.configForVersion(candidateVersion, candidates))
        assertEquals(99, RulesetCatalogue.configForVersion(candidateVersion, candidates).ecoLoboBiteDamage)
        // The real registries: not supported, not creatable, not announced.
        assertNull(RulesetCatalogue.rulesetFor(candidateVersion))
        assertFalse(RulesetCatalogue.isSupported(candidateVersion, candidate.contentVersion))
        assertFalse(candidateVersion in RulesetCatalogue.supportedRulesets.keys)
        assertTrue(RulesetCatalogue.candidateRulesets.keys.none { it in RulesetCatalogue.supportedRulesets })
        // Without the registration the same version is unknown.
        assertThrows(IllegalArgumentException::class.java) { RulesetCatalogue.configForVersion(candidateVersion) }
    }

    @Test fun anInventedVersionFailsLoudlyForCombatAndAdventure() {
        val e = assertThrows(IllegalArgumentException::class.java) { RulesetCatalogue.configForVersion("9.9-inventada") }
        assertTrue(e.message!!.contains("9.9-inventada"))
        val adventure = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, config = RulesetCatalogue.rulesetT2)
        assertThrows(IllegalArgumentException::class.java) { RulesetCatalogue.configFor(adventure.copy(rulesetVersion = "9.9-inventada")) }
        val combat = GameEngine.setupCombat("c", "a", 1L, listOf(EnemyKind.KAEL), config = RulesetCatalogue.rulesetT2)
        assertThrows(IllegalArgumentException::class.java) { RulesetCatalogue.configFor(combat.copy(rulesetVersion = "9.9-inventada")) }
    }
}
