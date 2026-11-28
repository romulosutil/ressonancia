package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.remote.*
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The client half of the remote journey (protocol 3), without a server or Compose: the journey screens run on an [AdventureState] rebuilt
 * from the room's view, the DECK / MERCHANT_DONE commands survive the outbox, retries are limited to the step still open for this seat,
 * and the rewards of the shared journey are paid once to this device's own profile.
 */
class RemoteJourneyTest {
    @get:Rule val folders = TemporaryFolder()

    private fun viewOf(adv: AdventureState, hero: HeroId, confirmed: Set<HeroId> = emptySet(), done: Set<HeroId> = emptySet()): RemoteRoomView {
        val j = adv.journey!!
        val journey = RemoteJourneyView(j.definitionId, j.actIndex, j.level, j.phase, j.perks, j.pendingPerkOffer, j.pendingLoanCandidates,
            j.loaned, j.decks, j.owned, j.choices, j.currentOptionId, j.kaelChargeDelta, j.restBridgeBonus, j.merchantPending, j.lastLevelUp,
            j.rewardEvents, confirmed, done)
        return RemoteRoomView("ABCDEFGH", 7, "journey/${j.actIndex}/${j.phase}", hero, true, adv.rulesetVersion, adv.contentVersion,
            protocolVersion = RemoteProtocol.JOURNEY_VERSION, scene = AdventureEngine.currentValidatedScene(adv), narrativeLeader = adv.narrativeLeader,
            adventureInfo = RemoteAdventureInfo(adv.adventureId, adv.rhenHp, adv.rhenMaxHp, adv.ilsaHp, adv.ilsaMaxHp, null, null),
            combatSummaries = adv.combatSummaries, journey = journey)
    }

    private fun newJourney() = AdventureEngine.createNewJourney("remote_test", "s", 20261019L, GameMode.LOCAL_DUO)

