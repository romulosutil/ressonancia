package br.com.ressonancia.prototype

import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.coroutines.CoroutineDispatcher
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext

class PersistenceAndContinuityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test fun `failed voice preference write does not claim mute was saved`() {
        val repo = SaveRepository(tempFolder.newFolder("voice_failure"))
        val vm = RessonanciaViewModel(repo)
        repo.simulateWriteFailure = true
        vm.setNarrationEnabled(false)
        assertTrue(vm.uiState.value.narrationEnabled)
        assertNotNull(vm.uiState.value.statusToastMessage)
    }

    @Test fun `narration mute survives restart independently from music and effects`() {
        val dir = tempFolder.newFolder("voice_preferences")
        val vm = RessonanciaViewModel(SaveRepository(dir))
        vm.setNarrationEnabled(false)
        val restoredWithoutAdventure = RessonanciaViewModel(SaveRepository(dir))
        assertFalse(restoredWithoutAdventure.uiState.value.narrationEnabled)
        assertTrue(restoredWithoutAdventure.uiState.value.musicAmbienceEnabled)
        restoredWithoutAdventure.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261021L)
        val restored = RessonanciaViewModel(SaveRepository(dir))
        assertFalse(restored.uiState.value.narrationEnabled)
        assertTrue(restored.uiState.value.soundEffectsEnabled)
    }

    @Test
    fun `atomic save and process restart during turn animation does not re-resolve turn`() {
        val dir = tempFolder.newFolder("save_test_1")
        val repo1 = SaveRepository(dir)
        var fakeClock = 1_000L
        val vm1 = RessonanciaViewModel(repo1) { fakeClock }

        // Start Solo adventure as Ilsa (verifies human can choose Ilsa and Bot plays Rhen)
        vm1.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.ILSA,
            customSeed = 20261019L
        )
        assertEquals(AppScreen.ADVENTURE_SCENE, vm1.uiState.value.currentScreen)
        assertEquals(HeroId.ILSA, vm1.uiState.value.adventure?.humanHero)
        assertEquals(BuildConfig.VERSION_NAME, vm1.uiState.value.playtestReport!!.appVersion)

        // Choose Vila Cinzenta route -> enters Encounter 1
        fakeClock += 2_500L
        vm1.selectNarrativeOptionInSoloOrConfirm("vila")
        assertEquals(AppScreen.COMBAT, vm1.uiState.value.currentScreen)

        val combatBeforeTurn = vm1.uiState.value.activeCombat!!
        assertEquals(1, combatBeforeTurn.turnNumber)

        // Confirm Ilsa's turn (even passing all 3 actions is valid; Bot Rhen will plan automatically)
        fakeClock += 4_200L
        vm1.confirmActiveHeroPlan()

        val stateAfterTurn1 = vm1.uiState.value
        val modalResult = stateAfterTurn1.activeTurnResolutionModal
        assertNotNull("Turn resolution modal must be active right after confirming turn", modalResult)
        assertEquals(2, stateAfterTurn1.activeCombat!!.turnNumber)

        val rhenHpAfterTurn1 = stateAfterTurn1.activeCombat!!.rhen.hp
        val ilsaHpAfterTurn1 = stateAfterTurn1.activeCombat!!.ilsa.hp
        val rngStepAfterTurn1 = stateAfterTurn1.activeCombat!!.rng.stepCount

        // Simulate process death WHILE the turn animation/summary modal is still on screen!
        val repo2 = SaveRepository(dir)
        val vm2 = RessonanciaViewModel(repo2) { fakeClock }

        val restoredState = vm2.uiState.value
        assertTrue(restoredState.hasValidSave)
        assertNotNull("Pending animation modal must be restored on process restart", restoredState.activeTurnResolutionModal)
        assertEquals(modalResult!!.resultId, restoredState.activeTurnResolutionModal!!.resultId)
        assertEquals(combatBeforeTurn.rhen.hp, restoredState.activeTurnResolutionModal!!.presentationStartState!!.rhen.hp)
        assertEquals(combatBeforeTurn.ilsa.hp, restoredState.activeTurnResolutionModal!!.presentationStartState!!.ilsa.hp)
        assertEquals(modalResult.causeAndEffectSteps.map { it.confirmedEvent },
            restoredState.activeTurnResolutionModal!!.causeAndEffectSteps.map { it.confirmedEvent })

        // Crucial check (§4.1): Turn was NOT resolved a second time!
        assertEquals(2, restoredState.activeCombat!!.turnNumber)
        assertEquals(rhenHpAfterTurn1, restoredState.activeCombat!!.rhen.hp)
        assertEquals(ilsaHpAfterTurn1, restoredState.activeCombat!!.ilsa.hp)
        assertEquals(rngStepAfterTurn1, restoredState.activeCombat!!.rng.stepCount)

        // Dismiss the modal and simulate another restart -> modal should now be null
        vm2.dismissTurnResolutionModal()
        val vm3 = RessonanciaViewModel(SaveRepository(dir)) { fakeClock }
        assertNull(vm3.uiState.value.activeTurnResolutionModal)
        assertEquals(2, vm3.uiState.value.activeCombat!!.turnNumber)
    }

    @Test
    fun `local duo process restart preserves first player confirmed plan and restores pass device screen`() {
        val dir = tempFolder.newFolder("save_test_duo")
        val repo1 = SaveRepository(dir)
        val vm1 = RessonanciaViewModel(repo1)

        vm1.startNewAdventure(
            mode = GameMode.LOCAL_DUO,
            humanHero = HeroId.RHEN,
            customSeed = 777L
        )
        // Scene 1 in Local Duo: Ilsa is first narrative leader, then Rhen votes
        vm1.unlockDuoNarrativeVotePassScreen()
        vm1.selectNarrativeOptionInSoloOrConfirm("rastros")
        assertTrue(vm1.uiState.value.adventure!!.duoVoteState.awaitingPassDeviceForVote)

        vm1.unlockDuoNarrativeVotePassScreen()
        vm1.selectNarrativeOptionInSoloOrConfirm("rastros")

        // Now in Combat (Sentinela de Fenda): Ilsa has Turn 1 initiative and plans first in Local Duo
        assertEquals(AppScreen.COMBAT, vm1.uiState.value.currentScreen)
        assertTrue("Local Duo combat must start behind pass device screen", vm1.uiState.value.activeCombat!!.awaitingPassDeviceScreen)
        assertEquals(HeroId.ILSA, vm1.uiState.value.activeCombat!!.activePlannerInDuo)

        // Unlock Ilsa's planning screen, add a ping, and confirm Ilsa's plan
        vm1.unlockDuoCombatPassScreen()
        assertFalse(vm1.uiState.value.activeCombat!!.awaitingPassDeviceScreen)
        vm1.togglePing(PingType.ATTACK)
        vm1.confirmActiveHeroPlan()

        // Now it should be Rhen's turn to plan, behind the pass device screen
        val combatMidTurn = vm1.uiState.value.activeCombat!!
        assertTrue(combatMidTurn.planIlsa.isConfirmed)
        assertFalse(combatMidTurn.planRhen.isConfirmed)
        assertEquals(HeroId.RHEN, combatMidTurn.activePlannerInDuo)
        assertTrue(combatMidTurn.awaitingPassDeviceScreen)

        // Even if Rhen unlocked the pass screen and then the process died mid-planning,
        // reopening the app MUST restore the Pass Device privacy screen before showing any hand!
        vm1.unlockDuoCombatPassScreen()
        assertFalse(vm1.uiState.value.activeCombat!!.awaitingPassDeviceScreen)

        val vmRestored = RessonanciaViewModel(SaveRepository(dir))
        val restoredCombat = vmRestored.uiState.value.activeCombat!!
        assertTrue("Reopening Local Duo mid-planning must require Pass Device screen", restoredCombat.awaitingPassDeviceScreen)
        assertEquals(HeroId.RHEN, restoredCombat.activePlannerInDuo)
        assertTrue("Ilsa's confirmed plan must remain intact", restoredCombat.planIlsa.isConfirmed)
        assertEquals(listOf(PingType.ATTACK), restoredCombat.planIlsa.pings)
    }

    @Test
    fun `duo pass screens reject stale scene and planning callbacks`() {
        val vm = RessonanciaViewModel(SaveRepository(tempFolder.newFolder("locked_duo")))
        vm.startNewAdventure(GameMode.LOCAL_DUO, HeroId.RHEN, 77L)
        // The first voter starts immediately; the privacy gate appears between votes.
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val firstVoteAdventure = vm.uiState.value.adventure!!
        assertTrue(firstVoteAdventure.duoVoteState.awaitingPassDeviceForVote)
        vm.selectNarrativeOptionInSoloOrConfirm("rastros")
        assertEquals(firstVoteAdventure, vm.uiState.value.adventure)

        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val lockedCombat = vm.uiState.value.activeCombat!!
        assertTrue(lockedCombat.awaitingPassDeviceScreen)
        val cardId = lockedCombat.ilsa.hand.first().primaryPhysicalId
        assertFalse(vm.updateActiveHeroPlan { it.copy(pings = listOf(PingType.ATTACK)) })
        assertFalse(vm.setPlannedActionInSlot(1, PlannedAction(
            verb = ActionVerb.PAID_MOVE,
            originPhysicalCardId = cardId,
            target = ActionTarget.MoveDestination(MoveTarget.ToStart)
        )).isValid)
        vm.confirmActiveHeroPlan()
        assertEquals(lockedCombat, vm.uiState.value.activeCombat)

        vm.unlockDuoCombatPassScreen()
        assertTrue(vm.setPlannedActionInSlot(1, PlannedAction(
            verb = ActionVerb.PAID_MOVE,
            originPhysicalCardId = cardId,
            target = ActionTarget.MoveDestination(MoveTarget.ToStart)
        )).isValid)
        val planned = vm.uiState.value.activeCombat!!.planIlsa.normalizedPaidActions()
        assertEquals(ActionVerb.PASS, planned[0].verb)
        assertEquals(cardId, planned[1].originPhysicalCardId)
        assertEquals(ActionVerb.PASS, planned[2].verb)
        vm.confirmActiveHeroPlan()
        val nextPassCombat = vm.uiState.value.activeCombat!!
        assertTrue(nextPassCombat.awaitingPassDeviceScreen)
        vm.confirmActiveHeroPlan()
        assertEquals(nextPassCombat, vm.uiState.value.activeCombat)
    }

    @Test
    fun `explicit paid slot accepts own card replacement but rejects another card and duplicate`() {
        val vm = RessonanciaViewModel(SaveRepository(tempFolder.newFolder("explicit_slot")))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 88L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val hand = vm.uiState.value.activeCombat!!.rhen.hand
        val firstId = hand[0].primaryPhysicalId
        val secondId = hand[1].primaryPhysicalId
        fun paidMove(id: String) = PlannedAction(
            verb = ActionVerb.PAID_MOVE,
            originPhysicalCardId = id,
            target = ActionTarget.MoveDestination(MoveTarget.ToStart)
        )

        assertTrue(vm.setPlannedActionInSlot(2, paidMove(firstId)).isValid)
        assertTrue(vm.setPlannedActionInSlot(2, paidMove(firstId)).isValid)
        assertFalse(vm.setPlannedActionInSlot(2, paidMove(secondId)).isValid)
        assertFalse(vm.setPlannedActionInSlot(0, paidMove(firstId)).isValid)
        val paid = vm.uiState.value.activeCombat!!.planRhen.normalizedPaidActions()
        assertEquals(ActionVerb.PASS, paid[0].verb)
        assertEquals(ActionVerb.PASS, paid[1].verb)
        assertEquals(firstId, paid[2].originPhysicalCardId)
    }

    @Test
    fun `incompatible rulesetVersion does not delete save file and salvages playtest report`() {
        val dir = tempFolder.newFolder("save_test_incompat")
        val repo = SaveRepository(dir)
        val vm1 = RessonanciaViewModel(repo)

        vm1.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = 42L
        )
        val saveFile = File(dir, "ressonancia_save_v1.json")
        assertTrue(saveFile.exists())

        // Mutate the rulesetVersion on disk to simulate an older incompatible save
        val originalJson = saveFile.readText(Charsets.UTF_8)
        val mutatedJson = originalJson.replace("\"rulesetVersion\": \"${br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset.rulesetVersion}\"", "\"rulesetVersion\": \"5.0-B.1\"")
        saveFile.writeText(mutatedJson, Charsets.UTF_8)

        val outcome = repo.load()
        assertTrue("Expected IncompatibleSave outcome", outcome is SaveLoadOutcome.IncompatibleSave)
        assertEquals("5.0-B.1", (outcome as SaveLoadOutcome.IncompatibleSave).savedRulesetVersion)
        assertTrue("Incompatible save file MUST NOT be deleted silently", saveFile.exists())

        val vm2 = RessonanciaViewModel(repo)
        val state2 = vm2.uiState.value
        assertFalse(state2.hasValidSave)
        assertNotNull(state2.incompatibleSaveNotice)
        assertNotNull("Playtest report from incompatible save must remain available for export", state2.salvagedReportFromIncompatibleSave)
        assertEquals(42L, state2.salvagedReportFromIncompatibleSave?.adventureSeed)
    }

    @Test
    fun `reference scenarios are isolated from natural adventure attempts in playtest report`() {
        val dir = tempFolder.newFolder("save_test_ref")
        val repo = SaveRepository(dir)
        val vm = RessonanciaViewModel(repo)

        vm.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = 99L
        )
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        vm.confirmActiveHeroPlan()
        vm.dismissTurnResolutionModal()

        assertEquals(1, vm.uiState.value.playtestReport!!.naturalAttempts.size)
        assertEquals(0, vm.uiState.value.playtestReport!!.referenceScenarioAttempts.size)

        // Launch a reference scenario and resolve 1 turn
        vm.startReferenceScenario(
            scenarioType = "RESONANCE",
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            seed = 99L
        )
        vm.confirmActiveHeroPlan()

        val report = vm.uiState.value.playtestReport!!
        assertEquals("Natural attempts count must remain 1", 1, report.naturalAttempts.size)
        assertEquals("Reference scenario attempt must be recorded separately", 1, report.referenceScenarioAttempts.size)
        assertTrue(report.referenceScenarioAttempts.first().isReferenceScenario)
    }

    @Test
    fun `viewmodel card planning actions, bridge, retry with full hp, and both routes work end-to-end`() {
        val dir = tempFolder.newFolder("save_test_e2e")
        val repo = SaveRepository(dir)
        val vm = RessonanciaViewModel(repo)

        vm.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = 20261019L
        )
        vm.selectNarrativeOptionInSoloOrConfirm("rastros")
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)

        val combat = vm.uiState.value.activeCombat!!
        val rhenHand = combat.rhen.hand
        assertTrue(rhenHand.size >= 4)

        // Plan a Free Move using second card in hand to the start of the hand
        val secondCardId = rhenHand[1].primaryPhysicalId
        val freeMoveRes = vm.setFreeMoveAction(MoveTarget.ToStart, secondCardId)
        assertTrue(freeMoveRes.isValid)

        // Plan a Play action on an enemy using first card
        val firstCard = rhenHand[0]
        val enemyId = combat.enemies.first().instanceId
        val targetForFirst = when (firstCard.abilityId) {
            CardAbilityId.POSTURA_LEAO -> ActionTarget.HeroTarget(HeroId.RHEN)
            else -> ActionTarget.EnemyTarget(enemyId)
        }
        val playRes = vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(
                verb = ActionVerb.PLAY,
                originPhysicalCardId = firstCard.primaryPhysicalId,
                target = targetForFirst
            )
        )
        assertTrue(playRes.isValid)

        // Toggle free discard on card at index 2
        vm.toggleFreeDiscardCard(rhenHand[2].primaryPhysicalId)
        assertEquals(rhenHand[2].primaryPhysicalId, vm.uiState.value.activeCombat!!.planRhen.freeDiscardPhysicalCardId)

        // Confirm turn and verify resolution
        vm.confirmActiveHeroPlan()
        assertNotNull(vm.uiState.value.activeTurnResolutionModal)
        vm.dismissTurnResolutionModal()

        // Test retryCurrentFightWithFullHp restores full HP and increments attempt counter with same seed
        val seedBeforeRetry = vm.uiState.value.activeCombat!!.rng.initialSeed
        vm.retryCurrentFightWithFullHp()
        val retriedCombat = vm.uiState.value.activeCombat!!
        assertEquals(1, retriedCombat.turnNumber)
        assertEquals(retriedCombat.rhen.maxHp, retriedCombat.rhen.hp)
        assertEquals(retriedCombat.ilsa.maxHp, retriedCombat.ilsa.hp)
        assertEquals(seedBeforeRetry, retriedCombat.rng.initialSeed)
        assertEquals("attempt_2", retriedCombat.attemptId)

        // Also verify Bridge planning in the BRIDGE_PROMOTION reference scenario where Ponte Flamejante is on Rhen's left edge (index 0)
        vm.startReferenceScenario(
            scenarioType = "BRIDGE_PROMOTION",
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            seed = 20261019L
        )
        val bridgeScenarioHand = vm.uiState.value.activeCombat!!.rhen.hand
        val bridgeCard = bridgeScenarioHand.first()
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, bridgeCard.abilityId)
        val bridgeRes = vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(
                verb = ActionVerb.BRIDGE,
                originPhysicalCardId = bridgeCard.primaryPhysicalId,
                target = ActionTarget.None
            )
        )
        assertTrue("Ponte Flamejante must be valid for Bridge", bridgeRes.isValid)
    }

    @Test
    fun `write failure during atomic save preserves last valid save on disk and cleans up temp files`() {
        val dir = tempFolder.newFolder("save_test_atomic_fail")
        val repo = SaveRepository(dir)
        val vm = RessonanciaViewModel(repo)

        vm.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = 20261019L
        )
        val saveFile = File(dir, "ressonancia_save_v1.json")
        val tempSaveFile = File(dir, "ressonancia_save_v1.json.tmp")
        assertTrue(saveFile.exists())
        val initialSaveBytes = saveFile.readBytes()

        // 1. Inject failure AFTER temp file is written and flushed, right before atomic move
        repo.writeFailureInjector = {
            assertTrue("Temp file must exist before injector runs", tempSaveFile.exists())
            java.io.IOException("Simulated atomic move failure")
        }

        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")

        // UI state must NOT have transitioned to COMBAT; must still be ADVENTURE_SCENE at TAVERNA_DO_ELO
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
        assertEquals(AdventureNodeId.TAVERNA_DO_ELO, vm.uiState.value.adventure!!.currentNode)
        assertNull(vm.uiState.value.adventure!!.chosenRoute)
        assertNotNull("Failure toast must be shown", vm.uiState.value.statusToastMessage)

        // Disk save file must be byte-for-byte identical to the last valid save, and .tmp must be cleaned up
        assertFalse("Temp save file must be cleaned up on failure", tempSaveFile.exists())
        assertArrayEquals("Last valid save on disk must be preserved intact", initialSaveBytes, saveFile.readBytes())

        // Reloading from disk and continuing must match the displayed UI state (minus transient toast)
        val reloadedVm = RessonanciaViewModel(SaveRepository(dir))
        reloadedVm.continueSavedAdventure()
        assertEquals(vm.uiState.value.currentScreen, reloadedVm.uiState.value.currentScreen)
        assertEquals(vm.uiState.value.adventure, reloadedVm.uiState.value.adventure)

        // 2. Restore normal saving and retry -> choice commits and saves cleanly once
        repo.writeFailureInjector = null
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        assertEquals(RouteChoice.VILA, vm.uiState.value.adventure!!.chosenRoute)
        assertEquals(1, vm.uiState.value.adventure!!.committedChoices.size)
    }

    @Test
    fun `write failures across plans, turn confirmation, modal dismissal, excess discard, and transitions preserve coherence without duplicating effects`() {
        val dir = tempFolder.newFolder("save_test_vm_coherence")
        val repo = SaveRepository(dir)
        var fakeClock = 1_000L
        val vm = RessonanciaViewModel(repo) { fakeClock }

        vm.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = 20261019L
        )
        vm.selectNarrativeOptionInSoloOrConfirm("opt_rota_rastros")
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        assertEquals(RouteChoice.RASTROS, vm.uiState.value.adventure!!.chosenRoute)

        val initialCombat = vm.uiState.value.activeCombat!!
        val rhenHand = initialCombat.rhen.hand

        // A. Provoke write failure during draft plan edits (free move, paid slot, free discard, ping)
        repo.simulateWriteFailure = true

        val moveResFail = vm.setFreeMoveAction(MoveTarget.ToStart, rhenHand[1].primaryPhysicalId)
        assertFalse("Free move must report failure when save fails", moveResFail.isValid)
        assertNull("Free move must not appear confirmed in UI state when save fails", vm.uiState.value.activeCombat!!.planRhen.freeMove)

        val firstCard = rhenHand[0]
        val targetForFirst = if (firstCard.abilityId == CardAbilityId.POSTURA_LEAO) {
            ActionTarget.HeroTarget(HeroId.RHEN)
        } else {
            ActionTarget.EnemyTarget(initialCombat.enemies.first().instanceId)
        }
        val playResFail = vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(ActionVerb.PLAY, firstCard.primaryPhysicalId, targetForFirst)
        )
        assertFalse("Paid slot must report failure when save fails", playResFail.isValid)
        assertTrue(
            "Paid slots must remain PASS when save fails",
            vm.uiState.value.activeCombat!!.planRhen.normalizedPaidActions().all { it.verb == ActionVerb.PASS }
        )

        vm.toggleFreeDiscardCard(rhenHand[2].primaryPhysicalId)
        assertNull(
            "Free discard must not be marked when save fails",
            vm.uiState.value.activeCombat!!.planRhen.freeDiscardPhysicalCardId
        )

        vm.togglePing(PingType.ATTACK)
        assertTrue("Ping must not be added when save fails", vm.uiState.value.activeCombat!!.planRhen.pings.isEmpty())

        // Verify displayed state and resumed state from disk are identical
        val vmCheckDraft = RessonanciaViewModel(SaveRepository(dir)) { fakeClock }
        vmCheckDraft.continueSavedAdventure()
        assertEquals(vm.uiState.value.adventure, vmCheckDraft.uiState.value.adventure)

        // Recover write and apply paid action
        repo.simulateWriteFailure = false
        val playResOk = vm.setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(ActionVerb.PLAY, firstCard.primaryPhysicalId, targetForFirst)
        )
        assertTrue(playResOk.isValid)
        assertEquals(ActionVerb.PLAY, vm.uiState.value.activeCombat!!.planRhen.normalizedPaidActions()[0].verb)

        // B. Provoke write failure when confirming turn (confirmActiveHeroPlan)
        val stateBeforeConfirm = vm.uiState.value.adventure!!
        repo.simulateWriteFailure = true
        fakeClock += 3_000L
        vm.confirmActiveHeroPlan()

        // Turn must NOT advance in UI; modal must remain null; Rhen's plan must remain unconfirmed
        assertEquals(1, vm.uiState.value.activeCombat!!.turnNumber)
        assertFalse(vm.uiState.value.activeCombat!!.planRhen.isConfirmed)
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        assertEquals(stateBeforeConfirm, vm.uiState.value.adventure)
        assertNotNull(vm.uiState.value.statusToastMessage)

        // Verify resumed state from disk matches displayed state
        val vmAfterFailedConfirm = RessonanciaViewModel(SaveRepository(dir)) { fakeClock }
        assertEquals(stateBeforeConfirm, vmAfterFailedConfirm.uiState.value.adventure)
        assertNull(vmAfterFailedConfirm.uiState.value.activeTurnResolutionModal)

        // Recover write and confirm turn -> resolves exactly once!
        repo.simulateWriteFailure = false
        vm.confirmActiveHeroPlan()
        assertEquals(2, vm.uiState.value.activeCombat!!.turnNumber)
        assertNotNull(vm.uiState.value.activeTurnResolutionModal)
        assertEquals(1, vm.uiState.value.playtestReport!!.naturalAttempts.single().heroTurnLogs.size / 2)

        val stateWithModalOpen = vm.uiState.value.adventure!!
        val modalId = vm.uiState.value.activeTurnResolutionModal!!.resultId

        // C. Provoke write failure when dismissing the turn resolution modal (dismissTurnResolutionModal)
        repo.simulateWriteFailure = true
        vm.dismissTurnResolutionModal()

        // Modal must STILL be displayed because dismissal failed to persist!
        assertNotNull("Modal must remain open when saving dismissal fails", vm.uiState.value.activeTurnResolutionModal)
        assertEquals(modalId, vm.uiState.value.activeTurnResolutionModal!!.resultId)
        assertNotNull(vm.uiState.value.statusToastMessage)

        // Restarting process after failed dismissal must still show the modal without re-resolving the turn
        val vmAfterFailedDismiss = RessonanciaViewModel(SaveRepository(dir)) { fakeClock }
        assertNotNull(vmAfterFailedDismiss.uiState.value.activeTurnResolutionModal)
        assertEquals(modalId, vmAfterFailedDismiss.uiState.value.activeTurnResolutionModal!!.resultId)
        assertEquals(stateWithModalOpen, vmAfterFailedDismiss.uiState.value.adventure)

        // Recover write and dismiss modal -> modal closes and persists
        repo.simulateWriteFailure = false
        vm.dismissTurnResolutionModal()
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        assertNull(RessonanciaViewModel(SaveRepository(dir)).uiState.value.activeTurnResolutionModal)

        // D. Provoke write failure during mandatory excess discard (chooseMandatoryExcessDiscard)
        val currentCombat = vm.uiState.value.activeCombat!!
        val extraCard = PhysicalCard("r_extra_99", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val sevenStacksHand = (currentCombat.rhen.hand + HandStack(
            abilityId = CardAbilityId.PONTE_FLAMEJANTE,
            cardType = CardType.BRIDGE,
            rank = CardRank.BRONZE,
            members = listOf(extraCard)
        )).take(7)
        // Ensure 7 distinct stacks if hand had fewer than 6
        val paddedSevenHand = sevenStacksHand.toMutableList()
        var padIdx = 100
        while (paddedSevenHand.size < 7) {
            val c = PhysicalCard("r_pad_${padIdx++}", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
            paddedSevenHand.add(HandStack(CardAbilityId.CORTE_SOLAR, CardType.ATTACK, CardRank.BRONZE, listOf(c)))
        }
        val excessCombat = currentCombat.copy(
            phase = CombatPhase.AWAITING_EXCESS_DISCARD,
            pendingExcessDiscardHero = HeroId.RHEN,
            rhen = currentCombat.rhen.copy(hand = paddedSevenHand)
        )
        val advWithExcess = vm.uiState.value.adventure!!.copy(activeCombat = excessCombat)
        repo.saveAtomic(
            br.com.ressonancia.prototype.persistence.SaveSnapshot(
                lastCommitId = "setup_excess",
                savedAtEpochMs = 1000L,
                adventure = advWithExcess,
                pendingAnimationResult = null,
                lastCompletedTurnResult = vm.uiState.value.lastCompletedTurnResult,
                playtestReport = vm.uiState.value.playtestReport!!,
                reducedMotionEnabled = false
            )
        )
        vm.reloadFromDisk()
        vm.continueSavedAdventure()
        assertEquals(CombatPhase.AWAITING_EXCESS_DISCARD, vm.uiState.value.activeCombat!!.phase)
        assertEquals(7, vm.uiState.value.activeCombat!!.rhen.hand.size)

        val discardCardId = paddedSevenHand.last().primaryPhysicalId
        repo.simulateWriteFailure = true
        vm.chooseMandatoryExcessDiscard(discardCardId)

        // Must stay in AWAITING_EXCESS_DISCARD with 7 stacks when save fails!
        assertEquals(CombatPhase.AWAITING_EXCESS_DISCARD, vm.uiState.value.activeCombat!!.phase)
        assertEquals(7, vm.uiState.value.activeCombat!!.rhen.hand.size)
        assertEquals(
            vm.uiState.value.adventure,
            RessonanciaViewModel(SaveRepository(dir)).uiState.value.adventure
        )

        // Recover write and discard -> transitions to PLANNING with 6 stacks once!
        repo.simulateWriteFailure = false
        vm.chooseMandatoryExcessDiscard(discardCardId)
        assertEquals(CombatPhase.PLANNING, vm.uiState.value.activeCombat!!.phase)
        assertEquals(6, vm.uiState.value.activeCombat!!.rhen.hand.size)

        // E. Provoke write failure on retryCurrentFightWithFullHp and confirmVictoryAndContinueAdventure
        val damagedCombat = vm.uiState.value.activeCombat!!.copy(
            phase = CombatPhase.DEFEAT,
            rhen = vm.uiState.value.activeCombat!!.rhen.copy(hp = 0),
            ilsa = vm.uiState.value.activeCombat!!.ilsa.copy(hp = 0)
        )
        repo.saveAtomic(
            br.com.ressonancia.prototype.persistence.SaveSnapshot(
                lastCommitId = "setup_defeat",
                savedAtEpochMs = 2000L,
                adventure = vm.uiState.value.adventure!!.copy(rhenHp = 0, ilsaHp = 0, activeCombat = damagedCombat),
                pendingAnimationResult = null,
                lastCompletedTurnResult = null,
                playtestReport = vm.uiState.value.playtestReport!!,
                reducedMotionEnabled = false
            )
        )
        vm.reloadFromDisk()
        vm.continueSavedAdventure()
        assertEquals(CombatPhase.DEFEAT, vm.uiState.value.activeCombat!!.phase)

        repo.simulateWriteFailure = true
        vm.retryCurrentFightWithFullHp()
        // Must remain in DEFEAT with attempt_1 when save fails
        assertEquals(CombatPhase.DEFEAT, vm.uiState.value.activeCombat!!.phase)
        assertEquals("attempt_1", vm.uiState.value.activeCombat!!.attemptId)

        repo.simulateWriteFailure = false
        vm.retryCurrentFightWithFullHp()
        assertEquals(CombatPhase.PLANNING, vm.uiState.value.activeCombat!!.phase)
        assertEquals("attempt_2", vm.uiState.value.activeCombat!!.attemptId)
        assertEquals(80, vm.uiState.value.activeCombat!!.rhen.hp)
        assertEquals(60, vm.uiState.value.activeCombat!!.ilsa.hp)
    }

    @Test
    fun `viewmodel progresses through full arc up to ENCERRAMENTO after defeating Kael on both routes and both campfire options`() {
        for (routeOption in listOf("opt_rota_vila", "opt_rota_rastros")) {
            for (campfireOption in listOf("opt_fogueira_descansar", "opt_fogueira_ponte")) {
                val comboDir = tempFolder.newFolder("arc_${routeOption}_$campfireOption")
                val repo = SaveRepository(comboDir)
                val vm = RessonanciaViewModel(repo)

                vm.startNewAdventure(
                    mode = GameMode.SOLO_BOT,
                    humanHero = HeroId.RHEN,
                    customSeed = 20261019L
                )
                assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.TAVERNA_DO_ELO, vm.uiState.value.adventure!!.currentNode)

                // 1. Choose Route
                vm.selectNarrativeOptionInSoloOrConfirm(routeOption)
                assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.ENCONTRO_ROTA, vm.uiState.value.adventure!!.currentNode)
                val expectedRoute = if (routeOption == "opt_rota_vila") RouteChoice.VILA else RouteChoice.RASTROS
                assertEquals(expectedRoute, vm.uiState.value.adventure!!.chosenRoute)

                // Play Encounter 1 until VICTORY via ViewModel
                var encTurns = 0
                while (vm.uiState.value.activeCombat?.phase == CombatPhase.PLANNING && encTurns < 30) {
                    planTacticalHeroTurnInVm(vm)
                    vm.confirmActiveHeroPlan()
                    vm.dismissTurnResolutionModal()
                    encTurns++
                }
                assertEquals(
                    "Route encounter ($routeOption) must end in VICTORY via ViewModel",
                    CombatPhase.VICTORY,
                    vm.uiState.value.activeCombat!!.phase
                )

                // Test that write failure during confirmVictoryAndContinueAdventure does not advance or duplicate healing
                repo.simulateWriteFailure = true
                vm.confirmVictoryAndContinueAdventure()
                assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.ENCONTRO_ROTA, vm.uiState.value.adventure!!.currentNode)

                repo.simulateWriteFailure = false
                vm.confirmVictoryAndContinueAdventure()
                assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.FOGUEIRA, vm.uiState.value.adventure!!.currentNode)

                // 2. Choose Campfire option
                val rhenBeforeCamp = vm.uiState.value.adventure!!.rhenHp
                val ilsaBeforeCamp = vm.uiState.value.adventure!!.ilsaHp
                vm.selectNarrativeOptionInSoloOrConfirm(campfireOption)
                assertEquals(AdventureNodeId.PORTAO_DE_CINZAS, vm.uiState.value.adventure!!.currentNode)

                if (campfireOption == "opt_fogueira_descansar") {
                    assertEquals(CampfireChoice.DESCANSAR, vm.uiState.value.adventure!!.chosenCampfire)
                    assertEquals(80, vm.uiState.value.adventure!!.rhenHp)
                    assertEquals(60, vm.uiState.value.adventure!!.ilsaHp)
                    assertEquals(0, vm.uiState.value.adventure!!.bridgeBonusDamageFixed)
                } else {
                    assertEquals(CampfireChoice.PREPARAR_PONTE, vm.uiState.value.adventure!!.chosenCampfire)
                    assertEquals(minOf(80, rhenBeforeCamp + 20), vm.uiState.value.adventure!!.rhenHp)
                    assertEquals(minOf(60, ilsaBeforeCamp + 20), vm.uiState.value.adventure!!.ilsaHp)
                    assertEquals(4, vm.uiState.value.adventure!!.bridgeBonusDamageFixed)
                }

                // 3. Enter Kael fight at Portão de Cinzas
                vm.selectNarrativeOptionInSoloOrConfirm("opt_iniciar_kael")
                assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.COMBATE_KAEL, vm.uiState.value.adventure!!.currentNode)

                // Play Kael combat until VICTORY via real ViewModel turns
                var kaelTurns = 0
                while (vm.uiState.value.activeCombat?.phase == CombatPhase.PLANNING && kaelTurns < 35) {
                    if (vm.uiState.value.activeCombat!!.rhen.isFallen) {
                        vm.passTurnWhenHumanFallenInSolo()
                    } else {
                        planTacticalHeroTurnInVm(vm)
                        vm.confirmActiveHeroPlan()
                    }
                    vm.dismissTurnResolutionModal()
                    kaelTurns++
                }
                assertEquals(
                    "Kael combat ($routeOption + $campfireOption) must end in VICTORY via ViewModel (ended at turn ${vm.uiState.value.activeCombat?.turnNumber}, Kael HP=${vm.uiState.value.activeCombat?.enemies?.firstOrNull()?.hp})",
                    CombatPhase.VICTORY,
                    vm.uiState.value.activeCombat!!.phase
                )

                // 4. Advance after defeating Kael to ENCERRAMENTO
                vm.confirmVictoryAndContinueAdventure()
                assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.ENCERRAMENTO, vm.uiState.value.adventure!!.currentNode)
                assertNull(vm.uiState.value.activeCombat)
                assertEquals(2, vm.uiState.value.adventure!!.combatSummaries.count { it.victory })

                // Reload from disk at ENCERRAMENTO and verify persisted ending state matches displayed state
                val reloadedAtEnd = RessonanciaViewModel(SaveRepository(comboDir))
                reloadedAtEnd.continueSavedAdventure()
                assertEquals(AppScreen.ADVENTURE_SCENE, reloadedAtEnd.uiState.value.currentScreen)
                assertEquals(AdventureNodeId.ENCERRAMENTO, reloadedAtEnd.uiState.value.adventure!!.currentNode)
                assertEquals(vm.uiState.value.adventure, reloadedAtEnd.uiState.value.adventure)
            }
        }
    }

    private fun planTacticalHeroTurnInVm(vm: RessonanciaViewModel) {
        val combat = vm.uiState.value.activeCombat ?: return
        val rhen = combat.rhen
        if (rhen.isFallen) return

        // Use BotPlanner's merge move if available
        val botSuggestion = br.com.ressonancia.core.bot.BotPlanner.plan(combat, HeroId.RHEN)
        val suggestedMove = botSuggestion.freeMove
        if (suggestedMove != null && suggestedMove.originPhysicalCardId != null) {
            val dest = (suggestedMove.target as? ActionTarget.MoveDestination)?.moveTarget
            if (dest != null) {
                vm.setFreeMoveAction(dest, suggestedMove.originPhysicalCardId!!)
            }
        }

        val updatedCombat = vm.uiState.value.activeCombat ?: return
        val simHand = br.com.ressonancia.core.rules.GameEngine.preview(updatedCombat, updatedCombat.planRhen).simulatedHandAfterPlan
        val livingEnemies = updatedCombat.enemies.filter { it.isAlive }
        if (livingEnemies.isEmpty()) return
        val mainEnemy = livingEnemies.minWith(compareByDescending<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })
        val focusEnemy = livingEnemies.minWith(compareBy<EnemyCombatState> { it.hp }.thenBy { it.positionIndex })
        val enemyHasOffense = livingEnemies.any { it.currentIntention.damageComponents.isNotEmpty() && !it.isControlledThisTurn }

        val usedIds = mutableSetOf<String>()
        var usedUlt = false
        var usedPosture = false

        for (slot in 0..2) {
            if (rhen.ultimateState == UltimateState.READY && !usedUlt) {
                usedUlt = true
                vm.togglePing(PingType.ULTIMATE_READY)
                vm.setPlannedActionInFirstAvailablePaidSlot(
                    PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(mainEnemy.instanceId))
                )
                continue
            }
            if (enemyHasOffense && !usedPosture) {
                val postura = simHand.filter {
                    it.abilityId == CardAbilityId.POSTURA_LEAO && it.primaryPhysicalId !in usedIds && !it.inTransit
                }.maxByOrNull { it.rank.stars }
                if (postura != null) {
                    usedIds.add(postura.primaryPhysicalId)
                    usedPosture = true
                    vm.setPlannedActionInFirstAvailablePaidSlot(
                        PlannedAction(ActionVerb.PLAY, postura.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
                    )
                    continue
                }
            }
            val attackCard = simHand.filter {
                it.primaryPhysicalId !in usedIds && !it.inTransit &&
                    (it.abilityId == CardAbilityId.CORTE_SOLAR ||
                        it.abilityId == CardAbilityId.INVESTIDA_RUBRA ||
                        it.abilityId == CardAbilityId.PONTE_FLAMEJANTE)
            }.maxByOrNull { it.rank.stars }
            if (attackCard != null) {
                usedIds.add(attackCard.primaryPhysicalId)
                vm.setPlannedActionInFirstAvailablePaidSlot(
                    PlannedAction(ActionVerb.PLAY, attackCard.primaryPhysicalId, ActionTarget.EnemyTarget(focusEnemy.instanceId))
                )
            }
        }
    }

    @Test
    fun `mid-sequence turn playback step, audio and speed preferences, and scenario enemy visual mappings persist and resume cleanly`() {
        val dir = tempFolder.newFolder("save_test_playback_and_prefs")
        val repo1 = SaveRepository(dir)
        val vm1 = RessonanciaViewModel(repo1)

        // 1. Toggle audio, speed, and reduced motion BEFORE any adventure exists -> saved in AppPreferencesSnapshot
        vm1.setSoundEffectsEnabled(false)
        vm1.setMusicAmbienceEnabled(false)
        vm1.setPlaybackSpeedMultiplier(2)
        vm1.setReducedMotion(true)

        val vmPrefsRestored = RessonanciaViewModel(SaveRepository(dir))
        assertFalse(vmPrefsRestored.uiState.value.soundEffectsEnabled)
        assertFalse(vmPrefsRestored.uiState.value.musicAmbienceEnabled)
        assertEquals(2, vmPrefsRestored.uiState.value.playbackSpeedMultiplier)
        assertTrue(vmPrefsRestored.uiState.value.reducedMotionEnabled)

        // Turn reduced motion back off to test step-by-step mid-sequence playback persistence
        vm1.setReducedMotion(false)
        vm1.setSoundEffectsEnabled(true)

        // 2. Start adventure on Vila route (Eco-Lobos) and verify encounter background & enemy portrait mapping
        vm1.startNewAdventure(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = 20261019L
        )
        vm1.selectNarrativeOptionInSoloOrConfirm("opt_rota_vila")
        val vilaCombat = vm1.uiState.value.activeCombat!!
        assertEquals(
            R.drawable.bg_vila_combat,
            br.com.ressonancia.prototype.ui.SolvarraVisualAssets.combatBackgroundRes(vilaCombat.enemies)
        )
        assertEquals(
            R.drawable.enemy_eco_lobo,
            br.com.ressonancia.prototype.ui.SolvarraVisualAssets.enemyPortraitRes(EnemyKind.ECO_LOBO)
        )
        assertEquals(
            R.drawable.enemy_sentinela_lasca,
            br.com.ressonancia.prototype.ui.SolvarraVisualAssets.enemyPortraitRes(EnemyKind.SENTINELA_LASCA)
        )
        assertEquals(
            R.drawable.enemy_kael_portrait,
            br.com.ressonancia.prototype.ui.SolvarraVisualAssets.enemyPortraitRes(EnemyKind.KAEL)
        )
        assertNotEquals(
            R.drawable.bg_vila_combat,
            R.drawable.bg_kael_combat
        )
        assertNotEquals(
            R.drawable.bg_rastros_combat,
            R.drawable.bg_kael_combat
        )

        // 3. Test setPaidMoveAction and clearAllPlannedActionsInTurn
        val rhenHand = vilaCombat.rhen.hand
        val paidMoveRes = vm1.setPaidMoveAction(MoveTarget.ToStart, rhenHand[1].primaryPhysicalId)
        assertTrue(paidMoveRes.isValid)
        assertEquals(ActionVerb.PAID_MOVE, vm1.uiState.value.activeCombat!!.planRhen.normalizedPaidActions()[0].verb)

        vm1.clearAllPlannedActionsInTurn()
        assertTrue(vm1.uiState.value.activeCombat!!.planRhen.normalizedPaidActions().all { it.verb == ActionVerb.PASS })

        // 4. Plan a turn and confirm -> generates causeAndEffectSteps and contributionSummary
        planTacticalHeroTurnInVm(vm1)
        vm1.confirmActiveHeroPlan()

        val modal = vm1.uiState.value.activeTurnResolutionModal
        assertNotNull(modal)
        assertTrue("causeAndEffectSteps must be populated from engine events", modal!!.causeAndEffectSteps.isNotEmpty())
        assertTrue(modal.contributionSummary.agencyHeadlinePt.isNotBlank())
        assertEquals(0, vm1.uiState.value.activeTurnPlaybackStepIndex)

        // Advance playback to step 2 mid-sequence and simulate app close/reopen
        val midStep = minOf(2, modal.causeAndEffectSteps.size)
        vm1.updateTurnPlaybackStepIndex(midStep)
        assertEquals(midStep, vm1.uiState.value.activeTurnPlaybackStepIndex)
        val rngStepBeforeRestart = vm1.uiState.value.activeCombat!!.rng.stepCount

        val vmReopenedMidSequence = RessonanciaViewModel(SaveRepository(dir))
        val restored = vmReopenedMidSequence.uiState.value
        assertNotNull("Modal must still be active on reopen", restored.activeTurnResolutionModal)
        assertEquals(modal.resultId, restored.activeTurnResolutionModal!!.resultId)
        assertEquals("Playback step index must resume from saved step", midStep, restored.activeTurnPlaybackStepIndex)
        assertEquals("RNG must not be consumed on reopen", rngStepBeforeRestart, restored.activeCombat!!.rng.stepCount)
        assertEquals(2, restored.playbackSpeedMultiplier)
        assertTrue(restored.soundEffectsEnabled)
        assertFalse(restored.musicAmbienceEnabled)

        // Skip to end of sequence and dismiss modal
        vmReopenedMidSequence.skipTurnPlaybackToEnd()
        assertEquals(modal.causeAndEffectSteps.size, vmReopenedMidSequence.uiState.value.activeTurnPlaybackStepIndex)
        vmReopenedMidSequence.dismissTurnResolutionModal()
        assertNull(vmReopenedMidSequence.uiState.value.activeTurnResolutionModal)
        assertEquals(0, vmReopenedMidSequence.uiState.value.activeTurnPlaybackStepIndex)
        assertNotNull("Last completed turn result remains available for history inspection", vmReopenedMidSequence.uiState.value.lastCompletedTurnResult)
    }

    private class ManualQueueDispatcher : CoroutineDispatcher() {
        private val queue = ConcurrentLinkedQueue<Runnable>()
        val dispatchedCount = AtomicInteger(0)

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatchedCount.incrementAndGet()
            queue.add(block)
        }

        fun drainPending() {
            while (true) {
                val next = queue.poll() ?: break
                next.run()
            }
        }
    }

    private fun awaitHydrated(vm: RessonanciaViewModel, dispatcher: ManualQueueDispatcher, timeoutMs: Long = 5_000L) {
        val deadline = System.nanoTime() + timeoutMs * 1_000_000L
        while (vm.uiState.value.isStartupLoading && System.nanoTime() < deadline) {
            dispatcher.drainPending()
            Thread.sleep(5L)
        }
        assertFalse("Timed out waiting for startup hydration", vm.uiState.value.isStartupLoading)
    }

    @Test
    fun `SaveRepository does not eagerly create storageDir during construction`() {
        val missingDir = File(tempFolder.root, "lazy_storage_dir_not_created")
        assertFalse(missingDir.exists())

        val repo = SaveRepository(missingDir)
        assertFalse("SaveRepository constructor must not perform eager mkdirs()", missingDir.exists())
        assertEquals(SaveLoadOutcome.NoSaveFound, repo.load())
        assertFalse(missingDir.exists())

        assertTrue(repo.savePreferencesAtomic(br.com.ressonancia.prototype.persistence.AppPreferencesSnapshot()).isSuccess)
        assertTrue("savePreferencesAtomic should create storageDir lazily on first write", missingDir.exists())
    }

    @Test
    fun `async startup offloads 224kb fixture load parses save once and guards actions while loading`() {
        val dir = tempFolder.newFolder("async_224kb_fixture")
        val fixtureText = requireNotNull(
            javaClass.getResourceAsStream("/t2duo/save-023-seed412-ressonancia-pendente.json")
        ) { "Missing 224KB golden save fixture" }.reader(Charsets.UTF_8).use { it.readText() }
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val obj = json.parseToJsonElement(fixtureText) as kotlinx.serialization.json.JsonObject
        val pendingResult = json.decodeFromJsonElement(TurnResolutionResult.serializer(), obj.getValue("pendingAnimationResult"))
        val adventure = json.decodeFromJsonElement(AdventureState.serializer(), obj.getValue("adventure"))
        val report = json.decodeFromJsonElement(br.com.ressonancia.core.replay.PlaytestReport.serializer(), obj.getValue("playtestReport"))
        assertTrue(
            SaveRepository(dir).saveAtomic(
                br.com.ressonancia.prototype.persistence.SaveSnapshot(
                    rulesetVersion = adventure.rulesetVersion,
                    contentVersion = adventure.contentVersion,
                    lastCommitId = pendingResult.resultId,
                    savedAtEpochMs = 1L,
                    adventure = adventure,
                    pendingAnimationResult = pendingResult,
                    pendingPlaybackStepIndex = 3,
                    lastCompletedTurnResult = pendingResult,
                    playtestReport = report
                )
            ).isSuccess
        )
        val saveFile = File(dir, "ressonancia_save_v1.json")
        val fixtureBytes = saveFile.readBytes()

        val saveReadCount = AtomicInteger(0)
        val countingRepo = object : SaveRepository(dir) {
            override fun readSaveFileText(): String {
                saveReadCount.incrementAndGet()
                return super.readSaveFileText()
            }
        }
        val dispatcher = ManualQueueDispatcher()
        val vm = RessonanciaViewModel(
            saveRepository = countingRepo,
            collectionRepository = CollectionRepository(dir),
            startupIoDispatcher = dispatcher
        )

        // Immediately after construction, zero main-thread save reads occurred and UI is in startup-loading state
        assertTrue(vm.uiState.value.isStartupLoading)
        assertEquals(0, saveReadCount.get())
        assertFalse(vm.uiState.value.hasValidSave)

        // Mutating and navigation actions during startup loading must be ignored and must not overwrite the save on disk
        vm.openJourneySetup()
        vm.navigateTo(AppScreen.MORE)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 999L)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 999L)
        vm.continueSavedAdventure()
        vm.setReducedMotion(true)
        assertEquals(AppScreen.HOME, vm.uiState.value.currentScreen)
        assertTrue(vm.uiState.value.isStartupLoading)
        assertArrayEquals("Save file on disk must not be overwritten during startup loading", fixtureBytes, saveFile.readBytes())

        // Flush background dispatcher and verify single-read hydration
        awaitHydrated(vm, dispatcher)
        assertEquals(1, saveReadCount.get())
        assertTrue(vm.uiState.value.hasValidSave)
        assertNotNull(vm.uiState.value.adventure)
        assertEquals(412L, vm.uiState.value.adventure?.seed)
    }

    @Test
    fun `async startup runs pending confirmed turn recovery on background dispatcher before publishing`() {
        val dir = tempFolder.newFolder("async_pending_turn_recovery")
        val card = PhysicalCard("async-cut", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        var combat = br.com.ressonancia.core.rules.GameEngine.setupCombat("async-kael", "attempt_1", 42, listOf(EnemyKind.KAEL))
        combat = combat.copy(enemies = combat.enemies.map { it.copy(hp = 1) })
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(HandStack(card.abilityId, card.cardType, CardRank.BRONZE, listOf(card)))) }
            .copy(
                planRhen = HeroTurnPlan(
                    HeroId.RHEN,
                    paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.id, ActionTarget.EnemyTarget(combat.enemies.single().instanceId))),
                    isConfirmed = true
                ),
                planIlsa = HeroTurnPlan(HeroId.ILSA, isConfirmed = true)
            )
        val adventure = br.com.ressonancia.core.adventure.AdventureEngine.createNewAdventure(
            "async-adv", "async-sess", 42, GameMode.SOLO_BOT, HeroId.RHEN
        ).copy(currentNode = AdventureNodeId.COMBATE_KAEL, chosenRoute = RouteChoice.VILA, activeCombat = combat)
        val seedRepo = SaveRepository(dir)
        assertTrue(
            seedRepo.saveAtomic(
                br.com.ressonancia.prototype.persistence.SaveSnapshot(
                    lastCommitId = "confirmed_plans_only",
                    savedAtEpochMs = 0L,
                    adventure = adventure,
                    playtestReport = br.com.ressonancia.core.replay.PlaytestReport(
                        appVersion = BuildConfig.VERSION_NAME,
                        sessionId = adventure.sessionId,
                        adventureId = adventure.adventureId,
                        adventureSeed = adventure.seed,
                        mode = adventure.mode,
                        humanHero = adventure.humanHero
                    )
                )
            ).isSuccess
        )

        val saveAtomicCalls = AtomicInteger(0)
        val observedLoadingDuringSaveAtomic = AtomicInteger(0)
        val dispatcher = ManualQueueDispatcher()
        lateinit var vm: RessonanciaViewModel
        val repo = object : SaveRepository(dir) {
            override fun saveAtomic(snapshot: br.com.ressonancia.prototype.persistence.SaveSnapshot): Result<Unit> {
                saveAtomicCalls.incrementAndGet()
                if (vm.uiState.value.isStartupLoading) {
                    observedLoadingDuringSaveAtomic.incrementAndGet()
                }
                return super.saveAtomic(snapshot)
            }
        }

        vm = RessonanciaViewModel(saveRepository = repo, startupIoDispatcher = dispatcher)
        assertEquals(0, saveAtomicCalls.get())
        assertTrue(vm.uiState.value.isStartupLoading)

        awaitHydrated(vm, dispatcher)
        assertEquals(1, saveAtomicCalls.get())
        assertEquals("State must remain isStartupLoading until saveAtomic finishes", 1, observedLoadingDuringSaveAtomic.get())
        assertEquals(CombatPhase.VICTORY, vm.uiState.value.activeCombat?.phase)
        assertNotNull(vm.uiState.value.activeTurnResolutionModal)
        assertEquals(1, vm.uiState.value.victoryProgress.victories)
    }

    @Test
    fun `async startup preserves collection bak and corrupt recovery`() {
        val dir = tempFolder.newFolder("async_collection_bak_recovery")
        val collectionRepo = CollectionRepository(dir)
        // First save creates v2 file; second save creates .bak with the previous valid copy
        assertTrue(collectionRepo.saveAtomic(CollectionProfile(collection = br.com.ressonancia.core.collection.PlayerCollection(diamonds = 50))).isSuccess)
        assertTrue(collectionRepo.saveAtomic(CollectionProfile(collection = br.com.ressonancia.core.collection.PlayerCollection(diamonds = 75))).isSuccess)
        assertTrue(collectionRepo.backupFile.exists())
        // Corrupt main v2 file while keeping valid .bak (diamonds = 50)
        collectionRepo.file.writeText("{corrupted-collection-json", Charsets.UTF_8)

        val dispatcher = ManualQueueDispatcher()
        val vm = RessonanciaViewModel(
            saveRepository = SaveRepository(dir),
            collectionRepository = CollectionRepository(dir),
            startupIoDispatcher = dispatcher
        )
        assertTrue(vm.uiState.value.isStartupLoading)
        assertEquals(0, vm.uiState.value.diamonds)
        assertNull(vm.uiState.value.collectionNotice)

        awaitHydrated(vm, dispatcher)
        assertEquals(50, vm.uiState.value.diamonds)
        assertNotNull("Restored-from-backup notice must be published after async load", vm.uiState.value.collectionNotice)
        assertTrue(
            "Corrupt copy must be preserved during async recovery",
            dir.listFiles().orEmpty().any { it.name.contains(".corrupt") }
        )
    }
}
