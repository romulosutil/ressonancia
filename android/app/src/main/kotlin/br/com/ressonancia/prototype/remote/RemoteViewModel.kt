package br.com.ressonancia.prototype.remote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.UUID

data class RemoteUiState(
    val session: RemoteSession? = null,
    val room: RemoteRoomView? = null,
    val draft: HeroTurnPlan? = null,
    val busy: Boolean = false,
    val connected: Boolean = false,
    val message: String? = null,
    val editingServer: Boolean = false,
    val confirmEmptyPlan: Boolean = false,
    val connectionIssue: String? = null,
    val syncFailures: Int = 0,
    /** A final rejection (room refused, room unavailable): no automatic polling until the person retries. */
    val halted: Boolean = false
)

class RemoteViewModel(private val repository: RemoteSessionRepository) : ViewModel() {
    private val mutable = MutableStateFlow(RemoteUiState())
    val state = mutable.asStateFlow()
    private val mutex = Mutex()
    private var cachedEtag: String? = null
    private var cachedEtagKey: String? = null
    init {
        runCatching { repository.load() }.onSuccess { loaded ->
            // Upgrade only handshake metadata, keeping the same request ID/token for a lost create response. Only a protocol no server
            // speaks any more is raised, and to the protocol of the room asked for (classic rooms stay on 2, journey ones on 3).
            val restored = if (loaded != null && !loaded.registered && loaded.registration.protocolVersion < RemoteProtocol.MIN_COMPATIBLE_VERSION)
                loaded.copy(registration = loaded.registration.copy(protocolVersion = protocolFor(loaded.registration))) else loaded
            if (restored != loaded && restored != null) {
                runCatching { repository.save(restored) }.onFailure {
                    mutable.value = mutable.value.copy(session = loaded, draft = loaded?.draft,
                        message = "Não foi possível atualizar o pedido de conexão. A credencial foi preservada.")
                    return@onSuccess
                }
            }
            mutable.value = mutable.value.copy(session = restored, draft = restored?.draft)
        }
            .onFailure { mutable.value = mutable.value.copy(message = "Credencial remota ilegível. Seu save offline está preservado.") }
    }
    fun register(url: String, code: String?, hero: HeroId) = work {
        check(mutable.value.session == null) { "Retome ou remova a conexão anterior primeiro." }
        val normalized = RemoteHttpClient.normalizeUrl(url)
        val normalizedCode = code?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        require(normalizedCode == null || normalizedCode.matches(Regex("[A-Z2-7]{8}"))) { "Código da sala inválido." }
        val token = ByteArray(32).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        // New rooms are journey rooms (5.0-J.1, protocol 3). Joining asks for the same rules: a classic room answers with a clear
        // "create a new room" refusal, and the seat holders of classic rooms resume them through the saved session instead.
        val session = RemoteSession(normalized, token, RoomRegistration.journey(UUID.randomUUID().toString(), hero), normalizedCode)
        persist(session) // Save credential before first request, including lost create/join responses.
        sync()
    }
    suspend fun refresh() {
        if (mutex.isLocked || mutable.value.busy || mutable.value.session == null || mutable.value.halted) return
        mutex.withLock { execute({ sync() }, showBusy = false) }
    }
    fun reconnect() { if (!mutable.value.busy) work { mutable.value = mutable.value.copy(halted = false); sync() } }
    fun editServer(editing: Boolean) { mutable.value = mutable.value.copy(editingServer = editing) }
    fun changeServer(url: String) = work {
        val session = mutable.value.session ?: return@work
        val normalized = RemoteHttpClient.normalizeUrl(url)
        if (session.registered) {
            // Authenticate this exact occupied seat first; a typo cannot discard the previous endpoint.
            val candidate = withContext(Dispatchers.IO) { RemoteHttpClient(normalized, session.token).view(session.code!!) }
            val currentHero = mutable.value.room?.hero
            check(candidate.code == session.code && (currentHero == null || candidate.hero == currentHero)) { "Este endereço não corresponde à sala atual." }
        }
        persist(session.copy(baseUrl = normalized)) // Credential/outbox/registration IDs remain byte-for-byte unchanged.
        cachedEtag = null
        cachedEtagKey = null
        mutable.value = mutable.value.copy(halted = false)
        sync()
        mutable.value = mutable.value.copy(editingServer = false)
    }
    fun clearMessage() { mutable.value = mutable.value.copy(message = null) }
    fun requestConfirm() {
        val plan = mutable.value.room?.combat?.ownPlan ?: return
        if (plan.freeMove == null && plan.paidActions.all { it.verb == ActionVerb.PASS })
            mutable.value = mutable.value.copy(confirmEmptyPlan = true)
        else send(RemoteCommandKind.CONFIRM)
    }
    fun cancelEmptyConfirmation() { mutable.value = mutable.value.copy(confirmEmptyPlan = false) }
    fun confirmEmpty() { cancelEmptyConfirmation(); send(RemoteCommandKind.CONFIRM) }
    fun setDraft(plan: HeroTurnPlan) = work {
        val state = mutable.value
        val room = state.room ?: return@work
        check(state.connected && state.session?.pendingCommand == null && !room.awaitingResultAck && room.combat?.ownPlan?.isConfirmed == false) { "Aguarde a sincronização." }
        val session = state.session!!.copy(draft = plan, draftContext = room.context)
        persist(session)
        mutable.value = mutable.value.copy(draft = plan)
    }
    fun submitDraft(plan: HeroTurnPlan) = work {
        val room = mutable.value.room ?: return@work
        check(mutable.value.connected && !room.awaitingResultAck && room.combat?.ownPlan?.isConfirmed == false) { "Aguarde a sincronização." }
        persist(mutable.value.session!!.copy(draft = plan, draftContext = room.context))
        mutable.value = mutable.value.copy(draft = plan)
        sendInternal(RemoteCommandKind.DRAFT)
    }
    fun send(kind: RemoteCommandKind, option: String? = null, card: String? = null) = work { sendInternal(kind, option, card) }

