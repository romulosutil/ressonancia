package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class ApprovedCombatLayoutTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrument = InstrumentationRegistry.getInstrumentation()
        instrument.waitForIdleSync()
        val image = requireNotNull(instrument.uiAutomation.takeScreenshot())
        val directory = File(instrument.targetContext.getExternalFilesDir(null), "approved-evidence").apply { mkdirs() }
        try { File(directory,"$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) } }
        finally { image.recycle() }
    }

    @Test fun naturalCombatUsesApprovedGroundedArtAndLabelsBelowEachEnemyWithoutChangingState() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir,"approved-${System.nanoTime()}").apply { mkdirs() }))
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN,20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("vila")
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state,vm) } }
        val before = vm.uiState.value.activeCombat!!
        compose.onNodeWithTag("combat-menu").assertIsDisplayed()
        compose.onNodeWithTag("combat-menu-move").assertDoesNotExist()
        compose.onNodeWithTag("drop-slot:-1").assertDoesNotExist()
        compose.onNodeWithText("Sua mão",substring=true).assertDoesNotExist()
        for(enemy in before.enemies) {
            val sprite = compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val life = compose.onNodeWithTag("enemy-life:${enemy.instanceId}").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("Minimalist enemy life belongs above the sprite without overlapping it", life.bottom <= sprite.top + 1f)
            // 0.4.0: the wolf is no longer a 7-piece rig; like every enemy it is one painting with a contact shadow under the feet.
            compose.onNodeWithTag("enemy-shadow:${enemy.instanceId}",useUnmergedTree=true).assertExists()
        }
        val plane = compose.onNodeWithTag("enemy-ground-plane").fetchSemanticsNode().boundsInRoot
        val frontWolf = compose.onNodeWithTag("enemy-sprite:${before.enemies.first().instanceId}").fetchSemanticsNode().boundsInRoot
        assertTrue("Front enemy stands grounded on the arena floor", plane.bottom - frontWolf.bottom <= 24f * compose.density.density)
        before.rhen.hand.forEach { card ->
            compose.onNodeWithTag("card-role:${card.primaryPhysicalId}",useUnmergedTree=true).assertIsDisplayed()
        }
        compose.onNodeWithTag("action-budget",useUnmergedTree=true).assertContentDescriptionEquals("3 ações disponíveis")
        // L1-3: "Combinar" sits on the main screen (48 dp) and the empty plan's button is the quiet "Passar a vez".
        compose.onNodeWithTag("combat-signals").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("combat-confirm").assertTextContains("Passar a vez", substring = true)
            .assert(SemanticsMatcher.expectValue(CombatConfirmEmphasisKey, GameActionEmphasis.SECONDARY))
        capture("natural-wolves")
        compose.onNodeWithTag("combat-menu").performClick()
        compose.onNodeWithTag("combat-menu-move").assertIsDisplayed()
        compose.onNodeWithText("Mão em lista").assertIsDisplayed()
        assertEquals("Combinar left the ☰ menu", 1, compose.onAllNodesWithText("Combinar", substring = true).fetchSemanticsNodes().size)
        capture("single-menu")
        assertEquals(before,vm.uiState.value.activeCombat)
    }
}
