package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionTarget
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HandStack
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.HeroTurnPlan
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PhysicalCard
import br.com.ressonancia.core.model.PlannedAction
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.core.shop.CardGrant
import br.com.ressonancia.core.shop.ShopCatalogue
import br.com.ressonancia.core.shop.SkuId
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.economy.VolteriaAccess
import br.com.ressonancia.prototype.economy.deckOwnershipOf
import br.com.ressonancia.prototype.persistence.AppPreferencesSnapshot
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.CombatPresentation
import br.com.ressonancia.prototype.ui.PlaytestRules
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import br.com.ressonancia.prototype.ui.SolvarraVisualAssets
import br.com.ressonancia.prototype.ui.TECHNIQUES_COLLECTION_NOTE_PT
import br.com.ressonancia.prototype.ui.TECHNIQUES_COLLECTION_SECTION_PT
import br.com.ressonancia.prototype.ui.heroCollectionCount
import br.com.ressonancia.prototype.ui.homeResumeSummaryPt
import br.com.ressonancia.prototype.ui.techniqueCutInsByFrame
import br.com.ressonancia.prototype.ui.techniquePacksShown
import br.com.ressonancia.prototype.ui.techniquesCollectionNotePt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 0.7.0 Etapa 1 (Passo 5): comportamento no ViewModel e apresentação para o J.4 (`5.0-J.4`), empréstimo temporário de teste (`TEST_LOAN`),
 * cut-in de técnica sem duplicação e seção "Técnicas" na Coleção fora da loja.
 */
