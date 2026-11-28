package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyState
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.persistence.CollectionProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Etapa 6 (B6.9) a 360x640 dp: o detalhe da carta mostra a fonte do direito embaixo da linha de estado ("Carta inicial", "Comprada com
 * Diamantes"); no mercador da jornada, a carta emprestada diz "Emprestada até o fim desta jornada" e continua com preço e botão; a linha
 * "Eras abertas" só aparece na Coleção de quem tem Voltéria. A compra roda num [ProfileEconomy] real (sem disco). Escrito para emulador ou
 * aparelho; nesta etapa foi só compilado.
 */
class CardSourceDetailTest {
    @get:Rule val compose = createComposeRule()

    @Composable private fun Phone(content: @Composable () -> Unit) {
        RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) { content() } }
    }

    @Composable private fun Host(start: PlayerCollection, merchant: Boolean = false, journey: JourneyState? = null, volteria: Boolean = false) {
        val economy = remember { ProfileEconomy(null, CollectionProfile(collection = start)) }
        var collection by remember { mutableStateOf(economy.collection) }
        Phone {
            CollectionScreen(
                collection = collection,
                onPurchase = { id, purchaseId -> economy.purchase(id, purchaseId).also { collection = economy.collection } },
                onSaveDeck = { _, _ -> },
                onBack = {},
                merchant = merchant,
                volteriaUnlocked = volteria,
                journeyEntitlements = journey?.let { ProfileEntitlements.ofJourney(collection, it) }
            )
        }
    }

    private fun text(tag: String): String =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }

    private fun openDetail(id: CardAbilityId) {
        compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-card:${id.name}"))
        compose.onNodeWithTag("collection-card:${id.name}").performClick()
        compose.onNodeWithTag("card-detail:${id.name}").assertIsDisplayed()
    }

    @Test fun theDetailOfAnOwnedCardShowsWhereItCameFrom() {
        compose.setContent { Host(PlayerCollection(diamonds = 0).unlock(CardAbilityId.CORTE_SOLAR)) }
        openDetail(CardAbilityId.IMPACTO_ALVORECER)
        compose.onNodeWithTag("card-detail-source").assertIsDisplayed()
        assertEquals(CARD_SOURCE_BASE_PT, text("card-detail-source"))
        compose.onNodeWithTag("card-detail-close").performClick()

        openDetail(CardAbilityId.CORTE_SOLAR)
        assertEquals("Na coleção · 3 cópias", text("card-detail-status"))
        assertEquals(CARD_SOURCE_DIAMONDS_PT, text("card-detail-source"))
    }

    @Test fun aLoanedCardAtTheMerchantSaysUntilWhenAndKeepsItsPrice() {
        val journey = AdventureEngine.createNewJourney("adv_src", "sess_src", 7L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.world1,
            RulesetCatalogue.localJourneyRuleset).journey!!.copy(loaned = mapOf(HeroId.RHEN to listOf(CardAbilityId.CORTE_SOLAR)))
        compose.setContent { Host(PlayerCollection(diamonds = 50), merchant = true, journey = journey) }
        compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-loaned:CORTE_SOLAR"))
        compose.onNodeWithTag("collection-loaned:CORTE_SOLAR").assertIsDisplayed()
        compose.onNodeWithTag("collection-buy:CORTE_SOLAR").assertIsDisplayed()
        openDetail(CardAbilityId.CORTE_SOLAR)
        assertEquals(CARD_SOURCE_LOAN_PT, text("card-detail-source"))
        compose.onNodeWithTag("card-detail-buy").assertIsDisplayed().performClick()
        compose.onNodeWithTag("purchase-confirm").performClick()
        // Comprada no mesmo mercador: o direito mais durável vence.
        openDetail(CardAbilityId.CORTE_SOLAR)
        assertEquals(CARD_SOURCE_DIAMONDS_PT, text("card-detail-source"))
    }

    @Test fun theOpenErasLineShowsOnlyWithVolteria() {
        var volteria by mutableStateOf(false)
        compose.setContent { Host(PlayerCollection(), volteria = volteria) }
        compose.onNodeWithTag("collection-open-eras").assertDoesNotExist()
        volteria = true
        compose.waitForIdle()
        compose.onNodeWithTag("collection-open-eras").assertIsDisplayed()
        assertEquals(OPEN_ERAS_PT, text("collection-open-eras"))
    }
}
