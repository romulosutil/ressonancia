package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class FullBleedCardsTest {
    @get:Rule val compose = createComposeRule()

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        // Capture the rendered Compose surface directly, avoiding the native window's
        // cold-start transition (which can otherwise produce an empty first frame).
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "cards-c-evidence").apply { mkdirs() }
        try { File(directory, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun everyAbilityUsesApprovedFrameAccessibleRankExposedMedallionAndHorizontalTitle() {
        var ability by mutableStateOf(CardAbilityId.IMPACTO_ALVORECER)
        compose.setContent { RessonanciaTheme {
            Column(Modifier.fillMaxSize().background(LocalWorldVisualTheme.current.background)
                .statusBarsPadding().navigationBarsPadding().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Solvarra · moldura aprovada", color = LocalWorldVisualTheme.current.text)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CardRank.entries.forEach { rank ->
                        GameCardFace(BattleCardVisual(ability, rank, HeroId.RHEN, listOf(rank.name), rules = RulesetCatalogue.defaultRuleset),
                            Modifier.width(92.dp).height(138.dp).testTag("face:${rank.name}"), selected = rank == CardRank.GOLD)
                    }
                }
                GameCardFace(BattleCardVisual(ability, CardRank.GOLD, HeroId.ILSA, listOf("reader"), rules = RulesetCatalogue.defaultRuleset),
                    Modifier.width(204.dp).height(306.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(24, 38, 60).forEach { width ->
                        GameCardFace(BattleCardVisual(ability, CardRank.SILVER, HeroId.ILSA, listOf("mini-$width"), rules = RulesetCatalogue.defaultRuleset),
                            Modifier.width(width.dp).height((width * 1.5f).dp), compact = true)
                    }
                }
            }
        } }
        assertEquals(7, compose.onAllNodesWithTag("card-rim", useUnmergedTree = true).fetchSemanticsNodes().size)
        RulesetCatalogue.cardsFor(RulesetCatalogue.defaultRuleset).keys.forEach { next ->
            compose.runOnIdle { ability = next }
            CardRank.entries.forEach { rank ->
                compose.onNodeWithTag("card-rank:${rank.name}", useUnmergedTree = true)
                    .assertIsDisplayed().assertContentDescriptionEquals("Rank ${rank.displayName}")
                val medallion = compose.onNodeWithTag("card-role:${rank.name}", useUnmergedTree = true)
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val face = compose.onNodeWithTag("face:${rank.name}", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertTrue("Medallion stays in the exposed left 28%", medallion.right <= face.left + face.width * .28f)
                assertTrue("Medallion stays inside the card", medallion.top >= face.top && medallion.bottom <= face.bottom)
                compose.onNodeWithText(rank.displayName, useUnmergedTree = true).assertDoesNotExist()

            }
            compose.onAllNodesWithTag("card-title", useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action!!(results))
                assertFalse("${next.name}: title must fit", results.single().hasVisualOverflow)
                assertEquals("Horizontal title fits one line", 1, results.single().lineCount)
            }
            capture(next.name.lowercase())
        }
    }

    @Test fun concealedPartnerCardsExposeRanksAndRolesWithoutRevealingAbilityArtOrName() {
        compose.setContent { RessonanciaTheme {
            Row(Modifier.fillMaxSize().background(LocalWorldVisualTheme.current.background).statusBarsPadding().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                CardRank.entries.forEach { rank ->
                    GameCardFace(BattleCardVisual(CardAbilityId.CORTE_SOLAR, rank, HeroId.RHEN, listOf(rank.name),
                        publicCardType = CardType.ATTACK, rules = RulesetCatalogue.defaultRuleset),
                        Modifier.width(92.dp).height(138.dp), concealed = true)
                }
            }
        } }
        CardRank.entries.forEach { rank ->
            compose.onNodeWithContentDescription("Rank ${rank.displayName}", useUnmergedTree = true).assertIsDisplayed()
            compose.onNodeWithTag("card-role:${rank.name}", useUnmergedTree = true).assertIsDisplayed()
        }
        compose.onNodeWithTag("card-art:CORTE_SOLAR", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Corte Solar", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Corte Solar", substring = true, useUnmergedTree = true).assertDoesNotExist()
        capture("partner-public-ranks")
    }
}