class TechniquesJ4ViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    private fun stack(hero: HeroId, ability: CardAbilityId, rank: CardRank, idx: Int = 1): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.rulesetJ4).cardType
        return HandStack(
            abilityId = ability,
            cardType = type,
            rank = rank,
            members = listOf(PhysicalCard("${hero.name.lowercase()}_${ability.code}_$idx", hero, ability, type))
        )
    }

    private fun testCombat(
        rulesetVersion: String,
        rhenHand: List<HandStack> = listOf(stack(HeroId.RHEN, CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE)),
        ilsaHand: List<HandStack> = listOf(stack(HeroId.ILSA, CardAbilityId.AGULHA_DE_CRISTAL, CardRank.BRONZE)),
        enemyKinds: List<EnemyKind> = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO)
    ): CombatState {
        val cfg = RulesetCatalogue.configForVersion(rulesetVersion)
        return GameEngine.setupCombat("comb_cutin", "att_1", 20261021L, enemyKinds, config = cfg)
            .updateHero(HeroId.RHEN) { it.copy(hand = rhenHand, drawPile = emptyList(), discardPile = emptyList(), guard = 0) }
            .updateHero(HeroId.ILSA) { it.copy(hand = ilsaHand, drawPile = emptyList(), discardPile = emptyList(), guard = 0) }
    }

    @Test
    fun defaultsUseJ4WithAutoLoanInClosedTestAndDebugTogglesKeepJ2AndT3Available() {
        val prefs = AppPreferencesSnapshot()
        assertTrue(prefs.j4TechniquesEnabled)
        assertTrue(prefs.j4UnlockAllTechniquesForTest)
        assertFalse(prefs.playtestRulesEnabled)

        val dir = folders.newFolder("j4_toggle")
        val vm = vm(dir)
        // Sem tocar em nenhum interruptor, Nova Jornada inicia em 5.0-J.4 com kit base J.4.
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 100L)
        val j4Default = vm.uiState.value.adventure!!
        assertEquals("5.0-J.4", j4Default.rulesetVersion)
        assertEquals(CollectionCatalogue.j4BaseAbilities(HeroId.RHEN), JourneyDirector.effectiveDeck(j4Default, HeroId.RHEN))
        assertEquals(CollectionCatalogue.j4BaseAbilities(HeroId.ILSA), JourneyDirector.effectiveDeck(j4Default, HeroId.ILSA))
        assertEquals(RulesetCatalogue.rulesetJ4.journeyAbilities, vm.testLoanedCardsFor(j4Default))

        // Em debug, desligar J.4 volta para 5.0-J.2; ligar T.3 desliga J.4 e vice-versa.
        vm.setJ4TechniquesEnabled(false)
        assertFalse(vm.uiState.value.j4TechniquesEnabled)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 150L)
        assertEquals("5.0-J.2", vm.uiState.value.adventure!!.rulesetVersion)

        vm.setPlaytestRulesEnabled(true)
        assertTrue(vm.uiState.value.playtestRulesEnabled)
        vm.setJ4TechniquesEnabled(true)
        assertTrue(vm.uiState.value.j4TechniquesEnabled)
        assertFalse(vm.uiState.value.playtestRulesEnabled)
        assertEquals(RulesetCatalogue.rulesetJ4, PlaytestRules.forNewAdventure(false, true))

        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.ILSA, 200L)
        val j4Adv = vm.uiState.value.adventure!!
        assertEquals("5.0-J.4", j4Adv.rulesetVersion)
        assertEquals(CollectionCatalogue.j4BaseAbilities(HeroId.RHEN), JourneyDirector.effectiveDeck(j4Adv, HeroId.RHEN))
        assertEquals(CollectionCatalogue.j4BaseAbilities(HeroId.ILSA), JourneyDirector.effectiveDeck(j4Adv, HeroId.ILSA))

        // Mesmo desligando a preferência em debug, recomeçar a jornada J.4 preserva 5.0-J.4; e uma recarga lê a preferência.
        val reloaded = vm(dir)
        assertTrue(reloaded.uiState.value.j4TechniquesEnabled)
        reloaded.setJ4TechniquesEnabled(false)
        reloaded.restartEntireAdventure()
        assertEquals("5.0-J.4", reloaded.uiState.value.adventure!!.rulesetVersion)
    }

    @Test
    fun releaseModeForcesJ4AutoLoanIgnoresDebugOverridesAndBlocksRemote() {
        val dir = folders.newFolder("j4_release_mode")
        val saveRepo = SaveRepository(dir)
        val colRepo = CollectionRepository(dir)
        // Prefs gravados como se fossem de debug com T.3 ligado e J.4/empréstimo desligados.
        assertTrue(
            saveRepo.savePreferencesAtomic(
                AppPreferencesSnapshot(
                    playtestRulesEnabled = true,
                    j4TechniquesEnabled = false,
                    j4UnlockAllTechniquesForTest = false
                )
            ).isSuccess
        )

        val generatedSeeds = ArrayDeque(listOf(919191L))
        val releaseVm = RessonanciaViewModel(
            saveRepository = saveRepo,
            collectionRepository = colRepo,
            seedGenerator = { generatedSeeds.removeFirst() },
            debugToolsEnabled = false
        )
        val initial = releaseVm.uiState.value
        assertFalse(initial.debugToolsEnabled)
        assertFalse(initial.playtestRulesEnabled)
        assertTrue(initial.j4TechniquesEnabled)
        assertTrue(initial.j4UnlockAllTechniquesForTest)

        // Navegar para REMOTE_ROOM ou alterar toggles de debug em release não funciona.
        releaseVm.navigateTo(AppScreen.REMOTE_ROOM)
        assertEquals(AppScreen.MORE, releaseVm.uiState.value.currentScreen)
        releaseVm.setPlaytestRulesEnabled(true)
        releaseVm.setJ4TechniquesEnabled(false)
        releaseVm.setJ4UnlockAllTechniquesForTest(false)
        assertFalse(releaseVm.uiState.value.playtestRulesEnabled)
        assertTrue(releaseVm.uiState.value.j4TechniquesEnabled)
        assertTrue(releaseVm.uiState.value.j4UnlockAllTechniquesForTest)

        // Em release, a semente é sorteada e o modo aberto vale mesmo com a preferência de debug desligada.
        releaseVm.openJourneySetup()
        releaseVm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, customSeed = 12345L)
        val adv = releaseVm.uiState.value.adventure!!
        assertEquals("5.0-J.4", adv.rulesetVersion)
        assertEquals(919191L, adv.seed)
        assertEquals(RulesetCatalogue.rulesetJ4.journeyAbilities, releaseVm.testLoanedCardsFor(adv, unlockAll = false))
        assertTrue(releaseVm.uiState.value.collection.unlocked.values.flatten().none { it in RulesetCatalogue.j4TechniqueAbilities })
        assertTrue(adv.journey!!.owned.values.flatten().none { it in RulesetCatalogue.j4TechniqueAbilities })
        assertTrue(adv.journey!!.loaned.values.flatten().none { it in RulesetCatalogue.j4TechniqueAbilities })
    }

    @Test
    fun testLoanKeepsMixedDecksAndBridgeInTheFightAndFallsBackWhenDisabled() {
        val dir = folders.newFolder("j4_test_loan")
        val vm = vm(dir)
        vm.setJ4TechniquesEnabled(true)
        vm.setJ4UnlockAllTechniquesForTest(true)
        vm.openJourneySetup()
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 300L)

        // Avança da cena de abertura para o passo DECK.
        val openOption = AdventureEngine.currentValidatedScene(vm.uiState.value.adventure!!).options.first().optionId
        vm.selectNarrativeOptionInSoloOrConfirm(openOption)
        val atDeck = vm.uiState.value.adventure!!
        assertEquals(JourneyPhase.DECK, atDeck.journey!!.phase)

        val extraLoaned = vm.testLoanedCardsFor(atDeck)
        assertEquals(RulesetCatalogue.rulesetJ4.journeyAbilities, extraLoaned)
        assertTrue(extraLoaned.containsAll(RulesetCatalogue.j4TechniqueAbilities))

        val store = ProfileEntitlements.ofJourney(
            collection = vm.uiState.value.collection,
            journey = atDeck.journey,
            testLoanedCards = extraLoaned,
            config = RulesetCatalogue.configFor(atDeck)
        )
        assertEquals(EntitlementSource.BASE, store.sourceOf(CardGrant(CardAbilityId.GOLPE_DE_FORJA)))
        assertEquals(EntitlementSource.TEST_LOAN, store.sourceOf(CardGrant(CardAbilityId.GATILHO_CONTINUO)))
        val own = deckOwnershipOf(store)
        assertFalse(CardAbilityId.GATILHO_CONTINUO in own.unlocked.getValue(HeroId.RHEN))
        assertTrue(CardAbilityId.GATILHO_CONTINUO in own.loaned.getValue(HeroId.RHEN))
        assertTrue(CardAbilityId.NEVASCA_DE_DIAMANTES in own.loaned.getValue(HeroId.ILSA))

        val customDecks = mapOf(
            HeroId.RHEN to listOf(CardAbilityId.GATILHO_CONTINUO, CardAbilityId.CORTE_SOLAR, CardAbilityId.MURALHA_RUBRA),
            HeroId.ILSA to listOf(CardAbilityId.NEVASCA_DE_DIAMANTES, CardAbilityId.SENTENCA_DA_AURORA, CardAbilityId.VEU_ESPELHADO)
        )
        vm.confirmJourneyDeck(customDecks, CardAbilityId.PONTE_DE_GEADA)

        val afterConfirm = vm.uiState.value
        val combat = afterConfirm.adventure?.activeCombat
        assertTrue("combate deveria começar com as técnicas do TEST_LOAN", combat != null)
        val rhenCombatAbilities = (combat!!.rhen.hand.map { it.abilityId } + combat.rhen.drawPile.map { it.abilityId }).toSet()
        val ilsaCombatAbilities = (combat.ilsa.hand.map { it.abilityId } + combat.ilsa.drawPile.map { it.abilityId }).toSet()
        assertEquals(customDecks.getValue(HeroId.RHEN).toSet() + CardAbilityId.PONTE_DE_GEADA, rhenCombatAbilities)
        assertFalse(CardAbilityId.GOLPE_DE_FORJA in rhenCombatAbilities)
        assertFalse(CardAbilityId.CLAMOR_DA_FORJA in rhenCombatAbilities)
        assertEquals(customDecks.getValue(HeroId.ILSA).toSet() + CardAbilityId.PONTE_DE_GEADA, ilsaCombatAbilities)
        assertFalse(CardAbilityId.AGULHA_DE_CRISTAL in ilsaCombatAbilities)
        assertFalse(CardAbilityId.ELO_DE_RESSONANCIA in ilsaCombatAbilities)

        assertEquals(PlayerCollection().unlocked, afterConfirm.collection.unlocked)
        assertTrue(afterConfirm.collection.purchases.isEmpty())
        assertTrue(afterConfirm.diamondLedger.isEmpty())
        assertEquals(atDeck.journey!!.owned, afterConfirm.adventure!!.journey!!.owned)
        assertTrue("JourneyState.loaned nunca recebe TEST_LOAN", afterConfirm.adventure!!.journey!!.loaned.values.flatten().none { it in extraLoaned })
        assertTrue(afterConfirm.adventure!!.journey!!.loanedBridges.isEmpty())
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, CollectionRepository(dir).load().profile.collection.lastBridge)

        // Repetir com Vida cheia também preserva as técnicas emprestadas do TEST_LOAN no combate.
        vm.retryCurrentFightWithFullHp()
        val retryCombat = vm.uiState.value.adventure!!.activeCombat!!
        val retryRhenAbilities = (retryCombat.rhen.hand.map { it.abilityId } + retryCombat.rhen.drawPile.map { it.abilityId }).toSet()
        val retryIlsaAbilities = (retryCombat.ilsa.hand.map { it.abilityId } + retryCombat.ilsa.drawPile.map { it.abilityId }).toSet()
        assertTrue(CardAbilityId.GATILHO_CONTINUO in retryRhenAbilities)
        assertTrue(CardAbilityId.CORTE_SOLAR in retryRhenAbilities)
        assertTrue(CardAbilityId.PONTE_DE_GEADA in retryRhenAbilities)
        assertTrue(CardAbilityId.NEVASCA_DE_DIAMANTES in retryIlsaAbilities)
        assertTrue(CardAbilityId.SENTENCA_DA_AURORA in retryIlsaAbilities)

        // Desligando a chave, o empréstimo some e nenhum direito permanece fora do save.
        vm.setJ4UnlockAllTechniquesForTest(false)
        assertTrue(vm.testLoanedCardsFor(afterConfirm.adventure).isEmpty())
        val baseOnly = ProfileEntitlements.ofCollection(vm.uiState.value.collection, config = RulesetCatalogue.rulesetJ4)
        assertNull(baseOnly.sourceOf(CardGrant(CardAbilityId.GATILHO_CONTINUO)))
        assertTrue(RulesetCatalogue.j4TechniqueAbilities.none { vm.uiState.value.collection.isUnlocked(it) })
        val resumed = vm(dir)
        resumed.continueSavedAdventure()
        // Uma luta já iniciada retoma suas cartas físicas. Uma nova tentativa revalida o baralho.
        assertEquals(retryCombat, resumed.uiState.value.activeCombat)
        resumed.retryCurrentFightWithFullHp()
        val fallback = resumed.uiState.value.activeCombat!!
        assertEquals("Ponte Flamejante", GameEngine.bridgeNameInPlay(fallback, RulesetCatalogue.configFor(fallback)))
    }

    @Test
    fun releaseOpensEachRulesetWithoutGrantingOwnershipOrSkippingTheFirstWorld() {
        val dir = folders.newFolder("open_test_release")
        val saveRepo = SaveRepository(dir)
        val collectionRepo = CollectionRepository(dir)
        fun release() = RessonanciaViewModel(saveRepo, collectionRepo, seedGenerator = { 300L }, debugToolsEnabled = false)
        val fresh = release()
        assertFalse(VolteriaAccess.isUnlocked(fresh.uiState.value.collection, false))
        fresh.openJourneySetup(JourneyCatalogue.VOLTERIA_ID)
        assertEquals(JourneyCatalogue.WORLD1_ID, fresh.uiState.value.setupJourneyId)

        fun assertOpen(
            viewModel: RessonanciaViewModel,
            collection: PlayerCollection,
            worldId: String,
            config: br.com.ressonancia.core.content.RulesetConfig,
            option: String,
            cards: List<CardAbilityId>,
            bridge: CardAbilityId
        ) {
            viewModel.openJourneySetup(worldId)
            viewModel.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN)
            viewModel.selectNarrativeOptionInSoloOrConfirm(option)
            val deck = viewModel.uiState.value.adventure!!
            val journey = deck.journey!!
            assertEquals(worldId, journey.definitionId)
            assertEquals(config.rulesetVersion, deck.rulesetVersion)
            assertEquals(JourneyPhase.DECK, journey.phase)
            val loans = viewModel.testLoanedCardsFor(deck, unlockAll = false)
            assertEquals(config.journeyAbilities, loans)
            val real = ProfileEntitlements.ofCollection(collection, config = config)
            val store = ProfileEntitlements.ofJourney(collection, journey, testLoanedCards = loans, config = config)
            for (card in loans) {
                val grant = CardGrant(card)
                assertEquals(card.name, real.sourceOf(grant) ?: EntitlementSource.TEST_LOAN, store.sourceOf(grant))
            }
            assertEquals(setOf(CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.PONTE_DE_GEADA, CardAbilityId.ALVORADA_DUPLA),
                JourneyDirector.availableBridges(deck, extraLoaned = loans).toSet())
            for (hero in HeroId.entries) {
                val base = CollectionCatalogue.baseAbilities(hero, config)
                val expected = base + loans.filter { CollectionCatalogue.ownerOf(it) == hero }
                assertEquals(base, JourneyDirector.effectiveDeck(deck, hero, loans))
                assertEquals(expected.toSet(), JourneyDirector.availableAbilities(deck, hero, extraLoaned = loans).toSet())
            }
            viewModel.confirmJourneyDeck(mapOf(HeroId.RHEN to cards), bridge)
            assertEquals(AppScreen.COMBAT, viewModel.uiState.value.currentScreen)
            val persisted = (saveRepo.load() as SaveLoadOutcome.Loaded).snapshot.adventure
            assertEquals(bridge, persisted.journey!!.bridgeAbility)
            assertEquals(journey.owned, persisted.journey!!.owned)
            assertEquals(journey.loaned, persisted.journey!!.loaned)
            assertEquals(journey.loanedBridges, persisted.journey!!.loanedBridges)
            assertEquals(collection.unlocked, collectionRepo.load().profile.collection.unlocked)
            assertEquals(collection.lastBridge, collectionRepo.load().profile.collection.lastBridge)
            val resumed = release().also { it.continueSavedAdventure() }
            assertEquals(persisted.activeCombat, resumed.uiState.value.activeCombat)
            resumed.retryCurrentFightWithFullHp()
            val retry = resumed.uiState.value.activeCombat!!
            assertEquals(RulesetCatalogue.cardDefinition(bridge, config).namePt, GameEngine.bridgeNameInPlay(retry, config))
        }

        assertOpen(fresh, PlayerCollection(), JourneyCatalogue.WORLD1_ID, RulesetCatalogue.rulesetJ4, "opt_j1_vila",
            listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.GATILHO_CONTINUO, CardAbilityId.IMPACTO_ALVORECER), CardAbilityId.PONTE_DE_GEADA)
        assertFalse(fresh.uiState.value.volteriaUnlocked)
        val finished = collectionRepo.load().profile.let {
            it.copy(collection = it.collection.copy(redeemedAchievementKeys = setOf(AchievementCatalogue.volteriaUnlockKey)))
        }
        assertTrue(collectionRepo.saveAtomic(finished).isSuccess)
        val unlocked = release()
        assertTrue(unlocked.uiState.value.volteriaUnlocked)
        assertOpen(unlocked, finished.collection, JourneyCatalogue.VOLTERIA_ID, RulesetCatalogue.rulesetJ2, "opt_v1_mercado",
            listOf(CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.FORNALHA_AZUL, CardAbilityId.POSTURA_LEAO), CardAbilityId.ALVORADA_DUPLA)
    }

    @Test
    fun techniqueCutInFiresOncePerPackPlayIncludingMultiHitAoEAndPureBuffNeverOnBaseOrJ2() {
        // MultiHit com transbordo no J.4: deve disparar 1 único cut-in no primeiro golpe em destaque.
        val multiBase = testCombat(
            rulesetVersion = "5.0-J.4",
            rhenHand = listOf(stack(HeroId.RHEN, CardAbilityId.GATILHO_CONTINUO, CardRank.BRONZE))
        )
        val multiState = multiBase.copy(
            enemies = listOf(multiBase.enemies[0].copy(hp = 3, guard = 0), multiBase.enemies[1].copy(hp = 40, guard = 0))
        )
        val e1Id = multiState.enemies[0].instanceId
        val multiRes = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                multiState,
                HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, multiState.rhen.hand.first().primaryPhysicalId, ActionTarget.EnemyTarget(e1Id)),
                    PlannedAction.pass(), PlannedAction.pass()
                ), isConfirmed = true),
                HeroTurnPlan(HeroId.ILSA, isConfirmed = true),
                "cutin_multi"
            )
        )
        val multiCues = techniqueCutInsByFrame(CombatPresentation.frames(multiRes)).values.toList()
        assertEquals(1, multiCues.size)
        assertEquals("Gatilho Contínuo", multiCues.single().namePt)
        assertEquals(HeroId.RHEN, multiCues.single().heroId)

        // AoE (Nevasca de Diamantes em 2 inimigos): 1 único cut-in.
        val aoeState = testCombat(
            rulesetVersion = "5.0-J.4",
            ilsaHand = listOf(stack(HeroId.ILSA, CardAbilityId.NEVASCA_DE_DIAMANTES, CardRank.BRONZE))
        )
        val aoeTargetId = aoeState.enemies.first().instanceId
        val aoeRes = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                aoeState,
                HeroTurnPlan(HeroId.RHEN, isConfirmed = true),
                HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, aoeState.ilsa.hand.first().primaryPhysicalId, ActionTarget.EnemyTarget(aoeTargetId)),
                    PlannedAction.pass(), PlannedAction.pass()
                ), isConfirmed = true),
                "cutin_aoe"
            )
        )
        val aoeCues = techniqueCutInsByFrame(CombatPresentation.frames(aoeRes)).values.toList()
        assertEquals(1, aoeCues.size)
        assertEquals("Nevasca de Diamantes", aoeCues.single().namePt)

        // Buff puro (Despertar Rubro Bronze): marca ActionExecuted como featured e dispara 1 cut-in.
        val buffState = testCombat(
            rulesetVersion = "5.0-J.4",
            rhenHand = listOf(stack(HeroId.RHEN, CardAbilityId.DESPERTAR_RUBRO, CardRank.BRONZE))
        )
        val buffRes = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                buffState,
                HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, buffState.rhen.hand.first().primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN)),
                    PlannedAction.pass(), PlannedAction.pass()
                ), isConfirmed = true),
                HeroTurnPlan(HeroId.ILSA, isConfirmed = true),
                "cutin_buff"
            )
        )
        val buffCues = techniqueCutInsByFrame(CombatPresentation.frames(buffRes)).values.toList()
        assertEquals(1, buffCues.size)
        assertEquals("Despertar Rubro", buffCues.single().namePt)

        // Cartas base do J.4, técnicas de Voltéria e cartas do J.2 também recebem banner de poder (com explicação em 1 linha).
        val baseAndVolteria = testCombat(
            rulesetVersion = "5.0-J.4",
            rhenHand = listOf(stack(HeroId.RHEN, CardAbilityId.GOLPE_DE_FORJA, CardRank.BRONZE)),
            ilsaHand = listOf(stack(HeroId.ILSA, CardAbilityId.GAIOLA_DE_PRISMAS, CardRank.BRONZE))
        )
        val target0 = baseAndVolteria.enemies.first().instanceId
        val nonPackRes = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                baseAndVolteria,
                HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, baseAndVolteria.rhen.hand.first().primaryPhysicalId, ActionTarget.EnemyTarget(target0)),
                    PlannedAction.pass(), PlannedAction.pass()
                ), isConfirmed = true),
                HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, baseAndVolteria.ilsa.hand.first().primaryPhysicalId, ActionTarget.EnemyTarget(target0)),
                    PlannedAction.pass(), PlannedAction.pass()
                ), isConfirmed = true),
                "cutin_none_base_volteria"
            )
        )
        val baseAndVolteriaCues = techniqueCutInsByFrame(CombatPresentation.frames(nonPackRes)).values.toList()
        assertEquals(2, baseAndVolteriaCues.size)
        assertTrue(baseAndVolteriaCues.all { !it.summaryPt.isNullOrBlank() && !it.isHeroHighlight })

        // J.2 (Voltéria/legado) também exibe banner de poder nas jogadas confirmadas.
        val j2Combat = testCombat(
            rulesetVersion = "5.0-J.2",
            rhenHand = listOf(HandStack(CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK, CardRank.BRONZE,
                listOf(PhysicalCard("r_imp_1", HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK))))
        )
        val j2Target = j2Combat.enemies.first().instanceId
        val j2Res = TurnPlaybackBuilder.withRebuiltPresentation(
            GameEngine.resolveTurn(
                j2Combat,
                HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
                    PlannedAction(ActionVerb.PLAY, "r_imp_1", ActionTarget.EnemyTarget(j2Target)),
                    PlannedAction.pass(), PlannedAction.pass()
                ), isConfirmed = true),
                HeroTurnPlan(HeroId.ILSA, isConfirmed = true),
                "cutin_j2"
            )
        )
        val j2Cues = techniqueCutInsByFrame(CombatPresentation.frames(j2Res)).values.toList()
        assertEquals(1, j2Cues.size)
        assertEquals("Impacto do Alvorecer", j2Cues.single().namePt)
        assertFalse(j2Cues.single().summaryPt.isNullOrBlank())
    }

    @Test
    fun collectionTechniquesSectionGroupsSixPacksWithAptOnSaleAndFailingOutOfShopPreservingArtStatus() {
        assertEquals("Técnicas", TECHNIQUES_COLLECTION_SECTION_PT)
        assertEquals("Fora da loja nesta versão.", TECHNIQUES_COLLECTION_NOTE_PT)
        val note = techniquesCollectionNotePt()
        assertTrue(note.contains("Diamantes"))
        assertFalse("Nota visível ao jogador não deve citar 'paridade': $note", note.contains("paridade", ignoreCase = true))
        assertFalse("Nota visível ao jogador não deve citar código interno '5.0-J.4': $note", note.contains("5.0-J.4"))
        val rhenPacks = techniquePacksShown(HeroId.RHEN)
        val ilsaPacks = techniquePacksShown(HeroId.ILSA)
        val bridgePacks = techniquePacksShown(null)
        assertEquals(3, rhenPacks.size)
        assertEquals(3, ilsaPacks.size)
        assertTrue(bridgePacks.isEmpty())

        val allCards = (rhenPacks + ilsaPacks).flatMap { it.abilities }
        assertEquals(18, allCards.distinct().size)
        val apt = (CollectionCatalogue.shopTechniqueAbilities(HeroId.RHEN) + CollectionCatalogue.shopTechniqueAbilities(HeroId.ILSA)).toSet()
        assertEquals(7, apt.size)
        val failing = allCards.toSet() - apt
        assertEquals(11, failing.size)

        val fresh = PlayerCollection(diamonds = 100)
        for (card in apt) {
            assertEquals("${card.code} 1ª compra", CollectionCatalogue.FIRST_PURCHASE_PRICE, ShopPricing.priceOf(fresh, card))
            assertTrue("${card.code} deveria estar à venda", ShopCatalogue.byId(SkuId(ShopCatalogue.CARD_PREFIX + card.code))!!.onSale)
        }
        for (card in failing) {
            assertNull("${card.code} reprovada não pode ter preço", ShopPricing.priceOf(fresh, card))
            assertFalse("${card.code} reprovada não pode estar onSale", ShopCatalogue.byId(SkuId(ShopCatalogue.CARD_PREFIX + card.code))!!.onSale)
        }

        // Compra de uma técnica aprovada com Diamantes vira DIAMONDS (e prevalece sobre TEST_LOAN em jornada); reprovada é recusada.
        val dir = folders.newFolder("j4_buy_apt")
        assertTrue(CollectionRepository(dir).saveAtomic(br.com.ressonancia.prototype.persistence.CollectionProfile(collection = fresh)).isSuccess)
        val buyVm = vm(dir)
        buyVm.openJourneySetup()
        buyVm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN, 310L)
        val aptCard = apt.first()
        val failCard = failing.first()
        assertEquals(ShopStatus.NOT_FOR_SALE, buyVm.purchaseCard(failCard, "buy_fail").status)
        val bought = buyVm.purchaseCard(aptCard, "buy_apt")
        assertEquals(ShopStatus.PURCHASED, bought.status)
        assertEquals(CollectionCatalogue.FIRST_PURCHASE_PRICE, bought.charged)
        val adv = buyVm.uiState.value.adventure!!
        val store = ProfileEntitlements.ofJourney(
            collection = buyVm.uiState.value.collection,
            journey = adv.journey,
            testLoanedCards = buyVm.testLoanedCardsFor(adv),
            config = RulesetCatalogue.configFor(adv)
        )
        assertEquals(EntitlementSource.DIAMONDS, store.sourceOf(CardGrant(aptCard)))
        assertEquals(EntitlementSource.TEST_LOAN, store.sourceOf(CardGrant(failCard)))

        // 0.7.0 D3: as 18 técnicas de Rhen e Ilsa têm arte final própria (8 da Etapa 1 + 10 da D3).
        assertEquals(18, allCards.toSet().size)
        for (card in allCards) {
            assertFalse("esperava arte final em $card", SolvarraVisualAssets.isProvisionalArt(card))
        }
    }

    @Test
    fun heroCollectionCountReflectsBaseAndUnlockedTechniquesForJ4AndJ2() {
        val j4 = br.com.ressonancia.core.content.RulesetCatalogue.closedTestJourneyRuleset
        val j2 = br.com.ressonancia.core.content.RulesetCatalogue.localJourneyRuleset
        val empty = br.com.ressonancia.core.collection.PlayerCollection()

        assertEquals(3 to 11, heroCollectionCount(br.com.ressonancia.core.model.HeroId.RHEN, empty, rules = j4, merchant = false))
        assertEquals(3 to 9, heroCollectionCount(br.com.ressonancia.core.model.HeroId.ILSA, empty, rules = j4, merchant = false))

        val rhenBought = empty.copy(
            unlocked = empty.unlocked + (br.com.ressonancia.core.model.HeroId.RHEN to setOf(br.com.ressonancia.core.model.CardAbilityId.DESPERTAR_RUBRO))
        )
        val ilsaBought = empty.copy(
            unlocked = empty.unlocked + (br.com.ressonancia.core.model.HeroId.ILSA to setOf(br.com.ressonancia.core.model.CardAbilityId.SENTENCA_DA_AURORA))
        )
        assertEquals(4 to 11, heroCollectionCount(br.com.ressonancia.core.model.HeroId.RHEN, rhenBought, rules = j4, merchant = false))
        assertEquals(4 to 9, heroCollectionCount(br.com.ressonancia.core.model.HeroId.ILSA, ilsaBought, rules = j4, merchant = false))

        assertEquals(3 to 7, heroCollectionCount(br.com.ressonancia.core.model.HeroId.RHEN, empty, rules = j2, merchant = true))
        assertEquals(3 to 6, heroCollectionCount(br.com.ressonancia.core.model.HeroId.ILSA, empty, rules = j2, merchant = true))
    }

    @Test
    fun homeResumeSummaryNormalizesLegacyAttemptIdAndContradictoryFullHpClaim() {
        assertEquals(
            "Combate em andamento (tentativa 2).",
            homeResumeSummaryPt("Nova tentativa (attempt_2) com Vida cheia.")
        )
        assertEquals("Retomando tentativa 12.", homeResumeSummaryPt("Retomando attempt_12."))
        assertEquals(
            "Combate em andamento: Kael (tentativa 3).",
            homeResumeSummaryPt("Combate em andamento: Kael (tentativa 3).")
        )
    }
}
