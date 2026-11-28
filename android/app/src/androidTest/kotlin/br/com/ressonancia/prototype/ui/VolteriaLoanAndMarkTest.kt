package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.DelayedStrike
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * 0.6.0 Etapa 5, Passo 5, at 360x640 dp: the deck screen with a técnica de Voltéria loaned for the journey (the "Emprestada" seal, the
 * confirmation that keeps it) and the Alvorada Dupla lent as the Ponte da dupla; the Sentença's mark on an enemy of the stage, visible
 * and described for TalkBack. Written to run on an emulator or device.
 */
class VolteriaLoanAndMarkTest {
    @get:Rule val compose = createComposeRule()

    @Test fun theDeckScreenMarksTheLoanedTechniqueAndTheConfirmationKeepsIt() {
        val loaned = CardAbilityId.CANHAO_DE_FORJA
        var confirmed: Pair<Map<HeroId, List<CardAbilityId>>, CardAbilityId>? = null
        compose.setContent {
            RessonanciaTheme {
                Box(Modifier.size(360.dp, 640.dp)) {
                    DeckSelectionScreen(
                        heroes = HeroId.entries,
                        unlocked = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it).toSet() },
                        loaned = mapOf(HeroId.RHEN to setOf(loaned)),
                        initial = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it) },
                        onConfirm = { decks, bridge -> confirmed = decks to bridge },
                        config = RulesetCatalogue.localJourneyRuleset,
                        loanedBridges = setOf(CardAbilityId.ALVORADA_DUPLA)
                    )
                }
            }
        }
        compose.onNodeWithTag("deck-loaned:${loaned.name}", useUnmergedTree = true).assertExists()
        // Swap the base card it replaces for the loaned técnica.
        compose.onNodeWithTag("deck-card:${CardAbilityId.IMPACTO_ALVORECER.name}").performClick()
        compose.onNodeWithTag("deck-card:${loaned.name}").assertIsDisplayed().performClick()
        val description = compose.onNodeWithTag("deck-card:${loaned.name}").fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(description, description.contains("emprestada para esta jornada"))
        // The pair's Ponte: the lent Alvorada is the second choice of the seal, marked "Emprestada".
        compose.onNodeWithTag("deck-bridge").assertIsDisplayed().performClick()
        compose.onNodeWithTag("deck-bridge-loaned", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("deck-confirm").assertIsDisplayed().performClick()
        val (decks, bridge) = confirmed!!
        assertTrue("a técnica emprestada não some na confirmação: $decks", loaned in decks.getValue(HeroId.RHEN))
        assertEquals(3, decks.getValue(HeroId.RHEN).size)
        assertEquals(CardAbilityId.ALVORADA_DUPLA, bridge)
    }

    @Test fun theSentencaMarkShowsOnTheEnemyAndIsDescribedForTalkBack() {
        val base = GameEngine.setupCombat("mark", "a1", 7L, listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA),
            config = RulesetCatalogue.rulesetJ2)
        val marked = base.enemies.first()
        val mark = DelayedStrike(effectId = "t1:1:ilsa_sentenca", ownerHeroId = HeroId.ILSA, sourceLabelPt = "Sentença em Contagem (Bronze)",
            baseDamage = 10, order = 1, markedOnTurn = base.turnNumber)
        val state = base.copy(enemies = base.enemies.map { if (it.instanceId == marked.instanceId) it.copy(delayedStrikes = listOf(mark)) else it })
        compose.setContent {
            RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) { BattlefieldStage(state, HeroId.ILSA, true, Modifier.fillMaxSize()) } }
        }
        val node = compose.onNodeWithTag("enemy-delayed-mark:${marked.instanceId}", useUnmergedTree = true).assertIsDisplayed()
        val description = node.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(description, description.contains("Sentença em Contagem de Ilsa: detona no fim do turno"))
        val other = state.enemies[1].instanceId
        compose.onNodeWithTag("enemy-delayed-mark:$other", useUnmergedTree = true).assertDoesNotExist()
    }
}
