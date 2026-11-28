package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.remote.*

/** Only rebase explicit intent after a definite STALE rejection. Timeouts keep the exact request. */
object RemoteRecovery {
    fun canRetry(command: RemoteCommand, fresh: RemoteRoomView): Boolean {
        if (fresh.context != command.context) return false
        val combat = fresh.combat
        return when (command.kind) {
            RemoteCommandKind.DRAFT, RemoteCommandKind.CONFIRM -> !fresh.awaitingResultAck &&
                combat?.phase == CombatPhase.PLANNING && combat.ownPlan.isConfirmed == false &&
                !combat.ownHero.isFallen
            RemoteCommandKind.VOTE -> fresh.combat == null && fresh.ownVote == null &&
                fresh.scene.options.any { it.optionId == command.optionId }
            // Journey steps: only while the same step is still open for this seat (the context already matched).
            RemoteCommandKind.DECK -> fresh.journey?.phase == JourneyPhase.DECK && fresh.hero !in fresh.journey!!.deckConfirmed
            RemoteCommandKind.MERCHANT_DONE -> fresh.journey?.phase == JourneyPhase.MERCHANT && fresh.hero !in fresh.journey!!.merchantDone
            RemoteCommandKind.ACK_RESULT -> fresh.awaitingResultAck && !fresh.ownResultAck &&
                fresh.result?.resultId == command.resultId
            else -> false
        }
    }

    /** Continue/Repeat answered STALE: the shared step already moved on (usually the partner tapped first). */
    fun alreadyMovedOn(error: RemoteHttpException, command: RemoteCommand?): Boolean = error.error.code == "STALE" &&
        (command?.kind == RemoteCommandKind.ADVANCE || command?.kind == RemoteCommandKind.RETRY)

    /**
     * The server answered this exact request and resending it cannot help: client errors except 429, and a
     * server bug (500 INTERNAL). Network failures, 429 and 503 stay transient and keep the automatic resend.
     */
    fun isFinalRejection(error: RemoteHttpException): Boolean =
        (error.status in 400..499 && error.status != 429) || (error.status == 500 && error.error.code == "INTERNAL")

    /** Errors that stop automatic polling until the person acts (Tentar novamente, Conexão). */
    fun haltsPolling(error: RemoteHttpException, registered: Boolean): Boolean =
        error.error.code == "ROOM_UNAVAILABLE" || (!registered && isFinalRejection(error))

    fun needsReadAck(session: RemoteSession, room: RemoteRoomView): Boolean =
        session.pendingCommand == null && room.awaitingResultAck && !room.ownResultAck &&
            room.result != null && session.readResultId == room.result?.resultId
}
