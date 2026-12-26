package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.prototype.ui.journeySynergyHints
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * 0.3.0: the ViewModel drives a whole journey (solo with bot, then a local pair) through every step of [JourneyPhase]: scene, loan,
 * merchant with a purchase, deck change, fights with a retry, blessings, end. The Diamantes must arrive once, whatever is replayed.
 */
class JourneyViewModelTest {
    @get:Rule val folders = TemporaryFolder()

    private fun vm(dir: File) = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))

    /** Plays the active fight with the bot for the human hero too, until the end state (victory or defeat). */
    private fun playCombatToEnd(vm: RessonanciaViewModel, hero: HeroId) {
        var safety = 0
        while (vm.uiState.value.activeCombat!!.phase == CombatPhase.PLANNING && safety++ < 60) {
            val state = vm.uiState.value.activeCombat!!
            assertTrue(vm.updateActiveHeroPlan { BotPlanner.plan(state, hero).copy(isConfirmed = false) })
            vm.confirmActiveHeroPlan()
            vm.dismissTurnResolutionModal()
            while (vm.uiState.value.activeCombat!!.phase == CombatPhase.AWAITING_EXCESS_DISCARD) {
                val combat = vm.uiState.value.activeCombat!!
                vm.chooseMandatoryExcessDiscard(combat.hero(combat.pendingExcessDiscardHero!!).hand.last().primaryPhysicalId)
            }
        }
    }

    private fun RessonanciaViewModel.journey() = uiState.value.adventure!!.journey!!

    @Test fun aSoloJourneyReachesTheEndThroughEveryStepAndPaysEachVictoryOnce() {
        val dir = folders.newFolder("solo")
        val vm = vm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        val first = vm.uiState.value
        assertEquals(AppScreen.ADVENTURE_SCENE, first.currentScreen)
        assertEquals(br.com.ressonancia.core.content.RulesetCatalogue.localJourneyRuleset.rulesetVersion, first.adventure!!.rulesetVersion)
        assertEquals(JourneyPhase.SCENE, vm.journey().phase)
        assertEquals(0, first.diamonds)

        val seen = mutableSetOf<JourneyPhase>()
        var retriedOnce = false
        var purchased = false
        var deckChanged = false
        var perksPicked = 0
        var guard = 0
        val route = mapOf(0 to "opt_j1_vila", 1 to "opt_j2_caravana", 2 to "opt_j3_mercador", 3 to "opt_j4_sentinela", 4 to "opt_j5_kael")
        while (vm.journey().phase != JourneyPhase.FINISHED && guard++ < 500) {
            val adv = vm.uiState.value.adventure!!
            val journey = adv.journey!!
            seen += journey.phase
            val combat = adv.activeCombat
            // Every step has a scene the screens can show (title, options with a consequence) except the fight and the end.
            val scene = AdventureEngine.currentValidatedScene(adv)
            if (combat == null && journey.phase != JourneyPhase.FINISHED) {
                assertTrue("${journey.phase} sem opções", scene.options.isNotEmpty())
                assertTrue(scene.options.all { it.mechanicalConsequencePt.isNotBlank() })
            }
            if (combat != null) {
                assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
                assertEquals(JourneyPhase.COMBAT, journey.phase)
                assertEquals(journey.level, combat.modifiers!!.level)
                if (!retriedOnce) {
                    // A retry in the very first fight: same decks, full Vida, no new victory to pay.
                    val rewardsBefore = JourneyDirector.rewardEvents(adv)
                    val deckBefore = journey.decks
                    vm.retryCurrentFightWithFullHp()
                    val retried = vm.uiState.value.adventure!!
                    assertEquals(adv.attemptCounter + 1, retried.attemptCounter)
                    assertEquals(deckBefore, retried.journey!!.decks)
                    assertEquals(rewardsBefore, JourneyDirector.rewardEvents(retried))
                    assertEquals(0, vm.uiState.value.diamonds)
                    retriedOnce = true
                }
                playCombatToEnd(vm, HeroId.RHEN)
                val ended = vm.uiState.value.activeCombat!!
                if (ended.phase == CombatPhase.VICTORY) vm.confirmVictoryAndContinueAdventure()
                else vm.retryCurrentFightWithFullHp()
                continue
            }
            when (journey.phase) {
                JourneyPhase.SCENE -> vm.selectNarrativeOptionInSoloOrConfirm(route.getValue(journey.actIndex))
                JourneyPhase.LOAN_PICK -> {
                    assertTrue(journey.pendingLoanCandidates.isNotEmpty())
                    vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.LOAN_PREFIX + CardAbilityId.LANCA_DE_CRISTAL.code)
                    assertEquals(listOf(CardAbilityId.LANCA_DE_CRISTAL), vm.journey().loanedFor(HeroId.ILSA))
                }
                JourneyPhase.MERCHANT -> {
                    val price = ShopPricing.priceOf(vm.uiState.value.collection, CardAbilityId.CORTE_SOLAR)!!
                    assertTrue("a caravana + as vitórias pagam a primeira compra ($price ◆, saldo ${vm.uiState.value.diamonds})", vm.uiState.value.diamonds >= price)
                    val bought = vm.purchaseCard(CardAbilityId.CORTE_SOLAR)
                    assertEquals(ShopStatus.PURCHASED, bought.status)
                    purchased = true
                    vm.finishJourneyMerchant()
                    assertEquals("o mercador não tem luta: o ato termina e vem a bênção", JourneyPhase.PERK_PICK, vm.journey().phase)
                }
                JourneyPhase.DECK -> {
                    val owned = vm.uiState.value.collection
                    val rhen = JourneyDirector.effectiveDeck(adv, HeroId.RHEN)
                    val ilsa = JourneyDirector.effectiveDeck(adv, HeroId.ILSA)
                    val decks = if (purchased && owned.isUnlocked(CardAbilityId.CORTE_SOLAR) && journey.actIndex >= 3) {
                        deckChanged = true
                        mapOf(
                            HeroId.RHEN to listOf(CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA, CardAbilityId.CORTE_SOLAR),
                            HeroId.ILSA to listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.ELO_INSPIRACAO, CardAbilityId.LANCA_DE_CRISTAL)
                        )
                    } else mapOf(HeroId.RHEN to rhen, HeroId.ILSA to ilsa)
                    vm.confirmJourneyDeck(decks)
                    val started = vm.uiState.value.adventure!!
                    assertNotNull("o deck foi aceito e a luta começou", started.activeCombat)
                    assertEquals(decks, HeroId.entries.associateWith { JourneyDirector.effectiveDeck(started, it) })
                    assertEquals(decks.getValue(HeroId.RHEN), vm.uiState.value.collection.deckFor(HeroId.RHEN))
                }
                JourneyPhase.PERK_PICK -> {
                    assertNotNull(journey.lastLevelUp)
                    val offer = journey.pendingPerkOffer
                    assertEquals(3, offer.size)
                    vm.selectNarrativeOptionInSoloOrConfirm(JourneyDirector.PERK_PREFIX + offer.first().code)
                    perksPicked++
                    assertEquals(perksPicked, vm.journey().perks.size)
                }
                else -> fail("etapa inesperada ${journey.phase}")
            }
        }

        assertEquals(JourneyPhase.FINISHED, vm.journey().phase)
        assertEquals(AdventureNodeId.JOURNEY_END, vm.uiState.value.adventure!!.currentNode)
        assertTrue("passou por todas as etapas, só viu $seen", seen.containsAll(
            listOf(JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.MERCHANT, JourneyPhase.DECK, JourneyPhase.COMBAT, JourneyPhase.PERK_PICK)))
        assertTrue(purchased && deckChanged && retriedOnce)
        assertEquals(4, perksPicked)
        assertEquals(4, vm.journey().perks.size)

        // Diamantes: each confirmed victory (and the completion) exactly once; the purchase and the achievements are in the ledger.
        val events = JourneyDirector.rewardEvents(vm.uiState.value.adventure!!)
        assertEquals(events.size, events.map { it.victoryId }.toSet().size)
        val earnedByVictories = events.sumOf { CollectionCatalogue.rewardFor(it.kind) }
        val report = vm.economyReport()
        // One journey: every event is a different discovery, and each one was redeemed (no legacy id).
        val keys = events.map { br.com.ressonancia.core.content.AchievementCatalogue.keyForVictoryId(it.victoryId)!!.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(keys.sorted(), report.redeemedAchievementKeys)
        assertTrue(report.legacyRedeemedIds.isEmpty())
        val achievements = report.ledger.filter { it.entryId.startsWith("oneoff:") }.sumOf { it.amount }
        assertEquals(1, report.ledger.count { it.entryId == "oneoff:${ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY}" })
        val spent = report.ledger.filter { it.amount < 0 }.sumOf { -it.amount }
        assertEquals(earnedByVictories + achievements - spent, vm.uiState.value.diamonds)
        assertNotNull(vm.uiState.value.journeyNotice)

        // Replaying everything changes nothing: the same events, a new ViewModel on the same files (resume), a restart of the process.
        val balance = vm.uiState.value.diamonds
        assertEquals(0, vm.applyRewardEvents(events).granted)
        assertEquals(0, vm.grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY).granted)
        val resumed = vm(dir)
        assertEquals(balance, resumed.uiState.value.diamonds)
        assertEquals(JourneyPhase.FINISHED, resumed.journey().phase)
        assertTrue(resumed.uiState.value.collection.isUnlocked(CardAbilityId.CORTE_SOLAR))
        assertEquals(balance, vm(dir).uiState.value.diamonds)
        // The loaned card is not in the profile (only the shop makes a card permanent).
        assertFalse(resumed.uiState.value.collection.isUnlocked(CardAbilityId.LANCA_DE_CRISTAL))
    }

    @Test fun aJourneyResumesAtTheDeckStepAndInTheMiddleOfAFightWithoutPayingTwice() {
        val dir = folders.newFolder("resume")
        var vm = vm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.ILSA, 77L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        vm = vm(dir)
        assertEquals(JourneyPhase.DECK, vm.journey().phase)
        vm.continueSavedAdventure()
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
        val decks = HeroId.entries.associateWith { JourneyDirector.effectiveDeck(vm.uiState.value.adventure!!, it) }
        vm.confirmJourneyDeck(decks)
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        val combatId = vm.uiState.value.activeCombat!!.combatId
        vm = vm(dir)
        vm.continueSavedAdventure()
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
        assertEquals(combatId, vm.uiState.value.activeCombat!!.combatId)
        playCombatToEnd(vm, HeroId.ILSA)
        if (vm.uiState.value.activeCombat!!.phase == CombatPhase.VICTORY) {
            vm.confirmVictoryAndContinueAdventure()
            val paid = vm.uiState.value.diamonds
            assertEquals(CollectionCatalogue.REWARD_COMMON, paid)
            assertEquals(paid, vm(dir).uiState.value.diamonds)
            assertEquals(JourneyPhase.PERK_PICK, vm.journey().phase)
        }
    }

    @Test fun aLocalPairVotesThroughThePassDeviceFlowAndBothHeroesPickTheDeck() {
        val dir = folders.newFolder("duo")
        val vm = vm(dir)
        vm.startNewJourney(GameMode.LOCAL_DUO, HeroId.RHEN, 5L)
        var adv = vm.uiState.value.adventure!!
        assertEquals(HeroId.ILSA, adv.duoVoteState.currentVoter)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        adv = vm.uiState.value.adventure!!
        assertTrue(adv.duoVoteState.awaitingPassDeviceForVote)
        assertEquals(HeroId.RHEN, adv.duoVoteState.currentVoter)
        assertEquals(JourneyPhase.SCENE, adv.journey!!.phase)
        vm.unlockDuoNarrativeVotePassScreen()
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_rastros")
        adv = vm.uiState.value.adventure!!
        assertEquals(JourneyPhase.DECK, adv.journey!!.phase)
        // Votes diverged: the leader of the first choice (Ilsa) decides, which is "vila".
        assertEquals("opt_j1_vila", adv.journey!!.currentOptionId)
        vm.confirmJourneyDeck(HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adv, it) })
        val combat = vm.uiState.value.activeCombat!!
        assertTrue(combat.awaitingPassDeviceScreen)
        assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)
    }

    @Test fun anInvalidDeckIsRefusedAndNothingChanges() {
        val dir = folders.newFolder("invalid")
        val vm = vm(dir)
        vm.setJ4UnlockAllTechniquesForTest(false)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 9L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        val before = vm.uiState.value.adventure
        // Escolhe uma carta colecionável de Rhen que não foi sorteada como Carta em Teste desta jornada.
        val forbidden = CollectionCatalogue.collectibleAbilities(HeroId.RHEN).first { it != before!!.journey!!.trialCardId }
        vm.confirmJourneyDeck(mapOf(
            HeroId.RHEN to listOf(CardAbilityId.POSTURA_LEAO, CardAbilityId.INVESTIDA_RUBRA, forbidden),
            HeroId.ILSA to CollectionCatalogue.baseAbilities(HeroId.ILSA)
        ))
        assertEquals(before, vm.uiState.value.adventure)
        assertNotNull(vm.uiState.value.statusToastMessage)
        assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)
    }

    @Test fun theClassicCandidateAdventureStillStartsWhenAskedAndRestartKeepsTheKind() {
        val dir = folders.newFolder("classic")
        val vm = vm(dir)
        vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        assertNull(vm.uiState.value.adventure!!.journey)
        assertEquals("5.0-T.2", vm.uiState.value.adventure!!.rulesetVersion)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
        vm.restartEntireAdventure()
        assertNotNull(vm.uiState.value.adventure!!.journey)
        assertEquals(JourneyPhase.SCENE, vm.journey().phase)
    }

    @Test fun aCardIsArmedOnlyByAStatusAlreadyOnTheFieldAndTheNumbersAreThePreviews() {
        val dir = folders.newFolder("synergy")
        val vm = vm(dir)
        vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L)
        vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
        vm.confirmJourneyDeck(HeroId.entries.associateWith { JourneyDirector.effectiveDeck(vm.uiState.value.adventure!!, it) })
        val combat = vm.uiState.value.activeCombat!!
        val evaluate = { c: CombatState -> { stack: HandStack -> PlanAssistanceRules.evaluateCardOptions(c, HeroId.RHEN, c.planFor(HeroId.RHEN), stack) } }
        assertTrue(journeySynergyHints(combat, HeroId.RHEN, combat.rhen.hand, evaluate(combat)).isEmpty())

        val shattered = combat.copy(enemies = combat.enemies.map { it.copy(hasShatter = true) })
        val hints = journeySynergyHints(shattered, HeroId.RHEN, shattered.rhen.hand, evaluate(shattered))
        assertTrue("Rhen tem um Ataque na mão inicial e o alvo está Estilhaçado", hints.isNotEmpty())
        for ((id, hint) in hints) {
            val stack = shattered.rhen.hand.first { it.containsPhysicalId(id) }
            val preview = evaluate(shattered)(stack).enemyTargetPreviews.first { p -> p.modifierBreakdownPt.any { it.startsWith("Estilhaçar") } }
            val label = preview.modifierBreakdownPt.first { it.startsWith("Estilhaçar") }
            assertTrue(hint.fullLabel.contains(label))
            assertTrue(hint.shortLabel.startsWith("✦"))
        }
    }
}
