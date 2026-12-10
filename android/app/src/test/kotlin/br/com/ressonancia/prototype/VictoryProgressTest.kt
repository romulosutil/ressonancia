package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.*
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class VictoryProgressTest {
    @get:Rule val temp = TemporaryFolder()

    private fun readyToWin(route: RouteChoice = RouteChoice.VILA): AdventureState {
        val card = PhysicalCard("reward-cut", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        var combat = GameEngine.setupCombat("reward-kael", "attempt_1", 42, listOf(EnemyKind.KAEL))
        combat = combat.copy(enemies = combat.enemies.map { it.copy(hp = 1) })
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(HandStack(card.abilityId, card.cardType, CardRank.BRONZE, listOf(card)))) }
        combat = combat.copy(
            planRhen = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.id,
                ActionTarget.EnemyTarget(combat.enemies.single().instanceId))), isConfirmed = true),
            planIlsa = HeroTurnPlan(HeroId.ILSA, isConfirmed = true))
        return AdventureEngine.createNewAdventure("rewards", "rewards", 42, GameMode.SOLO_BOT, HeroId.RHEN)
            .copy(currentNode = AdventureNodeId.COMBATE_KAEL, chosenRoute = route, activeCombat = combat)
    }

    private fun save(repo: SaveRepository, adventure: AdventureState, progress: VictoryProgress = VictoryProgress()) {
        assertTrue(repo.saveAtomic(SaveSnapshot(lastCommitId = "fixture", savedAtEpochMs = 0,
            adventure = adventure, playtestReport = PlaytestReport(appVersion = BuildConfig.VERSION_NAME,
                sessionId = adventure.sessionId, adventureId = adventure.adventureId, adventureSeed = adventure.seed,
                mode = adventure.mode, humanHero = adventure.humanHero), victoryProgress = progress)).isSuccess)
    }

    @Test fun `victory reward commits before playback and survives restart double confirm and new adventure`() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        save(repo, readyToWin())
        val vm = RessonanciaViewModel(repo) // confirmed plans recover and resolve once
        assertNotNull(vm.uiState.value.activeTurnResolutionModal)
        assertEquals(CombatPhase.VICTORY, vm.uiState.value.activeCombat!!.phase)
        val earned = vm.uiState.value.victoryProgress
        assertEquals(1, earned.victories)
        assertTrue(earned.kaelBestiaryUnlocked)
        assertTrue(VictoryAchievement.SELO_VILA.name in earned.unlockedAchievementIds)
        val resumed = RessonanciaViewModel(SaveRepository(dir))
        assertEquals(earned, resumed.uiState.value.victoryProgress)
        resumed.confirmActiveHeroPlan()
        resumed.dismissTurnResolutionModal()
        resumed.confirmVictoryAndContinueAdventure()
        resumed.confirmVictoryAndContinueAdventure()
        assertEquals(earned, resumed.uiState.value.victoryProgress)
        resumed.startNewAdventure(GameMode.LOCAL_DUO, HeroId.ILSA, 99)
        assertEquals(earned, RessonanciaViewModel(SaveRepository(dir)).uiState.value.victoryProgress)
    }

    @Test fun `failed result save grants nothing until successful retry and still grants only once`() {
        val repo = SaveRepository(temp.newFolder())
        save(repo, readyToWin())
        repo.simulateWriteFailure = true
        val vm = RessonanciaViewModel(repo)
        assertEquals(0, vm.uiState.value.victoryProgress.victories)
        assertNull(vm.uiState.value.activeTurnResolutionModal)
        assertEquals(CombatPhase.PLANNING, vm.uiState.value.activeCombat!!.phase)
        repo.simulateWriteFailure = false
        vm.reloadFromDisk()
        assertEquals(1, vm.uiState.value.victoryProgress.victories)
        vm.reloadFromDisk()
        assertEquals(1, vm.uiState.value.victoryProgress.victories)
    }

    @Test fun `reference scenarios and defeats never award progression or change power`() {
        val adventure = readyToWin()
        val combat = adventure.activeCombat!!
        val victory = adventure.copy(activeCombat = combat.copy(phase = CombatPhase.VICTORY))
        val progress = VictoryProgress().recordConfirmedVictory(victory)
        assertEquals(1, progress.victories)
        assertEquals(combat, adventure.activeCombat)
        assertEquals(VictoryProgress(), VictoryProgress().recordConfirmedVictory(
            victory.copy(activeCombat = combat.copy(phase = CombatPhase.VICTORY, isReferenceScenario = true))))
        assertEquals(VictoryProgress(), VictoryProgress().recordConfirmedVictory(
            adventure.copy(activeCombat = combat.copy(phase = CombatPhase.DEFEAT))))
        assertEquals(progress, progress.recordConfirmedVictory(victory))
    }

    @Test fun `second route awards its own seal and resonance stays a shared achievement`() {
        val vila = readyToWin().let { it.copy(activeCombat = it.activeCombat!!.copy(phase = CombatPhase.VICTORY)) }
        val rastros = readyToWin(RouteChoice.RASTROS).let { it.copy(activeCombat = it.activeCombat!!.copy(
            combatId = "other-adventure-kael", phase = CombatPhase.VICTORY, resonanceTriggeredThisCombat = true)) }
        val progress = VictoryProgress().recordConfirmedVictory(vila).recordConfirmedVictory(rastros)
        assertEquals(2, progress.victories)
        assertTrue(setOf("SELO_VILA", "SELO_RASTROS", "EM_UNISSONO").all { it in progress.unlockedAchievementIds })
        assertEquals(1, progress.achievements.count { it == VictoryAchievement.EM_UNISSONO })
        assertFalse(progress.lastUnlockedAchievementIds.contains("KAEL_DERROTADO"))
        val encounterRastros = rastros.copy(currentNode = AdventureNodeId.ENCONTRO_ROTA)
        assertTrue(VictoryProgress().nextGoalPt(encounterRastros).contains("dos rastros"))
    }

    @Test fun `progress survives ruleset incompatibility and old snapshots default to empty`() {
        val dir = temp.newFolder()
        val repo = SaveRepository(dir)
        save(repo, readyToWin())
        val vm = RessonanciaViewModel(repo)
        val progress = vm.uiState.value.victoryProgress
        val file = File(dir, "ressonancia_save_v1.json")
        file.writeText(file.readText().replace(br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset.rulesetVersion, "old-rules"))
        val restored = RessonanciaViewModel(SaveRepository(dir))
        assertFalse(restored.uiState.value.hasValidSave)
        assertEquals(progress, restored.uiState.value.victoryProgress)
        restored.startNewAdventure(GameMode.SOLO_BOT, HeroId.ILSA, 44)
        assertEquals(progress, RessonanciaViewModel(SaveRepository(dir)).uiState.value.victoryProgress)
        // A snapshot predating this optional field is still a valid save in the same ruleset.
        val json = kotlinx.serialization.json.Json
        val fields = json.parseToJsonElement(file.readText()) as kotlinx.serialization.json.JsonObject
        file.writeText(kotlinx.serialization.json.JsonObject(fields.filterKeys { it != "victoryProgress" }).toString())
        assertTrue(repo.load() is SaveLoadOutcome.Loaded)
        assertEquals(VictoryProgress(), repo.loadVictoryProgressOrDefault())
    }

    @Test fun `reloadFromDisk reads save file once across normal incompatible and schema broken saves`() {
        class CountingSaveRepository(dir: File) : SaveRepository(dir) {
            var readCount = 0
            override fun readSaveFileText(): String {
                readCount++
                return super.readSaveFileText()
            }
        }

        val dir = temp.newFolder("single_read_save")
        val seedRepo = SaveRepository(dir)
        save(seedRepo, readyToWin())
        val earned = RessonanciaViewModel(seedRepo).uiState.value.victoryProgress
        assertEquals(1, earned.victories)

        // 1. Normal load: exactly one read of ressonancia_save_v1.json
        val normalRepo = CountingSaveRepository(dir)
        val normalVm = RessonanciaViewModel(normalRepo)
        assertEquals(1, normalRepo.readCount)
        assertTrue(normalVm.uiState.value.hasValidSave)
        assertEquals(earned, normalVm.uiState.value.victoryProgress)
        normalVm.reloadFromDisk()
        assertEquals(2, normalRepo.readCount)

        // 2. Incompatible ruleset version: still one read and VictoryProgress is salvaged
        val saveFile = File(dir, "ressonancia_save_v1.json")
        val originalJson = saveFile.readText(Charsets.UTF_8)
        saveFile.writeText(
            originalJson.replace(
                br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset.rulesetVersion,
                "old-rules"
            ),
            Charsets.UTF_8
        )
        val incompatRepo = CountingSaveRepository(dir)
        val incompatVm = RessonanciaViewModel(incompatRepo)
        assertEquals(1, incompatRepo.readCount)
        assertFalse(incompatVm.uiState.value.hasValidSave)
        assertEquals(earned, incompatVm.uiState.value.victoryProgress)

        // 3. Schema-broken JSON (fails SaveSnapshot decode) with valid victoryProgress and no standalone report
        val reportFile = File(dir, "ressonancia_latest_report.json")
        if (reportFile.exists()) reportFile.delete()
        val brokenSchemaJson = originalJson.replace("\"adventure\":", "\"brokenAdventure\":")
        saveFile.writeText(brokenSchemaJson, Charsets.UTF_8)
        val corruptRepo = CountingSaveRepository(dir)
        val corruptVm = RessonanciaViewModel(corruptRepo)
        assertEquals(1, corruptRepo.readCount)
        assertFalse(corruptVm.uiState.value.hasValidSave)
        assertEquals(earned, corruptVm.uiState.value.victoryProgress)
    }

    @Test fun `corrupt json and io errors fall back to empty victory progress without throwing`() {
        val dir = temp.newFolder("corrupt_and_io_fallback")
        val saveFile = File(dir, "ressonancia_save_v1.json")
        saveFile.writeText("{not valid json", Charsets.UTF_8)

        val corruptVm = RessonanciaViewModel(SaveRepository(dir))
        assertFalse(corruptVm.uiState.value.hasValidSave)
        assertNotNull(corruptVm.uiState.value.incompatibleSaveNotice)
        assertEquals(VictoryProgress(), corruptVm.uiState.value.victoryProgress)

        val ioErrorRepo = object : SaveRepository(dir) {
            var readAttempts = 0
            override fun readSaveFileText(): String {
                readAttempts++
                throw java.io.IOException("Simulated disk read error")
            }
        }
        val ioErrorVm = RessonanciaViewModel(ioErrorRepo)
        assertEquals(1, ioErrorRepo.readAttempts)
        assertFalse(ioErrorVm.uiState.value.hasValidSave)
        assertNotNull(ioErrorVm.uiState.value.incompatibleSaveNotice)
        assertEquals(VictoryProgress(), ioErrorVm.uiState.value.victoryProgress)
    }
}
