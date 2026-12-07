package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.PostFightLoanOffer
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import android.graphics.Bitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toPixelMap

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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
        compose.onNodeWithTag("journey-story-toggle").assertDoesNotExist()
        compose.onNodeWithTag("journey-narration").assertIsDisplayed()
        compose.onNodeWithTag("journey-confirm:opt_j1_vila").assertDoesNotExist()
        compose.onNodeWithTag("scene-option:opt_j1_vila").performScrollTo().performClick()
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
        val picked = mutableListOf<String>()
        compose.setContent { Phone { JourneySceneScreen(adventure, "+5 ◆ por descoberta nova", { picked += it }, {}, {}) } }
        compose.onNodeWithTag("level-up-banner").assertTextContains("Nível 2 · Rhen +10 Vida máx., Ilsa +8", substring = true)
        compose.onNodeWithTag("journey-notice").assertTextContains("+5 ◆", substring = true)
        compose.onNodeWithTag("scene-option:perk_dupla_gelo_e_brasa").assertIsDisplayed()
        // The card is clickable, so the badge only exists in the unmerged tree.
        compose.onNodeWithTag("scene-option-badge:perk_dupla_gelo_e_brasa", useUnmergedTree = true).assertTextContains("Só em cooperação")
        compose.onNodeWithTag("perk-emblem:perk_brasa_rancorosa", useUnmergedTree = true).assertExists()
        // Lore stays hidden on demand so the 3 cards read cleanly.
        compose.onNodeWithTag("perk-reward-lore").assertDoesNotExist()
        compose.onNodeWithTag("scene-option:perk_dano_rhen").performClick()
        compose.onNodeWithTag("perk-reward-rule").assertIsDisplayed()
        compose.onNodeWithTag("perk-reward-details-toggle").performClick()
        compose.onNodeWithTag("perk-reward-lore").assertIsDisplayed()
        compose.onNodeWithText("Toda ferida vira carvão", substring = true).assertIsDisplayed()
        assertEquals(emptyList<String>(), picked)
        compose.onNodeWithTag("journey-confirm:perk_dano_rhen").performClick()
        compose.waitForIdle()
        assertEquals(listOf("perk_dano_rhen"), picked)
    }

    @Test fun blessingRevealSealCanBeSkippedAndReducedMotionSkipsOpening() {
        val base = journey()
        val adventure = base.copy(journey = base.journey!!.copy(
            actIndex = 0, level = 2, phase = JourneyPhase.PERK_PICK,
            pendingPerkOffer = listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_ILSA, JourneyPerkId.DANO_DUPLA),
            lastLevelUp = LevelUpRecord(2, 10, 8)
        ))
        var reduced by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Phone {
                PerkRewardScreen(
                    adventure = adventure,
                    notice = null,
                    onSelectOption = {},
                    onUnlockDuoVotePass = {},
                    onReturnHome = {},
                    narration = NarrationHooks(reducedMotion = reduced)
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        repeat(8) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("perk-reward-seal", useUnmergedTree = true).assertIsDisplayed()
        capture("bencao-antes-abertura")

        // Tap anywhere in the reveal overlay to skip immediately to all 3 cards.
        compose.onNodeWithTag("perk-reward-skip-hint", useUnmergedTree = true).performClick()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("perk-reward-seal", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("scene-option:perk_dano_rhen").assertIsDisplayed()
        compose.onNodeWithTag("scene-option:perk_dano_ilsa").assertIsDisplayed()
        compose.onNodeWithTag("scene-option:perk_dano_dupla").assertIsDisplayed()
        capture("bencao-3-cartas")

        compose.onNodeWithTag("scene-option:perk_dano_dupla").performClick()
        compose.mainClock.advanceTimeBy(300)
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("perk-reward-details-toggle").performClick()
        compose.mainClock.advanceTimeBy(300)
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        capture("bencao-selecionada")

        // Switching to reducedMotion opens immediately without the seal.
        compose.runOnIdle { reduced = true }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("perk-reward-seal", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun blessingRewardFitsAtLargeFont() {
        val base = journey()
        val adventure = base.copy(journey = base.journey!!.copy(
            actIndex = 0, level = 2, phase = JourneyPhase.PERK_PICK,
            pendingPerkOffer = listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DUPLA_GELO_E_BRASA, JourneyPerkId.VIDA_MAXIMA),
            lastLevelUp = LevelUpRecord(2, 10, 8)
        ))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                Phone {
                    PerkRewardScreen(
                        adventure = adventure,
                        notice = null,
                        onSelectOption = {},
                        onUnlockDuoVotePass = {},
                        onReturnHome = {},
                        narration = NarrationHooks(reducedMotion = true)
                    )
                }
            }
        }
        compose.onNodeWithTag("scene-option:perk_dano_rhen").assertIsDisplayed()
        compose.onNodeWithTag("scene-option:perk_dupla_gelo_e_brasa").assertIsDisplayed()
        compose.onNodeWithTag("scene-option:perk_vida_maxima").assertIsDisplayed()
        capture("bencao-fonte-15")
    }

    @Test fun duoPassDeviceBeforeBlessingVote() {
        val duoBase = journey(GameMode.LOCAL_DUO)
        val duoAdv = duoBase.copy(
            duoVoteState = duoBase.duoVoteState.copy(awaitingPassDeviceForVote = true),
            journey = duoBase.journey!!.copy(
                actIndex = 0, level = 2, phase = JourneyPhase.PERK_PICK,
                pendingPerkOffer = listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_ILSA, JourneyPerkId.VIDA_MAXIMA)
            )
        )
        var unlocked = false
        compose.setContent {
            Phone {
                PerkRewardScreen(
                    adventure = duoAdv,
                    notice = null,
                    onSelectOption = {},
                    onUnlockDuoVotePass = { unlocked = true },
                    onReturnHome = {},
                    narration = NarrationHooks(reducedMotion = true)
                )
            }
        }
        compose.onNodeWithText("Passe o aparelho").assertIsDisplayed()
        compose.onNodeWithText("Minha vez", substring = true).performClick()
        assertEquals(true, unlocked)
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
        compose.onNodeWithTag("scene-option:opt_j2_caravana").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Ato 1, Taverna do Elo, concluído", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("journey-map").performClick()
        compose.onNodeWithTag("journey-map-expanded").assertIsDisplayed()
        compose.onNodeWithText("1 de 5 atos concluídos").assertIsDisplayed()
        compose.onNodeWithText("Bênçãos", useUnmergedTree = true).assertExists()
        capture("solvarra-mapa-expandido")
        compose.onNodeWithText("Fechar").performClick()
        compose.onNodeWithTag("journey-map-expanded").assertDoesNotExist()
        capture("solvarra-minimapa")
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

    @Test fun postFightLoanSwitchesTheChosenTechniqueBeforeConfirmation() {
        val base = AdventureEngine.createNewJourney("loan", "loan-test", 42L, GameMode.SOLO_BOT,
            definition = JourneyCatalogue.volteria)
        val cards = CollectionCatalogue.collectibleAbilities(HeroId.RHEN)
            .filter { RulesetCatalogue.cardDefinitionOrNull(it)?.eraId ==
                EraCatalogue.FUTURO_VOLTERIA }.take(2)
        assertEquals(2, cards.size)
        val adventure = base.copy(journey = base.journey!!.copy(phase = JourneyPhase.POST_FIGHT_LOAN_PICK,
            pendingPostFightLoans = listOf(PostFightLoanOffer(HeroId.RHEN, cards))))
        val confirmed = mutableListOf<CardAbilityId>()
        compose.setContent {
            RessonanciaTheme(VolteriaVisualTheme) {
                Box(Modifier.size(360.dp, 640.dp)) {
                    JourneyPostFightLoanScreen(adventure, null, { confirmed += it }, {}, reducedMotion = true)
                }
            }
        }
        compose.onNodeWithTag("post-fight-loan-prompt").assertTextContains("1 das 2", substring = true)
        for (card in cards) compose.onNodeWithTag("post-fight-loan-card:${card.name}").performClick()
        compose.onNodeWithTag("post-fight-loan-confirm:${cards.first().name}").assertDoesNotExist()
        compose.onNodeWithTag("post-fight-loan-tradeoff:${cards.last().name}").assertDoesNotExist()
        compose.onNodeWithTag("post-fight-loan-details-toggle").performClick()
        compose.onNodeWithTag("post-fight-loan-tradeoff:${cards.last().name}").assertIsDisplayed()
        capture("emprestimo-pos-luta")
        assertEquals(emptyList<CardAbilityId>(), confirmed)
        compose.onNodeWithTag("post-fight-loan-confirm:${cards.last().name}").performClick()
        assertEquals(listOf(cards.last()), confirmed)
    }

    @Test fun fogFallsOffOnTheSoftwareCanvas() {
        val image = androidx.compose.ui.graphics.ImageBitmap(96, 96)
        val fog = JourneyFog(31f, androidx.compose.ui.graphics.Color.Cyan)
        androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(Density(1f),
            androidx.compose.ui.unit.LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image),
            androidx.compose.ui.geometry.Size(96f, 96f)) {
            translate(48f, 48f) { fog.draw(this, .25f, 1f) }
        }
        val pixels = image.toPixelMap()
        org.junit.Assert.assertTrue(pixels[48, 48].alpha > .2f)
        assertEquals(0f, pixels[0, 0].alpha, 0f)
    }

    @Test fun volteriaMapListsFutureActsAtLargeFont() {
        val adventure = AdventureEngine.createNewJourney("map", "map-test", 42L, GameMode.SOLO_BOT,
            definition = JourneyCatalogue.volteria)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                RessonanciaTheme(VolteriaVisualTheme) { JourneyMapDialog(adventure, reducedMotion = true, onDismiss = {}) }
            }
        }
        compose.onNodeWithTag("journey-map-expanded").assertIsDisplayed()
        compose.onNodeWithText("0 de ${JourneyCatalogue.volteria.acts.size} atos concluídos").assertIsDisplayed()
        capture("volteria-mapa-expandido")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        captureJourneyScreen(name)
    }
}

internal fun captureJourneyScreen(name: String) {
    if (InstrumentationRegistry.getArguments().getString("visualCapture") != "true") return
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val output = File(context.getExternalFilesDir(null), "visual-map").apply { mkdirs() }
    // Dialogs finish appearing on the native window clock.
    Thread.sleep(700)
    repeat(6) {
        val screenshot = deviceScreenshot()
        // A newly attached test window can still contain only its dark clear color, below the system bars.
        val sample = screenshot.getPixel(screenshot.width / 2, screenshot.height / 2)
        val visible = (1..7).any { x -> (1..7).any { y ->
            screenshot.getPixel(screenshot.width * x / 8, screenshot.height * y / 8) != sample
        } }
        if (visible) {
            File(output, "$name.png").outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
            screenshot.recycle()
            return
        }
        screenshot.recycle()
        Thread.sleep(150)
    }
    error("A janela de $name ainda estava vazia na captura")
}
