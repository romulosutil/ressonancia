package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 0.7.0 Etapa 1 (Passo 5 / B9): o anúncio de técnica (cut-in sobre a arena) cabe em 360 dp sem cortar o nome mais longo
 * ("Transmutação de Batalha"), não bloqueia toque e mostra rótulo estático com movimento reduzido.
 */
class TechniqueCutInTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun longestTechniqueNameFitsIn360dpWithoutClipping() {
        val longName = "Transmutação de Batalha"
        val cue = TechniqueCutInCue(ordinal = 1, heroId = HeroId.ILSA, namePt = longName, rank = CardRank.GOLD,
            abilityId = CardAbilityId.NEVASCA_DE_DIAMANTES)
        compose.setContent {
            val density = LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                RessonanciaTheme {
                    Box(Modifier.size(360.dp, 640.dp).padding(horizontal = 12.dp, vertical = 10.dp)) {
                        TechniqueCutInBanner(
                            cue = cue,
                            reducedMotion = false,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("technique-cut-in").assertIsDisplayed()
        val nameNode = compose.onNodeWithTag("technique-cut-in-name", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(longName).assertIsDisplayed()
        val bounds = nameNode.getBoundsInRoot()
        assertTrue("largura do cut-in excede 360dp: ${bounds.right}", bounds.right <= 360.dp)
        assertTrue("margem esquerda inválida: ${bounds.left}", bounds.left >= 0.dp)
        val bannerNode = compose.onNodeWithTag("technique-cut-in").fetchSemanticsNode()
        assertFalse("cut-in não pode interceptar cliques", SemanticsActions.OnClick in bannerNode.config)
    }

    @Test
    fun reducedMotionRendersStaticLabelWithoutMotion() {
        val cue = TechniqueCutInCue(ordinal = 2, heroId = HeroId.RHEN, namePt = "Onda do Sol Nascente", rank = CardRank.SILVER,
            abilityId = CardAbilityId.ONDA_DO_SOL_NASCENTE)
        compose.setContent {
            RessonanciaTheme {
                Box(Modifier.size(360.dp, 640.dp).padding(12.dp)) {
                    TechniqueCutInBanner(cue = cue, reducedMotion = true)
                }
            }
        }
        compose.onNodeWithTag("technique-cut-in").assertIsDisplayed()
        compose.onNodeWithText("Onda do Sol Nascente").assertIsDisplayed()
        val match = compose.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.LiveRegion))
        assertEquals(1, match.fetchSemanticsNodes().size)
    }
}
