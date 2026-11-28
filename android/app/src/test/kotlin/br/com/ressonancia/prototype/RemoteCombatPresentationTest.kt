package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.remote.*
import br.com.ressonancia.prototype.ui.RessonanciaUiState
import org.junit.Assert.*
import org.junit.Test

class RemoteCombatPresentationTest {
    private fun room(hero: HeroId): RemoteRoomView {
        val adventure = AdventureEngine.createNewAdventure("private-adventure", "private-session", 4242, GameMode.LOCAL_DUO)
        val c = GameEngine.setupCombat("combat", "attempt", 4242, listOf(EnemyKind.ECO_LOBO))
        return RemoteRoomView("ABCDEFGH", 4, "turn-context", hero, true, c.rulesetVersion, c.contentVersion,
            scene = AdventureEngine.currentValidatedScene(adventure), narrativeLeader = HeroId.ILSA,
            combat = RemoteCombatView(c.combatId, c.attemptId, c.turnNumber, c.phase, c.initiative,
                c.hero(hero).copy(drawPile = emptyList()), c.planFor(hero), c.publicPartnerStateFor(hero), c.enemies,
                GameEngine.preview(c, c.planFor(hero)), false))
    }
    @Test fun sharedArenaReceivesOwnCardsAndNoInventedPartnerAbilitiesForEitherHero() {
        for (hero in HeroId.entries) {
            val wire = room(hero)
            val state = RemoteCombatPresentation.uiState(RemoteUiState(room = wire), RessonanciaUiState())!!
            val combat = state.activeCombat!!
            assertEquals(hero, state.activeHumanPlannerHero())
            assertEquals(wire.combat!!.ownHero, combat.hero(hero))
            assertTrue(combat.hero(hero.partner()).hand.isEmpty())
            assertTrue(combat.hero(hero.partner()).drawPile.isEmpty())
            assertTrue(combat.hero(hero.partner()).discardPile.isEmpty())
            assertEquals(wire.combat!!.partner.hp, combat.hero(hero.partner()).hp)
            assertFalse(combat.awaitingPassDeviceScreen)
            assertEquals(wire.combat!!.partner.pings, combat.planFor(hero.partner()).pings)
        }
    }
    @Test fun unconfirmedLocalEditCannotReplacePlanMatchingServerPreviewInArena() {
        val wire = room(HeroId.RHEN)
        val pending = wire.combat!!.ownPlan.copy(paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE)))
        val state = RemoteCombatPresentation.uiState(RemoteUiState(room = wire, draft = pending), RessonanciaUiState())!!
        assertEquals(wire.combat!!.ownPlan, state.activeCombat!!.planRhen)
        assertNotEquals(pending, state.activeCombat!!.planRhen)
    }
    @Test fun recordedReadAcknowledgementPreventsPlaybackRestartOnEveryPoll() {
        val wire = room(HeroId.RHEN)
        val c = wire.combat!!
        val snapshot = RemoteBattleSnapshot(c.combatId, c.attemptId, 1, c.phase, c.initiative, c.ownHero, c.partner, c.enemies)
        val p = RemotePlayback("result", 1, snapshot, snapshot, emptyList(), emptyList(), emptyList(), TurnContributionSummary())
        val result = wire.copy(playback = p, result = RemoteTurnSummary("result", 1, emptyList()), awaitingResultAck = true)
        val session = RemoteSession("http://127.0.0.1:18080", "a".repeat(64), RoomRegistration("abcdefghijklmnop"), "ABCDEFGH", true)
        assertNotNull(RemoteCombatPresentation.uiState(RemoteUiState(session, result), RessonanciaUiState())!!.activeTurnResolutionModal)
        assertNull(RemoteCombatPresentation.uiState(RemoteUiState(session.copy(readResultId = "result"), result), RessonanciaUiState())!!.activeTurnResolutionModal)
    }
    @Test fun concealedPartnerMovementUsesPublicRankAndRoleWithoutInventingAbility() {
        val wire = room(HeroId.RHEN)
        val c = wire.combat!!
        val publicCard = c.partner.handView.first().copy(rank = CardRank.BRONZE, cardType = CardType.CONTROL)
        val start = RemoteCombatPresentation.snapshot(RemoteBattleSnapshot(c.combatId, c.attemptId, 1, c.phase,
            c.initiative, c.ownHero, c.partner.copy(handView = listOf(publicCard)), c.enemies), wire.rulesetVersion, wire.contentVersion)
        val event = CombatDomainEvent.ActionExecuted(HeroId.ILSA, "M", ActionVerb.FREE_MOVE,
            originPhysicalCardId = publicCard.primaryPhysicalId, summaryPt = "A dupla reposicionou uma carta.")
        val result = TurnResolutionResult("move", 1, start, listOf(event), emptyList(),
            causeAndEffectSteps = listOf(CauseAndEffectEntry(causeTitlePt = "Movimento", effectSummaryPt = "", confirmedEvent = event)),
            presentationStartState = start)
        val card = br.com.ressonancia.prototype.ui.CombatPresentation.frames(result, listOf(publicCard)).single().card!!
        assertEquals(CardRank.BRONZE, card.rank)
        assertEquals(CardType.CONTROL, card.publicCardType)
        assertNull(card.abilityId)
        assertTrue(start.ilsa.hand.isEmpty())
    }
}
