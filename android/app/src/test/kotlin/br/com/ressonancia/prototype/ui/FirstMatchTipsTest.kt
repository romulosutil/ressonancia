package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.prototype.persistence.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FirstMatchTipsTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun adventure(vm: RessonanciaViewModel, hero: HeroId = HeroId.RHEN, mode: GameMode = GameMode.SOLO_BOT) {
        vm.startNewAdventure(mode, hero, 20261019L)
        if (mode == GameMode.SOLO_BOT) vm.selectNarrativeOptionInSoloOrConfirm("vila")
    }

    @Test fun `reading tips survives process restart without changing combat RNG plans or report`() {
        val directory = temporary.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(directory))
        adventure(vm)
        val before = vm.uiState.value
        val tip = nextCombatTip(before)!!
        assertEquals("RHEN:intentions", tip.key)
        vm.acknowledgeFirstMatchTip(tip.key)
        val restored = RessonanciaViewModel(SaveRepository(directory)).uiState.value
        assertEquals(before.adventure, restored.adventure)
        assertEquals(before.playtestReport, restored.playtestReport)
        assertEquals(before.activeTurnResolutionModal, restored.activeTurnResolutionModal)
        assertTrue(tip.key in restored.firstMatchTips.acknowledged)
        assertNotEquals(tip.key, nextCombatTip(restored)?.key)
    }

    @Test fun `write failure keeps unread tip and dismiss preference unchanged`() {
        val repo = SaveRepository(temporary.newFolder())
        val vm = RessonanciaViewModel(repo)
        adventure(vm)
        val before = vm.uiState.value.firstMatchTips
        repo.simulateWriteFailure = true
        vm.acknowledgeFirstMatchTip(nextCombatTip(vm.uiState.value)!!.key)
        vm.dismissFirstMatchTips()
        assertEquals(before, vm.uiState.value.firstMatchTips)
        assertNotNull(vm.uiState.value.statusToastMessage)
    }

    @Test fun `tips are limited to first adventure and can explicitly restart`() {
        val directory = temporary.newFolder()
        val vm = RessonanciaViewModel(SaveRepository(directory))
        adventure(vm)
        val originalId = vm.uiState.value.adventure!!.adventureId
        vm.dismissFirstMatchTips()
        assertNull(nextCombatTip(vm.uiState.value))
        adventure(vm)
        assertNotEquals(originalId, vm.uiState.value.adventure!!.adventureId)
        assertEquals(originalId, vm.uiState.value.firstMatchTips.adventureId)
        vm.restartFirstMatchTips()
        assertNotNull(nextCombatTip(vm.uiState.value))
        val restored = RessonanciaViewModel(SaveRepository(directory))
        assertEquals(vm.uiState.value.firstMatchTips, restored.uiState.value.firstMatchTips)
    }

    @Test fun `reference practice never claims first adventure`() {
        val vm = RessonanciaViewModel(SaveRepository(temporary.newFolder()))
        vm.startReferenceScenario("VISUAL_COMBAT")
        assertNull(nextCombatTip(vm.uiState.value))
        assertNull(vm.uiState.value.firstMatchTips.adventureId)
        adventure(vm)
        assertNotNull(nextCombatTip(vm.uiState.value))
    }

    @Test fun `old schema one snapshot loads with default progress and keeps combat`() {
        val directory = temporary.newFolder()
        val repo = SaveRepository(directory)
        val vm = RessonanciaViewModel(repo)
        adventure(vm)
        val before = vm.uiState.value.activeCombat
        val file = java.io.File(directory, "ressonancia_save_v1.json")
        val old = Json.parseToJsonElement(file.readText()).let { it as kotlinx.serialization.json.JsonObject }
        file.writeText(kotlinx.serialization.json.JsonObject(old.filterKeys { it != "firstMatchTips" }).toString())
        val restored = RessonanciaViewModel(SaveRepository(directory)).uiState.value
        assertEquals(before, restored.activeCombat)
        assertNotNull(nextCombatTip(restored))
    }

    @Test fun `duo pass screen hides tips and acknowledgments belong to each hero`() {
        val vm = RessonanciaViewModel(SaveRepository(temporary.newFolder()))
        adventure(vm)
        val state = vm.uiState.value
        val combat = state.activeCombat!!
        val adv = state.adventure!!.copy(mode = GameMode.LOCAL_DUO,
            activeCombat = combat.copy(activePlannerInDuo = HeroId.ILSA, awaitingPassDeviceScreen = true))
        assertNull(nextCombatTip(state.copy(adventure = adv)))
        val unlocked = state.copy(adventure = adv.copy(activeCombat = adv.activeCombat!!.copy(awaitingPassDeviceScreen = false)))
        assertEquals("ILSA:intentions", nextCombatTip(unlocked)!!.key)
        assertEquals("ILSA:intentions", nextCombatTip(unlocked.copy(firstMatchTips = unlocked.firstMatchTips.copy(
            acknowledged = setOf("RHEN:intentions"))))!!.key)
    }

    @Test fun `own selected bridge prompts transit and promotion tips without reading secret plans`() {
        val vm = RessonanciaViewModel(SaveRepository(temporary.newFolder()))
        adventure(vm)
        val base = vm.uiState.value
        val prepared = ReferenceScenarios.createBridgeAndPromotionScenario(20261019L).copy(isReferenceScenario = false)
        val state = base.copy(adventure = base.adventure!!.copy(activeCombat = prepared), firstMatchTips = base.firstMatchTips.copy(acknowledged = setOf("RHEN:intentions")))
        val bridge = prepared.rhen.hand.first { it.abilityId == CardAbilityId.PONTE_FLAMEJANTE }
        assertEquals("RHEN:bridge", nextCombatTip(state, bridge)!!.key)
        assertEquals("RHEN:transit", nextCombatTip(state, bridge.copy(inTransit = true))!!.key)
        assertEquals("RHEN:inspired", nextCombatTip(state, bridge.copy(inspired = true))!!.key)
        val secret = prepared.planIlsa.copy(paidActions = listOf(PlannedAction(ActionVerb.PASS)))
        assertEquals(nextCombatTip(state, bridge), nextCombatTip(state.copy(adventure = state.adventure!!.copy(activeCombat = prepared.copy(planIlsa = secret))), bridge))
    }
}
