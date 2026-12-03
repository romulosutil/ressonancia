package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.persistence.CollectionProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 0.7.0 E1 (arte por nível), na tela: a prévia dos três níveis no detalhe da Coleção a 360 dp (fonte 1 e 1,5), a arte base na grade da
 * Coleção e as duas camadas da troca de arte na face da carta. O Corte Solar recebe aqui uma arte por nível de mentira (ilustrações de
 * outras cartas), para o teste não depender de quais arquivos de arte já existem. Escrito para rodar em emulador ou aparelho.
 */
class CardTierArtUiTest {
    @get:Rule val compose = createComposeRule()

    private val requested = mutableListOf<Pair<CardAbilityId, CardRank?>>()

    private val tierAssets = object : WorldVisualAssets by SolvarraVisualAssets {
        override fun hasTierArt(abilityId: CardAbilityId): Boolean = abilityId == CardAbilityId.CORTE_SOLAR
        override fun cardArtRes(abilityId: CardAbilityId, rank: CardRank?): Int {
            requested += abilityId to rank
            if (abilityId != CardAbilityId.CORTE_SOLAR) return SolvarraVisualAssets.cardArtRes(abilityId, null)
            return when (rank) {
                CardRank.BRONZE -> R.drawable.art_impacto_alvorecer
                CardRank.SILVER -> R.drawable.art_corte_do_ogro
                CardRank.GOLD -> R.drawable.art_cruz_do_amanhecer
                null -> R.drawable.art_corte_solar
            }
        }
    }
    private val tierWorld = SolvarraVisualTheme.copy(assets = tierAssets)

