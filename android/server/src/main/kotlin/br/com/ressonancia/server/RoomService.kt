@file:OptIn(ExperimentalSerializationApi::class)

package br.com.ressonancia.server

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class RoomException(val status: Int, val code: String, override val message: String) : RuntimeException(message)
private fun checkRoom(ok: Boolean, message: String, status: Int = 409, code: String = "CONFLICT") {
    if (!ok) throw RoomException(status, code, message)
}

/**
 * [revision] is the room revision this command produced and [contextAfter] the stage right after it.
 * Since 0.2.3 [command] is stored without its plan and [digest] (SHA-256 of the full command JSON) proves a
 * resend is identical. All three are absent in older receipts: those compare the full command and never relax
 * the revision check.
 */
@Serializable
data class CommandReceipt(val hero: HeroId, val command: RemoteCommand, val revision: Long? = null,
    val contextAfter: String? = null, val digest: String? = null) {
    fun sameAs(other: RemoteCommand): Boolean = digest?.let { it == commandDigest(other) } ?: (command == other)
}

internal fun commandDigest(command: RemoteCommand): String = MessageDigest.getInstance("SHA-256")
    .digest(RemoteProtocol.json.encodeToString(command).toByteArray(StandardCharsets.UTF_8)).joinToString("") { "%02x".format(it) }

/** Rooms that could be decoded, plus codes kept reserved because their file is unusable (code to player message). */
data class RoomLoad(val rooms: List<StoredRoom>, val unavailable: Map<String, String>)

internal const val UNREADABLE_ROOM = "O arquivo desta sala está danificado e foi separado. Crie uma nova sala."
internal const val INCOMPATIBLE_ROOM = "Esta sala foi criada com outra versão das regras e não pode continuar neste servidor."