    /**
     * Journey DECK step: this seat's 3 abilities plus the collectible cards this device has unlocked for its hero (the server checks
     * the deck against them; the base three are implicit). One command both sets the deck and confirms it.
     */
    fun sendDeck(deck: List<CardAbilityId>, owned: Set<CardAbilityId>) = work { sendInternal(RemoteCommandKind.DECK, deck = deck, owned = ownedList(owned)) }

    /** Journey MERCHANT step: leaves the shop, reporting what this device owns now (after its purchases). */
    fun sendMerchantDone(owned: Set<CardAbilityId>) = work { sendInternal(RemoteCommandKind.MERCHANT_DONE, owned = ownedList(owned)) }

    private fun ownedList(owned: Set<CardAbilityId>) = owned.sortedBy { it.ordinal }

    private suspend fun sendInternal(kind: RemoteCommandKind, option: String? = null, card: String? = null,
        deck: List<CardAbilityId>? = null, owned: List<CardAbilityId>? = null) {
        val state = mutable.value
        val room = state.room ?: return
        val session = state.session ?: return
        check(session.pendingCommand == null) { "Há um pedido pendente. Reconecte para confirmar o recebimento." }
        check(state.connected) { "Reconecte antes de enviar." }
        val command = RemoteCommand(UUID.randomUUID().toString(), room.context, room.revision, kind,
            plan = when (kind) {
                RemoteCommandKind.DRAFT -> state.draft ?: room.combat?.ownPlan
                RemoteCommandKind.CONFIRM -> room.combat?.ownPlan
                else -> null
            },
            optionId = option, physicalCardId = card, resultId = if (kind == RemoteCommandKind.ACK_RESULT) room.result?.resultId else null,
            deck = deck, owned = owned)
        persist(session.copy(pendingCommand = command))
        sync()
    }
    fun updatePlaybackStep(index: Int) = work(showBusy = false) {
        val playback = mutable.value.room?.playback ?: return@work
        persist(mutable.value.session!!.copy(playbackResultId = playback.resultId, playbackStepIndex = index.coerceIn(0, playback.steps.size)))
    }
    fun acknowledgeTip(key: String) = work(showBusy = false) {
        val session = mutable.value.session ?: return@work
        persist(session.copy(firstMatchTips = session.firstMatchTips.copy(acknowledged = session.firstMatchTips.acknowledged + key)))
    }
    fun dismissTips() = work(showBusy = false) {
        val session = mutable.value.session ?: return@work
        persist(session.copy(firstMatchTips = session.firstMatchTips.copy(dismissed = true)))
    }
    fun finishPlayback() = work {
        val result = mutable.value.room?.result ?: return@work
        persist(mutable.value.session!!.copy(readResultId = result.resultId))
        sendInternal(RemoteCommandKind.ACK_RESULT)
    }
    fun forget() = work {
        withContext(Dispatchers.IO) { repository.forget() }
        cachedEtag = null
        cachedEtagKey = null
        mutable.value = RemoteUiState(message = "Conexão removida deste aparelho. A sala no servidor continua preservada.")
    }
    fun export() = work {
        val room = mutable.value.room ?: return@work
        val file = withContext(Dispatchers.IO) { repository.export(room) }
        mutable.value = mutable.value.copy(message = "Relatório remoto salvo: ${file.name}")
    }
    private fun protocolFor(registration: RoomRegistration) =
        if (registration.rulesetVersion == RulesetCatalogue.remoteJourneyRuleset.rulesetVersion) RemoteProtocol.JOURNEY_VERSION else RemoteProtocol.CLASSIC_VERSION