    @Composable private fun Phone(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            RessonanciaTheme(tierWorld) { Box(Modifier.size(360.dp, 640.dp)) { content() } }
        }
    }

    @Composable private fun CollectionHost(fontScale: Float) {
        val economy = remember { ProfileEconomy(null, CollectionProfile(collection = PlayerCollection(diamonds = 50))) }
        var collection by remember { mutableStateOf(economy.collection) }
        Phone(fontScale) {
            CollectionScreen(
                collection = collection,
                onPurchase = { id, purchaseId -> economy.purchase(id, purchaseId).also { collection = economy.collection } },
                onSaveDeck = { _, _ -> },
                onBack = {}
            )
        }
    }

    private fun closeOpeningDialogs() {
        if (compose.onAllNodesWithTag("insufficient-close").fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithTag("insufficient-close").performClick()
    }

    private fun tierPreviewFits(fontScale: Float) {
        compose.setContent { CollectionHost(fontScale) }
        closeOpeningDialogs()
        compose.onNodeWithTag("collection-card:CORTE_SOLAR").performClick()
        val detail = compose.onNodeWithTag("card-detail:CORTE_SOLAR").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("card-tier-art", useUnmergedTree = true).assertIsDisplayed()
        val boxes = listOf("BRONZE", "SILVER", "GOLD").map {
            compose.onNodeWithTag("card-tier-art:$it", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        for (box in boxes) {
            assertTrue("miniatura dentro do detalhe (x$fontScale): $box em $detail", box.left >= detail.left && box.right <= detail.right)
            assertEquals("as três miniaturas na mesma linha (x$fontScale)", boxes.first().top, box.top, 1f)
            assertEquals("as três colunas com a mesma largura (x$fontScale)", boxes.first().width, box.width, 1f)
        }
        assertTrue("Bronze, Prata e Ouro em ordem, sem sobrepor (x$fontScale)",
            boxes[0].right <= boxes[1].left && boxes[1].right <= boxes[2].left)
        // Os rótulos dos níveis saem inteiros: sem transbordo, sem linha elidida e em uma linha só.
        for (label in listOf("Bronze", "Prata", "Ouro")) {
            val nodes = compose.onAllNodesWithText(label, useUnmergedTree = true)
            nodes.fetchSemanticsNodes().indices.forEach { i ->
                nodes[i].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                    val layouts = mutableListOf<TextLayoutResult>()
                    assertTrue(action(layouts))
                    layouts.forEach { layout ->
                        assertFalse("\"$label\" transborda (x$fontScale)", layout.hasVisualOverflow)
                        assertEquals("\"$label\" em uma linha (x$fontScale)", 1, layout.lineCount)
                    }
                }
            }
        }
        compose.runOnIdle {
            assertTrue("a prévia pede a arte de cada nível", listOf(CardRank.BRONZE, CardRank.SILVER, CardRank.GOLD)
                .all { (CardAbilityId.CORTE_SOLAR to it) in requested })
        }
    }

    @Test fun collectionDetailShowsTheThreeTierArtsAtFont100() = tierPreviewFits(1f)
    @Test fun collectionDetailShowsTheThreeTierArtsAtFont150() = tierPreviewFits(1.5f)

    @Test fun collectionGridAndCardsWithoutTierArtKeepTheBaseArt() {
        compose.setContent { CollectionHost(1f) }
        closeOpeningDialogs()
        compose.onNodeWithTag("collection-card:CORTE_SOLAR").assertIsDisplayed()
        compose.runOnIdle {
            val asked = requested.filter { it.first == CardAbilityId.CORTE_SOLAR }
            assertTrue("a grade da Coleção desenha o Corte Solar", asked.isNotEmpty())
            assertTrue("a grade da Coleção pede a arte base (sem nível): $asked", asked.all { it.second == null })
        }
        // Carta sem arte de nível: o detalhe não mostra a prévia.
        compose.onNodeWithTag("collection-card:IMPACTO_ALVORECER").performClick()
        compose.onNodeWithTag("card-detail:IMPACTO_ALVORECER").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithTag("card-tier-art", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test fun cardFaceUsesTheArtOfItsRankAndLayersThePreviousOneOnlyDuringTheSwap() {
        var blend by mutableFloatStateOf(.4f)
        compose.setContent {
            RessonanciaTheme(tierWorld) {
                Box(Modifier.size(120.dp, 180.dp)) {
                    GameCardFace(BattleCardVisual(CardAbilityId.CORTE_SOLAR, CardRank.SILVER, HeroId.RHEN, listOf("promoted"),
                        rules = RulesetCatalogue.defaultRuleset), artFromRank = CardRank.BRONZE, artBlend = blend)
                }
            }
        }
        compose.onNodeWithTag("card-art:CORTE_SOLAR", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("card-art-previous", useUnmergedTree = true).assertExists()
        compose.runOnIdle {
            assertTrue("a face pede a arte do nível novo e a do anterior",
                (CardAbilityId.CORTE_SOLAR to CardRank.SILVER) in requested && (CardAbilityId.CORTE_SOLAR to CardRank.BRONZE) in requested)
            blend = 1f
        }
        compose.onNodeWithTag("card-art-previous", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("card-art:CORTE_SOLAR", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun finalSolvarraCardsRenderRealGameCardFaces() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                RessonanciaTheme {
                    Box(
                        Modifier
                            .size(360.dp, 640.dp)
                            .background(LocalWorldVisualTheme.current.background)
                            .padding(top = 56.dp, start = 8.dp, end = 8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameCardFace(
                                BattleCardVisual(CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE, HeroId.RHEN, listOf("gf"),
                                    rules = RulesetCatalogue.closedTestJourneyRuleset),
                                Modifier.size(110.dp, 165.dp)
                            )
                            GameCardFace(
                                BattleCardVisual(CardAbilityId.BIGORNA_FIRME, CardRank.BRONZE, HeroId.RHEN, listOf("bf"),
                                    rules = RulesetCatalogue.closedTestJourneyRuleset),
                                Modifier.size(110.dp, 165.dp)
                            )
                            GameCardFace(
                                BattleCardVisual(CardAbilityId.RUNA_DA_FISSURA, CardRank.BRONZE, HeroId.ILSA, listOf("rf"),
                                    rules = RulesetCatalogue.closedTestJourneyRuleset),
                                Modifier.size(110.dp, 165.dp)
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("card-art:GOLPE_DE_FORJA", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("card-art:BIGORNA_FIRME", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("card-art:RUNA_DA_FISSURA", useUnmergedTree = true).assertIsDisplayed()
        compose.waitForIdle()
        val shot = compose.onRoot().captureFromDisplay()
        try {
            val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "immersion-evidence")
                .apply { mkdirs() }
            File(folder, "cartas-solvarra-reais-360.png").outputStream().use {
                shot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally {
            shot.recycle()
        }
    }

    @Test fun finalSolvarraCardsHaveNoProvisionalBadgeInCollection() {
        compose.setContent {
            val economy = remember {
                ProfileEconomy(null, CollectionProfile(collection = PlayerCollection(diamonds = 50).unlock(CardAbilityId.RUNA_DA_FISSURA)))
            }
            var collection by remember { mutableStateOf(economy.collection) }
            RessonanciaTheme {
                Box(Modifier.size(360.dp, 640.dp).padding(top = 24.dp)) {
                    CollectionScreen(
                        collection = collection,
                        onPurchase = { id, purchaseId -> economy.purchase(id, purchaseId).also { collection = economy.collection } },
                        onSaveDeck = { _, _ -> },
                        onBack = {},
                        rules = RulesetCatalogue.closedTestJourneyRuleset
                    )
                }
            }
        }
        closeOpeningDialogs()
        for (card in listOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.BIGORNA_FIRME)) {
            compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-card:${card.name}"))
            compose.onNodeWithTag("collection-card:${card.name}").performClick()
            compose.onNodeWithTag("card-detail:${card.name}").assertIsDisplayed()
            assertTrue(compose.onAllNodesWithText("Arte provisória", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
            assertTrue(compose.onAllNodesWithTag("card-tier-art", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
            compose.onNodeWithTag("card-detail-close").performClick()
        }
        compose.onNodeWithTag("collection-tab:ILSA").performClick()
        compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-card:RUNA_DA_FISSURA"))
        compose.onNodeWithTag("collection-card:RUNA_DA_FISSURA").performClick()
        compose.onNodeWithTag("card-detail:RUNA_DA_FISSURA").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Arte provisória", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }
}
