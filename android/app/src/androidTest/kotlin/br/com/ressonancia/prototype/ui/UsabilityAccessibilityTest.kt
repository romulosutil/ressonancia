package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.ReferenceScenarios
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * UX-01/02/04/05/06/07/13 and A3-12 (implementation I2). Written to run on an emulator or device; these are
 * instrumented tests and were only compiled, not executed, when they were added.
 */
class UsabilityAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun vm() = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "ux-${System.nanoTime()}").apply { mkdirs() }))

    // ---- UX-01: hot-seat hand-off survives small screens and large fonts -------------------------------

    private fun passDeviceKeepsItsButtonReachable(widthDp: Int, heightDp: Int, fontScale: Float) {
        var ready = 0
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                Box(Modifier.size(widthDp.dp, heightDp.dp)) {
                    RessonanciaTheme {
                        PassDeviceScreen(
                            nextHero = HeroId.ILSA,
                            subtitlePt = "Rhen confirmou o plano. O plano confirmado fica oculto: entregue o aparelho para Ilsa montar o plano dela sem ver as cartas de Rhen.",
                            leaderNotePt = "Desempate: Ilsa lidera esta escolha.",
                            skippedFallenHeroNotePt = "Rhen está caído e não age neste turno.",
                            onReadyClick = { ready++ }
                        )
                    }
                }
            }
        }
        val button = compose.onNodeWithText("Sou Ilsa · Minha vez")
        button.assertIsDisplayed()
        val density = compose.density
        val bounds = button.fetchSemanticsNode().boundsInRoot
        assertTrue("Button must stay inside the ${widthDp}x$heightDp dp window at font x$fontScale",
            bounds.bottom <= with(density) { heightDp.dp.toPx() } + 1f && bounds.right <= with(density) { widthDp.dp.toPx() } + 1f)
        button.performClick()
        assertEquals(1, ready)
    }

    @Test fun passDevice320dpFont200() = passDeviceKeepsItsButtonReachable(320, 640, 2f)
    @Test fun passDevice320dpFont130() = passDeviceKeepsItsButtonReachable(320, 640, 1.3f)
    @Test fun passDevice360dpFont200() = passDeviceKeepsItsButtonReachable(360, 640, 2f)
    @Test fun passDevice414dpFont130() = passDeviceKeepsItsButtonReachable(414, 800, 1.3f)

    // ---- UX-02: replacing the saved adventure always asks first ----------------------------------------

    @Test fun newAdventureAsksBeforeReplacingTheSaveAndCancelDoesNotStart() {
        var starts = 0
        compose.setContent { RessonanciaTheme { ModeAndHeroSetupScreen(
            onStartAdventure = { _, _, _ -> starts++ }, onBack = {}, hasValidSave = true) } }
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        compose.onNodeWithTag("replace-save-dialog").assertIsDisplayed()
        assertEquals(0, starts)
        compose.onNodeWithTag("replace-save-cancel").performClick()
        compose.onNodeWithTag("replace-save-dialog").assertDoesNotExist()
        assertEquals("Cancelar must not reach the ViewModel", 0, starts)
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        compose.onNodeWithTag("replace-save-confirm").performClick()
        assertEquals(1, starts)
        compose.onNodeWithTag("replace-save-dialog").assertDoesNotExist()
    }

    @Test fun newAdventureStartsDirectlyWhenThereIsNoSave() {
        var starts = 0
        compose.setContent { RessonanciaTheme { ModeAndHeroSetupScreen(
            onStartAdventure = { _, _, _ -> starts++ }, onBack = {}, hasValidSave = false) } }
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        compose.onNodeWithTag("replace-save-dialog").assertDoesNotExist()
        assertEquals(1, starts)
    }

    @Test fun trainingAsksBeforeReplacingTheSaveAndCancelDoesNotLaunch() {
        val launched = mutableListOf<String>()
        compose.setContent { RessonanciaTheme { ReferenceScenariosScreen(
            onLaunchScenario = { code, _, _ -> launched += code }, onBack = {}, hasValidSave = true) } }
        compose.onNodeWithTag("reference-scenario:IMPACTO_BRONZE").performScrollTo().performClick()
        compose.onNodeWithTag("replace-save-dialog").assertIsDisplayed()
        compose.onNodeWithTag("replace-save-cancel").performClick()
        assertTrue("Cancelar must not launch a scenario", launched.isEmpty())
        compose.onNodeWithTag("reference-scenario:IMPACTO_BRONZE").performScrollTo().performClick()
        compose.onNodeWithTag("replace-save-confirm").performClick()
        assertEquals(listOf("IMPACTO_BRONZE"), launched)
    }

    @Test fun restartAdventureFromCombatOptionsAsksFirst() {
        val vm = vm()
        vm.startReferenceScenario("VISUAL_COMBAT", humanHero = HeroId.RHEN)
        var restarts = 0
        val actions = object : CombatActions by LocalCombatActions(vm) {
            override fun restartEntireAdventure() { restarts++ }
        }
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, actions) } }
        compose.onNodeWithTag("combat-menu").performClick()
        compose.onNodeWithText("Opções de combate").performClick()
        compose.onNodeWithText("Recomeçar a aventura").performClick()
        compose.onNodeWithTag("replace-save-dialog").assertIsDisplayed()
        assertEquals(0, restarts)
        compose.onNodeWithTag("replace-save-cancel").performClick()
        assertEquals("Cancelar must not call the ViewModel", 0, restarts)
        compose.onNodeWithText("Recomeçar a aventura").performClick()
        compose.onNodeWithTag("replace-save-confirm").performClick()
        assertEquals(1, restarts)
    }

    // ---- UX-04/06/07: names, announcements and touch targets -------------------------------------------

    @Test fun combatMenuAndSelectionControlsKeepTheMinimumTouchTarget() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        compose.onNodeWithTag("combat-menu").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Opções das dicas").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val card = vm.uiState.value.activeCombat!!.rhen.hand.first()
        compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithContentDescription("Cancelar seleção").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Ler carta e opções").assertHeightIsAtLeast(48.dp)
        compose.onAllNodesWithTag("drop-slot:-1").fetchSemanticsNodes().let { moves ->
            if (moves.isNotEmpty()) compose.onNodeWithTag("drop-slot:-1").assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithTag("plan-controls").assertHeightIsAtLeast(56.dp)
        compose.onNodeWithContentDescription("Ler carta e opções").performClick()
        assertTrue("The card reader close button needs an accessible name",
            compose.onAllNodesWithContentDescription("Fechar").fetchSemanticsNodes().isNotEmpty())
    }

    @Test fun rejectionToastIsAnnouncedAssertivelyAndClosesWithAnAccessibleTarget() {
        val vm = vm()
        vm.startReferenceScenario("VISUAL_COMBAT", humanHero = HeroId.RHEN)
        var cleared = 0
        val actions = object : CombatActions by LocalCombatActions(vm) {
            override fun clearToast() { cleared++ }
        }
        val state = vm.uiState.value.copy(statusToastMessage = "Essa carta não pode ir para lá.")
        compose.setContent { RessonanciaTheme { CombatScreen(state, actions) } }
        val toast = compose.onNodeWithTag("status-toast")
        toast.assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive))
        toast.assertHeightIsAtLeast(48.dp)
        toast.performClick()
        assertEquals(1, cleared)
    }

    // ---- UX-05: every switch is labelled -----------------------------------------------------------------

    @Test fun settingsSwitchesMergeTheirLabelAndReflectState() {
        val vm = vm()
        val state = vm.uiState.value
        var reduced: Boolean? = null
        compose.setContent { RessonanciaTheme { ReportAndSettingsScreen(
            uiState = state, storageDir = File(context.cacheDir, "ux-settings").apply { mkdirs() },
            onToggleReducedMotion = { reduced = it }, onToggleAccessibleHandList = {}, onBack = {}) } }
        compose.onAllNodes(isToggleable()).assertCountEquals(5)
        val expected = listOf(
            Triple("setting-toggle:sound-effects", "Sons das cartas e golpes", state.soundEffectsEnabled),
            Triple("setting-toggle:music", "Trilha sonora", state.musicAmbienceEnabled),
            Triple("setting-toggle:narration", "Voz do mestre", state.narrationEnabled),
            Triple("setting-toggle:reduced-motion", "Movimento reduzido", state.reducedMotionEnabled),
            Triple("setting-toggle:hand-list", "Cartas em lista", state.accessibleHandListMode)
        )
        for ((tag, label, on) in expected) {
            val row = compose.onNodeWithTag(tag).performScrollTo()
            row.assert(hasText(label))
            if (on) row.assertIsOn() else row.assertIsOff()
            row.assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithTag("setting-toggle:reduced-motion").performClick()
        assertEquals(!state.reducedMotionEnabled, reduced)
    }

    // ---- UX-13: the caption advances with reduced motion and no voice -----------------------------------

    @Test fun captionAdvancesWithReducedMotionAndSilentNarrator() {
        val adventure = AdventureEngine.createNewAdventure("ui", "s1", 20261020L, GameMode.SOLO_BOT)
        compose.mainClock.autoAdvance = false
        compose.setContent { RessonanciaTheme { AdventureSceneScreen(
            adventure = adventure, onSelectOption = {}, onUnlockDuoVotePass = {}, onStartNewAdventureFromEnding = {},
            onReturnHome = {}, reducedMotionEnabled = true, narrationEnabled = false) } }
        val clip = NarrationAssets.clips.getValue(requireNotNull(narrationClipId(adventure)))
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("narrator-caption").assertTextEquals(clip.lines.first().text)
        compose.mainClock.advanceTimeBy(clip.lines[1].startMs + 100L)
        compose.onNodeWithTag("narrator-caption").assertTextEquals(clip.lines[1].text)
        compose.mainClock.advanceTimeBy(clip.durationMs.toLong())
        compose.onNodeWithTag("narrator-caption").assertTextEquals(clip.lines.last().text)
    }

    // ---- A3-12: impact text keeps its three lines with large fonts ---------------------------------------

    @Test fun impactFeedbackFitsInsideTheArenaWithLargeFont() {
        val start = ReferenceScenarios.createVisualCombatScenario()
        val enemy = ActionTarget.EnemyTarget(start.enemies.single().instanceId)
        val impact = start.hero(HeroId.RHEN).hand.first { it.abilityId == CardAbilityId.IMPACTO_ALVORECER }
        val result = GameEngine.resolveTurn(start,
            HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, impact.primaryPhysicalId, enemy))),
            HeroTurnPlan(HeroId.ILSA))
        val frame = CombatPresentation.frames(result).first { it.isHit }
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 1.5f)) {
                RessonanciaTheme { BattlePlaybackScreen(result, HeroId.RHEN, frame.index, 1, true, {}, {}, {}, {}, {}) }
            }
        }
        val text = compose.onNodeWithTag("impact-feedback")
        text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(action(layouts))
            assertFalse("Impact text must fit its box at font x1.5", layouts.single().didOverflowHeight)
        }
        val stage = compose.onNodeWithTag("battlefield-stage").fetchSemanticsNode().boundsInRoot
        val bounds = text.fetchSemanticsNode().boundsInRoot
        assertTrue("Impact text stays inside the arena horizontally", bounds.left >= stage.left - 1f && bounds.right <= stage.right + 1f)
    }

    @Test fun fallenHeroHidesPassWithoutActingAndActionBudgetInCombat() {
        val repo = br.com.ressonancia.prototype.persistence.SaveRepository(
            java.io.File(
                androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
                "a11y-fallen-${System.nanoTime()}"
            ).apply { mkdirs() }
        )
        val vm = RessonanciaViewModel(repo)
        vm.startNewAdventure(br.com.ressonancia.core.model.GameMode.SOLO_BOT, br.com.ressonancia.core.model.HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        val base = vm.uiState.value
        val combat = base.activeCombat!!
        val fallenState = base.copy(
            adventure = base.adventure!!.copy(
                rhenHp = 0,
                activeCombat = combat.copy(rhen = combat.rhen.copy(hp = 0))
            )
        )
        compose.setContent { RessonanciaTheme { CombatScreen(fallenState, vm) } }
        compose.onNodeWithTag("fallen-hero-banner").assertIsDisplayed()
        compose.onNodeWithText("Rhen caiu", substring = true).assertIsDisplayed()
        assertTrue(
            "Botão 'Passar sem agir' deve estar oculto quando o herói ativo está Caído",
            compose.onAllNodes(androidx.compose.ui.test.hasText("Passar sem agir", substring = true)).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            compose.onAllNodes(androidx.compose.ui.test.hasTestTag("combat-confirm")).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            compose.onAllNodes(androidx.compose.ui.test.hasTestTag("action-budget")).fetchSemanticsNodes().isEmpty()
        )
    }
}