    private suspend fun sync() {
        try {
            syncRoom()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            val halt = e is RemoteHttpException && RemoteRecovery.haltsPolling(e, mutable.value.session?.registered == true)
            mutable.value = mutable.value.copy(connected = false, connectionIssue = RemoteConnectionFeedback.failureDetail(e),
                syncFailures = mutable.value.syncFailures + 1, halted = mutable.value.halted || halt)
        }
    }
    private suspend fun syncRoom(staleRetries: Int = 0) {
        var session = mutable.value.session ?: return
        val client = RemoteHttpClient(session.baseUrl, session.token)
        val currentRoom = mutable.value.room
        val etagKey = "${session.baseUrl}|${session.code}"
        val activeEtag = if (currentRoom != null && cachedEtagKey == etagKey) cachedEtag else null
        val view = try {
            if (!session.registered) {
                cachedEtag = null
                cachedEtagKey = null
                withContext(Dispatchers.IO) {
                    if (session.code == null) client.create(session.registration) else client.join(session.code, session.registration)
                }
            } else if (session.pendingCommand != null) {
                cachedEtag = null
                cachedEtagKey = null
                withContext(Dispatchers.IO) { client.command(session.code!!, session.pendingCommand) }
            } else {
                val poll = withContext(Dispatchers.IO) { client.viewIfChanged(session.code!!, activeEtag) }
                if (poll.etag != null) {
                    cachedEtag = poll.etag
                    cachedEtagKey = etagKey
                }
                poll.view ?: currentRoom ?: withContext(Dispatchers.IO) { client.view(session.code!!) }
            }
        } catch (e: RemoteHttpException) {
            if (e.error.code == "STALE" || RemoteRecovery.isFinalRejection(e)) {
                val rejected = session.pendingCommand
                // Keep durable intent until the fresh view is available, even if this GET times out.
                if (session.registered) {
                    cachedEtag = null
                    cachedEtagKey = null
                    val fresh = withContext(Dispatchers.IO) { client.view(session.code!!) }
                    session = session.copy(pendingCommand = null)
                    persist(session)
                    if (e.error.code == "STALE" && rejected != null && RemoteRecovery.canRetry(rejected, fresh)) {
                        val rebased = session.copy(pendingCommand = rejected.copy(requestId = UUID.randomUUID().toString(), expectedRevision = fresh.revision))
                        persist(rebased)
                        if (staleRetries < 2) syncRoom(staleRetries + 1) else accept(rebased, fresh)
                        return
                    }
                    // Both tapped Continue/Repeat: the step already happened, so just show it (no "revise" message).
                    if (RemoteRecovery.alreadyMovedOn(e, rejected)) {
                        accept(session, fresh)
                        return
                    }
                    // Already acknowledged by this seat: accept the receipt without another playback.
                    if (rejected?.kind == RemoteCommandKind.ACK_RESULT && fresh.result?.resultId == rejected.resultId) {
                        accept(session, fresh)
                        return
                    }
                    session = session.copy(draft = fresh.combat?.ownPlan, draftContext = fresh.context)
                    accept(session, fresh)
                } else {
                    persist(session.copy(pendingCommand = null))
                    // Create/join refused (full server, wrong code, other version): resending the same request
                    // cannot succeed, so stop polling until the person taps "Tentar novamente".
                    mutable.value = mutable.value.copy(halted = true)
                }
                mutable.value = mutable.value.copy(message = when (e.error.code) {
                    "STALE" -> "Sala atualizada. Revise seu plano e envie novamente."
                    "VERSION" -> RemoteConnectionFeedback.versionDetail(e.error.message)
                    else -> e.message
                })
                return
            }
            throw e
        }
        session = session.copy(code = view.code, registered = true, pendingCommand = null)
        accept(session, view)
        // Also repairs sessions written by 0.2.1 after a rejected ACK, including process restart.
        if (RemoteRecovery.needsReadAck(session, view)) {
            val ack = RemoteCommand(UUID.randomUUID().toString(), view.context, view.revision,
                RemoteCommandKind.ACK_RESULT, resultId = view.result!!.resultId)
            persist(mutable.value.session!!.copy(pendingCommand = ack))
            syncRoom(staleRetries)
        }
    }
    private suspend fun accept(session: RemoteSession, view: RemoteRoomView) {
        val combat = view.combat
        val draft = if (session.draftContext == view.context && combat?.ownPlan?.isConfirmed == false) session.draft ?: combat.ownPlan
            else view.combat?.ownPlan
        val updated = session.copy(draft = draft, draftContext = view.context)
        persist(updated)
        mutable.value = mutable.value.copy(room = view, draft = draft, connected = true,
            connectionIssue = null, syncFailures = 0)
    }
    private suspend fun persist(session: RemoteSession) {
        if (session != mutable.value.session) withContext(Dispatchers.IO) { repository.save(session) }
        mutable.value = mutable.value.copy(session = session)
    }
    private fun work(showBusy: Boolean = true, block: suspend () -> Unit) {
        if (showBusy) mutable.value = mutable.value.copy(busy = true)
        viewModelScope.launch { mutex.withLock { execute(block, showBusy) } }
    }
    private suspend fun execute(block: suspend () -> Unit, showBusy: Boolean = true) {
        if (showBusy) mutable.value = mutable.value.copy(busy = true)
        try { block() } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            mutable.value = mutable.value.copy(message = e.message ?: "Não foi possível concluir agora. Tente novamente.")
        } finally { if (showBusy) mutable.value = mutable.value.copy(busy = false) }
    }
}
