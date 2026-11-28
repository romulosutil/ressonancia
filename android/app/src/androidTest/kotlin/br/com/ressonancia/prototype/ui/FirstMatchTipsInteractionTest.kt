package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class FirstMatchTipsInteractionTest {
    @get:Rule val compose = createComposeRule()
    private fun directory() = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
        "tips-${System.nanoTime()}").apply { mkdirs() }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val out = File(instrumentation.targetContext.getExternalFilesDir(null), "tips-evidence").apply { mkdirs() }
        try { File(out, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun readReturnAcknowledgeAndDismissKeepTheNaturalCombatUnchanged() {
        val storage = directory()
        val vm = RessonanciaViewModel(SaveRepository(storage))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        val before = vm.uiState.value.activeCombat!!
        compose.onNodeWithTag("first-match-tip").assertIsDisplayed()
        compose.onNodeWithTag("first-match-tip-dialog").assertDoesNotExist()
        capture("intentions-tip")
        val firstCard = before.rhen.hand.first()
        compose.onNodeWithTag("hand-card:${firstCard.primaryPhysicalId}")
            .performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithContentDescription("Ler carta e opções").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cancelar seleção").performClick()
        compose.onNodeWithTag("first-match-tip-dialog").assertDoesNotExist()
        assertEquals(before, vm.uiState.value.activeCombat)
        assertTrue(vm.uiState.value.firstMatchTips.acknowledged.isEmpty())
        compose.onNodeWithTag("acknowledge-tip").performClick()
        compose.onNodeWithContentDescription("Carta, depois alvo").assertIsDisplayed()
        assertTrue("RHEN:intentions" in vm.uiState.value.firstMatchTips.acknowledged)
        capture("combat-with-tip")
        compose.onNodeWithContentDescription("Opções das dicas").performClick()
        compose.onNodeWithTag("dismiss-all-tips").performClick()
        compose.onNodeWithTag("first-match-tip").assertDoesNotExist()
        compose.onNodeWithText("Eco-Lobo 1").assertIsDisplayed()
        compose.onNodeWithText("Eco-Lobo 2").assertIsDisplayed()
        assertEquals(before, vm.uiState.value.activeCombat)
        assertTrue(RessonanciaViewModel(SaveRepository(storage)).uiState.value.firstMatchTips.dismissed)
        val card = before.rhen.hand.first()
        compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithContentDescription("Ler carta e opções").performClick()
        compose.onNodeWithText("1 AÇÃO · VALORES BASE").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Atacar Eco-Lobo 1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Atacar Eco-Lobo 2").performScrollTo().assertIsDisplayed()
        capture("reader-with-rules-panel")
        val rules = RulesetCatalogue.configFor(before)
        val flavor = RulesetCatalogue.cardDefinition(card.abilityId, rules).flavorTextPt
        compose.onNodeWithText(flavor).assertDoesNotExist()
        compose.onNodeWithText("Detalhes da carta").performScrollTo().performClick()
        compose.onNodeWithText(flavor).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Detalhes da carta").performScrollTo().performClick()
        compose.onNodeWithText(flavor).assertDoesNotExist()
        assertEquals(before, vm.uiState.value.activeCombat)
    }

    @Test fun duoHandoffProtectsTipsAndEachHeroGetsTheirOwnFirstPrompt() {
        val vm = RessonanciaViewModel(SaveRepository(directory()))
        vm.startNewAdventure(GameMode.LOCAL_DUO, HeroId.RHEN, 20261019L)
        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        compose.onNodeWithText("Passe o aparelho").assertIsDisplayed()
        compose.onNodeWithTag("first-match-tip").assertDoesNotExist()
        val planner = vm.uiState.value.activeHumanPlannerHero()
        compose.onNodeWithText("Sou ${planner.displayName} · Minha vez").performClick()
        compose.onNodeWithTag("acknowledge-tip").performClick()
        assertTrue("${planner.name}:intentions" in vm.uiState.value.firstMatchTips.acknowledged)
        compose.runOnIdle { vm.confirmActiveHeroPlan() }
        compose.onNodeWithText("Passe o aparelho").assertIsDisplayed()
        compose.onNodeWithTag("first-match-tip").assertDoesNotExist()
        compose.onNodeWithText("Sou ${planner.partner().displayName} · Minha vez").performClick()
        compose.onNodeWithText("Leia a intenção", substring = true).assertIsDisplayed()
        capture("duo-second-planner-tip")
    }

    @Test fun storyTipShowsConsequencesWithoutVotingOrAdvancingScene() {
        val vm = RessonanciaViewModel(SaveRepository(directory()))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.ILSA, 20261019L)
        val before = vm.uiState.value.adventure!!
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { AdventureSceneScreen(state.adventure!!,
                onSelectOption = vm::selectNarrativeOptionInSoloOrConfirm,
                onUnlockDuoVotePass = vm::unlockDuoNarrativeVotePassScreen,
                onStartNewAdventureFromEnding = {}, onReturnHome = {}, narrationEnabled = false,
                tipContent = { FirstMatchTipPrompt(nextAdventureTip(state), vm::acknowledgeFirstMatchTip, vm::dismissFirstMatchTips) }) }
        }
        compose.onNodeWithTag("first-match-tip").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Sua escolha muda o encontro").assertIsDisplayed()
        compose.onNodeWithTag("first-match-tip-dialog").assertDoesNotExist()
        capture("route-tip")
        compose.onNodeWithTag("acknowledge-tip").performClick()
        assertEquals(before, vm.uiState.value.adventure)
        compose.onNodeWithTag("first-match-tip").assertDoesNotExist()
    }
}
