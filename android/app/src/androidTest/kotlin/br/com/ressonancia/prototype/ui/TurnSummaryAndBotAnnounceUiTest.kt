package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * Lote 2, trilha E, em 360 dp a 1,0× e 1,5× (escrito para rodar no aparelho; não rodado: sem aparelho nesta rodada). A JVM cobre o texto e
 * o ViewModel em `TurnSummaryStripAndBotAnnounceTest`.
 * UX-4 · a faixa do fim do turno aparece no planejamento depois do replay, some no próximo toque e, tocada, abre "Rever turno";
 * MOB-2 · a opção "Bot avisa antes" só existe na tela Mais com as ferramentas de teste, e o chip do bot aparece no solo com ela ligada.
 */
class TurnSummaryAndBotAnnounceUiTest {
    @get:Rule val compose = createComposeRule()

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "e-${System.nanoTime()}").apply { mkdirs() }))

    @Composable private fun Phone(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            RessonanciaTheme { Box(Modifier.width(360.dp).fillMaxHeight()) { content() } }
        }
    }

    private fun RessonanciaViewModel.villageFight(): RessonanciaViewModel = apply {
        openJourneySetup()
        startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 100L)
        selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        confirmJourneyDeck(emptyMap(), CardAbilityId.PONTE_FLAMEJANTE)
    }

    @Test fun stripComposableReadsAsOneButtonThatOpensTheReview() {
        var opened = 0
        var scale by mutableStateOf(1f)
        val text = "Causaram 26 · evitaram 12 (Eco-Lobo 1 caiu antes) · Guarda segurou 6"
        compose.setContent { Phone(scale) { TurnSummaryStrip(text, 3, onOpenReview = { opened++ }) } }
        for (s in listOf(1f, 1.5f)) {
            scale = s
            compose.waitForIdle()
            compose.onNodeWithTag(TURN_SUMMARY_STRIP_TAG).assertIsDisplayed().assertHasClickAction()
                .assertContentDescriptionContains("Resumo do turno 3", substring = true)
                .assertHeightIsAtLeast(48.dp)
            compose.onNodeWithTag(TURN_SUMMARY_STRIP_TAG).performClick()
        }
        compose.runOnIdle { assertEquals(2, opened) }
    }

    @Test fun stripShowsAfterTheReplayAndGoesAwayOnTheNextTouch() {
        val vm = vm().villageFight()
        compose.setContent { Phone(1f) { val ui by vm.uiState.collectAsState(); CombatScreen(ui, vm) } }
        compose.runOnIdle { vm.confirmActiveHeroPlan() }
        compose.runOnIdle { vm.dismissTurnResolutionModal() }
        compose.waitForIdle()
        val strip = turnSummaryStripPt(vm.uiState.value.lastCompletedTurnResult!!)
        if (strip == null) {
            compose.onNodeWithTag(TURN_SUMMARY_STRIP_TAG).assertDoesNotExist()
            return
        }
        compose.onNodeWithTag(TURN_SUMMARY_STRIP_TAG).assertIsDisplayed()
        // Any touch elsewhere hides it and still reaches its target.
        compose.onRoot().performTouchInput { down(center); up() }
        compose.waitForIdle()
        compose.onNodeWithTag(TURN_SUMMARY_STRIP_TAG).assertDoesNotExist()
    }

    @Test fun botAnnounceToggleOnlyWithDebugTools() {
        compose.setContent { Phone(1f) { MoreScreen(false, {}, {}, {}, {}, {}, showRemoteMultiplayer = true, showDebugTools = true) } }
        compose.onNodeWithTag("more-scroll").performScrollToNode(hasTestTag(PlaytestRules.BOT_ANNOUNCE_TOGGLE_TAG))
        compose.onNodeWithTag(PlaytestRules.BOT_ANNOUNCE_TOGGLE_TAG).assertIsDisplayed()
    }

    @Test fun releaseMoreScreenHasNoBotAnnounceToggle() {
        compose.setContent { Phone(1f) { MoreScreen(false, {}, {}, {}, {}, {}, showRemoteMultiplayer = false, showDebugTools = false) } }
        compose.onNodeWithTag(PlaytestRules.BOT_ANNOUNCE_TOGGLE_TAG).assertDoesNotExist()
    }

    @Test fun soloBotChipShowsTheAnnouncementWithTheKeyOn() {
        val vm = vm()
        vm.setBotAnnouncesFirst(true)
        vm.villageFight()
        vm.syncSoloBotAnnouncement()
        val announced = vm.uiState.value.activeCombat!!.planFor(HeroId.ILSA).pings
        compose.setContent { Phone(1.5f) { val ui by vm.uiState.collectAsState(); CombatScreen(ui, vm) } }
        compose.waitForIdle()
        if (announced.isEmpty()) {
            compose.onNodeWithTag("partner-signal-chip").assertDoesNotExist()
        } else {
            compose.onNodeWithTag("partner-signal-chip").assertIsDisplayed()
            compose.onNodeWithText("Ilsa pretende:", substring = true).assertExists()
        }
    }
}
