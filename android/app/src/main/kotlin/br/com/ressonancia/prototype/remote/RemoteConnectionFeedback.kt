package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.model.CombatPhase
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.remote.*
import java.io.IOException

data class RemoteConnectionNotice(val title: String, val detail: String, val canRetry: Boolean = false)

object RemoteConnectionFeedback {
    fun retryDelayMillis(failures: Int): Long = when (failures) {
        0 -> 1500L
        1 -> 2000L
        2 -> 4000L
        3 -> 8000L
        else -> 15000L
    }

    fun failureDetail(error: Exception): String = when (error) {
        is RemoteHttpException -> when (error.error.code) {
            "UNAUTHORIZED" -> "O servidor não reconheceu este aparelho. Confira se o endereço é o mesmo da sala."
            "NOT_FOUND" -> "A sala não foi encontrada neste endereço. Confira o servidor em Conexão."
            "VERSION" -> versionDetail(error.error.message)
            "INTERNAL" -> "O servidor encontrou um erro ao ler a sala. Tente de novo em instantes."
            "CAPACITY", "ROOM_UNAVAILABLE" -> error.error.message
            else -> if (error.status == 429 || error.status >= 500)
                "O servidor precisa de um momento. Vamos tentar de novo automaticamente."
            else error.error.message
        }
        is IOException -> "Confira o Wi-Fi e se o servidor está ligado. Vamos tentar de novo automaticamente."
        else -> error.message ?: "Não foi possível atualizar a sala agora. Confira a conexão."
    }

    /**
     * Servers since 0.2.4 explain the ruleset conflict themselves (room rules vs app, or rules unknown to the
     * server). Older servers only know their own rules: they refuse this app both when creating a room and when
     * joining one of their (older-rules) rooms. Updating the server alone does not fix the second case: the old
     * room keeps its rules, so a new room is needed too.
     */
    fun versionDetail(serverMessage: String): String =
        if (serverMessage.startsWith("Esta sala usa as regras") || serverMessage.startsWith("Este servidor não conhece as regras")) serverMessage
        else "O servidor do computador é de uma versão anterior e não aceita a Jornada (regras 5.0-J.1, servidor 0.3.0 ou mais novo). " +
            "Para jogar, atualize o servidor do computador e crie uma sala nova (salas antigas continuam com as regras anteriores)."

    fun notice(state: RemoteUiState): RemoteConnectionNotice? {
        if (state.session == null) return null
        if (state.halted && !state.connected) return RemoteConnectionNotice("Conexão em pausa",
            (state.connectionIssue ?: "O servidor recusou este pedido.") +
                " Não vamos reenviar sozinhos: toque em Tentar novamente ou edite a conexão.", true)
        if (!state.connected) return RemoteConnectionNotice(
            if (state.connectionIssue == null) "Retomando a aventura…" else "Vamos retomar a conexão",
            (state.connectionIssue ?: "Buscando o último ponto da sala.") +
                if (state.session.pendingCommand != null || !state.session.registered) " Seu pedido está guardado neste aparelho e será reenviado com segurança."
                else " Sua sala continua guardada. Você pode sair e voltar depois.", true)
        state.session.pendingCommand?.let {
            return RemoteConnectionNotice(when (it.kind) {
                RemoteCommandKind.ACK_RESULT -> "Enviando sua confirmação…"
                RemoteCommandKind.CONFIRM -> "Confirmando suas jogadas…"
                RemoteCommandKind.DRAFT -> "Guardando seu plano…"
                RemoteCommandKind.VOTE -> "Enviando sua escolha…"
                RemoteCommandKind.DECK -> "Enviando seu deck…"
                RemoteCommandKind.MERCHANT_DONE -> "Saindo do mercador…"
                else -> "Preparando o próximo passo…"
            }, "Seu pedido está guardado neste aparelho. Assim que o servidor responder, seguimos daqui.")
        }
        return null
    }

    fun status(state: RemoteUiState): String {
        notice(state)?.let { return it.title }
        val room = state.room ?: return "Conectado"
        if (room.awaitingResultAck && (room.ownResultAck || state.session?.readResultId == room.result?.resultId))
            return if (room.ownResultAck) "Esperando ${room.hero.partner().displayName} concluir a leitura" else "Enviando sua confirmação…"
        val c = room.combat
        return when {
            c?.phase == CombatPhase.AWAITING_EXCESS_DISCARD && !c.mustDiscard -> "${room.hero.partner().displayName} está escolhendo o descarte"
            c?.ownPlan?.isConfirmed == true -> "Plano pronto · esperando ${room.hero.partner().displayName}"
            room.journey?.phase == JourneyPhase.DECK && room.hero in room.journey!!.deckConfirmed ->
                "Deck pronto · esperando ${room.hero.partner().displayName}"
            room.journey?.phase == JourneyPhase.MERCHANT && room.hero in room.journey!!.merchantDone ->
                "Você saiu do mercador · esperando ${room.hero.partner().displayName}"
            room.combat == null && room.ownVote != null -> "Escolha enviada · esperando ${room.hero.partner().displayName}"
            else -> "Conectado"
        }
    }
}
