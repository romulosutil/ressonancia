package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.AppLinks
import br.com.ressonancia.prototype.BuildConfig
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Jornada 0.3.0 §5: HOME, MODE_SETUP and MORE fit a 360x640 dp portrait at 100% font without scrolling; the scroll stays only
 * as a fallback for large fonts, where the primary action must still be visible. Written to run on an emulator or device.
 */
class PreCombatScreensFitTest {
    @get:Rule val compose = createComposeRule()

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "fit-${System.nanoTime()}").apply { mkdirs() }))

    @Composable private fun Phone(fontScale: Float, widthDp: Int = 360, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            RessonanciaTheme { Box(Modifier.size(widthDp.dp, 640.dp)) { content() } }
        }
    }

    private fun assertNeedsNoScroll(tag: String) {
        val range = compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertEquals("$tag must not need scrolling at 100% font", 0f, range.maxValue(), .5f)
    }

    @Test fun homeWithSaveCollectionAndDiamondsFitsWithoutScrolling() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1f) {
            HomeScreen(state, {}, {}, {}, {}, onOpenCollection = {}, diamonds = 120) } }
        assertNeedsNoScroll("home-scroll")
        for (tag in listOf("home-continue", "home-new-journey", "home-journal", "home-collection", "home-more", "home-diamonds"))
            compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    @Test fun homeWithoutSaveFitsWithoutScrolling() {
        val vm = vm()
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1f) { HomeScreen(state, {}, {}, {}, {}) } }
        assertNeedsNoScroll("home-scroll")
        compose.onNodeWithTag("home-new-journey").assertIsDisplayed()
        compose.onNodeWithTag("home-collection").assertDoesNotExist()
        compose.onNodeWithTag("home-diamonds").assertDoesNotExist()
    }

    @Test fun homeKeepsThePrimaryActionVisibleAtLargeFont() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.ILSA, 20261019L)
        compose.setContent { val state by vm.uiState.collectAsState(); Phone(1.3f) { HomeScreen(state, {}, {}, {}, {}) } }
        compose.onNodeWithTag("home-continue").assertIsDisplayed()
    }

    @Test fun newJourneyCanBeOpenedBeforeTheEntranceFinishes() {
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent { Phone(1f) { HomeScreen(RessonanciaUiState(), {}, { clicks++ }, {}) } }
        compose.mainClock.advanceTimeBy(250)
        compose.onNodeWithTag("home-new-journey").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun compactHomeWithReducedMotionKeepsTitleAndActionsReachableAtLargeFont() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.ILSA, 20261019L)
        compose.setContent {
            val state by vm.uiState.collectAsState()
            Phone(fontScale = 1.5f, widthDp = 320) {
                val unlocked = state.collection.copy(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey))
                HomeScreen(state.copy(reducedMotionEnabled = true, collection = unlocked), {}, {}, {},
                    onOpenCollection = {}, diamonds = 120, onVolteriaClick = {})
            }
        }
        compose.onNodeWithTag("home-intro-title").assertIsDisplayed().assertTextEquals("RESSONÂNCIA")
        compose.onNodeWithTag("home-continue").assertIsDisplayed()
        for (tag in listOf("home-new-journey", "home-volteria", "home-journal", "home-collection", "home-more")) {
            compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertHasClickAction()
        }
    }

    @Test fun newJourneySoloFitsWithoutScrollingAndKeepsTheStartButtonPinned() {
        compose.setContent { Phone(1f) { ModeAndHeroSetupScreen({ _, _, _ -> }, {}) } }
        assertNeedsNoScroll("mode-setup-scroll")
        compose.onNodeWithTag("hero-choice:RHEN").assertIsDisplayed()
        compose.onNodeWithTag("hero-choice:ILSA").assertIsDisplayed()
        compose.onNodeWithTag("setup-start").assertIsDisplayed()
    }

    @Test fun newJourneyDuoFitsWithoutScrolling() {
        compose.setContent { Phone(1f) { ModeAndHeroSetupScreen({ _, _, _ -> }, {}) } }
        compose.onNodeWithTag("mode-choice:${GameMode.LOCAL_DUO.name}").performClick()
        assertNeedsNoScroll("mode-setup-scroll")
        compose.onNodeWithTag("setup-start").assertIsDisplayed()
    }

    @Test fun newJourneyKeepsTheStartButtonVisibleAtLargeFont() {
        compose.setContent { Phone(1.6f) { ModeAndHeroSetupScreen({ _, _, _ -> }, {}) } }
        compose.onNodeWithTag("setup-start").assertIsDisplayed()
    }

    @Test fun moreFitsWithoutScrolling() {
        compose.setContent { Phone(1f) { MoreScreen(false, {}, {}, {}, {}, {}, showRemoteMultiplayer = true, showDebugTools = true) } }
        assertNeedsNoScroll("more-scroll")
        for (tag in listOf("more-about-privacy", "more-guide", "more-training", "more-report", "home-remote", PlaytestRules.TOGGLE_TAG, PlaytestRules.J4_TOGGLE_TAG, PlaytestRules.J4_LOAN_TOGGLE_TAG, "more-seed"))
            compose.onNodeWithTag(tag).assertIsDisplayed()
        compose.onNodeWithTag("more-about-privacy-card").assertDoesNotExist()
    }

    @Test fun moreInReleaseHidesRemoteAndDebugToolsAndKeepsFeedbackExportWithoutScrolling() {
        compose.setContent { Phone(1f) { MoreScreen(false, {}, {}, {}, {}, {}, showRemoteMultiplayer = false, showDebugTools = false) } }
        assertNeedsNoScroll("more-scroll")
        for (tag in listOf("more-about-privacy", "more-guide", "more-training", "more-report", "more-about-privacy-card"))
            compose.onNodeWithTag(tag).assertIsDisplayed()
        for (hidden in listOf("home-remote", PlaytestRules.TOGGLE_TAG, PlaytestRules.J4_TOGGLE_TAG, PlaytestRules.J4_LOAN_TOGGLE_TAG, "more-seed"))
            compose.onNodeWithTag(hidden).assertDoesNotExist()
    }

    @Test fun privacyLinkAtLargeFont() = privacyDialog(1.5f)

    @Test fun moreOpensAndClosesAboutPrivacyModalWithVersionAndOfflinePolicy() = privacyDialog(1f)

    private fun privacyDialog(scale: Float) {
        compose.setContent { Phone(scale) { MoreScreen(false, {}, {}, {}, {}, {}, showRemoteMultiplayer = false, showDebugTools = false) } }
        compose.onNodeWithTag("more-about-privacy").performClick()
        compose.onNodeWithTag("about-privacy-dialog").assertIsDisplayed()
        compose.onNodeWithText("Ressonância · v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        compose.onNodeWithText("jogo offline", substring = true, ignoreCase = true).assertIsDisplayed()
        // A Play exige o link da política também dentro do app.
        compose.onNodeWithTag("about-privacy-policy-url").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(AppLinks.PRIVACY_POLICY_URL, substring = true).assertExists()
        val linkNode = compose.onNodeWithTag("about-privacy-policy-link").assertIsDisplayed().assertHasClickAction()
        if (scale == 1.5f) captureJourneyScreen("privacidade")
        val dialogBounds = compose.onNodeWithTag("about-privacy-dialog").fetchSemanticsNode().boundsInRoot
        val linkBounds = linkNode.fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Botão da política não pode ser cortado na base ($linkBounds vs $dialogBounds)",
            linkBounds.bottom + 6f <= dialogBounds.bottom &&
                kotlin.math.abs(linkBounds.height - linkNode.fetchSemanticsNode().size.height) <= 1f
        )
        compose.onNodeWithTag("about-privacy-close").performClick()
        compose.onNodeWithTag("about-privacy-dialog").assertDoesNotExist()
    }
}
