package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.persistence.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Prepared UI checks and automated natural flows; these are not human playtests. */
class VictoryAndResourcesTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun repository() = SaveRepository(File(context.cacheDir, "rewards-${System.nanoTime()}").apply { mkdirs() })
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrument = InstrumentationRegistry.getInstrumentation()
        instrument.waitForIdleSync()
        // Native Dialog window transitions run outside Compose's idle clock.
        android.os.SystemClock.sleep(450)
        instrument.waitForIdleSync()
        val bitmap = requireNotNull(instrument.uiAutomation.takeScreenshot())
        val folder = File(context.getExternalFilesDir(null), "victory-evidence").apply { mkdirs() }
        try { File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun fullMeterExplainsNextTurnAndUsesCurrentCatalogue() {
        val combat = ReferenceScenarios.createDoubleResonanceReadyScenario(20261019).let { state ->
            state.updateHero(HeroId.RHEN) { it.copy(ultimateState = UltimateState.INACTIVE) }
        }
        compose.setContent { RessonanciaTheme {
            UltimateDetailModal(combat, combat.rhen, combat.publicPartnerStateFor(HeroId.RHEN), combat.planRhen, {}, {}, {})
        } }
        val close = compose.onNodeWithContentDescription("Fechar Supremo").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val title = compose.onNodeWithText("🔥 ${RulesetCatalogue.ultimateDefinition(HeroId.RHEN, RulesetCatalogue.defaultRuleset).namePt} (Supremo U)")
            .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("The title must leave a separate accessible close target", title.right <= close.left + 1f)
        compose.onNodeWithText("Medidor completo", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Supremo libera no próximo turno", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Escolher para este turno").assertDoesNotExist()
        capture("ultimate-full-next-turn")
    }

    @Test fun bridgeReaderExplainsFusionAndTransferUsingPublicState() {
        val start = ReferenceScenarios.createBridgeAndPromotionScenario(20261019)
        var combat by mutableStateOf(start)
        val index = start.rhen.hand.indexOfFirst { it.cardType == CardType.BRIDGE }
        compose.setContent { RessonanciaTheme {
            ExpandedCardDetailModal(combat, combat.rhen, combat.publicPartnerStateFor(HeroId.RHEN), combat.planRhen,
                index, {}, {}, {}, {}, {})
        } }
        compose.onNodeWithTag("bridge-consequence").performScrollTo().assertIsDisplayed()
        capture("bridge-fusion-possible")
        compose.runOnIdle { combat = start.updateHero(HeroId.ILSA) { it.copy(hand = emptyList()) } }
        compose.onNodeWithTag("bridge-consequence").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Transferência sem fusão", substring = true).assertExists()
        capture("bridge-transfer-only")
        assertEquals(start.rng, combat.rng)
    }

    @Test fun victoryShowsSavedRewardsAndJournalRemainsReadable() {
        val repo = repository()
        val vm = RessonanciaViewModel(repo)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        playToVictory(vm)
        val earned = vm.uiState.value.victoryProgress
        assertEquals(1, earned.victories)
        assertTrue(VictoryAchievement.VILA_PROTEGIDA.name in earned.unlockedAchievementIds)
        compose.setContent {
            val ui by vm.uiState.collectAsState()
            RessonanciaTheme {
                if (ui.currentScreen == AppScreen.VICTORY_JOURNAL) VictoryJournalScreen(ui.victoryProgress, RulesetCatalogue.defaultRuleset) { vm.navigateTo(AppScreen.HOME) }
                else CombatScreen(ui, vm)
            }
        }
        compose.onNodeWithTag("victory-reward").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("✦ Vila protegida").assertIsDisplayed()
        capture("victory-saved-reward")
        compose.runOnIdle { vm.navigateTo(AppScreen.VICTORY_JOURNAL) }
        compose.onNodeWithTag("achievement:VILA_PROTEGIDA").performScrollTo().assertIsDisplayed()
        capture("journal-earned-and-next-goals")
        compose.onNodeWithText("Bestiário · Kael").performScrollTo().assertIsDisplayed()
        capture("journal-bestiary-locked")
        assertEquals(earned, RessonanciaViewModel(repo).uiState.value.victoryProgress)
    }

    @Test fun naturalRhenRastrosAdventureAwardsOnceBeforePlaybackAndSurvivesNewAdventure() {
        val repo = repository()
        var vm = RessonanciaViewModel(repo)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019)
        vm.selectNarrativeOptionInSoloOrConfirm("rastros")
        for (fight in 0..1) {
            playToVictory(vm)
            val before = vm.uiState.value.victoryProgress
            assertEquals(fight + 1, before.victories)
            vm = RessonanciaViewModel(repo)
            assertEquals(before, vm.uiState.value.victoryProgress)
            vm.confirmVictoryAndContinueAdventure()
            vm.confirmVictoryAndContinueAdventure()
            assertEquals(before, vm.uiState.value.victoryProgress)
            if (fight == 0) {
                vm.selectNarrativeOptionInSoloOrConfirm("opt_fogueira_descansar")
                vm.selectNarrativeOptionInSoloOrConfirm("opt_iniciar_kael")
            }
        }
        val earned = vm.uiState.value.victoryProgress
        assertTrue(earned.kaelBestiaryUnlocked)
        assertTrue(VictoryAchievement.SELO_RASTROS.name in earned.unlockedAchievementIds)
        val folder = File(context.getExternalFilesDir(null), "victory-evidence").apply { mkdirs() }
        File(folder, "natural-rhen-rastros.json").writeText(TelemetryRecorder.exportReportAsJson(vm.uiState.value.playtestReport!!))
        File(folder, "natural-rhen-progress.json").writeText(Json.encodeToString(earned))
        val ending = vm.uiState.value.adventure!!
        var showJournal by mutableStateOf(false)
        compose.setContent { RessonanciaTheme {
            if (showJournal) VictoryJournalScreen(earned, RulesetCatalogue.defaultRuleset) { showJournal = false }
            else AdventureSceneScreen(ending, {}, {}, {}, {}, narrationEnabled = false,
                endingContent = {
                    VictoryRewardSummary(earned, adventure = ending)
                    GameOutlinedButton(onClick = { showJournal = true }) { androidx.compose.material3.Text("Abrir Diário da dupla") }
                })
        } }
        compose.onNodeWithTag("victory-reward").performScrollTo().assertIsDisplayed()
        capture("ending-route-seal")
        compose.onNodeWithText("Abrir Diário da dupla").performScrollTo().performClick()
        compose.onNodeWithText("Registro desbloqueado").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("${RulesetCatalogue.defaultRuleset.kaelMaxHp} de Vida", substring = true).performScrollTo().assertIsDisplayed()
        capture("journal-kael-unlocked")
        vm.startNewAdventure(GameMode.LOCAL_DUO, HeroId.ILSA, 44)
        assertEquals(earned, RessonanciaViewModel(repo).uiState.value.victoryProgress)
    }

    private fun playToVictory(vm: RessonanciaViewModel) {
        var safety = 0
        while (vm.uiState.value.activeCombat!!.phase == CombatPhase.PLANNING && safety++ < 40) {
            val state = vm.uiState.value.activeCombat!!
            val hero = vm.uiState.value.adventure!!.humanHero
            vm.updateActiveHeroPlan { BotPlanner.plan(state, hero).copy(isConfirmed = false) }
            vm.confirmActiveHeroPlan()
            assertNotNull(vm.uiState.value.activeTurnResolutionModal)
            // Reward has already been committed here if this turn won, before playback dismissal.
            if (vm.uiState.value.activeCombat!!.phase == CombatPhase.VICTORY) assertTrue(vm.uiState.value.victoryProgress.victories > 0)
            vm.dismissTurnResolutionModal()
            while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
                val combat = vm.uiState.value.activeCombat!!
                vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
            }
        }
        assertEquals(CombatPhase.VICTORY, vm.uiState.value.activeCombat!!.phase)
    }
}
