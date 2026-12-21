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

    // --- MOB-6: four tips always, the others only when their term shows up ---

    /** Every tip [nextCombatTip] would show, acknowledging one after the other. */
    private fun sequence(state: RessonanciaUiState, selected: HandStack? = null): List<String> {
        var current = state
        val keys = mutableListOf<String>()
        while (keys.size < 40) {
            val tip = nextCombatTip(current, selected) ?: break
            keys += tip.key
            current = current.copy(firstMatchTips = current.firstMatchTips.copy(acknowledged = current.firstMatchTips.acknowledged + tip.key))
        }
        return keys
    }

    /** The natural first fight, with a hand of distinct cards (no pair to join) so only the core tips can show. */
    private fun firstTurn(vm: RessonanciaViewModel, edit: (CombatState) -> CombatState = { it }): RessonanciaUiState {
        // One adventure per ViewModel: the tips belong to the first adventure only.
        if (vm.uiState.value.adventure == null) adventure(vm)
        val state = vm.uiState.value
        val combat = state.activeCombat!!
        val distinctHand = combat.rhen.hand.distinctBy { it.abilityId to it.rank }
        val clean = combat.copy(turnNumber = 1, rhen = combat.rhen.copy(hand = distinctHand, sparks = 0))
        return state.copy(adventure = state.adventure!!.copy(activeCombat = edit(clean)))
    }

    @Test fun `first turn shows only intention card-target and fusion-Centelha, and Lutar once an action is chosen`() {
        val vm = RessonanciaViewModel(SaveRepository(temporary.newFolder()))
        val state = firstTurn(vm)
        assertFalse(state.activeCombat!!.enemies.any { it.isAlive && it.currentIntention.isSpecial })
        assertEquals(listOf("RHEN:intentions", "RHEN:actions", "RHEN:sparks"), sequence(state))
        val withAction = firstTurn(vm) { c ->
            c.copy(planRhen = c.planRhen.copy(paidActions = listOf(PlannedAction(ActionVerb.PLAY, c.rhen.hand.first().primaryPhysicalId),
                PlannedAction.pass(), PlannedAction.pass())))
        }
        assertEquals(listOf("RHEN:intentions", "RHEN:confirm", "RHEN:actions", "RHEN:sparks"), sequence(withAction))
        assertEquals(CORE_FIRST_FIGHT_TIP_KEYS.map { "RHEN:$it" }.toSet(), sequence(withAction).toSet())
        // The fusion tip carries the merge rule and the catalogue numbers.
        val sparks = nextCombatTip(withAction.copy(firstMatchTips = withAction.firstMatchTips.copy(
            acknowledged = setOf("RHEN:intentions", "RHEN:confirm", "RHEN:actions"))))!!
        val rules = br.com.ressonancia.core.content.RulesetCatalogue.configFor(withAction.activeCombat!!)
        assertTrue(sparks.body.contains("fundem sozinhas até Ouro"))
        assertTrue(sparks.body.contains("Com ${rules.sparkMeterMax}, o Supremo acende"))
    }

    @Test fun `the other tips wait for their term`() {
        val vm = RessonanciaViewModel(SaveRepository(temporary.newFolder()))
        val core = setOf("RHEN:intentions", "RHEN:actions", "RHEN:sparks")
        // A pair of equal cards apart in the hand: "Aproxime cartas iguais".
        val paired = firstTurn(vm) { c ->
            val a = c.rhen.hand.first { it.canMergeAutomatically && !it.inTransit }
            val twin = a.copy(members = a.members.map { it.copy(id = it.id + "-gemea") })
            c.copy(rhen = c.rhen.copy(hand = c.rhen.hand + twin))
        }
        assertEquals(core + "RHEN:merge", sequence(paired).toSet())
        // A Centelha gained: Brasa Crescente.
        assertEquals(core + "RHEN:passive", sequence(firstTurn(vm) { c -> c.copy(rhen = c.rhen.copy(sparks = 1)) }).toSet())
        // From the second turn: Combinar; with a card in hand selected, the free discard too.
        val second = firstTurn(vm) { c -> c.copy(turnNumber = 2) }
        assertEquals(core + "RHEN:coop", sequence(second).toSet())
        val card = second.activeCombat!!.rhen.hand.first()
        assertTrue(sequence(second, card).containsAll(listOf("RHEN:coop", "RHEN:discard")))
        assertFalse("RHEN:discard" in sequence(second))
        assertTrue(nextCombatTip(second.copy(firstMatchTips = second.firstMatchTips.copy(acknowledged = core)))!!.body.contains("Toque em Combinar"))
    }

    @Test fun `progress saved before MOB-6 keeps every tip already read`() {
        val vm = RessonanciaViewModel(SaveRepository(temporary.newFolder()))
        val state = firstTurn(vm) { c -> c.copy(turnNumber = 2) }
        val id = state.adventure!!.adventureId
        // The JSON of FirstMatchTipsProgress as the app wrote it before this change (same keys).
        val old = Json.decodeFromString(FirstMatchTipsProgress.serializer(),
            """{"adventureId":"$id","acknowledged":["RHEN:intentions","RHEN:merge","RHEN:coop","RHEN:discard"]}""")
        val restored = state.copy(firstMatchTips = old)
        assertEquals("RHEN:actions", nextCombatTip(restored)!!.key)
        assertEquals(listOf("RHEN:actions", "RHEN:sparks"), sequence(restored))
    }
}
