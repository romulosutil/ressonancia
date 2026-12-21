package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.prototype.telemetry.AnotherJourneyAnswer
import br.com.ressonancia.prototype.telemetry.ExportPromptTrigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Lote 2, trilha C, em 360x640 dp com fonte 1,0× e 1,5×: a linha curta de cada opção (UX-7), o marco de chegada a um ato (MOB-6) e o
 * pedido de exportação (PR-2). Escrito para rodar num emulador ou aparelho; ainda não rodou em nenhum.
 */
class JourneyLote2ScreensTest {
    @get:Rule val compose = createComposeRule()

    private fun journey(): AdventureState = AdventureEngine.createNewJourney("adv_l2", "sess_l2", 20261019L, GameMode.SOLO_BOT, HeroId.RHEN)

    private fun AdventureState.atAct(index: Int) = copy(journey = journey!!.copy(actIndex = index, phase = JourneyPhase.SCENE))

    @Composable private fun Phone(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) { content() } }
        }
    }

    private val quiet = NarrationHooks(enabled = false, reducedMotion = true)

    @Test fun everyOptionShowsItsEffectLineAtBothFontScales() {
        val adv = journey().atAct(2)
        val scale = mutableFloatStateOf(1f)
        compose.setContent { Phone(scale.floatValue) { JourneySceneScreen(adv, null, {}, {}, {}, narration = quiet) } }
        for (value in listOf(1f, 1.5f)) {
            compose.runOnIdle { scale.floatValue = value }
            for (option in JourneyDirector.visibleOptions(adv)) {
                compose.onNodeWithTag("scene-option-effect:${option.optionId}").performScrollTo().assertIsDisplayed()
                    .assertTextEquals(optionEffectLinePt(adv, option.optionId, null)!!)
            }
        }
    }

    @Test fun milestoneShowsOnArrivalAndContinueClosesIt() {
        val adv = journey().atAct(1)
        compose.setContent { Phone(1.5f) {
            JourneySceneScreen(adv, null, {}, {}, {}, narration = quiet, mapProgress = remember { mutableIntStateOf(0) }, showActMilestone = true)
        } }
        compose.onNodeWithTag("journey-act-milestone").assertIsDisplayed()
        compose.onNodeWithTag("journey-act-milestone-text").assertIsDisplayed()
        compose.onNodeWithTag("journey-act-milestone-stop").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("journey-act-milestone-continue").performScrollTo().performClick()
        compose.onNodeWithTag("journey-act-milestone").assertDoesNotExist()
        compose.onNodeWithTag("journey-scene").assertIsDisplayed()
    }

    @Test fun stopHereGoesHome() {
        var home = 0
        val adv = journey().atAct(1)
        compose.setContent { Phone(1f) {
            JourneySceneScreen(adv, null, {}, {}, { home++ }, narration = quiet, mapProgress = remember { mutableIntStateOf(0) }, showActMilestone = true)
        } }
        compose.onNodeWithTag("journey-act-milestone-stop").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, home) }
    }

    @Test fun reopenedActShowsNoMilestone() {
        val adv = journey().atAct(1)
        compose.setContent { Phone(1f) {
            // The map already shows this act (journey reopened from home): no arrival.
            JourneySceneScreen(adv, null, {}, {}, {}, narration = quiet, mapProgress = remember { mutableIntStateOf(1) }, showActMilestone = true)
        } }
        compose.onNodeWithTag("journey-act-milestone").assertDoesNotExist()
    }

    @Test fun exportRequestFitsAndReturnsTheAnswers() {
        var answered: Triple<AnotherJourneyAnswer?, String, String>? = null
        var notNow = false
        compose.setContent { Phone(1.5f) {
            ExportFeedbackDialog(ExportPromptTrigger.FIRST_JOURNEY, onNotNow = { notNow = true }, onSubmit = { a, d, m -> answered = Triple(a, d, m) })
        } }
        compose.onNodeWithTag("export-feedback-prompt").assertIsDisplayed()
        compose.onNodeWithTag("export-feedback-another:SIM").performScrollTo().performClick()
        compose.onNodeWithTag("export-feedback-decided").performScrollTo().performTextInput("Quem segurava o lobo")
        compose.onNodeWithTag("export-feedback-missing").performScrollTo().performTextInput("Mais tempo juntos")
        compose.onNodeWithTag("export-feedback-not-now").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("export-feedback-submit").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(Triple(AnotherJourneyAnswer.SIM, "Quem segurava o lobo", "Mais tempo juntos"), answered)
            assertFalse(notNow)
        }
    }

    @Test fun exportRequestNotNowIsOneTap() {
        var notNow = false
        compose.setContent { Phone(1f) { ExportFeedbackDialog(ExportPromptTrigger.D7, onNotNow = { notNow = true }, onSubmit = { _, _, _ -> }) } }
        compose.onNodeWithTag("export-feedback-not-now").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(notNow) }
    }

    /** R-6: Back closes the request as "Agora não", so a test (or a tester) is never stuck behind it. */
    @Test fun exportRequestBackCountsAsNotNow() {
        var notNow = 0
        var answered = false
        compose.setContent { Phone(1f) { ExportFeedbackDialog(ExportPromptTrigger.D7, onNotNow = { notNow++ }, onSubmit = { _, _, _ -> answered = true }) } }
        compose.onNodeWithTag("export-feedback-prompt").assertIsDisplayed()
        Espresso.pressBack()
        compose.runOnIdle {
            assertEquals(1, notNow)
            assertFalse(answered)
        }
    }
}
