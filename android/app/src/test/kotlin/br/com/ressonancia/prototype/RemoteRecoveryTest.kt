package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.remote.*
import org.junit.Assert.*
import org.junit.Test
import java.net.SocketTimeoutException

class RemoteRecoveryTest {
    private val adventure = AdventureEngine.createNewAdventure("a", "s", 123, GameMode.LOCAL_DUO)
    private val combat = GameEngine.setupCombat("c", "attempt", 123, listOf(EnemyKind.ECO_LOBO))
    private val room = RemoteRoomView("ABCDEFGH", 84, "turn", HeroId.ILSA, true, combat.rulesetVersion, combat.contentVersion,
        scene = AdventureEngine.currentValidatedScene(adventure), narrativeLeader = HeroId.ILSA,
        combat = RemoteCombatView(combat.combatId, combat.attemptId, 1, combat.phase, combat.initiative,
            combat.ilsa, combat.planIlsa, combat.publicPartnerStateFor(HeroId.ILSA), combat.enemies,
            GameEngine.preview(combat, combat.planIlsa), false))
    private val session = RemoteSession("http://127.0.0.1:18080", "a".repeat(64), RoomRegistration("a".repeat(16)), room.code, true)
    private val result = room.copy(context = "result/result-5", awaitingResultAck = true,
        result = RemoteTurnSummary("result-5", 5, emptyList()))
    private val ack = RemoteCommand("request".repeat(3), result.context, 83, RemoteCommandKind.ACK_RESULT, resultId = "result-5")

    @Test fun staleAckRetriesOnlyForTheSameUnreadResult() {
        assertTrue(RemoteRecovery.canRetry(ack, result))
        assertFalse(RemoteRecovery.canRetry(ack, result.copy(ownResultAck = true)))
        assertFalse(RemoteRecovery.canRetry(ack, result.copy(awaitingResultAck = false)))
        assertFalse(RemoteRecovery.canRetry(ack, result.copy(result = RemoteTurnSummary("other", 6, emptyList()))))
        assertFalse(RemoteRecovery.canRetry(ack, result.copy(context = "next-turn")))
    }
    @Test fun legacyReadMarkerIsIntentToAckButNeverAcknowledgesAnotherResult() {
        val read = session.copy(readResultId = "result-5")
        assertTrue(RemoteRecovery.needsReadAck(read, result))
        assertFalse(RemoteRecovery.needsReadAck(read.copy(pendingCommand = ack), result))
        assertFalse(RemoteRecovery.needsReadAck(read, result.copy(ownResultAck = true)))
        assertFalse(RemoteRecovery.needsReadAck(read, result.copy(awaitingResultAck = false)))
        assertFalse(RemoteRecovery.needsReadAck(read.copy(readResultId = "other"), result))
        assertFalse(RemoteRecovery.needsReadAck(session, result))
    }
    @Test fun confirmedPlansAndChangedTurnsCannotBeReopenedByRetry() {
        for (kind in listOf(RemoteCommandKind.DRAFT, RemoteCommandKind.CONFIRM)) {
            val command = RemoteCommand("r".repeat(16), room.context, 83, kind, combat.planIlsa)
            assertTrue(RemoteRecovery.canRetry(command, room))
            assertFalse(RemoteRecovery.canRetry(command, room.copy(context = "other-turn")))
            assertFalse(RemoteRecovery.canRetry(command, room.copy(awaitingResultAck = true)))
            assertFalse(RemoteRecovery.canRetry(command, room.copy(combat = room.combat!!.copy(ownPlan = combat.planIlsa.copy(isConfirmed = true)))))
            assertFalse(RemoteRecovery.canRetry(command, room.copy(combat = room.combat!!.copy(phase = CombatPhase.VICTORY))))
        }
    }
    @Test fun voteRebaseRequiresTheSameSceneAndAnAvailableChoice() {
        val scene = room.copy(combat = null, context = "scene")
        val vote = RemoteCommand("v".repeat(16), scene.context, 83, RemoteCommandKind.VOTE,
            optionId = scene.scene.options.first().optionId)
        assertTrue(RemoteRecovery.canRetry(vote, scene))
        assertFalse(RemoteRecovery.canRetry(vote, scene.copy(ownVote = vote.optionId)))
        assertFalse(RemoteRecovery.canRetry(vote.copy(optionId = "absent"), scene))
        assertFalse(RemoteRecovery.canRetry(vote, scene.copy(context = "next-scene")))
    }
    @Test fun stateChangingTransitionsAreNotAutomaticallyRebased() {
        for (kind in listOf(RemoteCommandKind.DISCARD, RemoteCommandKind.ADVANCE, RemoteCommandKind.RETRY))
            assertFalse(RemoteRecovery.canRetry(ack.copy(kind = kind), result))
    }
    @Test fun connectionLossExplainsAutomaticRecoveryWithoutRawException() {
        val raw = SocketTimeoutException("failed to connect /192.168.0.1")
        val state = RemoteUiState(session.copy(pendingCommand = ack), result, connectionIssue = RemoteConnectionFeedback.failureDetail(raw))
        val notice = RemoteConnectionFeedback.notice(state)!!
        assertTrue(notice.canRetry)
        assertTrue(notice.detail.contains("automaticamente"))
        assertTrue(notice.detail.contains("pedido está guardado"))
        assertFalse(notice.detail.contains("failed to connect"))
    }
    @Test fun waitingForPartnerAndPendingOwnAckAreDifferentStates() {
        val read = session.copy(readResultId = "result-5")
        val waiting = RemoteUiState(read, result.copy(ownResultAck = true), connected = true)
        assertEquals("Esperando Rhen concluir a leitura", RemoteConnectionFeedback.status(waiting))
        assertEquals("Enviando sua confirmação…", RemoteConnectionFeedback.status(waiting.copy(room = result)))
        assertNull(RemoteConnectionFeedback.notice(waiting))
    }
    @Test fun backgroundReadsAndLocalPlaybackPersistenceDoNotShowSendingFeedback() {
        assertNull(RemoteConnectionFeedback.notice(RemoteUiState(session, room, connected = true)))
        assertNull(RemoteConnectionFeedback.notice(RemoteUiState(session, room, busy = true, connected = true)))
    }
    @Test fun backoffIsBoundedAndSuccessfulConnectionReturnsToNormalPolling() {
        assertEquals(listOf(1500L, 2000L, 4000L, 8000L, 15000L, 15000L), (0..5).map(RemoteConnectionFeedback::retryDelayMillis))
        assertEquals(15000L, RemoteConnectionFeedback.retryDelayMillis(Int.MAX_VALUE))
    }
    @Test fun accessProblemsGiveRecoveryInstructions() {
        val detail = RemoteConnectionFeedback.failureDetail(RemoteHttpException(401, RemoteError("UNAUTHORIZED", "private raw detail")))
        assertTrue(detail.contains("endereço"))
        assertFalse(detail.contains("private raw detail"))
    }
}
