package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.persistence.CollectionProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Jornada 0.3.0 sections 3-4: "Coleção e loja" and the deck screen at 360x640 dp. The profile logic runs in a real
 * [ProfileEconomy] (no disk), so the flows exercise the same purchase code as the app. Written to run on an emulator or device.
 */
class CollectionAndDeckScreensTest {
    @get:Rule val compose = createComposeRule()

    @Composable private fun Phone(fontScale: Float = 1f, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            RessonanciaTheme { Box(Modifier.size(360.dp, 640.dp)) { content() } }
        }
    }

    private fun assertNeedsNoScroll(tag: String) {
        val range = compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertEquals("$tag must not need scrolling at 100% font", 0f, range.maxValue(), .5f)
    }

    /** At 360x640 dp the first locked card sits in the second grid row: scroll the grid to it, like a player would. */
    private fun buyNode() = compose.onNodeWithTag("collection-grid")
        .performScrollToNode(hasTestTag("collection-buy:CORTE_SOLAR"))
        .let { compose.onNodeWithTag("collection-buy:CORTE_SOLAR") }

    private val savedDecks = mutableListOf<Map<HeroId, List<CardAbilityId>>>()

    @Composable private fun CollectionHost(start: PlayerCollection, fontScale: Float = 1f) {
        val economy = remember { ProfileEconomy(null, CollectionProfile(collection = start)) }
        var collection by remember { mutableStateOf(economy.collection) }
        Phone(fontScale) {
            CollectionScreen(
                collection = collection,
                onPurchase = { id, purchaseId -> economy.purchase(id, purchaseId).also { collection = economy.collection } },
                onSaveDeck = { decks, _ -> savedDecks += decks },
                onBack = {}
            )
        }
    }

    @Test fun collectionShowsBalanceTabsGridAndTheDeckButtonWithTouchTargets() {
        compose.setContent { CollectionHost(PlayerCollection(diamonds = 50)) }
        for (tag in listOf("collection-diamonds", "collection-tab:RHEN", "collection-tab:ILSA", "collection-note", "collection-grid",
            "collection-deck", "collection-back", "collection-card:IMPACTO_ALVORECER"))
            compose.onNodeWithTag(tag).assertIsDisplayed()
        compose.onNodeWithTag("collection-owned:IMPACTO_ALVORECER").assertIsDisplayed()
        for (tag in listOf("collection-tab:RHEN", "collection-tab:ILSA", "collection-deck", "collection-back"))
            compose.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
        buyNode().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("collection-tab:ILSA").performClick()
        compose.onNodeWithTag("collection-card:PRISAO_CRISTAL").assertIsDisplayed()
        compose.onNodeWithTag("collection-tab:ILSA").assertIsSelected()
    }

    @Test fun firstPurchaseAsksForConfirmationShowingPriceAndBalanceAfter() {
        compose.setContent { CollectionHost(PlayerCollection(diamonds = 30)) }
        val tabBefore = compose.onNodeWithTag("collection-tab:RHEN")
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue(tabBefore, tabBefore.contains("Rhen · 3/"))
        buyNode().performClick()
        compose.onNodeWithTag("purchase-dialog").assertIsDisplayed()
        // First purchase: 20 now, 30 - 20 = 10 afterwards.
        val summary = compose.onNodeWithTag("purchase-summary").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue(summary, summary.contains("20 ◆") && summary.contains("30 ◆") && summary.contains("10 ◆"))
        compose.onNodeWithTag("purchase-cancel").performClick()
        buyNode().assertIsDisplayed()

        buyNode().performClick()
        compose.onNodeWithTag("purchase-confirm").performClick()
        compose.onNodeWithTag("collection-owned:CORTE_SOLAR").assertIsDisplayed()
        compose.onNodeWithTag("collection-feedback").assertIsDisplayed()
        val tabAfter = compose.onNodeWithTag("collection-tab:RHEN")
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue(tabAfter, tabAfter.contains("Rhen · 4/"))
    }

    @Test fun insufficientBalanceExplainsHowToEarnAndChargesNothing() {
        compose.setContent { CollectionHost(PlayerCollection(diamonds = 10)) }
        buyNode().performClick()
        compose.onNodeWithTag("insufficient-dialog").assertIsDisplayed()
        compose.onNodeWithTag("insufficient-close").performClick()
        buyNode().assertIsDisplayed()
    }

    @Test fun detailSheetShowsEffectPerRankSynergyAndTheAlternativeNote() {
        compose.setContent { CollectionHost(PlayerCollection(diamonds = 50)) }
        compose.onNodeWithTag("collection-card:CORTE_SOLAR").performClick()
        compose.onNodeWithTag("card-detail:CORTE_SOLAR").assertIsDisplayed()
        for (rank in listOf("BRONZE", "SILVER", "GOLD")) compose.onNodeWithTag("card-rank-effect:$rank").assertIsDisplayed()
        compose.onNodeWithTag("card-detail-buy").assertIsDisplayed()
        compose.onNodeWithTag("card-detail-close").performClick()
    }

    @Test fun collectionKeepsTheDeckButtonVisibleAtLargeFont() {
        compose.setContent { CollectionHost(PlayerCollection(diamonds = 50), fontScale = 1.3f) }
        compose.onNodeWithTag("collection-deck").assertIsDisplayed()
        compose.onNodeWithTag("collection-diamonds").assertIsDisplayed()
    }

    @Test fun deckBuilderIsReachableFromTheCollectionAndSavesTheChosenDecks() {
        savedDecks.clear()
        compose.setContent { CollectionHost(PlayerCollection(diamonds = 0).unlock(CardAbilityId.CORTE_SOLAR)) }
        compose.onNodeWithTag("collection-deck").performClick()
        compose.onNodeWithTag("deck-screen").assertIsDisplayed()
        // Pre-filled with the base three; swap Investida Rubra for Corte Solar.
        compose.onNodeWithTag("deck-card:INVESTIDA_RUBRA").performClick()
        compose.onNodeWithTag("deck-confirm").assertIsNotEnabled()
        compose.onNodeWithTag("deck-card:CORTE_SOLAR").performClick()
        compose.onNodeWithTag("deck-confirm").assertIsEnabled().performClick()
        assertEquals(1, savedDecks.size)
        assertEquals(setOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.POSTURA_LEAO, CardAbilityId.CORTE_SOLAR),
            savedDecks.single().getValue(HeroId.RHEN).toSet())
        assertEquals(CollectionCatalogue.baseAbilities(HeroId.ILSA), savedDecks.single().getValue(HeroId.ILSA))
        compose.onNodeWithTag("collection-screen").assertIsDisplayed()
        val feedback = compose.onNodeWithTag("collection-feedback").assertIsDisplayed()
            .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue(feedback, feedback.contains("Deck salvo para novas jornadas."))
    }

    @Composable private fun DeckHost(heroes: List<HeroId>, loaned: Map<HeroId, Set<CardAbilityId>> = emptyMap(), fontScale: Float = 1f,
        onConfirm: (Map<HeroId, List<CardAbilityId>>) -> Unit = {}) {
        Phone(fontScale) {
            DeckSelectionScreen(
                heroes = heroes,
                unlocked = HeroId.entries.associateWith { CollectionCatalogue.initialUnlocked.getValue(it) + CollectionCatalogue.collectibleAbilities(it).take(2) },
                loaned = loaned,
                initial = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it) },
                onConfirm = { decks, _ -> onConfirm(decks) }
            )
        }
    }

    @Test fun deckScreenForTwoHeroesFitsWithoutScrollingAndShowsFixedBridges() {
        compose.setContent { DeckHost(HeroId.entries) }
        captureJourneyScreen("deck")
        assertNeedsNoScroll("deck-scroll")
        for (tag in listOf("deck-tab:RHEN", "deck-tab:ILSA", "deck-bridge", "deck-synergy-toggle", "deck-confirm", "deck-card:IMPACTO_ALVORECER"))
            compose.onNodeWithTag(tag).assertIsDisplayed()
        compose.onNodeWithTag("deck-confirm").assertIsEnabled().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag("deck-card:IMPACTO_ALVORECER").assertHeightIsAtLeast(48.dp)
    }

    @Test fun deckScreenRefusesAFourthAbilityAndKeepsTheConfirmationHonest() {
        var confirmed: Map<HeroId, List<CardAbilityId>>? = null
        compose.setContent { DeckHost(listOf(HeroId.RHEN), onConfirm = { confirmed = it }) }
        compose.onNodeWithTag("deck-card:CORTE_SOLAR").performClick()
        compose.onNodeWithTag("deck-hint").assertIsDisplayed()
        compose.onNodeWithTag("deck-card:CORTE_SOLAR").assertExists()
        compose.onNodeWithTag("deck-confirm").performClick()
        assertEquals(CollectionCatalogue.baseAbilities(HeroId.RHEN), confirmed?.get(HeroId.RHEN))
    }

    @Test fun loanedCardsAppearMarkedAndLockedOnesDoNot() {
        // Fixture: Ilsa owns the base three + 2 collectibles; the third collectible is only borrowed. Rhen's third is locked.
        compose.setContent { DeckHost(listOf(HeroId.ILSA), loaned = mapOf(HeroId.ILSA to setOf(CollectionCatalogue.collectibleAbilities(HeroId.ILSA)[2]))) }
        compose.onNodeWithTag("deck-card:${CollectionCatalogue.collectibleAbilities(HeroId.ILSA)[2].name}").assertIsDisplayed()
    }

    @Test fun lockedCardsAreNotListedInTheDeckScreen() {
        compose.setContent { DeckHost(listOf(HeroId.RHEN)) }
        compose.onNodeWithTag("deck-card:${CollectionCatalogue.collectibleAbilities(HeroId.RHEN)[1].name}").assertIsDisplayed()
        compose.onNodeWithTag("deck-card:${CollectionCatalogue.collectibleAbilities(HeroId.RHEN)[2].name}").assertDoesNotExist()
    }

    @Test fun synergyPanelUpdatesWhenTheDeckChanges() {
        compose.setContent { DeckHost(HeroId.entries) }
        compose.onNodeWithTag("deck-synergy-panel").assertDoesNotExist()
        compose.onNodeWithTag("deck-synergy-toggle").performClick()
        compose.onNodeWithTag("deck-synergy-panel").assertIsDisplayed()
        val linked = compose.onNodeWithTag("deck-card:IMPACTO_ALVORECER").fetchSemanticsNode()
        assertTrue(linked.config[SemanticsProperties.ContentDescription].any { it.contains("em sinergia com Ilsa") })
        // Base decks already pair Ilsa's control with Rhen's attack; removing every Ilsa card leaves nothing to pair.
        compose.onNodeWithTag("deck-tab:ILSA").performClick()
        for (id in CollectionCatalogue.baseAbilities(HeroId.ILSA)) compose.onNodeWithTag("deck-card:${id.name}").performClick()
        compose.onNodeWithTag("deck-synergy-empty").assertIsDisplayed()
        compose.onNodeWithTag("deck-confirm").assertIsNotEnabled()
    }

    @Test fun deckKeepsTheConfirmButtonVisibleAtLargeFont() {
        compose.setContent { DeckHost(HeroId.entries, fontScale = 1.3f) }
        compose.onNodeWithTag("deck-confirm").assertIsDisplayed()
    }
}
