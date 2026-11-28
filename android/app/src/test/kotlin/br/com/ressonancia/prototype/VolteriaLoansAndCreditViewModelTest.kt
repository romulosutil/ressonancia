package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.EraPayability
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.economy.DiscoveryView
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerOrigin
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.DiscoveryStatus
import br.com.ressonancia.prototype.ui.OUT_OF_SHOP_LABEL_PT
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.VOLTERIA_COLLECTION_NOTE_PT
import br.com.ressonancia.prototype.ui.VOLTERIA_COLLECTION_SECTION_PT
import br.com.ressonancia.prototype.ui.VOLTERIA_LOAN_NOTE_PT
import br.com.ressonancia.prototype.ui.deckBridgeChoices
import br.com.ressonancia.prototype.ui.deckConfirmationOrder
import br.com.ressonancia.prototype.ui.discoveryLineOf
import br.com.ressonancia.prototype.ui.discoveryRewardPt
import br.com.ressonancia.prototype.ui.journeyEndRewardTextsPt
import br.com.ressonancia.prototype.ui.loanedCardsEndLinesPt
import br.com.ressonancia.prototype.ui.postFightLoanConsequencePt
import br.com.ressonancia.prototype.ui.postFightLoanViewOf
import br.com.ressonancia.prototype.ui.volteriaTechniquesShown
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 0.6.0 Etapa 5, Passo 5 (B5.9, B5.10, B5.11 e B5.13 no app): o empréstimo pós-luta de Voltéria no solo (só o herói humano confirma; o bot
 * já escolheu no motor) e na dupla (Rhen, depois Ilsa, cada um o seu), a retomada no ponto certo depois de reabrir o app, a técnica
 * emprestada que chega à luta pela confirmação do deck (nunca descartada), a Alvorada Dupla emprestada pela oficina no seletor de Ponte,
 * a seção "Técnicas de Voltéria" da Coleção só para quem tem Voltéria e o crédito retroativo das chaves do Códex (dormente enquanto
 * Voltéria não paga; com uma tabela de eras injetada em que ela paga: o crédito, a idempotência, luta e crédito nas duas ordens com um
 * pagamento só, a marca de visita sem linha e a tela de descoberta mostrando a chave como paga).
 */
class VolteriaLoansAndCreditViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    /** Voltéria paying (B5.13): an injected table of eras, the catalogue untouched. */
    private val volteriaPays: EraPayability =
        EraCatalogue.payabilityOf(EraCatalogue.eras.map { if (it.id == EraCatalogue.FUTURO_VOLTERIA) it.copy(payable = true) else it })

    private fun vm(dir: File, payability: EraPayability = EraCatalogue.payability) =
        RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir), eraPayability = payability)

    private val route = mapOf(0 to "opt_v1_mercado", 1 to "opt_v2_bonde", 2 to "opt_v3_ponte", 3 to "opt_v4_executor", 4 to "opt_v5_aurora")

    /**
     * Engine-only fast forward of a Voltéria journey until [stop]; each fight on the way is won, each pick takes its first option (the
     * post-fight loan included, through the engine's own command).
     */
    private fun volteriaUntil(mode: GameMode, human: HeroId, seed: Long = 20261103L, stop: (AdventureState) -> Boolean): AdventureState {
        var adv = AdventureEngine.createNewJourney("adv_pl_${mode.name}_${human.name}", "sess_pl", seed, mode, human, JourneyCatalogue.volteria,
            RulesetCatalogue.localJourneyRuleset, provasEnabled = true)
        var guard = 0
        while (!stop(adv) && guard++ < 200) {
            val j = adv.journey!!
            adv = when (j.phase) {
                JourneyPhase.SCENE -> AdventureEngine.commitChoice(adv, route.getValue(j.actIndex), "fx_c$guard")
                JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "fx_o$guard")
                JourneyPhase.POST_FIGHT_LOAN_PICK -> JourneyDirector.commitPostFightLoanOption(adv,
                    JourneyDirector.POST_LOAN_PREFIX + JourneyDirector.postFightLoanCandidates(adv).first().code, "fx_p$guard")
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(adv, JourneyDirector.OPT_MERCHANT_DONE, "fx_m$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "fx_d$guard")
                JourneyPhase.COMBAT -> JourneyDirector.confirmVictory(adv.copy(activeCombat = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)),
                    "fx_v$guard", RulesetCatalogue.configFor(adv))
                JourneyPhase.PUZZLE, JourneyPhase.FINISHED -> error("fixture: ${j.phase}")
            }
        }
        assertTrue("o fixture parou onde devia", stop(adv))
        return adv
    }

    /** The first fight of the journey (act 1, the Mercado), won and not confirmed yet. */
    private fun firstFightWon(mode: GameMode, human: HeroId): AdventureState =
        volteriaUntil(mode, human) { it.journey!!.phase == JourneyPhase.COMBAT }
            .let { it.copy(activeCombat = it.activeCombat!!.copy(phase = CombatPhase.VICTORY)) }

    private fun save(dir: File, adv: AdventureState) {
        val report = PlaytestReport(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion, sessionId = adv.sessionId,
            adventureId = adv.adventureId, adventureSeed = adv.seed, mode = adv.mode, humanHero = adv.humanHero)
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = adv.rulesetVersion, contentVersion = adv.contentVersion,
            lastCommitId = "fixture", savedAtEpochMs = 0L, adventure = adv, playtestReport = report)).isSuccess)
    }

    private fun reopened(dir: File, payability: EraPayability = EraCatalogue.payability): RessonanciaViewModel =
        vm(dir, payability).also { it.continueSavedAdventure() }

    private fun RessonanciaViewModel.adventure() = uiState.value.adventure!!
    private fun RessonanciaViewModel.journey() = adventure().journey!!

    private fun isVolteriaTechnique(card: CardAbilityId) = RulesetCatalogue.cardDefinitionOrNull(card)?.eraId == EraCatalogue.FUTURO_VOLTERIA

    // ---------------------------------------------------------------- empréstimo pós-luta

    @Test fun soloTheHumanHeroPicksOneOfItsTwoTechniquesAndTheBotHeroAlreadyCarriesItsOwnInItsDeck() {
        val dir = folders.newFolder("solo")
        save(dir, firstFightWon(GameMode.SOLO_BOT, HeroId.ILSA))
        val vm = reopened(dir)
        vm.confirmVictoryAndContinueAdventure()
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, vm.journey().phase)
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
        val view = postFightLoanViewOf(vm.adventure())!!
        // Rhen (the bot) picked first in the engine, and its card took the slot of its alternativeTo in its deck.
        assertEquals(HeroId.ILSA, view.hero)
        assertNull("no solo, ninguém espera depois", view.nextHero)
        assertFalse(view.passDevice)
        val botCard = vm.journey().loanedFor(HeroId.RHEN).single()
        assertTrue(isVolteriaTechnique(botCard))
        assertTrue("a carta do bot entra no deck dele", botCard in vm.journey().decks.getValue(HeroId.RHEN))
        assertEquals("Rhen leva emprestada: ${RulesetCatalogue.cardDefinition(botCard, RulesetCatalogue.localJourneyRuleset).namePt}.", view.botNotePt)
        // Two técnicas of Ilsa, each with its card, its trade and its synergy (catalogue data).
        assertEquals(2, view.cards.size)
        for (card in view.cards) {
            assertEquals(HeroId.ILSA, CollectionCatalogue.ownerOf(card.card))
            assertTrue(isVolteriaTechnique(card.card))
            assertNotNull(card.tradeoffPt)
            assertNotNull(card.synergyPt)
            assertTrue(card.alternativePt!!.startsWith("Alternativa a "))
        }
        assertEquals("Prêmio da luta: escolha uma técnica de Voltéria emprestada até o fim da jornada.", view.promptPt)
        assertEquals("Vez de Ilsa", view.turnPt)
        val pick = view.cards.last()
        assertEquals("Empresta ${pick.namePt} a Ilsa até o fim da jornada; não entra na coleção. $VOLTERIA_LOAN_NOTE_PT",
            postFightLoanConsequencePt(HeroId.ILSA, pick))

        vm.confirmPostFightLoan(pick.card)
        assertNotEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, vm.journey().phase)
        assertEquals(listOf(pick.card), vm.journey().loanedFor(HeroId.ILSA))
        assertFalse("o humano escolhe, mas a carta não troca sozinha no deck dele", pick.card in (vm.journey().decks[HeroId.ILSA] ?: emptyList()))
        assertFalse("um empréstimo nunca entra na coleção", vm.uiState.value.collection.isUnlocked(pick.card))
        // Replaying the same confirmation (double tap, reopening) lends nothing more.
        val after = vm.adventure()
        vm.confirmPostFightLoan(pick.card)
        assertEquals(after, vm.adventure())
        assertEquals(after, reopened(dir).adventure())
    }

    @Test fun soloWithRhenTheHumanPicksFirstAndTheBotsPickFollowsAtOnce() {
        val dir = folders.newFolder("solo_rhen")
        save(dir, firstFightWon(GameMode.SOLO_BOT, HeroId.RHEN))
        val vm = reopened(dir)
        vm.confirmVictoryAndContinueAdventure()
        val view = postFightLoanViewOf(vm.adventure())!!
        assertEquals(HeroId.RHEN, view.hero)
        assertNull("Ilsa (bot) ainda não escolheu", view.botNotePt)
        // The bot's hero cannot be confirmed by the human player.
        val before = vm.adventure()
        vm.confirmPostFightLoan(CollectionCatalogue.collectibleAbilities(HeroId.ILSA).first(::isVolteriaTechnique))
        assertEquals(before, vm.adventure())
        vm.confirmPostFightLoan(view.cards.first().card)
        assertEquals(listOf(view.cards.first().card), vm.journey().loanedFor(HeroId.RHEN))
        assertEquals("o bot escolheu logo depois", 1, vm.journey().loanedFor(HeroId.ILSA).count(::isVolteriaTechnique))
        assertTrue(vm.journey().pendingPostFightLoans.isEmpty())
    }

    @Test fun duoRhenThenIlsaEachConfirmsItsOwnAndReopeningTheAppResumesAtIlsasTurn() {
        val dir = folders.newFolder("dupla")
        save(dir, firstFightWon(GameMode.LOCAL_DUO, HeroId.RHEN))
        val vm = reopened(dir)
        vm.confirmVictoryAndContinueAdventure()
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, vm.journey().phase)
        val rhenView = postFightLoanViewOf(vm.adventure())!!
        assertEquals(HeroId.RHEN, rhenView.hero)
        assertEquals(HeroId.ILSA, rhenView.nextHero)
        assertEquals("Vez de Rhen · depois, Ilsa", rhenView.turnPt)
        assertTrue("a dupla passa o aparelho", rhenView.passDevice)
        assertNull(rhenView.botNotePt)
        val ilsaOffer = vm.journey().pendingPostFightLoans[1].candidates
        val rhenPick = rhenView.cards.first().card
        vm.confirmPostFightLoan(rhenPick)
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, vm.journey().phase)
        assertEquals(listOf(rhenPick), vm.journey().loanedFor(HeroId.RHEN))
        assertTrue("Ilsa ainda não escolheu", vm.journey().loanedFor(HeroId.ILSA).isEmpty())

        // The app is closed and opened again: the same step, Ilsa's turn, the same two cards, Rhen's pick kept.
        val again = reopened(dir)
        assertEquals(AppScreen.ADVENTURE_SCENE, again.uiState.value.currentScreen)
        assertEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, again.journey().phase)
        val ilsaView = postFightLoanViewOf(again.adventure())!!
        assertEquals(HeroId.ILSA, ilsaView.hero)
        assertNull(ilsaView.nextHero)
        assertEquals(ilsaOffer, ilsaView.cards.map { it.card })
        assertEquals(listOf(rhenPick), again.journey().loanedFor(HeroId.RHEN))
        // Rhen's pick replayed now changes nothing (it is Ilsa's turn).
        val before = again.adventure()
        again.confirmPostFightLoan(rhenPick)
        assertEquals(before, again.adventure())

        again.confirmPostFightLoan(ilsaOffer.last())
        assertNotEquals(JourneyPhase.POST_FIGHT_LOAN_PICK, again.journey().phase)
        assertEquals(listOf(ilsaOffer.last()), again.journey().loanedFor(HeroId.ILSA))
        assertEquals(listOf(rhenPick), again.journey().loanedFor(HeroId.RHEN))
        // The next choice of the pair (the blessing, voted by both) is not blocked by the loan's command ids.
        assertEquals(JourneyPhase.PERK_PICK, again.journey().phase)
        val option = AdventureEngine.currentValidatedScene(again.adventure()).options.first().optionId
        again.selectNarrativeOptionInSoloOrConfirm(option)
        again.unlockDuoNarrativeVotePassScreen()
        again.selectNarrativeOptionInSoloOrConfirm(option)
        assertEquals(JourneyPhase.SCENE, again.journey().phase)
        assertEquals(1, again.journey().actIndex)
    }

    // ---------------------------------------------------------------- deck com técnica emprestada e Ponte emprestada

    @Test fun theLoanedTechniqueReachesTheFightThroughTheDeckConfirmationNeverDropped() {
        val dir = folders.newFolder("deck_emprestada")
        // Act 2's deck step, after the act 1 loans (Rhen human: his first offer card).
        save(dir, volteriaUntil(GameMode.SOLO_BOT, HeroId.RHEN) { it.journey!!.actIndex == 1 && it.journey!!.phase == JourneyPhase.DECK })
        val vm = reopened(dir)
        val loaned = vm.journey().loanedFor(HeroId.RHEN).single()
        val alt = RulesetCatalogue.cardDefinition(loaned, RulesetCatalogue.localJourneyRuleset).alternativeTo!!
        val rhenDeck = CollectionCatalogue.baseAbilities(HeroId.RHEN).map { if (it == alt) loaned else it }
        assertTrue("o deck tem a emprestada", loaned in rhenDeck)
        // The deck screen's confirmation keeps every chosen card (the loaned one included), in catalogue order.
        assertEquals(rhenDeck.toSet(), deckConfirmationOrder(HeroId.RHEN, rhenDeck.reversed()).toSet())
        assertEquals(3, deckConfirmationOrder(HeroId.RHEN, rhenDeck).size)
        val decks = mapOf(HeroId.RHEN to deckConfirmationOrder(HeroId.RHEN, rhenDeck),
            HeroId.ILSA to JourneyDirector.effectiveDeck(vm.adventure(), HeroId.ILSA))
        vm.confirmJourneyDeck(decks)
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        val combat = vm.adventure().activeCombat!!
        val rhenCards = (combat.rhen.hand.flatMap { it.members } + combat.rhen.drawPile + combat.rhen.discardPile).map { it.abilityId }
        assertTrue("a técnica emprestada está na luta", loaned in rhenCards)
        assertFalse(alt in rhenCards)
        assertEquals(decks.getValue(HeroId.RHEN).toSet(), vm.journey().decks.getValue(HeroId.RHEN).toSet())
        // The profile never keeps a loaned card as its last deck.
        assertFalse(loaned in (vm.uiState.value.collection.lastDeck[HeroId.RHEN] ?: emptyList()))
    }

    @Test fun theAlvoradaLentByTheWorkshopIsInThePonteSelectorAndReachesTheFight() {
        val dir = folders.newFolder("alvorada")
        save(dir, volteriaUntil(GameMode.SOLO_BOT, HeroId.RHEN) { it.journey!!.actIndex == 3 && it.journey!!.phase == JourneyPhase.DECK })
        val vm = reopened(dir)
        val adv = vm.adventure()
        assertEquals(listOf(CardAbilityId.ALVORADA_DUPLA), JourneyDirector.loanedBridges(adv))
        val unlocked = HeroId.entries.associateWith { vm.uiState.value.collection.unlockedFor(it) }
        val config = RulesetCatalogue.configFor(adv)
        assertEquals(listOf(CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.ALVORADA_DUPLA),
            deckBridgeChoices(config, unlocked, JourneyDirector.loanedBridges(adv).toSet()))
        assertFalse("sem o empréstimo, o seletor não a mostra", CardAbilityId.ALVORADA_DUPLA in deckBridgeChoices(config, unlocked, emptySet()))
        // The Ponte in use does not switch by itself.
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, JourneyDirector.effectiveBridge(adv))
        val decks = HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adv, it) }
        vm.confirmJourneyDeck(decks, CardAbilityId.ALVORADA_DUPLA)
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        val combat = vm.adventure().activeCombat!!
        val bridges = HeroId.entries.flatMap { h -> combat.hero(h).hand.flatMap { it.members } + combat.hero(h).drawPile + combat.hero(h).discardPile }
            .filter { it.cardType == CardType.BRIDGE }.map { it.abilityId }.toSet()
        assertEquals(setOf(CardAbilityId.ALVORADA_DUPLA), bridges)
        assertEquals("a Ponte emprestada não vai para o perfil", CardAbilityId.PONTE_FLAMEJANTE, vm.uiState.value.collection.lastBridge)
        assertFalse(vm.uiState.value.collection.isUnlocked(CardAbilityId.ALVORADA_DUPLA))
    }

    @Test fun theEndOfAVolteriaJourneyListsTheLoansWithTheVolteriaSentence() {
        val adv = volteriaUntil(GameMode.SOLO_BOT, HeroId.RHEN) { it.journey!!.phase == JourneyPhase.FINISHED }
        val lines = loanedCardsEndLinesPt(adv)
        assertEquals(VOLTERIA_LOAN_NOTE_PT, lines.note)
        assertEquals("Fora da loja nesta versão: só emprestada em Voltéria.", VOLTERIA_LOAN_NOTE_PT)
        assertTrue(lines.lines.toString(), lines.lines.contains("Alvorada Dupla · da dupla"))
        assertTrue(lines.lines.any { it.endsWith(" · Rhen") } && lines.lines.any { it.endsWith(" · Ilsa") })
        // A journey of the Presente keeps its sentence.
        val presente = AdventureEngine.createNewJourney("adv_pr", "sess_pr", 3L, GameMode.SOLO_BOT, HeroId.RHEN, JourneyCatalogue.world1,
            RulesetCatalogue.localJourneyRuleset)
        assertEquals("Nenhuma carta emprestada. Só a loja desbloqueia para sempre.", loanedCardsEndLinesPt(presente).note)
    }

    // ---------------------------------------------------------------- Coleção

    @Test fun theCollectionListsTheTechniquesOfVolteriaOnlyForWhoeverHasVolteria() {
        val collection = PlayerCollection()
        assertTrue(volteriaTechniquesShown(HeroId.RHEN, collection, volteriaUnlocked = false).isEmpty())
        assertTrue(volteriaTechniquesShown(null, collection, volteriaUnlocked = false).isEmpty())
        val rhen = volteriaTechniquesShown(HeroId.RHEN, collection, volteriaUnlocked = true)
        val ilsa = volteriaTechniquesShown(HeroId.ILSA, collection, volteriaUnlocked = true)
        assertEquals(6, rhen.size)
        assertEquals(6, ilsa.size)
        assertTrue((rhen + ilsa).all { isVolteriaTechnique(it) && !CollectionCatalogue.isForSale(it) })
        assertTrue(rhen.all { CollectionCatalogue.ownerOf(it) == HeroId.RHEN })
        assertEquals(listOf(CardAbilityId.ALVORADA_DUPLA), volteriaTechniquesShown(null, collection, volteriaUnlocked = true))
        assertEquals("Técnicas de Voltéria", VOLTERIA_COLLECTION_SECTION_PT)
        assertEquals("Fora da loja nesta versão. Chegam emprestadas na jornada de Voltéria.", VOLTERIA_COLLECTION_NOTE_PT)
        assertEquals("Fora da loja", OUT_OF_SHOP_LABEL_PT)

        // Through the ViewModel: a fresh profile does not have Voltéria; one that finished the Presente does.
        val fresh = vm(folders.newFolder("fresco"))
        assertFalse(fresh.uiState.value.volteriaUnlocked)
        val dir = folders.newFolder("liberado")
        assertTrue(CollectionRepository(dir).saveAtomic(CollectionProfile(collection = PlayerCollection(
            redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)))).isSuccess)
        val unlocked = vm(dir)
        assertTrue(unlocked.uiState.value.volteriaUnlocked)
        assertEquals(rhen, volteriaTechniquesShown(HeroId.RHEN, unlocked.uiState.value.collection, unlocked.uiState.value.volteriaUnlocked))
    }

    // ---------------------------------------------------------------- crédito retroativo (B5.13)

    private val fight = AchievementCatalogue.volteria.first { it.kind == AchievementKind.FIGHT && it.engineKey == "mercado" }
    private val visit = AchievementCatalogue.volteria.first { AchievementCatalogue.isVisit(it) }
    private val echo = AchievementCatalogue.volteria.first { it.kind == AchievementKind.SCENE && !AchievementCatalogue.isVisit(it) }
    private val fightEvent = JourneyRewardEvent("journey:adv_old:1:act1:mercado", VictoryRewardKind.COMMON)

    private fun pilotDir(name: String, keys: List<String>): File = folders.newFolder(name).also {
        assertTrue(CollectionRepository(it).saveAtomic(CollectionProfile(codexSeen = keys.sorted())).isSuccess)
    }

    @Test fun theCreditIsDormantWhileVolteriaPaysNothing() {
        val dir = pilotDir("dormente", listOf(fight.key, visit.key, echo.key))
        val vm = vm(dir)
        vm.reloadFromDisk()
        assertEquals(0, vm.uiState.value.collection.diamonds)
        assertTrue(vm.uiState.value.collection.redeemedAchievementKeys.isEmpty())
        assertTrue(vm.uiState.value.diamondLedger.isEmpty())
    }

    @Test fun withVolteriaPayingTheSeenKeysPayOnceByKeyInOneWriteAndTheVisitMarkMakesNoLine() {
        assertTrue(fight.amount > 0)
        assertEquals(0, visit.amount)
        assertTrue(echo.amount > 0)
        assertEquals(fight.key, AchievementCatalogue.keyFor(fightEvent, JourneyCatalogue.volteria)!!.key)
        val dir = pilotDir("credito", listOf(fight.key, visit.key, echo.key))
        val vm = vm(dir, volteriaPays) // init reads the disk: the credit runs there
        val ledger = vm.uiState.value.diamondLedger
        assertEquals(fight.amount + echo.amount, vm.uiState.value.collection.diamonds)
        assertEquals(setOf(fight.key, echo.key), vm.uiState.value.collection.redeemedAchievementKeys)
        assertEquals(listOf(fight.key, echo.key).sorted(), ledger.map { it.entryId }.sorted())
        assertTrue(ledger.all { it.origin == LedgerOrigin.GAME })
        assertEquals(fight.amount, ledger.single { it.entryId == fight.key }.amount)
        assertTrue("a marca de visita não gera linha", ledger.none { it.entryId == visit.key })
        // On disk, in the same file.
        val disk = (CollectionRepository(dir).load()).profile
        assertEquals(vm.uiState.value.collection, disk.collection)
        assertEquals(ledger, disk.ledger)

        // Idempotent: reloading and reopening pay nothing more.
        vm.reloadFromDisk()
        vm.reloadFromDisk()
        val again = vm(dir, volteriaPays)
        assertEquals(fight.amount + echo.amount, again.uiState.value.collection.diamonds)
        assertEquals(2, again.uiState.value.diamondLedger.size)

        // The discovery screen shows the key as paid (by the codex: its line names no victory, it is found by the key).
        val line = discoveryLineOf(fightEvent, JourneyCatalogue.volteria, again.uiState.value.collection, again.uiState.value.diamondLedger, volteriaPays)
        assertEquals(DiscoveryStatus.PAID_BY_CODEX, line.status)
        assertEquals(fight.amount, line.amount)
        assertEquals("+${fight.amount} ◆ recebidos pelo Códex", discoveryRewardPt(line))
        assertNotNull(DiscoveryView.codexCreditOf(again.uiState.value.diamondLedger, fight.key))
        assertNull("a linha do Códex não é a de uma vitória", DiscoveryView.paidEntry(again.uiState.value.diamondLedger, fightEvent.victoryId))
        // With the catalogue (Voltéria in pilot), the same line reads as the pilot's.
        assertEquals(DiscoveryStatus.PILOT,
            discoveryLineOf(fightEvent, JourneyCatalogue.volteria, again.uiState.value.collection, again.uiState.value.diamondLedger).status)
    }

    @Test fun fightThenCreditPaysOnce() {
        val economy = ProfileEconomy(null, CollectionProfile(codexSeen = listOf(fight.key)), volteriaPays)
        val paid = economy.applyRewardEvents(listOf(fightEvent), JourneyCatalogue.volteria)
        assertEquals(fight.amount, paid.granted)
        assertEquals(0, economy.creditCodexKeys().granted)
        assertEquals(fight.amount, economy.collection.diamonds)
        assertEquals(1, economy.profile.ledger.count { it.entryId == fight.key })
        // The discovery screen: this victory paid it.
        val line = discoveryLineOf(fightEvent, JourneyCatalogue.volteria, economy.collection, economy.profile.ledger, volteriaPays)
        assertEquals(DiscoveryStatus.PAID_HERE, line.status)
    }

    @Test fun creditThenFightPaysOnce() {
        val economy = ProfileEconomy(null, CollectionProfile(codexSeen = listOf(fight.key)), volteriaPays)
        val credit = economy.creditCodexKeys()
        assertEquals(fight.amount, credit.granted)
        assertTrue(credit.saved)
        assertEquals(0, economy.applyRewardEvents(listOf(fightEvent), JourneyCatalogue.volteria).granted)
        assertEquals(0, economy.creditCodexKeys().granted)
        assertEquals(fight.amount, economy.collection.diamonds)
        assertEquals(1, economy.profile.ledger.count { it.entryId == fight.key })
    }

    @Test fun aVolteriaJourneyThatEndsWithTheEraPayingCreditsItsCodexKeysAtTheEnd() {
        val dir = folders.newFolder("fim_pagante")
        // The last fight of a Voltéria journey, won; its scenes already in the codex as the pilot recorded them.
        val adv = volteriaUntil(GameMode.SOLO_BOT, HeroId.RHEN) { it.journey!!.actIndex == 4 && it.journey!!.phase == JourneyPhase.COMBAT }
            .let { it.copy(activeCombat = it.activeCombat!!.copy(phase = CombatPhase.VICTORY)) }
        assertTrue(CollectionRepository(dir).saveAtomic(CollectionProfile(codexSeen = listOf(echo.key))).isSuccess)
        save(dir, adv)
        val vm = reopened(dir, volteriaPays)
        val atStart = vm.uiState.value.collection.diamonds
        assertTrue("a chave de eco já pagou ao abrir", vm.uiState.value.collection.isRedeemed(echo.key))
        vm.confirmVictoryAndContinueAdventure()
        assertEquals(JourneyPhase.FINISHED, vm.journey().phase)
        val texts = journeyEndRewardTextsPt(vm.adventure(), vm.uiState.value.collection, vm.uiState.value.diamondLedger, volteriaPays)
        assertFalse("com a era pagante, o fim não fala em piloto", texts.pilot)
        assertTrue(vm.uiState.value.collection.diamonds > atStart)
        // Every key the end left in the codex is redeemed once; every ledger line is unique.
        val ledger = vm.uiState.value.diamondLedger
        assertEquals(ledger.size, ledger.map { it.entryId }.distinct().size)
        assertTrue(vm.uiState.value.codexSeen.filter { k -> AchievementCatalogue.byKey(k)?.let { it.amount > 0 && it.kind != null } == true }
            .all { vm.uiState.value.collection.isRedeemed(it) })
    }
}