@Serializable
data class StoredRoom(
    val code: String,
    val creationId: String,
    val revision: Long = 0,
    val ownerHero: HeroId,
    val ownerTokenHash: String,
    val partnerTokenHash: String? = null,
    val adventure: AdventureState,
    val receipts: List<CommandReceipt> = emptyList(),
    val result: RemoteTurnSummary? = null,
    val resultAcks: Set<HeroId> = emptySet(),
    val history: List<RemoteTurnSummary> = emptyList(),
    val lastResolution: TurnResolutionResult? = null,
    /** Journey DECK step: heroes whose deck is confirmed. Absent from classic rooms' files (EncodeDefault NEVER keeps them byte-identical). */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val deckConfirmed: Set<HeroId> = emptySet(),
    /** Journey MERCHANT step: heroes who left the shop. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val merchantDone: Set<HeroId> = emptySet()
)

/** One authoritative process; a complete command/result/receipt is one atomic durable snapshot. */
open class RoomStore(val directory: Path) {
    init { Files.createDirectories(directory) }
    fun loadAll(): List<StoredRoom> = loadReport().rooms

    /**
     * One unusable file never stops the others: it is renamed to `.invalid` and its code stays reserved. A file
     * whose name differs from the code inside it (e.g. a renamed backup) is unusable too: only `<code>.json`,
     * the file [save] writes, can hold a room, so an old copy never replaces the real room on restart.
     */
    fun loadReport(): RoomLoad {
        val rooms = mutableListOf<StoredRoom>()
        val unavailable = linkedMapOf<String, String>()
        val paths = Files.list(directory).use { it.toList() }.sortedBy { it.fileName.toString() }
        fun quarantine(path: Path, reason: String) {
            val name = path.fileName.toString()
            unavailable[name.take(8)] = UNREADABLE_ROOM
            val target = path.resolveSibling(if (Files.exists(path.resolveSibling("$name.invalid")))
                "$name.${System.currentTimeMillis()}.invalid" else "$name.invalid")
            val moved = runCatching { Files.move(path, target) }.isSuccess
            System.err.println("Sala ${name.take(8)} $reason; " +
                if (moved) "movida para ${target.fileName}." else "não foi possível movê-la; ignorada.")
        }
        for (path in paths) {
            val name = path.fileName.toString()
            when {
                name.matches(ROOM_FILE) -> {
                    val room = try {
                        RemoteProtocol.json.decodeFromString<StoredRoom>(Files.readString(path))
                    } catch (e: Exception) {
                        quarantine(path, "ilegível (${e.javaClass.simpleName})"); continue
                    }
                    if (room.code == name.removeSuffix(".json")) rooms += room
                    else quarantine(path, "contém o código de outra sala (${room.code}) e não a substitui")
                }
                name.matches(QUARANTINED_FILE) -> unavailable.putIfAbsent(name.take(8), UNREADABLE_ROOM)
            }
        }
        return RoomLoad(rooms, unavailable)
    }
    open fun save(room: StoredRoom) {
        val target = directory.resolve("${room.code}.json")
        val temp = Files.createTempFile(directory, "room-", ".tmp")
        try {
            FileChannel.open(temp, StandardOpenOption.WRITE).use { channel ->
                val bytes = java.nio.ByteBuffer.wrap(RemoteProtocol.json.encodeToString(room).toByteArray(StandardCharsets.UTF_8))
                while (bytes.hasRemaining()) channel.write(bytes)
                channel.force(true)
            }
            // Fail closed on filesystems without atomic replace; never acknowledge a partial commit.
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally { Files.deleteIfExists(temp) }
    }
    private companion object {
        val ROOM_FILE = Regex("[A-Z2-7]{8}\\.json")
        val QUARANTINED_FILE = Regex("[A-Z2-7]{8}\\.json(\\.[0-9]+)?\\.invalid")
    }
}

data class RoomViewResult(val etag: String, val view: RemoteRoomView?)

class RoomService(private val store: RoomStore, private val random: SecureRandom = SecureRandom()) {
    private data class ReceiptKey(val hero: HeroId, val requestId: String)
    private data class TransitionKey(val kind: RemoteCommandKind, val context: String)
    private data class PlaybackCacheKey(val roomCode: String, val resultId: String, val hero: HeroId)

    private val rooms = mutableMapOf<String, StoredRoom>()
    private val receiptsByKey = mutableMapOf<String, Map<ReceiptKey, CommandReceipt>>()
    private val transitionsByRoom = mutableMapOf<String, Set<TransitionKey>>()
    private val playbackCache = mutableMapOf<PlaybackCacheKey, RemotePlayback>()
    internal var playbackBuildCount: Long = 0L
        private set
    /** Codes whose room cannot be served (unreadable or other ruleset); they answer a clear error and stay reserved. */
    private val unavailable = mutableMapOf<String, String>()
    /**
     * Requests answered without a commit (draft equal to the stored plan, Continue/Repeat already done) keep
     * no durable receipt; this bounded memory still answers "same ID, other content" with CONFLICT. After a
     * restart such an ID is simply evaluated again: it had no effect, so nothing can be applied twice.
     */
    private val answeredWithoutCommit = mutableMapOf<String, LinkedHashMap<String, String>>()
    init {
        val load = store.loadReport()
        unavailable += load.unavailable
        load.rooms.forEach {
            // Every supported ruleset keeps being served: a room ends under the rules it was created with.
            if (RulesetCatalogue.isSupported(it.adventure.rulesetVersion, it.adventure.contentVersion)) {
                rooms[it.code] = it
                indexRoom(it)
            } else {
                unavailable[it.code] = INCOMPATIBLE_ROOM
                System.err.println("Sala ${it.code} usa regras ${it.adventure.rulesetVersion}/${it.adventure.contentVersion}; mantida em disco e indisponível.")
            }
        }
    }

    @Synchronized
    fun create(token: String, registration: RoomRegistration, viewLevel: Int = RemoteProtocol.VIEW_LEVEL): RemoteRoomView {
        validateRegistration(registration); validateToken(token)
        if (isJourneyRuleset(registration.rulesetVersion)) requireJourneyClient(registration, viewLevel)
        val hash = hash(token)
        rooms.values.firstOrNull { it.creationId == registration.requestId && sameHash(it.ownerTokenHash, hash) }?.let {
            checkRoom(it.ownerHero == registration.hero, "Pedido de criação reutilizado com outro herói.")
            requireJourneyClient(it, viewLevel)
            return project(it, it.ownerHero)
        }
        // Not transient: a client must not keep resending this. 409 is shown as-is by every app version.
        checkRoom(rooms.size < MAX_ROOMS, "Servidor cheio: o limite de salas foi atingido. Peça a quem cuida do servidor para liberar espaço.",
            409, "CAPACITY")
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        var code: String
        do { code = (1..8).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("") } while (code in rooms || code in unavailable)
        // The room uses the rules the creating app asked for (validated as supported): an older app keeps creating
        // rooms it can play, a newer one gets the current default.
        val config = RulesetCatalogue.rulesetFor(registration.rulesetVersion, registration.contentVersion)!!
        // A journey room (5.0-J.1) is two humans on the journey engine; the classic ones keep the fixed graph.
        val adventure = if (isJourneyRuleset(config.rulesetVersion))
            AdventureEngine.createNewJourney("remote_${UUID.randomUUID()}", UUID.randomUUID().toString(), random.nextLong(), GameMode.LOCAL_DUO,
                config = config)
        else AdventureEngine.createNewAdventure("remote_${UUID.randomUUID()}", UUID.randomUUID().toString(),
            random.nextLong(), GameMode.LOCAL_DUO, config = config)
        val room = StoredRoom(code, registration.requestId, ownerHero = registration.hero, ownerTokenHash = hash,
            adventure = adventure)
        commit(room)
        return project(room, room.ownerHero)
    }

    @Synchronized
    fun join(code: String, token: String, registration: RoomRegistration, viewLevel: Int = RemoteProtocol.VIEW_LEVEL): RemoteRoomView {
        validateRegistration(registration); validateToken(token)
        val room = getRoom(code)
        // A journey room never admits (or shows anything to) a protocol-2 client; nothing is stored for it.
        if (room.adventure.journey != null) requireJourneyClient(registration, viewLevel)
        val hash = hash(token)
        if (sameHash(room.ownerTokenHash, hash)) return project(room, room.ownerHero)
        room.partnerTokenHash?.let {
            checkRoom(sameHash(it, hash), "Sala completa.", 409, "ROOM_FULL")
            return project(room, room.ownerHero.partner())
        }
        // Both seats must play the same rules: the free seat only accepts an app asking for this room's ruleset.
        val roomRules = room.adventure.rulesetVersion
        checkRoom(registration.rulesetVersion == roomRules && registration.contentVersion == room.adventure.contentVersion,
            versionConflictMessage(roomRules, registration.rulesetVersion), 409, "VERSION")
        val joined = room.copy(partnerTokenHash = hash, revision = room.revision + 1)
        commit(joined)
        return project(joined, joined.ownerHero.partner())
    }

    @Synchronized
    fun view(code: String, token: String, viewLevel: Int = RemoteProtocol.VIEW_LEVEL): RemoteRoomView {
        val room = getRoom(code)
        val hero = authenticate(room, token)
        requireJourneyClient(room, viewLevel)
        return project(room, hero)
    }

    @Synchronized
    fun viewIfChanged(code: String, token: String, ifNoneMatch: String?, viewLevel: Int = RemoteProtocol.VIEW_LEVEL): RoomViewResult {
        val room = getRoom(code)
        val hero = authenticate(room, token)
        requireJourneyClient(room, viewLevel)
        val etag = computeEtag(room.code, room.revision, hero, viewLevel)
        if (etagMatches(ifNoneMatch, etag)) return RoomViewResult(etag, null)
        return RoomViewResult(etag, project(room, hero))
    }

    @Synchronized
    fun command(code: String, token: String, command: RemoteCommand, viewLevel: Int = RemoteProtocol.VIEW_LEVEL): RemoteRoomView {
        val room = getRoom(code)
        val hero = authenticate(room, token)
        requireJourneyClient(room, viewLevel)
        checkRoom(command.requestId.matches(Regex("[a-zA-Z0-9_-]{16,80}")), "ID inválido.", 400, "INVALID")
        receiptsByKey[code]?.get(ReceiptKey(hero, command.requestId))?.let {
            checkRoom(it.sameAs(command), "ID de comando reutilizado com outro conteúdo.")
            return project(room, hero)
        }
        val key = "$hero/${command.requestId}"
        answeredWithoutCommit[code]?.get(key)?.let {
            checkRoom(it == commandDigest(command), "ID de comando reutilizado com outro conteúdo.")
            return project(room, hero)
        }
        checkRoom(room.partnerTokenHash != null, "Aguarde a segunda pessoa.")
        if (command.context != context(room)) {
            // Both phones pressed Continue/Repeat: the transition this seat asked for already happened once.
            if (alreadyTransitioned(room, command)) return answeredWithoutCommit(room, hero, key, command)
            throw RoomException(409, "STALE", "A etapa mudou. Sincronize a sala.")
        }
        checkRoom(command.expectedRevision == room.revision || onlyPartnerChangedSince(room, hero, command),
            "A sala mudou. Revise e tente novamente.", 409, "STALE")
        checkRoom(room.receipts.size < 10000, "Limite de comandos desta sala atingido.", 409, "CAPACITY")
        val changed = apply(room, hero, command)
        // A draft equal to the stored plan changes nothing durable: no revision bump, no rewrite of the room file.
        if (command.kind == RemoteCommandKind.DRAFT && changed == room) return answeredWithoutCommit(room, hero, key, command)
        val revision = room.revision + 1
        val nextContext = context(changed)
        val receipt = CommandReceipt(hero, command.copy(plan = null), revision, nextContext, commandDigest(command))
        val next = changed.copy(revision = revision,
            receipts = pruneReceipts(room.receipts + receipt, nextContext))
        commit(next) // Memory changes only after persistence succeeds.
        return project(next, hero)
    }

    private fun answeredWithoutCommit(room: StoredRoom, hero: HeroId, key: String, command: RemoteCommand): RemoteRoomView {
        answeredWithoutCommit.getOrPut(room.code) { object : LinkedHashMap<String, String>() {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 256
        } }[key] = commandDigest(command)
        return project(room, hero)
    }

    /**
     * True when every commit after [RemoteCommand.expectedRevision] came from the partner, was a private step
     * (draft, confirmation, vote or reading) and left the stage exactly at the command's context. Anything else
     * (own change, join, stage change, legacy receipt without revision) keeps the strict STALE answer.
     */
    private fun onlyPartnerChangedSince(room: StoredRoom, hero: HeroId, command: RemoteCommand): Boolean {
        val gap = room.revision - command.expectedRevision
        if (gap <= 0 || gap > room.receipts.size) return false
        return room.receipts.takeLast(gap.toInt()).withIndex().all { (index, receipt) ->
            receipt.revision == command.expectedRevision + 1 + index && receipt.hero != hero &&
                receipt.command.kind in PARTNER_PRIVATE_KINDS &&
                receipt.command.context == command.context && receipt.contextAfter == command.context
        }
    }

    /** ADVANCE/RETRY from the same stage was already committed (by either seat): nothing left to do. */
    private fun alreadyTransitioned(room: StoredRoom, command: RemoteCommand): Boolean =
        (command.kind == RemoteCommandKind.ADVANCE || command.kind == RemoteCommandKind.RETRY) &&
            transitionsByRoom[room.code]?.contains(TransitionKey(command.kind, command.context)) == true

    private fun apply(room: StoredRoom, hero: HeroId, cmd: RemoteCommand): StoredRoom {
        val adv = room.adventure
        if (cmd.kind == RemoteCommandKind.ACK_RESULT) {
            checkRoom(room.result != null && cmd.resultId == room.result.resultId, "Resultado incorreto.")
            checkRoom(room.resultAcks.size < 2, "Resultado já encerrado.")
            return room.copy(resultAcks = room.resultAcks + hero)
        }
        checkRoom(room.result == null || room.resultAcks.size == 2, "A dupla precisa concluir a leitura do resultado.")
        if (cmd.kind == RemoteCommandKind.VOTE) {
            checkRoom(adv.activeCombat == null, "Há um combate ativo.")
            adv.journey?.let { checkRoom(it.phase in VOTE_PHASES, "Esta etapa da jornada usa outro comando.") }
            val scene = AdventureEngine.currentValidatedScene(adv)
            checkRoom(scene.options.any { it.optionId == cmd.optionId }, "Opção inválida.", 400, "INVALID")
            val vote = if (hero == HeroId.RHEN) adv.duoVoteState.rhenVoteOptionId else adv.duoVoteState.ilsaVoteOptionId
            checkRoom(vote == null, "Seu voto já está confirmado.")
            // Both remote players vote, including the single-option gate. Keep hidden until committed.
            val votes = if (hero == HeroId.RHEN) adv.duoVoteState.copy(rhenVoteOptionId = cmd.optionId)
                else adv.duoVoteState.copy(ilsaVoteOptionId = cmd.optionId)
            var next = adv.copy(duoVoteState = votes)
            if (votes.rhenVoteOptionId != null && votes.ilsaVoteOptionId != null) {
                val chosen = if (adv.narrativeLeader == HeroId.RHEN) votes.rhenVoteOptionId else votes.ilsaVoteOptionId
                next = AdventureEngine.commitChoice(next, chosen!!, "scene_${adv.currentNode}_${cmd.requestId}",
                    votes.rhenVoteOptionId, votes.ilsaVoteOptionId)
                next = opaqueNewCombat(next)
            }
            return room.copy(adventure = next, lastResolution = if (next.activeCombat != null) null else room.lastResolution)
        }
        if (cmd.kind == RemoteCommandKind.DECK) return applyDeck(room, hero, cmd)
        if (cmd.kind == RemoteCommandKind.MERCHANT_DONE) return applyMerchantDone(room, hero, cmd)
        val combat = adv.activeCombat ?: throw RoomException(409, "CONFLICT", "Sem combate ativo.")
        when (cmd.kind) {
            RemoteCommandKind.DRAFT, RemoteCommandKind.CONFIRM -> {
                checkRoom(combat.phase == CombatPhase.PLANNING && !combat.hero(hero).isFallen, "Não pode planejar agora.")
                checkRoom(!combat.planFor(hero).isConfirmed, "Plano já confirmado.")
                val plan = validatePlan(combat, hero, cmd.plan ?: combat.planFor(hero)).copy(
                    isConfirmed = cmd.kind == RemoteCommandKind.CONFIRM, botPolicyVersion = null)
                val updated = combat.updatePlan(hero) { plan }
                if (updated.planRhen.isConfirmed && updated.planIlsa.isConfirmed) {
                    val result = GameEngine.resolveTurn(updated, updated.planRhen, updated.planIlsa,
                        "remote_${updated.combatId}_${updated.attemptId}_${updated.turnNumber}")
                    return withResult(room, result)
                }
                return room.copy(adventure = adv.copy(activeCombat = updated))
            }
            RemoteCommandKind.DISCARD -> {
                checkRoom(combat.phase == CombatPhase.AWAITING_EXCESS_DISCARD && combat.pendingExcessDiscardHero == hero,
                    "O descarte pertence a outro jogador ou etapa.")
                val id = cmd.physicalCardId ?: ""
                checkRoom(combat.hero(hero).hand.any { it.containsPhysicalId(id) }, "Carta ausente.", 400, "INVALID")
                val result = GameEngine.resolveMandatoryExcessDiscard(combat, hero, id, cmd.requestId)
                val lines = publicLines(result)
                // Nothing public happened besides the discard itself: no reading barrier for either seat.
                if (lines.isEmpty()) return room.copy(adventure = withCombat(adv, result.nextState))
                return withResult(room, result, listOf("${hero.displayName} descartou 1 carta para ficar com " +
                    "${RulesetCatalogue.configFor(combat).handTargetPositions} posições.") + lines)
            }
            RemoteCommandKind.ADVANCE -> {
                checkRoom(combat.phase == CombatPhase.VICTORY, "O combate ainda não foi vencido.")
                return room.copy(adventure = AdventureEngine.confirmCombatVictoryAndAdvance(adv, cmd.requestId), lastResolution = null)
            }
            RemoteCommandKind.RETRY -> {
                checkRoom(combat.phase == CombatPhase.DEFEAT, "Repetição disponível apenas após derrota.")
                return room.copy(adventure = opaqueNewCombat(AdventureEngine.retryCurrentCombatWithFullHp(adv, cmd.requestId)), lastResolution = null)
            }
            else -> throw RoomException(400, "INVALID", "Comando inválido.")
        }
    }

    /** The unlocked collectible cards a device reports for its own hero: only that hero's, only cards the ruleset sells. */
    private fun reportedOwned(hero: HeroId, reported: List<CardAbilityId>, config: RulesetConfig): Set<CardAbilityId> {
        val set = reported.toSet()
        checkRoom(reported.size <= 16 && set.all { CollectionCatalogue.ownerOf(it) == hero && it in config.collectibleAbilities },
            "Cartas desbloqueadas inválidas para ${hero.displayName}.", 400, "INVALID")
        return set
    }

    /**
     * Journey DECK: this hero's 3 abilities, checked by the engine's own DeckRules against what the device says it owns (plus the
     * journey's loans). The fight starts when both heroes have confirmed; its cards get opaque physical IDs like any other fight.
     */
    private fun applyDeck(room: StoredRoom, hero: HeroId, cmd: RemoteCommand): StoredRoom {
        val adv = room.adventure
        val j = adv.journey ?: throw RoomException(409, "CONFLICT", NOT_A_JOURNEY)
        checkRoom(j.phase == JourneyPhase.DECK, "Os decks não estão em escolha agora.")
        checkRoom(hero !in room.deckConfirmed, "Seu deck já está confirmado.")
        val deck = cmd.deck ?: throw RoomException(400, "INVALID", "Envie as 3 habilidades do deck.")
        val owned = j.owned + (hero to reportedOwned(hero, cmd.owned ?: emptyList(), RulesetCatalogue.configFor(adv)))
        JourneyDirector.validateDeck(adv, hero, deck, owned).firstOrNull()?.let { throw RoomException(400, "INVALID", it) }
        var next = JourneyDirector.selectDeck(adv, hero, deck, cmd.requestId, owned)
        val confirmed = room.deckConfirmed + hero
        if (confirmed.size < HeroId.entries.size) return room.copy(adventure = next, deckConfirmed = confirmed)
        next = opaqueNewCombat(JourneyDirector.confirmDeck(next, "deck_start_${cmd.requestId}", next.journey!!.owned))
        checkRoom(next.activeCombat != null, "Os decks não puderam iniciar o combate.")
        return room.copy(adventure = next, deckConfirmed = emptySet(), lastResolution = null)
    }

    /** Journey MERCHANT: each device shops with its own profile; the journey goes on when both left, with what each reported. */
    private fun applyMerchantDone(room: StoredRoom, hero: HeroId, cmd: RemoteCommand): StoredRoom {
        val adv = room.adventure
        val j = adv.journey ?: throw RoomException(409, "CONFLICT", NOT_A_JOURNEY)
        checkRoom(j.phase == JourneyPhase.MERCHANT, "O mercador não está aberto.")
        checkRoom(hero !in room.merchantDone, "Você já saiu do mercador.")
        val owned = j.owned + (hero to reportedOwned(hero, cmd.owned ?: emptyList(), RulesetCatalogue.configFor(adv)))
        var next = JourneyDirector.withOwnedCards(adv, owned)
        val done = room.merchantDone + hero
        if (done.size < HeroId.entries.size) return room.copy(adventure = next, merchantDone = done)
        next = AdventureEngine.commitChoice(next, JourneyDirector.OPT_MERCHANT_DONE, "merchant_${cmd.requestId}",
            JourneyDirector.OPT_MERCHANT_DONE, JourneyDirector.OPT_MERCHANT_DONE)
        checkRoom(next.journey?.phase != JourneyPhase.MERCHANT, "O mercador não pôde ser encerrado.")
        return room.copy(adventure = next, merchantDone = emptySet())
    }

    private fun validatePlan(state: CombatState, hero: HeroId, candidate: HeroTurnPlan): HeroTurnPlan {
        checkRoom(candidate.heroId == hero && candidate.paidActions.size == 3, "Plano de outro herói ou tamanho inválido.", 400, "INVALID")
        checkRoom(candidate.pings.size <= PingType.entries.size && candidate.pings.distinct() == candidate.pings,
            "Sinais inválidos.", 400, "INVALID")
        checkRoom(candidate.freeMove?.verb == null || candidate.freeMove?.verb == ActionVerb.FREE_MOVE || candidate.freeMove?.verb == ActionVerb.PASS,
            "Movimento grátis inválido.", 400, "INVALID")
        checkRoom(candidate.paidActions.none { it.verb == ActionVerb.FREE_MOVE }, "Movimento grátis em ação paga.", 400, "INVALID")
        val used = candidate.paidActions.filter { it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE }.mapNotNull { it.originPhysicalCardId }
        checkRoom(used.distinct().size == used.size, "Carta repetida no plano.", 400, "INVALID")
        val plan = candidate.copy(isConfirmed = false, botPolicyVersion = null)
        // Same whole-plan validation the offline UI relies on (fallen partner, Elo targets, scheduled cards).
        GameEngine.validatePlan(state, plan).let { checkRoom(it.isValid, it.messagePt ?: "Plano inválido.", 400, "INVALID") }
        candidate.freeMove?.let {
            checkRoom(GameEngine.validatePlannedAction(state, hero, plan, null, it).isValid, "Movimento grátis inválido.", 400, "INVALID")
        }
        candidate.paidActions.forEachIndexed { index, action ->
            val validation = GameEngine.validatePlannedAction(state, hero, plan, index, action)
            checkRoom(validation.isValid, validation.messagePt ?: "Ação inválida.", 400, "INVALID")
            when (val target = action.target) {
                is ActionTarget.EnemyTarget -> checkRoom(state.enemies.any { it.instanceId == target.enemyInstanceId && it.hp > 0 }, "Inimigo inválido.", 400, "INVALID")
                is ActionTarget.PromotionTargets -> checkRoom(target.targetPhysicalCardIds.size in 1..2 &&
                    target.targetPhysicalCardIds.distinct().size == target.targetPhysicalCardIds.size &&
                    target.targetPhysicalCardIds.all { state.rhen.findStackByPhysicalId(it) != null }, "Alvos de Elo inválidos.", 400, "INVALID")
                else -> Unit
            }
        }
        candidate.freeDiscardPhysicalCardId?.let {
            checkRoom(state.hero(hero).findStackByPhysicalId(it) != null, "Descarte inválido.", 400, "INVALID")
        }
        candidate.promotionRequest?.let { request ->
            checkRoom(hero == HeroId.ILSA && request.actionSlotNumber in 1..3 && request.targetPhysicalCardIds.size in 1..2 &&
                request.targetPhysicalCardIds.all { state.rhen.findStackByPhysicalId(it) != null }, "Pedido de Elo inválido.", 400, "INVALID")
        }
        return plan
    }

    private fun withResult(room: StoredRoom, result: TurnResolutionResult, lines: List<String> = publicLines(result)): StoredRoom {
        val summary = RemoteTurnSummary(result.resultId, result.turnNumber, lines)
        return room.copy(adventure = withCombat(room.adventure, result.nextState), result = summary, resultAcks = emptySet(),
            history = (room.history + summary).takeLast(MAX_HISTORY), lastResolution = result)
    }

    private fun withCombat(adv: AdventureState, next: CombatState) =
        adv.copy(activeCombat = next, rng = next.rng, rhenHp = next.rhen.hp, ilsaHp = next.ilsa.hp)

    private fun publicLines(result: TurnResolutionResult): List<String> {
        // Never serialize result.nextState/presentationStartState or draw/merge events to a client.
        return result.events.mapNotNull { event -> when (event) {
            is CombatDomainEvent.ActionExecuted -> if (event.verb == ActionVerb.FREE_MOVE || event.verb == ActionVerb.PAID_MOVE)
                "${event.heroId.displayName} · ${event.slotLabel}: reposicionou uma carta."
                else "${event.heroId.displayName} · ${event.slotLabel}: ${event.summaryPt}"
            is CombatDomainEvent.ActionFailed -> "${event.heroId.displayName}: ${event.reason.explanationPt}"
            is CombatDomainEvent.DamageDealtToEnemy -> "${event.targetNamePt}: −${event.hpLost} Vida, ${event.absorbedByGuard} absorvido pela Guarda."
            is CombatDomainEvent.DamageDealtToHero -> "${event.targetHeroId.displayName}: −${event.hpLost} Vida, ${event.absorbedByGuard} absorvido pela Guarda."
            is CombatDomainEvent.DoubleResonanceTriggered -> "Ressonância contra ${event.targetNamePt}."
            is CombatDomainEvent.PromotionInvalid -> "Elo: ${event.reason.explanationPt}"
            is CombatDomainEvent.CombatEnded -> if (event.victory) "Combate vencido!" else "A dupla caiu."
            else -> null
        } }
    }

    /** Replace revealing local IDs once, before a new fight is exposed; retain every owner and copy. */
    private fun opaqueNewCombat(adv: AdventureState): AdventureState {
        val state = adv.activeCombat ?: return adv
        val ids = mutableMapOf<String, String>()
        fun card(c: PhysicalCard) = c.copy(id = ids.getOrPut(c.id) { UUID.randomUUID().toString() })
        fun hero(h: HeroCombatState) = h.copy(hand = h.hand.map { it.copy(members = it.members.map(::card)) },
            drawPile = h.drawPile.map(::card), discardPile = h.discardPile.map(::card),
            exilePile = h.exilePile.map { it.copy(physicalCard = card(it.physicalCard)) })
        return adv.copy(activeCombat = state.copy(rhen = hero(state.rhen), ilsa = hero(state.ilsa)))
    }

    private fun project(room: StoredRoom, hero: HeroId): RemoteRoomView {
        val adv = room.adventure
        val combat = adv.activeCombat
        val view = combat?.let {
            val plan = it.planFor(hero)
            val preview = GameEngine.preview(it, plan)
            val cards = (it.hero(hero).hand + preview.simulatedHandAfterPlan).distinctBy { stack -> stack.primaryPhysicalId }
            val evaluations = cards.map { stack ->
                val evaluation = PlanAssistanceRules.evaluateCardOptions(
                    it,
                    hero,
                    plan,
                    stack,
                    replacePaidMoveSlot = false
                )
                evaluation.copy(promotionTargetPreviews = evaluation.promotionTargetPreviews.mapIndexed { index, target ->
                    target.copy(cardNamePt = "Carta de Rhen · posição ${index + 1}")
                })
            }
            val bridgeNotes = plan.normalizedPaidActions().mapIndexedNotNull { index, action ->
                if (action.verb != ActionVerb.BRIDGE) null else {
                    val prefix = plan.copy(paidActions = plan.normalizedPaidActions().mapIndexed { i, a -> if (i < index) a else PlannedAction.pass() })
                    val stack = GameEngine.preview(it, prefix).simulatedHandAfterPlan.firstOrNull { s -> s.containsPhysicalId(action.originPhysicalCardId ?: "") }
                    stack?.let { s -> "Ponte na ação ${index + 1}: " + PlanAssistanceRules.evaluateCardOptions(it, hero, prefix, s).bridgeConsequencePt }
                }
            }
            RemoteCombatView(it.combatId, it.attemptId, it.turnNumber, it.phase, it.initiative,
                it.hero(hero).copy(drawPile = emptyList()), it.planFor(hero), it.publicPartnerStateFor(hero), it.enemies,
                preview, it.phase == CombatPhase.AWAITING_EXCESS_DISCARD && it.pendingExcessDiscardHero == hero,
                evaluations, PlanAssistanceRules.findMergeOpportunitiesInHand(it, hero, plan), bridgeNotes, it.bridgeBonusDamageFixed,
                modifiers = it.modifiers)
        }
        val vote = adv.duoVoteState
        val journey = adv.journey
        return RemoteRoomView(room.code, room.revision, context(room), hero, room.partnerTokenHash != null,
            adv.rulesetVersion, adv.contentVersion,
            // A classic room keeps answering protocol 2 (installed 0.2.x apps compare it); only a journey room says 3.
            protocolVersion = if (journey != null) RemoteProtocol.JOURNEY_VERSION else RemoteProtocol.CLASSIC_VERSION,
            scene = AdventureEngine.currentValidatedScene(adv),
            narrativeLeader = adv.narrativeLeader,
            ownVote = if (hero == HeroId.RHEN) vote.rhenVoteOptionId else vote.ilsaVoteOptionId,
            partnerVoted = (if (hero == HeroId.RHEN) vote.ilsaVoteOptionId else vote.rhenVoteOptionId) != null,
            combat = view, result = room.result, awaitingResultAck = room.result != null && room.resultAcks.size < 2,
            ownResultAck = hero in room.resultAcks, history = room.history, combatSummaries = adv.combatSummaries,
            playback = room.lastResolution?.takeIf { playbackShown(room, it, hero) }?.let { cachedPlaybackFor(room, it, hero) },
            adventureInfo = RemoteAdventureInfo(adv.adventureId, adv.rhenHp, adv.rhenMaxHp, adv.ilsaHp, adv.ilsaMaxHp, adv.chosenRoute, adv.chosenCampfire),
            journey = journey?.let { journeyView(room, adv, it) })
    }

    /**
     * Public journey state. The reward ids lose the ":seed:" segment the engine put in them, so the adventure seed never leaves the
     * server; the rest is stable per room (the adventure id is a random UUID), which is what the devices' idempotent payment needs.
     */
    private fun journeyView(room: StoredRoom, adv: AdventureState, j: JourneyState) = RemoteJourneyView(
        definitionId = j.definitionId, actIndex = j.actIndex, level = j.level, phase = j.phase, perks = j.perks,
        pendingPerkOffer = j.pendingPerkOffer, pendingLoanCandidates = j.pendingLoanCandidates, loaned = j.loaned, decks = j.decks,
        owned = j.owned, choices = j.choices, currentOptionId = j.currentOptionId, kaelChargeDelta = j.kaelChargeDelta,
        restBridgeBonus = j.restBridgeBonus, merchantPending = j.merchantPending, lastLevelUp = j.lastLevelUp,
        rewardEvents = j.rewardEvents.map { it.copy(victoryId = it.victoryId.replaceFirst(":${adv.seed}:", ":")) },
        deckConfirmed = if (j.phase == JourneyPhase.DECK) room.deckConfirmed else emptySet(),
        merchantDone = if (j.phase == JourneyPhase.MERCHANT) room.merchantDone else emptySet())

    /**
     * The playback (the heaviest part of a poll) is sent only where an app can show it: the unread result and,
     * after both readings, "Rever último turno" in the same fight attempt. Omitted while this seat already read
     * and waits for the partner (0.2.2 shows a waiting screen), on scenes, and after Retry/Advance (old attempt).
     */
    private fun playbackShown(room: StoredRoom, resolution: TurnResolutionResult, hero: HeroId): Boolean {
        val combat = room.adventure.activeCombat ?: return false
        if (resolution.nextState.combatId != combat.combatId || resolution.nextState.attemptId != combat.attemptId) return false
        return !(room.result != null && room.resultAcks.size < 2 && hero in room.resultAcks)
    }

    private fun cachedPlaybackFor(room: StoredRoom, result: TurnResolutionResult, observer: HeroId): RemotePlayback =
        playbackCache.getOrPut(PlaybackCacheKey(room.code, result.resultId, observer)) {
            playbackBuildCount++
            playbackFor(result, observer)
        }

    private fun playbackFor(result: TurnResolutionResult, observer: HeroId): RemotePlayback {
        fun snapshot(state: CombatState) = RemoteBattleSnapshot(state.combatId, state.attemptId, state.turnNumber,
            state.phase, state.initiative, state.hero(observer).copy(drawPile = emptyList()), state.publicPartnerStateFor(observer), state.enemies,
            state.modifiers)
        val events = result.events.mapNotNull { event -> when (event) {
            is CombatDomainEvent.CardDrawn -> event.takeIf { it.heroId == observer }
            is CombatDomainEvent.CardDiscarded -> event.takeIf { it.heroId == observer }
            is CombatDomainEvent.HandMerged -> event.takeIf { it.heroId == observer }
            is CombatDomainEvent.ActionExecuted -> if (event.heroId != observer &&
                (event.verb == ActionVerb.FREE_MOVE || event.verb == ActionVerb.PAID_MOVE))
                event.copy(abilityId = null, resolvedRank = null, summaryPt = "A dupla reposicionou uma carta.") else event
            else -> event
        } }
        return RemotePlayback(result.resultId, result.turnNumber, snapshot(result.presentationStartState ?: result.nextState),
            snapshot(result.nextState), events,
            listOf("Turno ${result.turnNumber} confirmado."), TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, RulesetCatalogue.configFor(result.nextState)),
            TurnPlaybackBuilder.buildContributionSummary(events))
    }
    private fun context(room: StoredRoom): String {
        val c = room.adventure.activeCombat
        // Journey steps outside a fight all share one node; the act and the step tell a command from an older step apart.
        val stage = c?.let { "${it.combatId}/${it.attemptId}/${it.turnNumber}/${it.phase}" }
            ?: room.adventure.journey?.let { "journey/${it.actIndex}/${it.phase}" } ?: room.adventure.currentNode.name
        return if (room.result != null && room.resultAcks.size < 2) "result/${room.result.resultId}" else stage
    }
    private fun commit(room: StoredRoom) {
        val previous = rooms[room.code]
        store.save(room)
        rooms[room.code] = room
        indexRoom(room)
        if (previous?.lastResolution?.resultId != room.lastResolution?.resultId) {
            playbackCache.keys.removeIf { it.roomCode == room.code }
        }
    }

    private fun indexRoom(room: StoredRoom) {
        val byKey = HashMap<ReceiptKey, CommandReceipt>(room.receipts.size * 2)
        val transitions = HashSet<TransitionKey>()
        for (receipt in room.receipts) {
            byKey.putIfAbsent(ReceiptKey(receipt.hero, receipt.command.requestId), receipt)
            val kind = receipt.command.kind
            if (kind == RemoteCommandKind.ADVANCE || kind == RemoteCommandKind.RETRY) {
                transitions.add(TransitionKey(kind, receipt.command.context))
            }
        }
        receiptsByKey[room.code] = byKey
        transitionsByRoom[room.code] = transitions
    }

    private fun pruneReceipts(receipts: List<CommandReceipt>, currentContext: String): List<CommandReceipt> {
        val keepIndices = HashSet<Int>()
        val priorIndices = ArrayList<Int>()
        var lastTransitionIndex = -1
        for (i in receipts.indices) {
            val r = receipts[i]
            if (r.contextAfter == currentContext || r.command.context == currentContext) {
                keepIndices.add(i)
            } else {
                priorIndices.add(i)
                if (r.command.kind == RemoteCommandKind.ADVANCE || r.command.kind == RemoteCommandKind.RETRY) {
                    lastTransitionIndex = i
                }
            }
        }
        val recentPrior = priorIndices.takeLast(PRIOR_RECEIPT_WINDOW)
        if (lastTransitionIndex >= 0 && lastTransitionIndex !in recentPrior) {
            keepIndices.add(lastTransitionIndex)
            keepIndices.addAll(priorIndices.takeLast(PRIOR_RECEIPT_WINDOW - 1))
        } else {
            keepIndices.addAll(recentPrior)
        }
        if (keepIndices.size == receipts.size) return receipts
        return receipts.filterIndexed { i, _ -> i in keepIndices }
    }

    private fun computeEtag(code: String, revision: Long, hero: HeroId, viewLevel: Int): String =
        "\"$code-$revision-${hero.name}-v$viewLevel\""

    private fun etagMatches(header: String?, etag: String): Boolean {
        if (header.isNullOrBlank()) return false
        return header.split(',').any { raw ->
            val token = raw.trim()
            token == "*" || token == etag || token.removePrefix("W/") == etag
        }
    }
    private fun getRoom(code: String): StoredRoom = rooms[code]
        ?: unavailable[code]?.let { throw RoomException(410, "ROOM_UNAVAILABLE", it) }
        ?: throw RoomException(404, "NOT_FOUND", "Sala não encontrada.")
    private fun authenticate(room: StoredRoom, token: String): HeroId {
        validateToken(token)
        val hash = hash(token)
        if (sameHash(room.ownerTokenHash, hash)) return room.ownerHero
        if (room.partnerTokenHash?.let { sameHash(it, hash) } == true) return room.ownerHero.partner()
        throw RoomException(401, "UNAUTHORIZED", "Credencial da sala inválida.")
    }
    private fun validateToken(token: String) = checkRoom(token.matches(Regex("[a-f0-9]{64}")), "Credencial inválida.", 401, "UNAUTHORIZED")
    private fun validateRegistration(r: RoomRegistration) {
        checkRoom(r.requestId.matches(Regex("[a-zA-Z0-9_-]{16,80}")), "ID inválido.", 400, "INVALID")
        checkRoom(r.protocolVersion in RemoteProtocol.MIN_COMPATIBLE_VERSION..RemoteProtocol.VERSION,
            "Versão incompatível. Atualize os dois aplicativos.", 409, "VERSION")
        checkRoom(RulesetCatalogue.isSupported(r.rulesetVersion, r.contentVersion),
            "Este servidor não conhece as regras ${r.rulesetVersion} deste aplicativo. Atualize o servidor do computador.", 409, "VERSION")
        // Journey rulesets (collectible cards) play remotely only as remoteJourneyRuleset (J.1): the local one (J.2) would otherwise
        // create a classic room under journey rules. The protocol and the server stay on J.1 in 0.6.0.
        val config = RulesetCatalogue.rulesetFor(r.rulesetVersion, r.contentVersion)
        checkRoom(config == null || config.collectibleAbilities.isEmpty() || isJourneyRuleset(r.rulesetVersion),
            "As regras ${r.rulesetVersion} são só do jogo local neste aparelho. Salas remotas de jornada usam as regras " +
                "${RulesetCatalogue.remoteJourneyRuleset.rulesetVersion}.", 409, "VERSION")
    }
    private fun isJourneyRuleset(rulesetVersion: String) = rulesetVersion == RulesetCatalogue.remoteJourneyRuleset.rulesetVersion

    /** Starts like the ruleset conflicts so every installed app shows it as is instead of its generic "old server" text. */
    private fun journeyNeedsUpdate() = RoomException(409, "VERSION",
        "Esta sala usa as regras ${RulesetCatalogue.remoteJourneyRuleset.rulesetVersion} (Jornada), que exigem o aplicativo 0.3.0 ou mais novo. " +
            "Atualize este aplicativo para entrar; a sala continua guardada e nada foi alterado.")
    private fun requireJourneyClient(room: StoredRoom, viewLevel: Int) {
        if (room.adventure.journey != null && viewLevel < RemoteProtocol.JOURNEY_VIEW_LEVEL) throw journeyNeedsUpdate()
    }
    private fun requireJourneyClient(registration: RoomRegistration, viewLevel: Int) {
        if (registration.protocolVersion < RemoteProtocol.JOURNEY_VERSION || viewLevel < RemoteProtocol.JOURNEY_VIEW_LEVEL) throw journeyNeedsUpdate()
    }

    /** Advice depends on which side is newer: a newer app cannot join an older room, an older app must update. */
    private fun versionConflictMessage(roomRules: String, appRules: String): String {
        val order = RulesetCatalogue.compareRulesetVersions(appRules, roomRules)
        return when {
            order != null && order > 0 -> "Esta sala usa as regras $roomRules: foi criada com regras anteriores às deste aplicativo " +
                "($appRules). Crie uma sala nova neste aparelho; o outro aparelho também precisa estar na mesma versão do aplicativo."
            order != null && order < 0 -> "Esta sala usa as regras $roomRules, mais novas que as deste aplicativo ($appRules). " +
                "Atualize este aplicativo para entrar na sala."
            else -> "Esta sala usa as regras $roomRules e este aplicativo pede $appRules. " +
                "Os dois aparelhos precisam da mesma versão do aplicativo."
        }
    }
    private fun hash(token: String) = MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun sameHash(a: String, b: String) = MessageDigest.isEqual(a.toByteArray(), b.toByteArray())
    companion object {
        const val MAX_ROOMS = 100
        internal const val PRIOR_RECEIPT_WINDOW = 64
        internal const val MAX_HISTORY = 50
        private const val NOT_A_JOURNEY = "Esta sala não é uma jornada."
        /** Journey steps decided by vote; DECK and MERCHANT have their own commands, FIGHT/FINISHED have none. */
        private val VOTE_PHASES = setOf(JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK)
        private val PARTNER_PRIVATE_KINDS = setOf(RemoteCommandKind.DRAFT, RemoteCommandKind.CONFIRM,
            RemoteCommandKind.VOTE, RemoteCommandKind.ACK_RESULT, RemoteCommandKind.DECK, RemoteCommandKind.MERCHANT_DONE)
    }
}
