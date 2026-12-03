package br.com.ressonancia.prototype.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.prototype.RessonanciaAppRoot
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * 0.2.5 / 0.3.0: the "Regras de teste (T.3)" option now lives in Mais › Para sessões de teste (solo and local pair). Off by
 * default; on, the adventure is the 5.0-T.3-cand4 and a discreet "Regras de teste" label stays visible. Written to run on an
 * emulator or device.
 */
class PlaytestRulesetTest {
    @get:Rule val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun storage() = File(context.cacheDir, "playtest-${System.nanoTime()}").apply { mkdirs() }

    /** The real app root over a real ViewModel: Início › Mais (switch) › Início › Nova jornada › Entrar. */
    private fun setContent(vm: RessonanciaViewModel) {
        vm.setNarrationEnabled(false)
        vm.setMusicAmbienceEnabled(false)
        vm.setSoundEffectsEnabled(false)
        val dir = storage()
        compose.setContent { RessonanciaTheme { RessonanciaAppRoot(vm, dir) } }
        compose.waitForIdle()
    }

    private fun dismissPrologueIfShown() {
        compose.waitForIdle()
        if (compose.onAllNodesWithTag("prologue-skip").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("prologue-skip").performClick()
            compose.waitForIdle()
        }
    }

    private fun vm(seedGenerator: () -> Long = ::defaultRandomSeed) =
        RessonanciaViewModel(SaveRepository(storage()), seedGenerator = seedGenerator)

    private fun openMore() { compose.onNodeWithTag("home-more").performClick(); compose.onNodeWithTag("more-screen").assertIsDisplayed() }
    private fun backToHomeAndOpenSetup() {
        compose.onNodeWithTag("more-back").performClick()
        compose.onNodeWithTag("home-new-journey").performClick()
        compose.onNodeWithTag("mode-setup-screen").assertIsDisplayed()
    }

    @Test fun theOptionExistsInMoreIsOffByDefaultAndIsAnAccessibleSwitch() {
        setContent(vm())
        openMore()
        val toggle = compose.onNodeWithTag(PlaytestRules.TOGGLE_TAG).performScrollTo()
        toggle.assertIsDisplayed().assertIsOff().assertHasClickAction()
        toggle.assertTextContains("Regras de teste (T.3)", substring = true)
        compose.onNodeWithText("Para sessões de teste", substring = true).performScrollTo().assertIsDisplayed()
        assertEquals(ToggleableState.Off, toggle.fetchSemanticsNode().config[SemanticsProperties.ToggleableState])
        assertTrue("touch target >= 48dp", toggle.getBoundsInRoot().height >= 48.dp)
        toggle.performClick().assertIsOn()
        toggle.performClick().assertIsOff()
    }

    @Test fun theSwitchIsGoneFromTheNewJourneyScreen() {
        setContent(vm())
        compose.onNodeWithTag("home-new-journey").performClick()
        compose.onNodeWithTag(PlaytestRules.TOGGLE_TAG).assertDoesNotExist()
    }

    @Test fun offStartsSoloWithoutTheLabel() {
        setContent(vm())
        compose.onNodeWithTag("home-new-journey").performClick()
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        dismissPrologueIfShown()
        compose.onNodeWithTag("narrated-scene").assertIsDisplayed()
        compose.onNodeWithTag(PlaytestRules.BADGE_TAG).assertDoesNotExist()
    }

    @Test fun onStartsSoloWithTheLabelAndTheCandidateAdventure() {
        val vm = vm()
        setContent(vm)
        openMore()
        compose.onNodeWithTag(PlaytestRules.TOGGLE_TAG).performScrollTo().performClick().assertIsOn()
        backToHomeAndOpenSetup()
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        compose.onNodeWithTag("narrated-scene").assertIsDisplayed()
        compose.onNodeWithTag(PlaytestRules.BADGE_TAG).assertIsDisplayed()
        compose.onNodeWithText("Regras de teste", substring = true).assertIsDisplayed()
        assertEquals("5.0-T.3-cand4", vm.uiState.value.adventure!!.rulesetVersion)
        assertEquals(GameMode.SOLO_BOT, vm.uiState.value.adventure!!.mode)
    }

    @Test fun onStartsLocalDuoWithTheLabelToo() {
        val vm = vm()
        setContent(vm)
        openMore()
        compose.onNodeWithTag(PlaytestRules.TOGGLE_TAG).performScrollTo().performClick().assertIsOn()
        backToHomeAndOpenSetup()
        compose.onNodeWithText("Dupla no mesmo aparelho").performClick()
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        // Local duo opens with the pass-device screen for the first voter; the adventure itself already is the candidate.
        assertEquals(GameMode.LOCAL_DUO, vm.uiState.value.adventure!!.mode)
        assertEquals("5.0-T.3-cand4", vm.uiState.value.adventure!!.rulesetVersion)
    }

    @Test fun theTestSeedFromMoreIsUsedByTheNextNewJourney() {
        val vm = vm()
        setContent(vm)
        openMore()
        compose.onNodeWithTag("more-seed").performScrollTo().performTextClearance()
        compose.onNodeWithTag("more-seed").performTextInput("424242")
        backToHomeAndOpenSetup()
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        assertEquals(424242L, vm.uiState.value.adventure!!.seed)
    }

    @Test fun emptyTestSeedInMoreGeneratesFreshSeedPerNewJourney() {
        val seeds = ArrayDeque(listOf(111111L, 222222L))
        val vm = vm { seeds.removeFirst() }
        setContent(vm)

        compose.onNodeWithTag("home-new-journey").performClick()
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        dismissPrologueIfShown()
        assertEquals(111111L, vm.uiState.value.adventure!!.seed)

        compose.onNodeWithText("Início").performClick()
        compose.onNodeWithTag("home-new-journey").performClick()
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        compose.onNodeWithTag("replace-save-confirm").performClick()
        dismissPrologueIfShown()
        assertEquals(222222L, vm.uiState.value.adventure!!.seed)
    }
}
