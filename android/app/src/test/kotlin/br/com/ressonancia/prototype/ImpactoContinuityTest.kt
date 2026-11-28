package br.com.ressonancia.prototype

import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.*
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ImpactoContinuityTest {
    @get:Rule val temp = TemporaryFolder()
    private fun ready(repo: SaveRepository, scenario: String = "IMPACTO_GOLD"): RessonanciaViewModel {
        val vm = RessonanciaViewModel(repo)
        vm.startReferenceScenario(scenario, GameMode.LOCAL_DUO, HeroId.RHEN)
        vm.unlockDuoCombatPassScreen()
        vm.confirmActiveHeroPlan() // Ilsa passes without exposing Rhen's hand.
        vm.unlockDuoCombatPassScreen()
        val combat = vm.uiState.value.activeCombat!!
        val card = combat.rhen.hand.first { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }
        assertTrue(vm.setPlannedActionInFirstAvailablePaidSlot(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId,
            ActionTarget.EnemyTarget(combat.enemies.last().instanceId))).isValid)
        return vm
    }
    @Test fun impactPlanningAndPendingPlaybackSurviveReloadAndDoubleConfirmWithoutDuplicateEffects() {
        val repo = SaveRepository(temp.newFolder())
        val vm = ready(repo)
        val planned = vm.uiState.value.activeCombat!!
        val restored = RessonanciaViewModel(repo)
        assertEquals(planned.copy(awaitingPassDeviceScreen = true), restored.uiState.value.activeCombat)
        // Local resume restores the privacy screen, then permits confirmation.
        restored.unlockDuoCombatPassScreen()
        restored.confirmActiveHeroPlan()
        val result = restored.uiState.value.activeTurnResolutionModal!!
        val damage = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceLabelPt.startsWith("Impacto") }
        assertEquals(listOf(26,10), damage.map { it.receivedDamage })
        assertEquals(planned.enemies.last().instanceId, damage.first().targetEnemyId)
        val committed = restored.uiState.value.activeCombat!!
        restored.confirmActiveHeroPlan()
        assertEquals(committed, restored.uiState.value.activeCombat)
        val duringPlayback = RessonanciaViewModel(repo)
        assertEquals(committed, duringPlayback.uiState.value.activeCombat)
        assertEquals(result, duringPlayback.uiState.value.activeTurnResolutionModal)
        assertEquals(0, duringPlayback.uiState.value.victoryProgress.victories)
    }
    @Test fun failedCommitKeepsImpactAndEnemiesUnchangedAndRetryAppliesOnce() {
        val repo = SaveRepository(temp.newFolder())
        val vm = ready(repo, "IMPACTO_SILVER")
        val before = vm.uiState.value.activeCombat
        repo.simulateWriteFailure = true
        vm.confirmActiveHeroPlan()
        assertEquals(before, vm.uiState.value.activeCombat)
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        repo.simulateWriteFailure = false
        vm.confirmActiveHeroPlan()
        val events = vm.uiState.value.activeTurnResolutionModal!!.events
        assertEquals(listOf(18,6), events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            .filter { it.sourceLabelPt.startsWith("Impacto") }.map { it.receivedDamage })
    }
    @Test fun realB3SnapshotIsPreservedAndReportCanBeExportedBeforeStartingExperimentalAdventure() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        val vm = ready(repo)
        val loaded = (repo.load() as SaveLoadOutcome.Loaded).snapshot
        val config = br.com.ressonancia.core.content.RulesetConfig()
        val director = br.com.ressonancia.core.adventure.AdventureEngine
        val oldAdventure = director.commitChoice(director.createNewAdventure("old-b3", "old-session", 20261019L,
            GameMode.SOLO_BOT, HeroId.RHEN, config), "opt_rota_vila", "old-route", config = config)
        val oldCards = oldAdventure.activeCombat!!.rhen.let { h -> h.hand.flatMap { it.members } + h.drawPile + h.discardPile }
        assertEquals(3, oldCards.count { it.abilityId == CardAbilityId.CORTE_SOLAR })
        val legacy = loaded.copy(rulesetVersion = "5.0-B.3", contentVersion = "0.1.0", adventure = oldAdventure,
            playtestReport = loaded.playtestReport.copy(rulesetVersion = "5.0-B.3"))
        assertTrue(repo.saveAtomic(legacy).isSuccess)
        val file = File(dir, "ressonancia_save_v1.json")
        val bytes = file.readBytes()
        val outcome = repo.load() as SaveLoadOutcome.IncompatibleSave
        assertNotNull(outcome.salvagedReport)
        assertArrayEquals(bytes, file.readBytes())
        val restored = RessonanciaViewModel(repo)
        assertFalse(restored.uiState.value.hasValidSave)
        assertNotNull(restored.uiState.value.incompatibleSaveNotice)
        assertEquals(vm.uiState.value.victoryProgress, restored.uiState.value.victoryProgress)
    }
}
