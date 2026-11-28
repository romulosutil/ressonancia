package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.remote.*
import org.junit.Assert.*
import org.junit.Test

/** PT1-4, PT1-6 and S1: which server answers end automatic resending and which stay transient. */
class RemoteFailurePolicyTest {
    private fun http(status: Int, code: String, message: String = "Mensagem do servidor.") = RemoteHttpException(status, RemoteError(code, message))
    private fun command(kind: RemoteCommandKind) = RemoteCommand("r".repeat(16), "c1/attempt_1/3/VICTORY", 9, kind)
    private val session = RemoteSession("http://127.0.0.1:18080", "a".repeat(64), RoomRegistration("a".repeat(16)))

    @Test fun staleContinueOrRepeatIsAlreadyDoneButStalePlansAreNot() {
        val stale = http(409, "STALE")
        assertTrue(RemoteRecovery.alreadyMovedOn(stale, command(RemoteCommandKind.ADVANCE)))
        assertTrue(RemoteRecovery.alreadyMovedOn(stale, command(RemoteCommandKind.RETRY)))
        for (kind in listOf(RemoteCommandKind.DRAFT, RemoteCommandKind.CONFIRM, RemoteCommandKind.VOTE, RemoteCommandKind.DISCARD, RemoteCommandKind.ACK_RESULT))
            assertFalse(RemoteRecovery.alreadyMovedOn(stale, command(kind)))
        assertFalse(RemoteRecovery.alreadyMovedOn(http(409, "CONFLICT"), command(RemoteCommandKind.ADVANCE)))
        assertFalse(RemoteRecovery.alreadyMovedOn(stale, null))
    }

    @Test fun capacityAndInternalErrorsAreFinalWhileOverloadStaysTransient() {
        assertTrue(RemoteRecovery.isFinalRejection(http(409, "CAPACITY")))
        assertTrue(RemoteRecovery.isFinalRejection(http(500, "INTERNAL")))
        assertTrue(RemoteRecovery.isFinalRejection(http(410, "ROOM_UNAVAILABLE")))
        assertFalse(RemoteRecovery.isFinalRejection(http(503, "UNAVAILABLE")))
        assertFalse(RemoteRecovery.isFinalRejection(http(503, "CAPACITY"))) // Old server: still transient.
        assertFalse(RemoteRecovery.isFinalRejection(http(429, "RATE_LIMIT")))
        assertFalse(RemoteRecovery.isFinalRejection(http(502, "HTTP_502")))
    }

    @Test fun refusedCreationAndUnavailableRoomPausePollingButPassingFailuresDoNot() {
        assertTrue(RemoteRecovery.haltsPolling(http(409, "CAPACITY"), registered = false))
        assertTrue(RemoteRecovery.haltsPolling(http(500, "INTERNAL"), registered = false))
        assertTrue(RemoteRecovery.haltsPolling(http(410, "ROOM_UNAVAILABLE"), registered = true))
        assertFalse(RemoteRecovery.haltsPolling(http(503, "UNAVAILABLE"), registered = false))
        assertFalse(RemoteRecovery.haltsPolling(http(429, "RATE_LIMIT"), registered = false))
        // A seated phone keeps polling after a single bad request; the room itself is still fine.
        assertFalse(RemoteRecovery.haltsPolling(http(500, "INTERNAL"), registered = true))
    }

    @Test fun messagesExplainFinalErrorsWithoutPromisingAnAutomaticRetry() {
        val full = RemoteConnectionFeedback.failureDetail(http(409, "CAPACITY", "Servidor cheio: o limite de salas foi atingido."))
        assertTrue(full.contains("limite de salas")); assertFalse(full.contains("automaticamente"))
        val internal = RemoteConnectionFeedback.failureDetail(http(500, "INTERNAL"))
        assertFalse(internal.contains("automaticamente"))
        assertTrue(RemoteConnectionFeedback.failureDetail(http(503, "UNAVAILABLE")).contains("automaticamente"))
        val halted = RemoteConnectionFeedback.notice(RemoteUiState(session, halted = true))!!
        assertTrue(halted.canRetry)
        assertTrue(halted.detail.contains("Tentar novamente"))
        assertFalse(halted.detail.contains("será reenviado"))
        assertTrue(RemoteConnectionFeedback.notice(RemoteUiState(session))!!.detail.contains("reenviado com segurança"))
    }

    @Test fun versionRefusalsGiveAdviceThatActuallyHelps() {
        // 0.2.4+ servers explain the conflict themselves (which side is newer); the app shows it as-is.
        val roomOlder = "Esta sala usa as regras 5.0-T.1: foi criada com regras anteriores às deste aplicativo (5.0-T.2). " +
            "Crie uma sala nova neste aparelho; o outro aparelho também precisa estar na mesma versão do aplicativo."
        assertEquals(roomOlder, RemoteConnectionFeedback.failureDetail(http(409, "VERSION", roomOlder)))
        val unknown = "Este servidor não conhece as regras 5.0-T.9 deste aplicativo. Atualize o servidor do computador."
        assertEquals(unknown, RemoteConnectionFeedback.versionDetail(unknown))
        // A 0.2.3 server refuses both a new room and a seat in its own (T.1) rooms: updating it is not enough
        // for the second case, so the advice includes creating a new room.
        val old = RemoteConnectionFeedback.failureDetail(http(409, "VERSION", "Versão incompatível. Atualize os dois aplicativos."))
        assertTrue(old, old.contains("servidor do computador é de uma versão anterior"))
        assertTrue(old, old.contains("atualize o servidor do computador e crie uma sala nova"))
    }
}
