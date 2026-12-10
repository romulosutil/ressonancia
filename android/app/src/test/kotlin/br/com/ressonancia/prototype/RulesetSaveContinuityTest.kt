package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** 0.2.4: offline saves of every supported ruleset continue under their own rules; new adventures use 5.0-T.2. */
class RulesetSaveContinuityTest {
    @get:Rule val temp = TemporaryFolder()

    /** What 0.2.3 wrote: T.1 in the snapshot header, the adventure and the report (schema 1). */
    private fun writeT1SaveAsIn023(dir: File) {
        val t1 = RulesetCatalogue.rulesetT1
        val adventure = AdventureEngine.createNewAdventure("adv_t1", "sess_t1", 20261019L, GameMode.SOLO_BOT, HeroId.RHEN, t1)
        val report = PlaytestReport(appVersion = "0.2.3", rulesetVersion = "5.0-T.1", contentVersion = "0.2.0",
            sessionId = "sess_t1", adventureId = "adv_t1", adventureSeed = 20261019L, mode = GameMode.SOLO_BOT, humanHero = HeroId.RHEN)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = "5.0-T.1", contentVersion = "0.2.0",
            lastCommitId = "new_adventure_adv_t1", savedAtEpochMs = 1L, adventure = adventure, playtestReport = report)).isSuccess)
        val savedJson = Json.parseToJsonElement(File(dir, "ressonancia_save_v1.json").readText()).jsonObject
        assertEquals(1, savedJson["schemaVersion"]?.jsonPrimitive?.int)
    }

    @Test fun `a T1 save loads and its next combat resolves with T1 numbers`() {
        val dir = temp.newFolder()
        writeT1SaveAsIn023(dir)
        val repo = SaveRepository(dir)
        val vm = RessonanciaViewModel(repo)
        assertTrue(vm.uiState.value.hasValidSave)
        assertNull(vm.uiState.value.incompatibleSaveNotice)
        vm.continueSavedAdventure()
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val combat = vm.uiState.value.activeCombat!!
        assertEquals("5.0-T.1", combat.rulesetVersion)
        assertEquals(listOf(35, 35), combat.enemies.map { it.maxHp })
        assertEquals(listOf(8, 8), combat.enemies.map { it.currentIntention.damageComponents.single().basePlusFuriaDamage })

        vm.confirmActiveHeroPlan() // Rhen passes; bot Ilsa plans with the same (T.1) rules.
        val result = vm.uiState.value.activeTurnResolutionModal!!
        val bites = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
        assertTrue(bites.isNotEmpty())
        assertTrue(bites.all { it.rawDamage == 8 })

        val saved = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        assertEquals("5.0-T.1", saved.rulesetVersion)
        assertEquals("5.0-T.1", saved.adventure.rulesetVersion)
        assertEquals("5.0-T.1", saved.adventure.activeCombat!!.rulesetVersion)
        assertEquals("5.0-T.1", saved.playtestReport.rulesetVersion)
        // Still T.1 after a process restart.
        assertEquals("5.0-T.1", RessonanciaViewModel(repo).uiState.value.activeCombat!!.rulesetVersion)
    }

    @Test fun `new adventures use T2 and record it in save and report`() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        val vm = RessonanciaViewModel(repo)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val combat = vm.uiState.value.activeCombat!!
        assertEquals("5.0-T.2", combat.rulesetVersion)
        assertEquals(listOf(55, 55), combat.enemies.map { it.maxHp })
        assertEquals(listOf(12, 12), combat.enemies.map { it.currentIntention.damageComponents.single().basePlusFuriaDamage })
        val saved = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        assertEquals(listOf("5.0-T.2", "5.0-T.2", "5.0-T.2"),
            listOf(saved.rulesetVersion, saved.adventure.rulesetVersion, saved.playtestReport.rulesetVersion))
    }

    @Test fun `unknown or inconsistent rulesets are refused and the file is kept`() {
        for (mutate in listOf<(String) -> String>(
            { it.replace("\"5.0-T.1\"", "\"5.0-T.9\"") }, // unknown everywhere
            { it.replaceFirst(Regex("\"rulesetVersion\"\\s*:\\s*\"5\\.0-T\\.1\""), "\"rulesetVersion\":\"5.0-T.2\"") } // header != adventure
        )) {
            val dir = temp.newFolder()
            writeT1SaveAsIn023(dir)
            val file = File(dir, "ressonancia_save_v1.json")
            file.writeText(mutate(file.readText()))
            val bytes = file.readBytes()
            val outcome = SaveRepository(dir).load()
            assertTrue(outcome is SaveLoadOutcome.IncompatibleSave)
            assertNotNull((outcome as SaveLoadOutcome.IncompatibleSave).salvagedReport)
            assertArrayEquals(bytes, file.readBytes())
            assertFalse(RessonanciaViewModel(SaveRepository(dir)).uiState.value.hasValidSave)
        }
    }
}
