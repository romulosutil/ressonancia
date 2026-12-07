package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

/**
 * 0.3.0 visual polish (v2): finished journey on the title screen, pinned "Confirmar", short act labels, three-enemy target chips,
 * equal mode cards, the synergy panel and the first-purchase price. The assertions hold at any window size; the screenshots
 * (`polish-v2/<largura>-<nome>.png`) are taken at the real window size, so run with `wm size`/`wm density` set to 360x640 dp or 414x736 dp.
 */
class PolishV2LayoutTest {
    @get:Rule val compose = createComposeRule()

    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "polish-${System.nanoTime()}").apply { mkdirs() }))

    private var widthDp = 0

    @Composable private fun Screen(content: @Composable () -> Unit) {
        widthDp = LocalConfiguration.current.screenWidthDp
        RessonanciaTheme { Box(Modifier.fillMaxSize()) { content() } }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val out = File(instrumentation.targetContext.getExternalFilesDir(null), "polish-v2").apply { mkdirs() }
        try { File(out, "$widthDp-$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    private fun journey(mode: GameMode = GameMode.SOLO_BOT): AdventureState =
        AdventureEngine.createNewJourney("adv_polish", "sess_polish", 20261019L, mode, HeroId.RHEN)

    // 1. A finished journey is history: no "Continuar aventura", "Nova jornada" is the primary action.
    @Test fun finishedJourneyIsNotOfferedAsContinue() {
        val base = journey()
        val finished = base.copy(
            currentNode = AdventureNodeId.JOURNEY_END,
            journey = base.journey!!.copy(phase = JourneyPhase.FINISHED),
            rhenHp = 56, rhenMaxHp = 120, ilsaHp = 66, ilsaMaxHp = 92,
            resumeSummaryTextPt = "Jornada concluída."
        )
        var continued = 0
        compose.setContent { Screen { HomeScreen(RessonanciaUiState(adventure = finished, hasValidSave = true), { continued++ }, {}, {}, {},
            onOpenCollection = {}, diamonds = 85) } }
        compose.onNodeWithTag("home-continue").assertDoesNotExist()
        compose.onNodeWithText("Continuar aventura").assertDoesNotExist()
        compose.onNodeWithTag("home-last-finished").assertIsDisplayed()
        compose.onNodeWithText("Última jornada concluída").assertIsDisplayed()
        compose.onNodeWithTag("home-new-journey").assertIsDisplayed()
        capture("home-after-victory-v2")
        compose.onNodeWithTag("home-last-finished").performClick()
        assertEquals(1, continued)
    }

    @Test fun aJourneyInProgressStillOffersContinue() {
        val adventure = journey()
        compose.setContent { Screen { HomeScreen(RessonanciaUiState(adventure = adventure, hasValidSave = true), {}, {}, {}, {}) } }
        compose.onNodeWithTag("home-continue").assertIsDisplayed()
        compose.onNodeWithTag("home-last-finished").assertDoesNotExist()
    }

    // 2 + 3. The confirmation is pinned under the scrolling cards and fully on screen; the strip has short labels.
    @Test fun confirmIsPinnedAndFullyVisibleAndTheMapUsesShortLabels() {
        val picked = mutableListOf<String>()
        val adventure = journey()
        compose.setContent { Screen { JourneySceneScreen(adventure, null, { picked += it }, {}, {}) } }
        capture("j01-scene")
        val last = adventure.let { AdventureEngine.currentValidatedScene(it).options.last().optionId }
        compose.onNodeWithTag("scene-option:$last").performScrollTo().performClick()
        compose.onNodeWithTag("journey-confirm:$last").assertIsDisplayed()
        val root = compose.onNodeWithTag("narrated-scene").fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithTag("journey-confirm:$last").fetchSemanticsNode().boundsInRoot
        assertTrue("Confirmar must be fully inside the screen: $button in $root", button.top >= root.top && button.bottom <= root.bottom + .5f)
        val scrollArea = compose.onNodeWithTag("journey-scene").fetchSemanticsNode().boundsInRoot
        assertTrue("Confirmar sits at the bottom of the scene column", button.bottom >= scrollArea.bottom - 16f * compose.density.density)
        capture("j02-consequence")
        compose.onNodeWithTag("journey-confirm:$last").performClick()
        assertEquals(listOf(last), picked)
        val acts = br.com.ressonancia.core.adventure.JourneyDirector.definitionOf(adventure).acts
        assertEquals("Acampamento", actShortName(acts[2].titlePt))
        assertEquals("Taverna do Elo", actShortName(acts[0].titlePt))
        assertEquals("Portão de Cinzas", actShortName(acts[4].titlePt))
        for (act in acts) assertTrue(actShortName(act.titlePt), actShortName(act.titlePt).length <= 20)
    }

    // 4. Three enemies: the target chips and intent lines stay inside their own lane.
    @Test fun threeEnemiesKeepTargetChipsApartAndIntentsOnOneLine() {
        val base = journey()
        val combat = GameEngine.setupCombat("polish-3", "attempt_1", 20261019L,
            listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), config = RulesetCatalogue.journeyRuleset)
        val adventure = base.copy(currentNode = AdventureNodeId.JOURNEY_COMBAT, activeCombat = combat,
            journey = base.journey!!.copy(phase = JourneyPhase.COMBAT))
        val vm = vm()
        compose.setContent { Screen { CombatScreen(RessonanciaUiState(currentScreen = AppScreen.COMBAT, adventure = adventure, hasValidSave = true), vm) } }
        val attack = combat.rhen.hand.first { it.cardType == CardType.ATTACK }
        compose.onNodeWithTag("hand-card:${attack.primaryPhysicalId}").performClick()
        compose.waitForIdle()
        val chips = combat.enemies.map { compose.onNodeWithTag("enemy-target-chip:${it.instanceId}").fetchSemanticsNode().boundsInRoot }
        for (i in chips.indices) for (j in i + 1 until chips.size)
            assertFalse("Target chips ${chips[i]} and ${chips[j]} overlap", chips[i].overlaps(chips[j]))
        for (enemy in combat.enemies) {
            val lane = compose.onNodeWithTag("enemy-life:${enemy.instanceId}").fetchSemanticsNode().boundsInRoot
            val intent = compose.onNodeWithTag("enemy-intent:${enemy.instanceId}", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue("Intent $intent must stay inside its lane $lane", intent.left >= lane.left - .5f && intent.right <= lane.right + .5f)
            val chip = compose.onNodeWithTag("enemy-target-chip:${enemy.instanceId}").fetchSemanticsNode().boundsInRoot
            assertTrue("Chip $chip must stay inside its lane $lane", chip.left >= lane.left - .5f && chip.right <= lane.right + .5f)
        }
        capture("combat-3-enemies-target")
    }

    // 5. Both mode cards share the same height (and the same frame).
    @Test fun modeCardsHaveTheSameHeight() {
        compose.setContent { Screen { ModeAndHeroSetupScreen({ _, _, _ -> }, {}) } }
        val solo = compose.onNodeWithTag("mode-choice:${GameMode.SOLO_BOT.name}").fetchSemanticsNode().boundsInRoot
        val duo = compose.onNodeWithTag("mode-choice:${GameMode.LOCAL_DUO.name}").fetchSemanticsNode().boundsInRoot
        assertEquals(duo.height, solo.height, .5f)
        capture("mode-setup-solo")
        compose.onNodeWithTag("mode-choice:${GameMode.LOCAL_DUO.name}").performClick()
        val solo2 = compose.onNodeWithTag("mode-choice:${GameMode.SOLO_BOT.name}").fetchSemanticsNode().boundsInRoot
        val duo2 = compose.onNodeWithTag("mode-choice:${GameMode.LOCAL_DUO.name}").fetchSemanticsNode().boundsInRoot
        assertEquals(duo2.height, solo2.height, .5f)
        capture("mode-setup-duo")
    }

    // 6. The synergy panel sizes to its content (capped) and never cuts a line without saying there is more.
    @Test fun synergyPanelFitsItsContentOrShowsAScrollCue() {
        compose.setContent { Screen { DeckSelectionScreen(
            heroes = HeroId.entries,
            unlocked = HeroId.entries.associateWith { CollectionCatalogue.ownedAbilities(it).toSet() },
            initial = mapOf(
                HeroId.RHEN to listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA),
                HeroId.ILSA to CollectionCatalogue.ownedAbilities(HeroId.ILSA).take(3)),
            onConfirm = { _, _ -> }, title = "Ato 1 · Matilha na vila", confirmLabel = "Confirmar decks e lutar") } }
        // Fase 2 checklist: synergy starts collapsed behind a toggle button, and expands cleanly above confirm.
        compose.onNodeWithTag("deck-synergy-toggle").assertIsDisplayed().performClick()
        val panel = compose.onNodeWithTag("deck-synergy-panel").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val density = compose.density.density
        assertTrue("Panel capped at 320dp but is ${panel.height / density}dp", panel.height <= 320.dp.value * density + 1f)
        assertTrue("Panel stays above the confirm button", panel.bottom <= compose.onNodeWithTag("deck-confirm").fetchSemanticsNode().boundsInRoot.top + .5f)
        val lines = compose.onAllNodesWithTag("deck-synergy:", useUnmergedTree = true)
        val count = lines.fetchSemanticsNodes().size
        capture("deck")
        if (compose.onAllNodesWithTag("deck-synergy-more").fetchSemanticsNodes().isEmpty() && count > 0) {
            val lastBottom = compose.onNodeWithTag("deck-synergy:${count - 1}").fetchSemanticsNode().boundsInRoot.bottom
            assertTrue("Last synergy line is cut: $lastBottom > ${panel.bottom}", lastBottom <= panel.bottom + .5f)
        }
    }

    // 7. Before the first purchase the card shows the regular price struck out and a note; after it, the regular price.
    @Test fun firstPurchaseIsExplainedAndOnlyOnce() {
        compose.setContent { Screen {
            val economy = remember { ProfileEconomy(null, CollectionProfile(collection = PlayerCollection(diamonds = 85))) }
            var collection by remember { mutableStateOf(economy.collection) }
            CollectionScreen(collection, { id, purchaseId -> economy.purchase(id, purchaseId).also { collection = economy.collection } }, { _, _ -> }, {})
        } }
        compose.onNodeWithTag("collection-first-purchase-note").assertIsDisplayed()
        compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-buy:CORTE_SOLAR"))
        val buy = compose.onNodeWithTag("collection-buy:CORTE_SOLAR")
        val first = CollectionCatalogue.FIRST_PURCHASE_PRICE
        val regular = CollectionCatalogue.CARD_PRICE
        assertTrue(buy.fetchSemanticsNode().config.toString(), buy.fetchSemanticsNode().config.toString().contains("${first}"))
        assertTrue(compose.onAllNodesWithText("$regular", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        capture("collection-first-purchase")
        buy.performClick()
        compose.onNodeWithTag("purchase-confirm").performClick()
        compose.onNodeWithTag("collection-first-purchase-note").assertDoesNotExist()
        compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-buy:LAMINA_ASCENDENTE"))
        compose.onNodeWithTag("collection-buy:LAMINA_ASCENDENTE").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("$regular ◆", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        capture("collection-after-purchase")
    }
}
