package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.DeterministicRngSnapshot
import br.com.ressonancia.core.model.DuoNarrativeVoteState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.remote.RemoteRoomView
import br.com.ressonancia.prototype.economy.ProfileEntitlements

/**
 * The client side of a journey room (protocol 3), kept free of Compose so it can be tested on the JVM. The room's view is the only
 * source: the journey screens of the local game (scene, blessings, end) run on an [AdventureState] rebuilt from it, so the texts and
 * numbers they show are the engine's own, never recomputed by the remote code.
 */
object RemoteJourney {
    /** The journey of [room] as the local screens read it; null for classic rooms. Never carries a seed or a combat. */
    fun adventureOf(room: RemoteRoomView): AdventureState? {
        val view = room.journey ?: return null
        val info = room.adventureInfo
        return AdventureState(
            rulesetVersion = room.rulesetVersion, contentVersion = room.contentVersion,
            adventureId = info?.adventureId ?: "remote_${room.code}", sessionId = room.code,
            seed = 0, rng = DeterministicRngSnapshot(initialSeed = 0, currentState = 0), mode = GameMode.LOCAL_DUO,
            humanHero = room.hero,
            currentNode = room.scene.sceneId, narrativeLeader = room.narrativeLeader,
            // This device only ever votes for its own seat; the partner's vote stays hidden until the room decides.
            duoVoteState = DuoNarrativeVoteState(currentVoter = room.hero),
            rhenHp = info?.rhenHp ?: 0, rhenMaxHp = info?.rhenMaxHp ?: 0,
            ilsaHp = info?.ilsaHp ?: 0, ilsaMaxHp = info?.ilsaMaxHp ?: 0,
            combatSummaries = room.combatSummaries, journey = view.toJourneyState()
        )
    }

    /**
     * Collectible cards this device has unlocked for [hero]: what DECK and MERCHANT_DONE report (the base three are implicit). B6.11: lido
     * da posse do perfil ([ProfileEntitlements.ofCollection], o mesmo conjunto de antes); o protocolo não muda.
     */
    fun reportedOwned(collection: PlayerCollection, hero: HeroId): Set<CardAbilityId> {
        val collectible = RulesetCatalogue.remoteJourneyRuleset.collectibleAbilities
        return ProfileEntitlements.ofCollection(collection).ownedCards(hero).filter { it in collectible && CollectionCatalogue.ownerOf(it) == hero }.toSet()
    }

    /**
     * Decks the DECK screen starts with: this device's own last deck for its hero when it is still valid here (the server only
     * knows the base three until a deck is sent), else the room's pre-fill; the partner's is whatever the room shows.
     */
    fun deckStart(room: RemoteRoomView, collection: PlayerCollection): Map<HeroId, List<CardAbilityId>> {
        val view = room.journey ?: return emptyMap()
        val config = RulesetCatalogue.remoteJourneyRuleset
        fun valid(hero: HeroId, deck: List<CardAbilityId>?, unlocked: Set<CardAbilityId>) =
            deck != null && DeckRules.validate(hero, deck, config, unlocked).isEmpty()
        return HeroId.entries.associateWith { hero ->
            val loaned = view.loaned[hero].orEmpty().toSet()
            val own = collection.lastDeck[hero]
            when {
                hero == room.hero && valid(hero, own, ProfileEntitlements.ofCollection(collection).ownedCards(hero) + loaned) -> own!!
                valid(hero, view.decks[hero], CollectionCatalogue.baseAbilities(hero).toSet() + loaned + view.owned[hero].orEmpty()) -> view.decks.getValue(hero)
                else -> CollectionCatalogue.baseAbilities(hero)
            }
        }
    }

    /** True while this seat has nothing to do in the current journey step and only waits for the partner. */
    fun waitingForPartner(room: RemoteRoomView): Boolean {
        val view = room.journey ?: return false
        return when (view.phase) {
            JourneyPhase.DECK -> room.hero in view.deckConfirmed
            JourneyPhase.MERCHANT -> room.hero in view.merchantDone
            JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK -> room.ownVote != null
            // Remote rooms never enter PUZZLE (Provas are offline only); nothing to wait for if a future server sent it.
            // Remote rooms never enter POST_FIGHT_LOAN_PICK either (Voltéria is offline only).
            JourneyPhase.COMBAT, JourneyPhase.FINISHED, JourneyPhase.PUZZLE, JourneyPhase.POST_FIGHT_LOAN_PICK -> false
        }
    }
}
