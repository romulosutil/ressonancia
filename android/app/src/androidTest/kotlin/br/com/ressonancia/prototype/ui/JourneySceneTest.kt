package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPerkId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.JourneyChoiceRecord
import br.com.ressonancia.core.model.LevelUpRecord
import br.com.ressonancia.core.model.PlaybackSoundCue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * 0.3.0 journey scene at 360x640 dp: act header and map, the consequence before the confirmation, the level-up banner and the
 * blessing cards (0.5.0: drawn emblem, lore and the "Só em cooperação" badge). Written to run on an emulator or device.
 */
class JourneySceneTest {
    @get:Rule val compose = createComposeRule()

    private fun journey(mode: GameMode = GameMode.SOLO_BOT): AdventureState =
        AdventureEngine.createNewJourney("adv_ui", "sess_ui", 20261019L, mode, HeroId.RHEN)

    @Composable private fun Phone(content: @Composable () -> Unit) = RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) { content() } }

    @Test fun theActSceneShowsHeaderMapAndTheConsequenceBeforeConfirming() {
        val picked = mutableListOf<String>()
        val adventure = journey()
        compose.setContent { Phone { JourneySceneScreen(adventure, null, { picked += it }, {}, {}) } }
        compose.onNodeWithTag("narrated-scene").assertIsDisplayed()
        compose.onNodeWithTag("journey-act-header").assertTextContains("Ato 1 de 5 · Nível 1")
        compose.onNodeWithTag("journey-map").assertIsDisplayed()
        compose.onNodeWithTag("journey-narration").assertDoesNotExist()
        compose.onNodeWithTag("journey-story-toggle").performClick()
        compose.onNodeWithTag("journey-narration").assertIsDisplayed()
        compose.onNodeWithTag("journey-story-toggle").performClick()
        compose.onNodeWithTag("journey-narration").assertDoesNotExist()
        compose.onNodeWithTag("journey-confirm:opt_j1_vila").assertDoesNotExist()
        compose.onNodeWithTag("scene-option:opt_j1_vila").performClick()
        compose.onNodeWithText("O que muda:", substring = true).assertIsDisplayed()
        assertEquals(emptyList<String>(), picked)
        compose.onNodeWithTag("journey-confirm:opt_j1_vila").performClick()
        assertEquals(listOf("opt_j1_vila"), picked)
    }

    @Test fun theBlessingStepShowsTheLevelUpBannerAndMarksPairBlessings() {
        val base = journey()
        val adventure = base.copy(journey = base.journey!!.copy(
            actIndex = 0, level = 2, phase = JourneyPhase.PERK_PICK,
            pendingPerkOffer = listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DUPLA_GELO_E_BRASA, JourneyPerkId.VIDA_MAXIMA),
            lastLevelUp = LevelUpRecord(2, 10, 8)
        ))
        compose.setContent { Phone { JourneySceneScreen(adventure, "+5 ◆ por descoberta nova", {}, {}, {}) } }
        compose.onNodeWithTag("level-up-banner").assertTextContains("Nível 2 · Rhen +10 Vida máx., Ilsa +8", substring = true)
        compose.onNodeWithTag("journey-notice").assertTextContains("+5 ◆", substring = true)
        compose.onNodeWithTag("scene-option:perk_dupla_gelo_e_brasa").assertIsDisplayed()
        // The card is clickable (descendants merged for TalkBack), so the badge only exists in the unmerged tree.
        compose.onNodeWithTag("scene-option-badge:perk_dupla_gelo_e_brasa", useUnmergedTree = true).assertTextContains("Só em cooperação")
        compose.onNodeWithTag("perk-emblem:perk_brasa_rancorosa", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Toda ferida vira carvão", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test fun livingMapOpensWithRouteAndBlessingsAtLargeFont() {
        val base = journey()
        val adventure = base.copy(journey = base.journey!!.copy(
            actIndex = 1, level = 2, choices = listOf(JourneyChoiceRecord(0, "opt_j1_vila")),
            perks = listOf(JourneyPerkId.DANO_RHEN)
        ))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                Phone { JourneySceneScreen(adventure, null, {}, {}, {}, narration = NarrationHooks(reducedMotion = true)) }
            }
        }
        compose.onNodeWithTag("journey-map").assertIsDisplayed()
        compose.onNodeWithTag("scene-option:opt_j2_caravana").assertIsDisplayed()
        compose.onNodeWithContentDescription("Ato 1, Taverna do Elo, concluído", useUnmergedTree = true).assertExists()
        capture("solvarra-minimapa")
        compose.onNodeWithTag("journey-map").performClick()
        compose.onNodeWithTag("journey-map-expanded").assertIsDisplayed()
        compose.onNodeWithText("1 de 5 atos concluídos").assertIsDisplayed()
        compose.onNodeWithText("Bênçãos", useUnmergedTree = true).assertExists()
        capture("solvarra-mapa-expandido")
        compose.onNodeWithText("Fechar").performClick()
        compose.onNodeWithTag("journey-map-expanded").assertDoesNotExist()
    }

    @Test fun volteriaTraversalCanBeSkippedAndReducedMotionFinishesImmediately() {
        val base = AdventureEngine.createNewJourney(
            "adv_volteria_ui", "sess_ui", 42L, GameMode.SOLO_BOT, definition = JourneyCatalogue.volteria
        )
        var adventure by mutableStateOf(base)
        var reduced by mutableStateOf(false)
        val progress = mutableIntStateOf(0)
        val cues = mutableListOf<PlaybackSoundCue>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            RessonanciaTheme(VolteriaVisualTheme) {
                Box(Modifier.size(360.dp, 640.dp)) {
                    JourneySceneScreen(adventure, null, {}, {}, {}, narration = NarrationHooks(reducedMotion = reduced),
                        mapProgress = progress, onPlaySoundCue = { cues.add(it) })
                }
            }
        }
        compose.runOnIdle { adventure = base.copy(journey = base.journey!!.copy(actIndex = 1, level = 2)) }
        compose.mainClock.advanceTimeByFrame()
        val record = InstrumentationRegistry.getArguments().getString("visualCapture") == "true"
        repeat(18) {
            compose.mainClock.advanceTimeByFrame()
            if (record) Thread.sleep(16)
        }
        compose.onNodeWithTag("journey-map-travel").assertIsDisplayed()
        capture("volteria-travessia")
        compose.onNodeWithTag("journey-map-travel").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("journey-map-travel").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, progress.intValue)
            assertEquals(listOf(PlaybackSoundCue.DRAW), cues)
            reduced = true
            adventure = base.copy(journey = base.journey!!.copy(actIndex = 2, level = 3))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("journey-map-travel").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(2, progress.intValue)
            assertEquals(listOf(PlaybackSoundCue.DRAW), cues)
        }
        capture("volteria-minimapa")
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("visualCapture") != "true") return
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val output = File(context.getExternalFilesDir(null), "visual-map").apply { mkdirs() }
        compose.waitForIdle()
        // The native dialog window can still be appearing after Compose has laid out its content.
        Thread.sleep(350)
        val screenshot = deviceScreenshot()
        File(output, "$name.png").outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Thread.sleep(700)
    }
}
