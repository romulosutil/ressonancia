package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.alternativeLinePt
import br.com.ressonancia.prototype.ui.cardOwnerPt
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Ponte da dupla de ponta a ponta no app (eras-e-economia §2.6): a Ponte escolhida no passo de deck chega à luta e à repetição, fica no
 * perfil (lastBridge, na mesma gravação dos decks) e abre a próxima jornada; a Ponte não desbloqueada é recusada; e um save J.1 só vê as
 * cartas e a Ponte do J.1, sem apagar a escolha do perfil.
 */
class JourneyBridgeViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    private fun withProfile(dir: File, collection: PlayerCollection) {
        assertTrue(CollectionRepository(dir).saveAtomic(CollectionProfile(collection = collection)).isSuccess)
    }

    private fun RessonanciaViewModel.journey() = uiState.value.adventure!!.journey!!

    private fun bridgesOf(c: CombatState): Map<HeroId, List<CardAbilityId>> = HeroId.entries.associateWith { h ->
        HeroId.entries.flatMap { holder -> c.hero(holder).hand.flatMap { it.members } + c.hero(holder).drawPile + c.hero(holder).discardPile }
            .filter { it.owner == h && it.cardType == CardType.BRIDGE }.map { it.abilityId }
    }

    private fun baseDecks() = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it) }

    @Test fun confirmingTheDeckWithPonteDeGeadaRemembersItAndTheFightRetryAndNextJourneyUseIt() {
        val dir = folders.newFolder("geada")
        withProfile(dir, PlayerCollection().unlock(CardAbilityId.PONTE_DE_GEADA))
        var vm = vm(dir)
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, vm.uiState.value.collection.lastBridge)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 5L)
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, vm.journey().bridgeAbility)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.PONTE_DE_GEADA),
            JourneyDirector.availableBridges(vm.uiState.value.adventure!!))

        vm.confirmJourneyDeck(baseDecks(), CardAbilityId.PONTE_DE_GEADA)
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        assertEquals(CardAbilityId.PONTE_DE_GEADA, vm.journey().bridgeAbility)
        for ((h, bridges) in bridgesOf(vm.uiState.value.activeCombat!!)) assertEquals("$h", List(3) { CardAbilityId.PONTE_DE_GEADA }, bridges)
        // the profile remembers it (same atomic write as the decks), also after a restart
        assertEquals(CardAbilityId.PONTE_DE_GEADA, vm.uiState.value.collection.lastBridge)
        assertEquals(CardAbilityId.PONTE_DE_GEADA, vm(dir).uiState.value.collection.lastBridge)
        assertEquals(baseDecks(), vm(dir).uiState.value.collection.lastDeck)

        // "Repetir com Vida cheia" keeps the Ponte
        vm.retryCurrentFightWithFullHp()
        for ((h, bridges) in bridgesOf(vm.uiState.value.activeCombat!!)) assertEquals("$h", List(3) { CardAbilityId.PONTE_DE_GEADA }, bridges)

        // the saved journey resumes with it
        vm = vm(dir)
        vm.continueSavedAdventure()
        assertEquals(CardAbilityId.PONTE_DE_GEADA, vm.journey().bridgeAbility)

        // and the next new journey starts with the profile's Ponte, up to its first fight
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.ILSA, 6L)
        assertEquals(CardAbilityId.PONTE_DE_GEADA, vm.journey().bridgeAbility)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        vm.confirmJourneyDeck(baseDecks())
        for ((h, bridges) in bridgesOf(vm.uiState.value.activeCombat!!)) assertEquals("$h", List(3) { CardAbilityId.PONTE_DE_GEADA }, bridges)
    }

    @Test fun aPonteNotUnlockedIsRefusedAndNothingIsRemembered() {
        val dir = folders.newFolder("locked")
        val vm = vm(dir)
        vm.setJ4UnlockAllTechniquesForTest(false)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 5L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        val before = vm.uiState.value.adventure
        vm.confirmJourneyDeck(baseDecks(), CardAbilityId.PONTE_DE_GEADA)
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        assertNull(vm.uiState.value.activeCombat)
        assertNotNull(vm.uiState.value.statusToastMessage)
        assertEquals(before, vm(dir).uiState.value.adventure)
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, vm(dir).uiState.value.collection.lastBridge)
    }

    @Test fun aJ1SaveOffersOnlyJ1CardsAndTheBasePonteAndKeepsTheProfileChoice() {
        val dir = folders.newFolder("j1")
        val owned = PlayerCollection().unlock(CardAbilityId.PONTE_DE_GEADA).unlock(CardAbilityId.BIGORNA_FIRME)
            .setLastBridge(CardAbilityId.PONTE_DE_GEADA)
        withProfile(dir, owned)
        // A J.1 journey saved at its deck step (made before J.2 existed, for example).
        var adv = AdventureEngine.createNewJourney("adv_j1", "sess_j1", 9L, GameMode.SOLO_BOT, HeroId.RHEN,
            config = RulesetCatalogue.rulesetJ1, owned = HeroId.entries.associateWith { owned.unlockedFor(it) },
            decks = owned.deckSelection(RulesetCatalogue.rulesetJ1), provasEnabled = true)
        assertEquals("J.1 não tem a Geada", CardAbilityId.PONTE_FLAMEJANTE, adv.journey!!.bridgeAbility)
        adv = AdventureEngine.commitChoice(adv, "opt_j1_vila", "c1")
        assertEquals(JourneyPhase.DECK, adv.journey!!.phase)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "c1", savedAtEpochMs = 1L, adventure = adv,
            playtestReport = PlaytestReport(appVersion = "t", rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
                sessionId = adv.sessionId, adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        )).isSuccess)

        val vm = vm(dir)
        vm.continueSavedAdventure()
        val loaded = vm.uiState.value.adventure!!
        assertEquals("5.0-J.1", loaded.rulesetVersion)
        val config = RulesetCatalogue.configFor(loaded)
        // What the deck screen offers for this save (DeckSelectionScreen filters by the save's config).
        assertFalse(CardAbilityId.BIGORNA_FIRME in DeckRules.abilitiesFor(HeroId.RHEN, config))
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE), DeckRules.availableBridges(config, HeroId.entries.associateWith { owned.unlockedFor(it) }))
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE), JourneyDirector.availableBridges(loaded, HeroId.entries.associateWith { owned.unlockedFor(it) }))
        // A Bigorna deck is refused for the J.1 save; the base deck plays with the base Ponte.
        vm.confirmJourneyDeck(mapOf(HeroId.RHEN to listOf(CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.BIGORNA_FIRME, CardAbilityId.INVESTIDA_RUBRA)))
        assertNull(vm.uiState.value.activeCombat)
        vm.confirmJourneyDeck(baseDecks(), CardAbilityId.PONTE_FLAMEJANTE)
        for ((h, bridges) in bridgesOf(vm.uiState.value.activeCombat!!)) assertEquals("$h", List(3) { CardAbilityId.PONTE_FLAMEJANTE }, bridges)
        // No choice was offered, so the profile keeps the Geada for the next local journey.
        assertEquals(CardAbilityId.PONTE_DE_GEADA, vm(dir).uiState.value.collection.lastBridge)
    }

    @Test fun theDeckAndCollectionTextsNameTheAlternativeAndThePairsPonte() {
        assertEquals(null, alternativeLinePt(CardAbilityId.POSTURA_LEAO))
        val bigorna = alternativeLinePt(CardAbilityId.BIGORNA_FIRME)!!
        assertTrue(bigorna, bigorna.startsWith("Alternativa a Postura do Leão. Troca:"))
        assertTrue(alternativeLinePt(CardAbilityId.PONTE_DE_GEADA)!!.startsWith("Alternativa a Ponte Flamejante."))
        assertEquals("da dupla", cardOwnerPt(CardAbilityId.PONTE_DE_GEADA))
        assertEquals("da dupla", cardOwnerPt(CardAbilityId.PONTE_FLAMEJANTE))
        assertEquals("Rhen", cardOwnerPt(CardAbilityId.BIGORNA_FIRME))
        assertEquals(DeckSelection.default().bridgeAbility, RulesetCatalogue.defaultBridgeAbility)
    }
}
