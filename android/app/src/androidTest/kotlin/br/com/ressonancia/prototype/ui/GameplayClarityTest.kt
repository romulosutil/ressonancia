package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class GameplayClarityTest {
    @get:Rule val compose = createComposeRule()
    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
        "clarity-${System.nanoTime()}").apply { mkdirs() }))

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "clarity-evidence").apply { mkdirs() }
        try { File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun everyRoleRemainsInTheExposedFanRailAndCardsStillPrepareOnTargets() {
        val vm = vm()
        vm.startReferenceScenario("VISUAL_COMBAT", humanHero = HeroId.RHEN)
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        val before = vm.uiState.value.activeCombat!!
        val hand = before.rhen.hand
        hand.forEachIndexed { index, card ->
            val wrapper = compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").fetchSemanticsNode().boundsInRoot
            val seal = compose.onNodeWithTag("card-role:${card.primaryPhysicalId}", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("The role must remain in the exposed touch strip: $seal / $wrapper",
                seal.left >= wrapper.left - 2f && seal.right <= wrapper.right + 2f)
            if (index < hand.lastIndex) {
                val next = compose.onNodeWithTag("hand-card:${hand[index + 1].primaryPhysicalId}").fetchSemanticsNode().boundsInRoot
                assertTrue("The next card must not cover the role seal", seal.right <= next.left + 2f)
            }
        }
        capture("exposed-roles-rhen")
        val posture = hand.first { it.abilityId == CardAbilityId.POSTURA_LEAO }
        compose.onNodeWithTag("hand-card:${posture.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithTag("battle-hero:RHEN").performClick()
        assertEquals(posture.primaryPhysicalId, vm.uiState.value.activeCombat!!.planRhen.paidActions.first().originPhysicalCardId)
        compose.runOnIdle { vm.startReferenceScenario("VISUAL_COMBAT", humanHero = HeroId.ILSA) }
        val ilsaHand = vm.uiState.value.activeCombat!!.ilsa.hand
        ilsaHand.forEachIndexed { index, card ->
            val seal = compose.onNodeWithTag("card-role:${card.primaryPhysicalId}", useUnmergedTree = true)
                .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            if (index < ilsaHand.lastIndex) {
                val next = compose.onNodeWithTag("hand-card:${ilsaHand[index + 1].primaryPhysicalId}").fetchSemanticsNode().boundsInRoot
                assertTrue("Support and control must remain exposed too", seal.right <= next.left + 2f)
            }
        }
        capture("exposed-roles-ilsa")
    }

    @Test fun homeExplainsTheGameAndGuideCanBeReadWithoutStartingAnAdventure() {
        val vm = vm()
        compose.setContent {
            val state by vm.uiState.collectAsState()
            var more by remember { mutableStateOf(false) }
            RessonanciaTheme {
                if (!more) HomeScreen(state, {}, {}, { more = true }, {})
                else MoreScreen(playtestRulesEnabled = false, onBack = { more = false }, onReferenceScenariosClick = {},
                    onReportAndSettingsClick = {}, onRemoteClick = {}, onPlaytestRulesChange = {})
            }
        }
        compose.onNodeWithText("RPG cooperativo de cartas").assertIsDisplayed()
        capture("home")
        compose.onNodeWithTag("home-more").performClick()
        compose.onNodeWithTag("more-screen").assertIsDisplayed()
        compose.onNodeWithText("Como jogar").performClick()
        compose.onNodeWithText("Uma aventura em dupla").assertIsDisplayed()
        compose.onNodeWithText("Próximo").performClick()
        for (rank in CardRank.entries) compose.onNodeWithContentDescription("Rank ${rank.displayName}", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        capture("guide-roles-ranks")
        compose.onNodeWithText("Próximo").performClick()
        compose.onNodeWithText("Prepare o turno").assertIsDisplayed()
        capture("guide-turn")
        compose.onNodeWithText("Próximo").performClick()
        compose.onNodeWithText("Cresçam juntos").assertIsDisplayed()
        compose.onNodeWithText("Vamos jogar").performClick()
        compose.onNodeWithTag("how-to-play-guide").assertDoesNotExist()
        assertNull(vm.uiState.value.adventure)
    }

    @Test fun contextualTipAndCombatGuideAreReadOnlyAndDetailedRulesRemainReachable() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.ILSA, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        val before = vm.uiState.value.activeCombat!!
        compose.onNodeWithTag("read-contextual-tip").performClick()
        compose.onNodeWithTag("first-match-tip-dialog").assertIsDisplayed()
        capture("contextual-explanation")
        compose.onNodeWithText("Voltar ao jogo").performClick()
        assertTrue(vm.uiState.value.firstMatchTips.acknowledged.isEmpty())
        compose.onNodeWithTag("combat-menu").performClick()
        compose.onNodeWithText("Como jogar · Ajuda de combate").performClick()
        repeat(3) { compose.onNodeWithText("Próximo").performClick() }
        compose.onNodeWithText("Consultar regras detalhadas").performScrollTo().performClick()
        compose.onNodeWithTag("how-to-play-guide").assertDoesNotExist()
        assertEquals(before, vm.uiState.value.activeCombat)
        assertTrue(vm.uiState.value.firstMatchTips.acknowledged.isEmpty())
    }
}
