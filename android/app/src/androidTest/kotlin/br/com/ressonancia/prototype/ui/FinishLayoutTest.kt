package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class FinishLayoutTest {
    @get:Rule val compose = createComposeRule()
    private fun vm() = RessonanciaViewModel(SaveRepository(File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "finish-${System.nanoTime()}").apply { mkdirs() }))
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val out = File(instrumentation.targetContext.getExternalFilesDir(null), "finish-evidence").apply { mkdirs() }
        try { File(out, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun multilineSignalsFitTheirTouchSurfacesAndKeepCombatReversible() {
        val vm = vm()
        vm.startReferenceScenario("VISUAL_COMBAT", humanHero = HeroId.RHEN)
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        val before = vm.uiState.value.activeCombat!!
        capture("arena")
        compose.onNodeWithTag("combat-signals").assertHeightIsAtLeast(48.dp).performClick()
        // "Quebrar" is a signal of the 5.0-J.5 only (DuoBreakCaptureTest): this fight offers the others, all of them.
        compose.onNodeWithTag("coop-ping:${PingType.BREAK.name}").assertDoesNotExist()
        // CG-6: no card of this ruleset heals, so "Curar" is not offered on the screen (the enum keeps the value).
        compose.onNodeWithTag("coop-ping:${PingType.HEAL.name}").assertDoesNotExist()
        for (ping in PingType.entries - PingType.BREAK - PingType.HEAL) {
            val row = compose.onNodeWithTag("coop-ping:${ping.name}")
            row.performScrollTo().assertIsDisplayed()
            val text = compose.onNodeWithText(ping.coopHint, useUnmergedTree = true)
            text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(action(layouts))
                val result = layouts.single()
                assertFalse("Signal text must fit vertically", result.didOverflowHeight)
                for (line in 0 until result.lineCount) assertTrue("Signal glyphs must fit horizontally",
                    result.getLineLeft(line) >= -.5f && result.getLineRight(line) <= result.size.width + .5f)
            }
            val surfaceBounds = row.fetchSemanticsNode().boundsInRoot
            val textBounds = text.fetchSemanticsNode().boundsInRoot
            assertTrue("Signal text must remain inside the frame", textBounds.left >= surfaceBounds.left && textBounds.top >= surfaceBounds.top && textBounds.right <= surfaceBounds.right && textBounds.bottom <= surfaceBounds.bottom)
        }
        compose.onNodeWithTag("coop-ping:${PingType.entries.first().name}").performScrollTo()
        capture("signals")
        compose.onNodeWithText("Concluir").performScrollTo().performClick()
        assertEquals(before, vm.uiState.value.activeCombat)
    }

    @Test fun savedAdventureKeepsContinueAsPrimaryActionAndTheTitleMenuNeedsNoScrolling() {
        val vm = vm()
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme {
            HomeScreen(state, {}, {}, {})
        } }
        compose.onNodeWithText("Continuar aventura").assertIsDisplayed()
        compose.onNodeWithTag("home-new-journey").assertIsDisplayed()
        compose.onNodeWithText("Nova jornada").assertIsDisplayed()
        compose.onNodeWithTag("home-journal").assertIsDisplayed()
        compose.onNodeWithTag("home-more").assertIsDisplayed()
        capture("home-save")
    }
}
