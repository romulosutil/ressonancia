package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.persistence.AppPreferencesSnapshot
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.PlaytestRules
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 0.2.5: "Regras de teste (T.3 candidato)". Off by default (new adventures are T.2); on, a LOCAL adventure is born as
 * 5.0-T.3-cand4, saves, resumes, retries and restarts under it, and the report says so. Saves of any other ruleset behave as before.
 */
class PlaytestRulesetTest {
    @get:Rule val temp = TemporaryFolder()
    private val cand4 = RulesetCatalogue.rulesetT3Cand4
    private val saveName = "ressonancia_save_v1.json"

    private fun saved(dir: File) = (SaveRepository(dir).load() as SaveLoadOutcome.Loaded).snapshot

    @Test fun `factory default is off and a new adventure is T2`() {
        val dir = temp.newFolder()
        assertFalse(AppPreferencesSnapshot().playtestRulesEnabled)
        val vm = RessonanciaViewModel(SaveRepository(dir))
        assertFalse(vm.uiState.value.playtestRulesEnabled)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        val adv = vm.uiState.value.adventure!!
        assertEquals("5.0-T.2", adv.rulesetVersion)
        assertEquals("5.0-T.2", vm.uiState.value.playtestReport!!.rulesetVersion)
        assertFalse(PlaytestRules.isActive(adv.rulesetVersion))
    }

    @Test fun `preference on creates a candidate adventure in solo and in local duo`() {
        for (mode in GameMode.entries) {
            val dir = temp.newFolder()
            val vm = RessonanciaViewModel(SaveRepository(dir))
            vm.setPlaytestRulesEnabled(true)
            vm.startNewAdventure(mode, HeroId.ILSA, 7L)
            val adv = vm.uiState.value.adventure!!
            assertEquals("$mode", "5.0-T.3-cand4", adv.rulesetVersion)
            assertEquals("0.3.0-cand4", adv.contentVersion)
            assertSame(cand4, RulesetCatalogue.configFor(adv))
            assertEquals(570, RulesetCatalogue.configFor(adv).kaelMaxHp)
            val s = saved(dir)
            assertEquals(listOf("5.0-T.3-cand4", "5.0-T.3-cand4", "5.0-T.3-cand4"),
                listOf(s.rulesetVersion, s.adventure.rulesetVersion, s.playtestReport.rulesetVersion))
        }
    }

    @Test fun `the preference is remembered across sessions and can be turned off again`() {
        val dir = temp.newFolder()
        RessonanciaViewModel(SaveRepository(dir)).setPlaytestRulesEnabled(true)
        val second = RessonanciaViewModel(SaveRepository(dir))
        assertTrue(second.uiState.value.playtestRulesEnabled)
        second.setPlaytestRulesEnabled(false)
        assertFalse(RessonanciaViewModel(SaveRepository(dir)).uiState.value.playtestRulesEnabled)
        // Other preferences changed afterwards do not silently reset it.
        second.setPlaytestRulesEnabled(true)
        second.setSoundEffectsEnabled(false)
        val third = RessonanciaViewModel(SaveRepository(dir)).uiState.value
        assertTrue(third.playtestRulesEnabled)
        assertFalse(third.soundEffectsEnabled)
    }

    @Test fun `a candidate save resumes as the candidate and plays under its numbers`() {
        val dir = temp.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.setPlaytestRulesEnabled(true)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val combat = vm.uiState.value.activeCombat!!
        assertEquals("5.0-T.3-cand4", combat.rulesetVersion)
        assertEquals(List(combat.enemies.size) { cand4.ecoLoboMaxHp }, combat.enemies.map { it.maxHp })
        assertEquals(70, cand4.ecoLoboMaxHp)

        // Process restart, even with the preference turned off in the meantime: the adventure stays the candidate.
        val resumed = RessonanciaViewModel(SaveRepository(dir))
        resumed.setPlaytestRulesEnabled(false)
        val ui = resumed.uiState.value
        assertTrue(ui.hasValidSave)
        assertNull(ui.incompatibleSaveNotice)
        assertEquals("5.0-T.3-cand4", ui.adventure!!.rulesetVersion)
        assertEquals("5.0-T.3-cand4", ui.activeCombat!!.rulesetVersion)
        resumed.continueSavedAdventure()
        resumed.confirmActiveHeroPlan() // Rhen passes; the bot plans with the same rules and the turn resolves once.
        assertEquals("5.0-T.3-cand4", resumed.uiState.value.activeCombat!!.rulesetVersion)
        assertEquals("5.0-T.3-cand4", saved(dir).adventure.rulesetVersion)
    }

