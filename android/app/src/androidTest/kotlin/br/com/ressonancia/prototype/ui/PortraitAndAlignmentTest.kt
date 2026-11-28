package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class PortraitAndAlignmentTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "portrait-evidence").apply { mkdirs() }
        try { File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun heroRowsAlignAndPortraitsKeepNativeProportions() {
        var portraitRatio = 0f
        var rhenRatio = 0f
        var cardRatio = 0f
        compose.setContent { RessonanciaTheme {
            val assets = LocalWorldVisualTheme.current.assets
            val portrait = assets.heroPainter(HeroId.ILSA)
            val rhen = assets.heroPainter(HeroId.RHEN)
            val card = worldArtPainter(assets.cardArtRes(CardAbilityId.PRISAO_CRISTAL), assets.cardArtCrop(CardAbilityId.PRISAO_CRISTAL))
            SideEffect {
                portraitRatio = portrait.intrinsicSize.width / portrait.intrinsicSize.height
                rhenRatio = rhen.intrinsicSize.width / rhen.intrinsicSize.height
                cardRatio = card.intrinsicSize.width / card.intrinsicSize.height
            }
            ModeAndHeroSetupScreen({ _, _, _ -> }, {})
        } }
        compose.onNodeWithTag("hero-choice:ILSA").performScrollTo().performClick()
        for (part in listOf("portrait", "name", "role", "life")) {
            val rhen = compose.onNodeWithTag("hero-$part:RHEN", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val ilsa = compose.onNodeWithTag("hero-$part:ILSA", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals("$part top", rhen.top, ilsa.top, 1f)
            assertEquals("$part height", rhen.height, ilsa.height, 1f)
            for (hero in HeroId.entries) {
                val frame = compose.onNodeWithTag("hero-choice:${hero.name}").fetchSemanticsNode().boundsInRoot
                val text = compose.onNodeWithTag("hero-$part:${hero.name}", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertTrue("$part must stay inside ${hero.name}'s frame", text.top >= frame.top && text.bottom <= frame.bottom)
            }
        }
        val rhen = compose.onNodeWithTag("hero-choice:RHEN").fetchSemanticsNode().boundsInRoot
        val ilsa = compose.onNodeWithTag("hero-choice:ILSA").fetchSemanticsNode().boundsInRoot
        assertEquals("The frames end on the same row", rhen.bottom, ilsa.bottom, 1f)
        // 0.3.2: both portraits are windows of the 1024x1536 originals; the window keeps its native proportion
        // (960x611), never stretched; the Prisao de Cristal card art is the whole 840x1080 (7:9) image.
        assertEquals("Ilsa portrait keeps the native window proportion", 960f / 611f, portraitRatio, .001f)
        assertEquals("Rhen portrait keeps the native window proportion", 960f / 611f, rhenRatio, .001f)
        assertEquals("Card art is shown whole at 7:9", 840f / 1080f, cardRatio, .001f)
        capture("hero-selection")
    }

    @Test fun wrappedControlLabelsStayCenteredAndCardNamesFitTheirPlaques() {
        compose.setContent { RessonanciaTheme {
            Column(Modifier.fillMaxSize().background(LocalWorldVisualTheme.current.background)
                .statusBarsPadding().navigationBarsPadding().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameCardFace(BattleCardVisual(CardAbilityId.PRISAO_CRISTAL, CardRank.GOLD, HeroId.ILSA, emptyList(), rules = br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset),
                        Modifier.weight(1f).aspectRatio(2f / 3f))
                    GameCardFace(BattleCardVisual(null, CardRank.GOLD, HeroId.ILSA, emptyList(), ultimate = true, rules = br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset),
                        Modifier.weight(1f).aspectRatio(2f / 3f))
                }
                GameButton({}, Modifier.fillMaxWidth()) { Text("Confirmar movimento\nantes das ações", Modifier.testTag("primary-label")) }
                GameOutlinedButton({}, Modifier.fillMaxWidth()) { Text("Revisar plano\ne escolher o alvo", Modifier.testTag("secondary-label")) }
                GameFilterChip(false, {}, { Text("Música\ndesligada", Modifier.testTag("chip-label")) }, Modifier.fillMaxWidth())
            }
        } }
        capture("ilsa-cards-and-labels")
        for (tag in listOf("primary-label", "secondary-label", "chip-label")) {
            val node = compose.onNodeWithTag(tag, useUnmergedTree = true)
            node.performScrollTo()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                val layouts = mutableListOf<TextLayoutResult>()
                assertTrue(action(layouts))
                val result = layouts.single()
                assertFalse("$tag fits vertically", result.didOverflowHeight)
                for (line in 0 until result.lineCount) {
                    assertEquals("$tag centered line $line", result.size.width / 2f,
                        (result.getLineLeft(line) + result.getLineRight(line)) / 2f, 1f)
                }
            }
        }
        compose.onAllNodesWithTag("card-title", useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!(layouts))
            assertFalse("Card title must fit", layouts.single().hasVisualOverflow)
        }
        compose.onNodeWithTag("primary-label", useUnmergedTree = true).performScrollTo()
        capture("ilsa-cards-and-labels")
    }
}