    @Test fun theLocalJourneyScreensReadTheSameSceneTheServerValidatedInEveryStep() {
        var adv = newJourney()
        val seen = mutableSetOf<JourneyPhase>()
        var guard = 0
        while (adv.journey!!.phase != JourneyPhase.FINISHED && guard++ < 40) {
            val j = adv.journey!!
            seen += j.phase
            for (hero in HeroId.entries) {
                val room = viewOf(adv, hero)
                val client = RemoteJourney.adventureOf(room)!!
                // Same text, options and numbers as the engine's own scene: nothing is recomputed differently on the phone.
                assertEquals("${j.phase} ato ${j.actIndex}", room.scene, AdventureEngine.currentValidatedScene(client))
                // Etapa 7 (B7.13): as decisões do Narrador ficam no estado do servidor e nunca vão pelo fio; fora elas, o estado é o mesmo.
                assertTrue(j.narratorDecisions.isNotEmpty() && client.journey!!.narratorDecisions.isEmpty())
                assertEquals(j.copy(narratorDecisions = emptyList()).toString(), client.journey.toString())
                assertEquals(hero, client.duoVoteState.currentVoter); assertEquals(hero, client.humanHero)
                assertEquals(adv.rhenMaxHp, client.rhenMaxHp); assertEquals(adv.ilsaHp, client.ilsaHp)
                assertEquals(0L, client.seed)
                assertNull(client.activeCombat)
            }
            adv = when (j.phase) {
                JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK, JourneyPhase.POST_FIGHT_LOAN_PICK ->
                    AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "c${guard}")
                JourneyPhase.MERCHANT -> AdventureEngine.commitChoice(adv, JourneyDirector.OPT_MERCHANT_DONE, "m$guard")
                JourneyPhase.DECK -> JourneyDirector.confirmDeck(adv, "d$guard")
                JourneyPhase.COMBAT -> {
                    // A won fight (fixture): the engine pays and levels up, exactly as the server does after ADVANCE.
                    val won = adv.activeCombat!!.copy(phase = CombatPhase.VICTORY)
                    JourneyDirector.confirmVictory(adv.copy(activeCombat = won), "v$guard", br.com.ressonancia.core.content.RulesetCatalogue.configFor(adv))
                }
                JourneyPhase.FINISHED -> adv
                JourneyPhase.PUZZLE -> error("Salas remotas não têm Provas")
            }
        }
        assertEquals(JourneyPhase.FINISHED, adv.journey!!.phase)
        assertTrue(seen.toString(), seen.containsAll(setOf(JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.DECK, JourneyPhase.COMBAT, JourneyPhase.PERK_PICK)))
        val end = viewOf(adv, HeroId.RHEN)
        assertEquals(AdventureNodeId.JOURNEY_END, AdventureEngine.currentValidatedScene(RemoteJourney.adventureOf(end)!!).sceneId)
        assertEquals(end.scene, AdventureEngine.currentValidatedScene(RemoteJourney.adventureOf(end)!!))
    }

    @Test fun deckStartPrefersThisDevicesLastDeckOnlyWhileItIsValidHereAndShowsThePartnersDeck() {
        val adv = newJourney()
        val toDeck = AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "c1")
        assertEquals(JourneyPhase.DECK, toDeck.journey!!.phase)
        val room = viewOf(toDeck, HeroId.RHEN)
        val rhenBase = CollectionCatalogue.baseAbilities(HeroId.RHEN)
        // A new profile: the base three for both.
        assertEquals(mapOf(HeroId.RHEN to rhenBase, HeroId.ILSA to CollectionCatalogue.baseAbilities(HeroId.ILSA)), RemoteJourney.deckStart(room, PlayerCollection()))
        // A profile that owns Corte Solar and played with it: that deck comes back.
        val owning = PlayerCollection(unlocked = PlayerCollection().unlocked + (HeroId.RHEN to PlayerCollection().unlockedFor(HeroId.RHEN) + CardAbilityId.CORTE_SOLAR))
            .setLastDeck(HeroId.RHEN, rhenBase.take(2) + CardAbilityId.CORTE_SOLAR)
        assertEquals(rhenBase.take(2) + CardAbilityId.CORTE_SOLAR, RemoteJourney.deckStart(room, owning).getValue(HeroId.RHEN))
        // The same deck on a device that does not own the card is not offered (the server would refuse it).
        val stale = PlayerCollection(lastDeck = mapOf(HeroId.RHEN to rhenBase.take(2) + CardAbilityId.CORTE_SOLAR))
        assertEquals(rhenBase, RemoteJourney.deckStart(room, stale).getValue(HeroId.RHEN))
        // Ilsa's last deck is never used for Rhen's seat, and the partner's deck is the room's.
        val partnerDeck = CollectionCatalogue.baseAbilities(HeroId.ILSA).reversed()
        val withPartner = room.copy(journey = room.journey!!.copy(decks = room.journey!!.decks + (HeroId.ILSA to partnerDeck)))
        assertEquals(partnerDeck, RemoteJourney.deckStart(withPartner, owning).getValue(HeroId.ILSA))
        assertTrue(RemoteJourney.deckStart(room.copy(journey = null), owning).isEmpty())
    }

    @Test fun reportedOwnedHoldsOnlyTheCollectibleCardsOfTheSeatsHero() {
        val unlocked = PlayerCollection().unlocked +
            (HeroId.RHEN to PlayerCollection().unlockedFor(HeroId.RHEN) + CardAbilityId.CORTE_SOLAR + CardAbilityId.BRADO_RUBRO) +
            (HeroId.ILSA to PlayerCollection().unlockedFor(HeroId.ILSA) + CardAbilityId.NEVASCA_FINA)
        val collection = PlayerCollection(unlocked = unlocked)
        assertEquals(setOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.BRADO_RUBRO), RemoteJourney.reportedOwned(collection, HeroId.RHEN))
        assertEquals(setOf(CardAbilityId.NEVASCA_FINA), RemoteJourney.reportedOwned(collection, HeroId.ILSA))
        assertTrue(RemoteJourney.reportedOwned(PlayerCollection(), HeroId.RHEN).isEmpty()) // the base three are implicit
    }

    @Test fun waitingStatesFollowWhatThisSeatAlreadySent() {
        var adv = newJourney()
        val scene = viewOf(adv, HeroId.RHEN)
        assertFalse(RemoteJourney.waitingForPartner(scene))
        assertTrue(RemoteJourney.waitingForPartner(scene.copy(ownVote = scene.scene.options.first().optionId)))
        adv = AdventureEngine.commitChoice(adv, scene.scene.options.first().optionId, "c1")
        val deck = viewOf(adv, HeroId.ILSA)
        assertFalse(RemoteJourney.waitingForPartner(deck))
        assertTrue(RemoteJourney.waitingForPartner(viewOf(adv, HeroId.ILSA, confirmed = setOf(HeroId.ILSA))))
        assertFalse(RemoteJourney.waitingForPartner(viewOf(adv, HeroId.ILSA, confirmed = setOf(HeroId.RHEN))))
        assertTrue(RemoteConnectionFeedback.status(RemoteUiState(room = viewOf(adv, HeroId.ILSA, confirmed = setOf(HeroId.ILSA)), connected = true))
            .startsWith("Deck pronto · esperando Rhen"))
        val merchant = deck.copy(journey = deck.journey!!.copy(phase = JourneyPhase.MERCHANT, merchantDone = setOf(HeroId.ILSA)))
        assertTrue(RemoteJourney.waitingForPartner(merchant))
        assertTrue(RemoteConnectionFeedback.status(RemoteUiState(room = merchant, connected = true)).contains("esperando Rhen"))
        assertFalse(RemoteJourney.waitingForPartner(merchant.copy(hero = HeroId.RHEN)))
    }

    @Test fun deckAndMerchantRequestsStaySavedAndAreRebasedOnlyWhileTheStepIsOpenForThisSeat() {
        val dir = folders.newFolder("outbox")
        val adv = newJourney()
        val toDeck = AdventureEngine.commitChoice(adv, AdventureEngine.currentValidatedScene(adv).options.first().optionId, "c1")
        val deckRoom = viewOf(toDeck, HeroId.RHEN)
        val deck = CollectionCatalogue.baseAbilities(HeroId.RHEN)
        val command = RemoteCommand("d".repeat(16), deckRoom.context, deckRoom.revision, RemoteCommandKind.DECK, deck = deck, owned = listOf(CardAbilityId.CORTE_SOLAR))
        // Persisted before sending and read back identical (a lost response resends exactly this).
        val session = RemoteSession("http://192.168.0.5:18080", "a".repeat(64), RoomRegistration.journey("r".repeat(16), HeroId.RHEN), "ABCDEFGH", true, command)
        RemoteSessionRepository(dir).save(session)
        assertEquals(session, RemoteSessionRepository(dir).load())
        assertEquals(deck, RemoteSessionRepository(dir).load()!!.pendingCommand!!.deck)
        assertTrue(RemoteConnectionFeedback.notice(RemoteUiState(session = session, connected = true))!!.title.contains("deck"))
        // STALE rebase: yes while the same step is open and this seat has not confirmed; never once confirmed or after the step moved on.
        assertTrue(RemoteRecovery.canRetry(command, deckRoom))
        assertFalse(RemoteRecovery.canRetry(command, viewOf(toDeck, HeroId.RHEN, confirmed = setOf(HeroId.RHEN))))
        assertTrue(RemoteRecovery.canRetry(command, viewOf(toDeck, HeroId.RHEN, confirmed = setOf(HeroId.ILSA))))
        assertFalse(RemoteRecovery.canRetry(command, deckRoom.copy(context = "journey/0/COMBAT")))
        val merchantRoom = deckRoom.copy(context = "journey/2/MERCHANT", journey = deckRoom.journey!!.copy(phase = JourneyPhase.MERCHANT))
        val done = RemoteCommand("m".repeat(16), merchantRoom.context, 3, RemoteCommandKind.MERCHANT_DONE, owned = emptyList())
        assertTrue(RemoteRecovery.canRetry(done, merchantRoom))
        assertFalse(RemoteRecovery.canRetry(done, merchantRoom.copy(journey = merchantRoom.journey!!.copy(merchantDone = setOf(HeroId.RHEN)))))
        assertTrue(RemoteConnectionFeedback.notice(RemoteUiState(session = session.copy(pendingCommand = done), connected = true))!!.title.contains("mercador"))
        // Journey rooms are asked for with protocol 3 and the journey ruleset; classic registrations keep protocol 2 semantics.
        val registration = RoomRegistration.journey("q".repeat(16), HeroId.ILSA)
        assertEquals(RemoteProtocol.JOURNEY_VERSION, registration.protocolVersion)
        assertEquals("5.0-J.1", registration.rulesetVersion)
        assertEquals(RemoteProtocol.VERSION, registration.protocolVersion)
    }

    @Test fun eachDevicePaysItsOwnProfileOncePerSharedVictoryEvenIfTheViewIsReadOnEveryPoll() {
        val events = listOf(
            JourneyRewardEvent("journey:remote_x:act1:vila", VictoryRewardKind.COMMON),
            JourneyRewardEvent("journey:remote_x:act4:sentinela", VictoryRewardKind.ELITE)
        )
        val dir = folders.newFolder("rewards")
        val vm = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))
        val world = br.com.ressonancia.core.content.JourneyCatalogue.WORLD1_ID
        vm.applyRemoteJourneyRewards(emptyList(), world)
        assertEquals(0, vm.uiState.value.diamonds)
        // A view of an unknown definition pays nothing (no definition, no key).
        vm.applyRemoteJourneyRewards(events, "mundo_que_nao_existe")
        assertEquals(0, vm.uiState.value.diamonds)
        vm.applyRemoteJourneyRewards(events, world)
        val expected = CollectionCatalogue.rewardFor(VictoryRewardKind.COMMON) + CollectionCatalogue.rewardFor(VictoryRewardKind.ELITE)
        assertEquals(expected, vm.uiState.value.diamonds)
        assertTrue(vm.uiState.value.journeyNotice!!.contains("+$expected"))
        repeat(3) { vm.applyRemoteJourneyRewards(events, world) }
        assertEquals(expected, vm.uiState.value.diamonds)
        // A later event (next victory) pays only itself; and it survives restarting the app.
        val more = events + JourneyRewardEvent("journey:remote_x:complete", VictoryRewardKind.JOURNEY_COMPLETE)
        vm.applyRemoteJourneyRewards(more, world)
        val total = expected + CollectionCatalogue.rewardFor(VictoryRewardKind.JOURNEY_COMPLETE)
        assertEquals(total, vm.uiState.value.diamonds)
        val reopened = RessonanciaViewModel(SaveRepository(dir), CollectionRepository(dir))
        reopened.applyRemoteJourneyRewards(more, world)
        assertEquals(total, reopened.uiState.value.diamonds)
        // The partner's device, with its own profile, receives the same amounts from the same view.
        val other = folders.newFolder("rewards-partner")
        val partnerVm = RessonanciaViewModel(SaveRepository(other), CollectionRepository(other))
        partnerVm.applyRemoteJourneyRewards(more, world)
        assertEquals(total, partnerVm.uiState.value.diamonds)
    }
}