    @Test fun `retry and restart keep the rules of the adventure in progress`() {
        val dir = temp.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.setPlaytestRulesEnabled(true)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        vm.retryCurrentFightWithFullHp()
        assertEquals("5.0-T.3-cand4", vm.uiState.value.activeCombat!!.rulesetVersion)

        // Preference now off: restarting a candidate adventure still restarts the candidate.
        vm.setPlaytestRulesEnabled(false)
        vm.restartEntireAdventure()
        assertEquals("5.0-T.3-cand4", vm.uiState.value.adventure!!.rulesetVersion)
        assertEquals("5.0-T.3-cand4", saved(dir).playtestReport.rulesetVersion)

        // And the other way round: a T.2 adventure restarts as T.2 even if the preference was turned on afterwards.
        val dir2 = temp.newFolder()
        val vm2 = RessonanciaViewModel(SaveRepository(dir2))
        vm2.startNewAdventure(GameMode.LOCAL_DUO, HeroId.RHEN, 42L)
        vm2.setPlaytestRulesEnabled(true)
        vm2.restartEntireAdventure()
        assertEquals("5.0-T.2", vm2.uiState.value.adventure!!.rulesetVersion)
        // ...while a NEW adventure uses the preference.
        vm2.startNewAdventure(GameMode.LOCAL_DUO, HeroId.RHEN, 42L)
        assertEquals("5.0-T.3-cand4", vm2.uiState.value.adventure!!.rulesetVersion)
    }

    @Test fun `turning the option on or off never touches an existing T2 save`() {
        val dir = temp.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val file = File(dir, saveName)
        val before = file.readBytes()
        vm.setPlaytestRulesEnabled(true)
        vm.setPlaytestRulesEnabled(false)
        assertArrayEquals(before, file.readBytes())
        val text = String(before, Charsets.UTF_8)
        assertFalse("the preference must not leak into the save format", text.contains("playtestRulesEnabled"))
        assertFalse(text.contains("T.3"))
        // The T.2 save still loads and continues as T.2.
        val reloaded = RessonanciaViewModel(SaveRepository(dir))
        assertEquals("5.0-T.2", reloaded.uiState.value.adventure!!.rulesetVersion)
        assertEquals("5.0-T.2", reloaded.uiState.value.activeCombat!!.rulesetVersion)
    }

    @Test fun `other candidates wrong content versions and unknown rulesets are still refused and the file is kept`() {
        for ((ruleset, content) in listOf(
            "5.0-T.3-cand3" to "0.3.0-cand3", // another candidate, not in the local test list
            "5.0-T.3-cand4" to "0.2.0",       // right ruleset, wrong content
            "5.0-T.9" to "0.2.0"              // unknown
        )) {
            val dir = temp.newFolder()
            val vm = RessonanciaViewModel(SaveRepository(dir))
            vm.setPlaytestRulesEnabled(true)
            vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
            val file = File(dir, saveName)
            // Rewrite ruleset/content everywhere they are recorded (header, adventure, report).
            file.writeText(file.readText()
                .replace("\"5.0-T.3-cand4\"", "\"$ruleset\"")
                .replace("\"0.3.0-cand4\"", "\"$content\""))
            val bytes = file.readBytes()
            assertTrue("$ruleset/$content", SaveRepository(dir).load() is SaveLoadOutcome.IncompatibleSave)
            assertArrayEquals(bytes, file.readBytes())
            assertFalse(RessonanciaViewModel(SaveRepository(dir)).uiState.value.hasValidSave)
        }
    }

    @Test fun `the exported report of a candidate adventure shows the candidate ruleset`() {
        val dir = temp.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.setPlaytestRulesEnabled(true)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        val report = vm.uiState.value.playtestReport!!
        assertEquals("5.0-T.3-cand4", report.rulesetVersion)
        assertEquals("0.3.0-cand4", report.contentVersion)
        assertTrue(TelemetryRecorder.exportReportAsJson(report).contains("\"rulesetVersion\": \"5.0-T.3-cand4\""))
        assertTrue(TelemetryRecorder.exportReportAsMarkdownSummary(report).contains("5.0-T.3-cand4"))
        assertEquals("5.0-T.3-cand4", saved(dir).playtestReport.rulesetVersion)
    }

    @Test fun `reference scenarios stay on the default rules even with the option on`() {
        val dir = temp.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.setPlaytestRulesEnabled(true)
        vm.startReferenceScenario("RESONANCE", GameMode.SOLO_BOT, HeroId.RHEN)
        assertEquals("5.0-T.2", vm.uiState.value.adventure!!.rulesetVersion)
    }

    @Test fun `new adventure rules come only from the choice and restart from the current adventure`() {
        assertSame(RulesetCatalogue.defaultRuleset, PlaytestRules.forNewAdventure(false))
        assertSame(cand4, PlaytestRules.forNewAdventure(true))
        val t1Adv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, HeroId.RHEN, RulesetCatalogue.rulesetT1)
        assertSame(RulesetCatalogue.defaultRuleset, PlaytestRules.forRestart(t1Adv))
        val candAdv = AdventureEngine.createNewAdventure("a", "s", 1L, GameMode.SOLO_BOT, HeroId.RHEN, cand4)
        assertSame(cand4, PlaytestRules.forRestart(candAdv))
    }
}
