package br.com.ressonancia.server.playtest

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.server.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** Uniform error seen by a simulated phone, whatever the transport. */
class PtError(val status: Int, val code: String, message: String) : RuntimeException(message)

/** Store that remembers the last committed snapshot; optionally skips fsync (flushes before a restart). */
class PtStore(dir: Path, private val durable: Boolean) : RoomStore(dir) {
    @Volatile var last: StoredRoom? = null
    @Volatile var saves = 0
    @Volatile var failNextSave = false
    @Volatile var maxRoomBytes = 0
    override fun save(room: StoredRoom) {
        if (failNextSave) { failNextSave = false; throw java.io.IOException("crash simulado antes do commit") }
        if (durable) super.save(room)
        last = room; saves++
    }
    fun flush() { last?.let { super.save(it) } }
    fun measure() { last?.let { maxRoomBytes = maxOf(maxRoomBytes, RemoteProtocol.json.encodeToString(it).length) } }
}

fun seededRandom(seed: Long) = object : SecureRandom() { override fun nextLong(): Long = seed }

private val projectMethod = RoomService::class.java.getDeclaredMethod("project", StoredRoom::class.java, HeroId::class.java)
    .also { it.isAccessible = true }
fun RoomService.projectFor(room: StoredRoom, hero: HeroId): RemoteRoomView = projectMethod.invoke(this, room, hero) as RemoteRoomView
private val validateMethod = RoomService::class.java.getDeclaredMethod("validatePlan", CombatState::class.java, HeroId::class.java, HeroTurnPlan::class.java)
    .also { it.isAccessible = true }
/** null when the server would accept the plan in a DRAFT, else the rejection message. */
fun RoomService.rejectionFor(state: CombatState, hero: HeroId, plan: HeroTurnPlan): String? = try { validateMethod.invoke(this, state, hero, plan); null }
    catch (e: java.lang.reflect.InvocationTargetException) { (e.cause as? RoomException)?.message ?: "EXCEPTION ${e.cause}" }

abstract class Transport(val store: PtStore, val seed: Long) : AutoCloseable {
    @Volatile var service = RoomService(store, seededRandom(seed)); protected set
    var restarts = 0
    abstract fun create(token: String, reg: RoomRegistration): RemoteRoomView
    abstract fun join(token: String, code: String, reg: RoomRegistration): RemoteRoomView
    abstract fun view(token: String, code: String): RemoteRoomView
    abstract fun command(token: String, code: String, cmd: RemoteCommand): RemoteRoomView
    open fun restart() { store.flush(); service = RoomService(store, seededRandom(seed)); restarts++ }
}

class InProcessTransport(store: PtStore, seed: Long) : Transport(store, seed) {
    private fun <T> call(block: () -> T): T = try { block() } catch (e: RoomException) { throw PtError(e.status, e.code, e.message) }
        catch (e: java.io.IOException) { throw PtError(503, "UNAVAILABLE", "Não foi possível confirmar a gravação. Tente novamente.") }
    override fun create(token: String, reg: RoomRegistration) = call { service.create(token, reg) }
    override fun join(token: String, code: String, reg: RoomRegistration) = call { service.join(code, token, reg) }
    override fun view(token: String, code: String) = call { service.view(code, token) }
    override fun command(token: String, code: String, cmd: RemoteCommand) = call { service.command(code, token, cmd) }
    override fun close() {}
}

class HttpTransport(store: PtStore, seed: Long) : Transport(store, seed) {
    private var server = RemoteServer(service, port = 0, requestLimit = 1_000_000).also { it.start() }
    private fun client(token: String) = RemoteHttpClient("http://127.0.0.1:${server.port}", token)
    private fun <T> call(block: () -> T): T = try { block() } catch (e: RemoteHttpException) { throw PtError(e.status, e.error.code, e.error.message) }
        catch (e: java.io.IOException) { throw PtError(-1, "IO", e.message ?: "io") }
    override fun create(token: String, reg: RoomRegistration) = call { client(token).create(reg) }
    override fun join(token: String, code: String, reg: RoomRegistration) = call { client(token).join(code, reg) }
    override fun view(token: String, code: String) = call { client(token).view(code) }
    override fun command(token: String, code: String, cmd: RemoteCommand) = call { client(token).command(code, cmd) }
    override fun restart() { server.close(); super.restart(); server = RemoteServer(service, port = 0, requestLimit = 1_000_000).also { it.start() } }
    override fun close() = server.close()
}

enum class Profile { BOT, GREEDY, RANDOM, PASSER, SLOW, SPAMMER }

data class GameConfig(
    val seed: Long, val rhen: Profile, val ilsa: Profile, val route: String, val campfire: String,
    val owner: HeroId, val chaos: Boolean, val concurrent: Boolean, val durable: Boolean, val http: Boolean,
    val privacySample: Double = 0.15, val maxAttempts: Int = 6, val maxTicks: Int = 25_000, val variant: Int = 0
) { val label get() = "seed=$seed ${rhen}/${ilsa} route=$route camp=$campfire owner=$owner chaos=$chaos conc=$concurrent http=$http durable=$durable" }

data class GameOutcome(val cfg: GameConfig, val outcome: String, val ticks: Int, val commands: Int, val turns: Int, val attempts: Int,
    val restarts: Int, val combatSummaries: List<CombatResultSummary>, val history: List<String>, val maxViewBytes: Int, val roomBytes: Int,
    val receipts: Int, val millis: Long, val routeChosen: RouteChoice?, val campfireChosen: CampfireChoice?)

class Stats {
    val counters = sortedMapOf<String, Long>()
    val anomalies = sortedMapOf<String, MutableList<String>>()
    val anomalyCounts = sortedMapOf<String, Long>()
    @Synchronized fun inc(key: String, by: Long = 1) { counters[key] = (counters[key] ?: 0) + by }
    @Synchronized fun anomaly(key: String, detail: String) {
        anomalyCounts[key] = (anomalyCounts[key] ?: 0) + 1
        val list = anomalies.getOrPut(key) { mutableListOf() }
        if (list.size < 4) list += detail
    }
}

class SimClient(val hero: HeroId, val profile: Profile) {
    @Volatile var view: RemoteRoomView? = null
    var pending: RemoteCommand? = null
    var pendingCommitted = false
    var staleRebases = 0
    var afkUntil = 0
    val editsByContext = mutableMapOf<String, Int>()
}

/** Mirror of the Android app's RemoteRecovery.canRetry (app module is not on the server test classpath). */
fun appCanRetry(command: RemoteCommand, fresh: RemoteRoomView): Boolean {
    if (fresh.context != command.context) return false
    val combat = fresh.combat
    return when (command.kind) {
        RemoteCommandKind.DRAFT, RemoteCommandKind.CONFIRM -> !fresh.awaitingResultAck &&
            combat?.phase == CombatPhase.PLANNING && !combat.ownPlan.isConfirmed && !combat.ownHero.isFallen
        RemoteCommandKind.VOTE -> fresh.combat == null && fresh.ownVote == null && fresh.scene.options.any { it.optionId == command.optionId }
        RemoteCommandKind.ACK_RESULT -> fresh.awaitingResultAck && !fresh.ownResultAck && fresh.result?.resultId == command.resultId
        else -> false
    }
}

fun jsonDiff(a: JsonElement, b: JsonElement, path: String = "$", out: MutableList<String> = mutableListOf(), limit: Int = 6): MutableList<String> {
    if (out.size >= limit || a == b) return out
    when {
        a is JsonObject && b is JsonObject -> (a.keys + b.keys).forEach { k -> jsonDiff(a[k] ?: JsonNull, b[k] ?: JsonNull, "$path.$k", out, limit) }
        a is JsonArray && b is JsonArray -> if (a.size != b.size) out += "$path[size ${a.size}!=${b.size}]" else a.indices.forEach { jsonDiff(a[it], b[it], "$path[$it]", out, limit) }
        else -> out += "$path: ${a.toString().take(90)} != ${b.toString().take(90)}"
    }
    return out
}

class PlaytestGame(val cfg: GameConfig, val stats: Stats) {
    private val rnd = Random(cfg.seed * 7919 + cfg.variant * 104729 + cfg.rhen.ordinal * 31 + cfg.ilsa.ordinal)
    private val dir: Path = Files.createTempDirectory("pt1-")
    val store = PtStore(dir, cfg.durable)
    private val transport: Transport = if (cfg.http) HttpTransport(store, cfg.seed) else InProcessTransport(store, cfg.seed)
    private val tokens = HeroId.entries.associateWith { (1..64).joinToString("") { "0123456789abcdef"[rnd.nextInt(16)].toString() } }
    private val clients = mapOf(HeroId.RHEN to SimClient(HeroId.RHEN, cfg.rhen), HeroId.ILSA to SimClient(HeroId.ILSA, cfg.ilsa))
    private lateinit var code: String
    private var tick = 0
    private var commands = 0
    private var maxViewBytes = 0
    private val restartedStages = mutableSetOf<RemoteCommandKind>()
    private val cardIdentity = mutableMapOf<String, Map<String, Pair<HeroId, CardAbilityId>>>()
    @Volatile private var concurrentTick = false
    private fun id() = UUID.randomUUID().toString()
    private fun tag() = "[${cfg.label} tick=$tick]"

    fun run(): GameOutcome {
        val started = System.currentTimeMillis()
        var outcome = "?"
        try {
            outcome = play()
        } catch (e: Throwable) {
            outcome = "EXCEPTION"
            stats.anomaly("EXCEPTION ${e.javaClass.simpleName}", "${tag()} ${e.message?.take(300)} @ ${e.stackTrace.take(4).joinToString(" < ")}")
        } finally { transport.close() }
        store.measure()
        val room = store.last
        val outcomeObj = GameOutcome(cfg, outcome, tick, commands, room?.history?.count { it.resultId.startsWith("remote_") } ?: 0,
            room?.adventure?.attemptCounter ?: 0, transport.restarts, room?.adventure?.combatSummaries ?: emptyList(),
            room?.history?.flatMap { it.lines } ?: emptyList(), maxViewBytes, store.maxRoomBytes, room?.receipts?.size ?: 0,
            System.currentTimeMillis() - started, room?.adventure?.chosenRoute, room?.adventure?.chosenCampfire)
        runCatching { dir.toFile().deleteRecursively() }
        return outcomeObj
    }

    private fun play(): String {
        val owner = cfg.owner
        val reg = RoomRegistration(id(), owner)
        val created = transport.create(tokens.getValue(owner), reg)
        if (cfg.chaos) {
            // Lost create response: identical retry must return the same seat/room.
            val again = transport.create(tokens.getValue(owner), reg)
            if (again.code != created.code) stats.anomaly("CREATE_RETRY_NEW_ROOM", tag())
        }
        code = created.code
        val joinReg = RoomRegistration(id(), owner.partner())
        val joined = transport.join(tokens.getValue(owner.partner()), code, joinReg)
        if (joined.hero != owner.partner()) stats.anomaly("JOIN_WRONG_SEAT", tag())
        if (cfg.chaos) transport.join(tokens.getValue(owner.partner()), code, joinReg)
        var lastRevision = -1L; var lastProgress = 0
        val pool = if (cfg.concurrent) Executors.newFixedThreadPool(2) else null
        try {
            while (true) {
                tick++
                val room = store.last!!
                if (finished(room)) return "WIN"
                if (room.adventure.attemptCounter > cfg.maxAttempts) return "ABANDONED_RETRIES"
                if (tick > cfg.maxTicks) { stats.anomaly("NONTERMINATING", "${tag()} ${describe(room)}"); return "NONTERMINATING" }
                if (room.revision != lastRevision) { lastRevision = room.revision; lastProgress = tick }
                else if (tick - lastProgress > 800 && clients.values.none { it.afkUntil > tick }) {
                    stats.anomaly("DEADLOCK", "${tag()} ${describe(room)} pend=${clients.values.map { it.pending?.kind }}")
                    return "DEADLOCK"
                }
                if (cfg.chaos && rnd.nextDouble() < 0.008) restart("random")
                if (pool != null && rnd.nextDouble() < 0.35) {
                    concurrentTick = true
                    val futures = clients.values.map { c -> pool.submit { step(c) } }
                    futures.forEach { it.get(30, TimeUnit.SECONDS) }
                    concurrentTick = false
                } else {
                    step(if (rnd.nextBoolean()) clients.getValue(HeroId.RHEN) else clients.getValue(HeroId.ILSA))
                }
            }
        } finally { pool?.shutdownNow() }
    }

    private fun finished(room: StoredRoom) = room.adventure.currentNode == AdventureNodeId.ENCERRAMENTO &&
        room.adventure.activeCombat == null && (room.result == null || room.resultAcks.size == 2)

    private fun describe(room: StoredRoom): String {
        val c = room.adventure.activeCombat
        return "rev=${room.revision} node=${room.adventure.currentNode} ctx=${c?.let { "${it.attemptId}/${it.turnNumber}/${it.phase}" }} " +
            "acks=${room.resultAcks} result=${room.result?.resultId?.takeLast(12)} votes=${room.adventure.duoVoteState.rhenVoteOptionId}/${room.adventure.duoVoteState.ilsaVoteOptionId} " +
            "plans=${c?.planRhen?.isConfirmed}/${c?.planIlsa?.isConfirmed} hp=${c?.rhen?.hp}/${c?.ilsa?.hp} pendingDiscard=${c?.pendingExcessDiscardHero}"
    }

    private fun restart(reason: String) {
        if (concurrentTick) return
        transport.restart()
        stats.inc("restart.$reason")
        // After a restart every projection must be byte-identical for the same committed snapshot.
        val room = store.last!!
        for (hero in HeroId.entries) {
            val v = transport.view(tokens.getValue(hero), code)
            val expected = transport.service.projectFor(room, hero)
            if (v != expected) stats.anomaly("RESTART_VIEW_CHANGED", "${tag()} $reason ${jsonDiff(enc(v), enc(expected))}")
        }
    }

    private fun enc(v: RemoteRoomView): JsonElement = RemoteProtocol.json.encodeToJsonElement(RemoteRoomView.serializer(), v)

    private fun step(c: SimClient) {
        if (tick < c.afkUntil) return
        if (c.profile == Profile.SLOW && rnd.nextDouble() < 0.03) { c.afkUntil = tick + 40 + rnd.nextInt(200); stats.inc("afk.spells"); return }
        c.pending?.let { send(c, it, replay = true); return }
        if (c.view == null || rnd.nextDouble() < 0.35) refresh(c)
        val v = c.view ?: return
        val cmd = decide(c, v)
        if (cmd == null) { refresh(c); return }
        send(c, cmd, replay = false)
    }

    private fun refresh(c: SimClient) {
        try {
            val v = transport.view(tokens.getValue(c.hero), code)
            stats.inc("http.view")
            c.view = v
            val bytes = RemoteProtocol.json.encodeToString(v).length
            if (bytes > maxViewBytes) maxViewBytes = bytes
            if (!concurrentTick) {
                val room = store.last!!
                if (room.revision == v.revision) {
                    checkPair(room)
                    if (rnd.nextDouble() < cfg.privacySample) checkNonInterference(room, c.hero)
                    if (rnd.nextDouble() < cfg.privacySample) checkDisplayedOptions(room, v)
                }
            }
        } catch (e: PtError) {
            stats.inc("reject.VIEW.${e.code}")
            stats.anomaly("VIEW_REJECTED ${e.code}", "${tag()} ${e.message}")
        }
    }

    // ---------------------------------------------------------------- decisions
    private fun decide(c: SimClient, v: RemoteRoomView): RemoteCommand? {
        fun cmd(kind: RemoteCommandKind, plan: HeroTurnPlan? = null, option: String? = null, card: String? = null) =
            RemoteCommand(id(), v.context, v.revision, kind, plan, option, card, if (kind == RemoteCommandKind.ACK_RESULT) v.result?.resultId else null)
        if (v.awaitingResultAck) return if (!v.ownResultAck) cmd(RemoteCommandKind.ACK_RESULT) else null
        val combat = v.combat
        if (combat == null) {
            if (v.scene.options.isEmpty() || v.ownVote != null) return null
            val option = when (v.scene.sceneId) {
                AdventureNodeId.TAVERNA_DO_ELO -> if (rnd.nextDouble() < 0.2) listOf("opt_rota_vila", "opt_rota_rastros").first { it != cfg.route } else cfg.route
                AdventureNodeId.FOGUEIRA -> if (rnd.nextDouble() < 0.2) listOf("opt_fogueira_descansar", "opt_fogueira_ponte").first { it != cfg.campfire } else cfg.campfire
                else -> v.scene.options.random(rnd).optionId
            }
            return cmd(RemoteCommandKind.VOTE, option = option)
        }
        return when (combat.phase) {
            CombatPhase.PLANNING -> if (combat.ownPlan.isConfirmed || combat.ownHero.isFallen) null else planStep(c, v, combat, ::cmd)
            CombatPhase.AWAITING_EXCESS_DISCARD -> if (!combat.mustDiscard) null else {
                val hand = combat.ownHero.hand
                val stack = if (c.profile == Profile.BOT || c.profile == Profile.SLOW) GameEngine.chooseBotExcessDiscardStack(hand) else hand.random(rnd)
                cmd(RemoteCommandKind.DISCARD, card = stack.members.random(rnd).id)
            }
            CombatPhase.VICTORY -> if (rnd.nextDouble() < 0.7) cmd(RemoteCommandKind.ADVANCE) else null
            CombatPhase.DEFEAT -> if (rnd.nextDouble() < 0.7) cmd(RemoteCommandKind.RETRY) else null
        }
    }

    private fun authoritativeFor(v: RemoteRoomView): CombatState? {
        val room = store.last ?: return null
        return room.adventure.activeCombat?.takeIf { room.revision == v.revision }
    }

    private fun botPlan(c: SimClient, v: RemoteRoomView): HeroTurnPlan? {
        val state = authoritativeFor(v) ?: return null
        return BotPlanner.plan(state, c.hero).copy(isConfirmed = false, botPolicyVersion = null)
    }

    private fun planStep(c: SimClient, v: RemoteRoomView, combat: RemoteCombatView,
                         cmd: (RemoteCommandKind, HeroTurnPlan?, String?, String?) -> RemoteCommand): RemoteCommand? {
        val edits = c.editsByContext[v.context] ?: 0
        fun draft(plan: HeroTurnPlan): RemoteCommand { c.editsByContext[v.context] = edits + 1; return cmd(RemoteCommandKind.DRAFT, plan, null, null) }
        fun confirm(plan: HeroTurnPlan?) = cmd(RemoteCommandKind.CONFIRM, plan, null, null)
        return when (c.profile) {
            Profile.BOT, Profile.SLOW -> {
                val plan = botPlan(c, v) ?: return null
                if (edits == 0 && plan != combat.ownPlan && rnd.nextDouble() < 0.5) draft(plan).also { stats.inc("source.bot") } else confirm(plan).also { stats.inc("source.bot") }
            }
            Profile.PASSER -> {
                if (edits == 0 && rnd.nextDouble() < 0.35) { c.editsByContext[v.context] = 1; stats.inc("pass.emptyPlan"); return confirm(HeroTurnPlan(c.hero)) }
                val plan = botPlan(c, v) ?: return null
                confirm(plan)
            }
            Profile.SPAMMER -> {
                val plan = botPlan(c, v) ?: return null
                // Taps one slot at a time, sometimes re-sending the very same draft.
                val stages = listOf(HeroTurnPlan(c.hero, freeMove = plan.freeMove, pings = plan.pings),
                    plan.copy(paidActions = listOf(plan.paidActions[0], PlannedAction.pass(), PlannedAction.pass()), promotionRequest = plan.promotionRequest?.takeIf { it.actionSlotNumber <= 1 }),
                    plan.copy(paidActions = listOf(plan.paidActions[0], plan.paidActions[1], PlannedAction.pass()), promotionRequest = plan.promotionRequest?.takeIf { it.actionSlotNumber <= 2 }),
                    plan)
                when {
                    edits < stages.size -> draft(stages[edits])
                    edits < stages.size + 2 && rnd.nextBoolean() -> draft(combat.ownPlan)
                    else -> confirm(null)
                }
            }
            Profile.GREEDY -> greedyEdit(c, combat)?.let { stats.inc("source.displayed"); draft(it) } ?: confirm(combat.ownPlan)
            Profile.RANDOM -> {
                val limit = 1 + (v.context.hashCode() and 0x7fffffff) % 6
                if (edits >= limit || rnd.nextDouble() < 0.15) confirm(combat.ownPlan)
                else randomEdit(c, combat)?.let { stats.inc("source.displayed"); draft(it) } ?: confirm(combat.ownPlan)
            }
        }
    }

    private fun stackOf(combat: RemoteCombatView, id: String) =
        (combat.ownHero.hand + combat.preview.simulatedHandAfterPlan).firstOrNull { it.containsPhysicalId(id) }

    private fun withSlot(plan: HeroTurnPlan, slot: Int, action: PlannedAction): HeroTurnPlan {
        val promotion = (action.target as? ActionTarget.PromotionTargets)?.let { PromotionRequest(slot + 1, it.targetPhysicalCardIds) }
        return plan.copy(paidActions = plan.normalizedPaidActions().mapIndexed { i, a -> if (i == slot) action else a },
            promotionRequest = promotion ?: plan.promotionRequest?.takeUnless { it.actionSlotNumber == slot + 1 })
    }

    private fun playTarget(hero: HeroId, e: CardActionEvaluation, stack: HandStack?, greedy: Boolean): ActionTarget {
        val eligible = e.promotionTargetPreviews.filter { it.isEligible }.map { it.physicalCardId }
        if (eligible.isNotEmpty()) return ActionTarget.PromotionTargets(eligible.shuffled(rnd).take(if (stack?.rank == CardRank.GOLD && rnd.nextBoolean()) 2 else 1))
        return when (stack?.abilityId) {
            CardAbilityId.VEU_ESPELHADO -> {
                // Only targets the UI offers (core: standing heroes for Véu Bronze/Prata; Gold ignores the target).
                val offered = e.allyTargetHeroIds.ifEmpty { listOf(hero) }
                ActionTarget.HeroTarget(if (greedy || offered.size == 1 || rnd.nextBoolean()) offered.first() else offered.last())
            }
            CardAbilityId.POSTURA_LEAO, CardAbilityId.ELO_INSPIRACAO -> ActionTarget.None
            else -> if (e.enemyTargetPreviews.isEmpty()) ActionTarget.None else ActionTarget.EnemyTarget(
                (if (greedy) e.enemyTargetPreviews.maxBy { it.predictedHpLost * 10 + it.predictedReceivedDamage } else e.enemyTargetPreviews.random(rnd)).enemyId)
        }
    }

    private fun greedyEdit(c: SimClient, combat: RemoteCombatView): HeroTurnPlan? {
        val plan = combat.ownPlan
        val open = plan.normalizedPaidActions().indexOfFirst { it.verb == ActionVerb.PASS }
        if (plan.freeMove == null) {
            combat.cardEvaluations.firstOrNull { it.canFreeMove && it.bestMergeMoveOption != null }?.let { e ->
                return plan.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, e.physicalCardId, ActionTarget.MoveDestination(e.bestMergeMoveOption!!.moveTarget)))
            }
        }
        if (open < 0) return null
        if (combat.ownHero.ultimateState == UltimateState.READY && plan.paidActions.none { it.verb == ActionVerb.ULTIMATE }) {
            val enemy = combat.enemies.filter { it.hp > 0 }.minByOrNull { it.hp } ?: return null
            return withSlot(plan, open, PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(enemy.instanceId)))
        }
        val best = combat.cardEvaluations.filter { it.canPlay && it.nextOpenPaidSlotIndex != null }.maxByOrNull { e ->
            (e.enemyTargetPreviews.maxOfOrNull { it.predictedHpLost } ?: 0) * 10 + (if (e.promotionTargetPreviews.any { it.isEligible }) 25 else 1)
        } ?: return null
        val slot = best.nextOpenPaidSlotIndex!!
        return withSlot(plan, slot, PlannedAction(ActionVerb.PLAY, best.physicalCardId, playTarget(c.hero, best, stackOf(combat, best.physicalCardId), true)))
    }

    private fun randomEdit(c: SimClient, combat: RemoteCombatView): HeroTurnPlan? {
        val plan = combat.ownPlan
        val open = plan.normalizedPaidActions().indexOfFirst { it.verb == ActionVerb.PASS }
        val options = mutableListOf<() -> HeroTurnPlan>()
        for (e in combat.cardEvaluations) {
            val stack = stackOf(combat, e.physicalCardId)
            if (e.canPlay && e.nextOpenPaidSlotIndex != null) options += { withSlot(plan, e.nextOpenPaidSlotIndex!!, PlannedAction(ActionVerb.PLAY, e.physicalCardId, playTarget(c.hero, e, stack, false))) }
            if (e.canSendBridge && e.nextOpenPaidSlotIndex != null) options += { withSlot(plan, e.nextOpenPaidSlotIndex!!, PlannedAction(ActionVerb.BRIDGE, e.physicalCardId, ActionTarget.HeroTarget(c.hero.partner()))) }
            if (e.canFreeMove && plan.freeMove == null && e.moveDestinations.isNotEmpty()) options += {
                plan.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, e.physicalCardId, ActionTarget.MoveDestination(e.moveDestinations.random(rnd).moveTarget))) }
            val paidDests = e.paidMoveDestinations.ifEmpty { e.moveDestinations }
            if (e.canPaidMove && e.nextOpenPaidSlotIndex != null && paidDests.isNotEmpty()) options += {
                withSlot(plan, e.nextOpenPaidSlotIndex!!, PlannedAction(ActionVerb.PAID_MOVE, e.physicalCardId, ActionTarget.MoveDestination(paidDests.random(rnd).moveTarget))) }
            if (e.canFreeDiscard) options += { plan.copy(freeDiscardPhysicalCardId = e.physicalCardId.takeUnless { it == plan.freeDiscardPhysicalCardId }) }
        }
        if (open >= 0 && combat.ownHero.ultimateState == UltimateState.READY && plan.paidActions.none { it.verb == ActionVerb.ULTIMATE }) {
            combat.enemies.filter { it.hp > 0 }.randomOrNull(rnd)?.let { en -> options += { withSlot(plan, open, PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(en.instanceId))) } }
        }
        // Os sinais que uma sala aceita: "Quebrar" só existe no 5.0-J.5, que o servidor recusa.
        options += { val p = (PingType.entries - PingType.BREAK).random(rnd); plan.copy(pings = if (p in plan.pings) plan.pings - p else plan.pings + p) }
        plan.normalizedPaidActions().withIndex().filter { it.value.verb != ActionVerb.PASS }.randomOrNull(rnd)?.let { (i, _) ->
            options += { plan.copy(paidActions = plan.normalizedPaidActions().mapIndexed { j, a -> if (j == i) PlannedAction.pass() else a },
                promotionRequest = plan.promotionRequest?.takeUnless { it.actionSlotNumber == i + 1 }) } }
        return options.randomOrNull(rnd)?.invoke()
    }

    // ---------------------------------------------------------------- sending
    private fun send(c: SimClient, cmd: RemoteCommand, replay: Boolean) {
        commands++
        stats.inc("cmd.${cmd.kind}${if (replay) ".replay" else ""}")
        val before = store.last!!
        val savesBefore = store.saves
        val knownCommitted = replay && c.pendingCommitted
        val faults = cfg.chaos && !concurrentTick
        val crashBefore = faults && !replay && rnd.nextDouble() < 0.03
        if (crashBefore) { store.failNextSave = true; stats.inc("fault.crashBeforeCommit") }
        try {
            val resp = transport.command(tokens.getValue(c.hero), code, cmd)
            store.failNextSave = false
            c.staleRebases = 0
            if (knownCommitted && !concurrentTick) {
                if (store.saves != savesBefore) stats.anomaly("DOUBLE_EFFECT_ON_REPLAY", "${tag()} ${cmd.kind} saves ${savesBefore}->${store.saves}")
                if (resp.revision != before.revision) stats.anomaly("REPLAY_CHANGED_REVISION", "${tag()} ${cmd.kind}")
                stats.inc("replay.idempotentOk")
            }
            c.pending = null; c.pendingCommitted = false
            if (!concurrentTick && store.saves > savesBefore) afterCommit(before, store.last!!, cmd, c)
            if (faults && !replay && rnd.nextDouble() < 0.04) {
                // Response lost on the way back (timeout / app killed). The phone keeps the exact command in its outbox.
                c.pending = cmd; c.pendingCommitted = store.saves > savesBefore
                stats.inc("fault.lostResponse")
                if (rnd.nextBoolean()) restart("crashAfterCommit")
                return
            }
            c.view = resp
            if (faults && store.saves > savesBefore && cmd.kind !in restartedStages) {
                restartedStages += cmd.kind; restart("stage.${cmd.kind}")
            }
            if (faults && rnd.nextDouble() < 0.02) probeReusedId(c, cmd)
        } catch (e: PtError) {
            store.failNextSave = false
            stats.inc("reject.${cmd.kind}.${e.status}.${e.code}")
            when (e.code) {
                "UNAVAILABLE", "IO" -> {
                    if (!crashBefore) stats.anomaly("UNEXPECTED_UNAVAILABLE", "${tag()} ${cmd.kind} ${e.message}")
                    c.pending = cmd; c.pendingCommitted = false
                }
                "STALE" -> {
                    c.pending = null
                    refresh(c)
                    val fresh = c.view
                    if (fresh != null && appCanRetry(cmd, fresh) && c.staleRebases < 2) {
                        c.staleRebases++
                        stats.inc("stale.rebased.${cmd.kind}")
                        c.pending = cmd.copy(requestId = id(), expectedRevision = fresh.revision); c.pendingCommitted = false
                    } else {
                        c.staleRebases = 0
                        stats.inc("stale.dropped.${cmd.kind}")
                        stats.inc("staleMsg.${cmd.kind}: ${e.message}")
                    }
                }
                else -> {
                    c.pending = null
                    refresh(c)
                    val source = when { cmd.kind == RemoteCommandKind.DRAFT || cmd.kind == RemoteCommandKind.CONFIRM -> c.profile.name; else -> "flow" }
                    stats.anomaly("REJECTED ${cmd.kind} ${e.status} ${e.code} [${source}] ${e.message}",
                        "${tag()} replay=$replay ${describe(before)} plan=${cmd.plan?.let { RemoteProtocol.json.encodeToString(it).take(600) }}")
                }
            }
        }
    }

    private fun probeReusedId(c: SimClient, cmd: RemoteCommand) {
        stats.inc("probe.reusedId")
        try {
            transport.command(tokens.getValue(c.hero), code, cmd.copy(optionId = "outro-conteudo"))
            stats.anomaly("REUSED_ID_ACCEPTED", "${tag()} ${cmd.kind}")
        } catch (e: PtError) {
            if (e.code != "CONFLICT") stats.anomaly("REUSED_ID_WRONG_CODE", "${tag()} ${e.code} ${e.message}")
            stats.inc("probe.reusedId.${e.code}")
        }
    }

    // ---------------------------------------------------------------- invariants
    private fun afterCommit(before: StoredRoom, after: StoredRoom, cmd: RemoteCommand, c: SimClient) {
        if (after.revision != before.revision + 1) stats.anomaly("REVISION_JUMP", "${tag()} ${before.revision}->${after.revision}")
        val ids = after.history.map { it.resultId }
        if (ids.distinct().size != ids.size) stats.anomaly("DUPLICATE_RESULT_IN_HISTORY", tag())
        val grew = after.history.size - before.history.size
        if (grew > 1) stats.anomaly("HISTORY_GREW_BY_${grew}", tag())
        if (grew == 1) stats.inc("results.${if (after.history.last().resultId.startsWith("remote_")) "turn" else "discard"}")
        if (cmd.kind == RemoteCommandKind.RETRY) stats.inc("flow.retry")
        if (cmd.kind == RemoteCommandKind.ADVANCE) stats.inc("flow.advance")
        after.adventure.activeCombat?.let { checkCards(it) }
        // HP / resources sanity
        after.adventure.activeCombat?.let { s ->
            for (h in listOf(s.rhen, s.ilsa)) {
                if (h.hp < 0 || h.hp > h.maxHp) stats.anomaly("HP_OUT_OF_RANGE", "${tag()} ${h.heroId} ${h.hp}/${h.maxHp}")
                if (h.sparks < 0 || h.sparks > RulesetCatalogue.defaultRuleset.sparkMeterMax) stats.anomaly("SPARKS_OUT_OF_RANGE", "${tag()} ${h.heroId} ${h.sparks}")
            }
            s.enemies.forEach { if (it.hp < 0 || it.hp > it.maxHp) stats.anomaly("ENEMY_HP_OUT_OF_RANGE", "${tag()} ${it.kind} ${it.hp}") }
        }
        if (after.receipts.size > 9000) stats.anomaly("RECEIPTS_NEAR_CAP", "${tag()} ${after.receipts.size}")
    }

    private fun checkCards(s: CombatState) {
        val key = "${s.combatId}/${s.attemptId}"
        val all = listOf(s.rhen, s.ilsa).flatMap { h -> h.hand.flatMap { it.members } + h.drawPile + h.discardPile + h.exilePile.map { it.physicalCard } }
        if (all.size != 24 || all.map { it.id }.distinct().size != 24) stats.anomaly("CARD_COUNT", "${tag()} size=${all.size} distinct=${all.map { it.id }.distinct().size}")
        if (all.count { it.owner == HeroId.RHEN } != 12) stats.anomaly("CARD_OWNER_COUNT", tag())
        for (h in listOf(s.rhen, s.ilsa)) {
            (h.drawPile + h.discardPile + h.exilePile.map { it.physicalCard }).filter { it.owner != h.heroId }.forEach {
                stats.anomaly("FOREIGN_CARD_IN_PILE", "${tag()} ${it.owner} card in ${h.heroId} pile")
            }
            h.hand.forEach { st -> if (st.members.any { it.abilityId != st.abilityId }) stats.anomaly("MIXED_STACK", tag()) }
        }
        val identity = all.associate { it.id to (it.owner to it.abilityId) }
        val known = cardIdentity[key]
        if (known == null) cardIdentity[key] = identity
        else if (known != identity) stats.anomaly("CARD_IDENTITY_CHANGED", "${tag()} ${key}")
    }

    private fun checkPair(room: StoredRoom) {
        val svc = transport.service
        val r = svc.projectFor(room, HeroId.RHEN); val i = svc.projectFor(room, HeroId.ILSA)
        fun same(name: String, a: Any?, b: Any?) { if (a != b) stats.anomaly("DIVERGENCE $name", "${tag()} ${a.toString().take(160)} != ${b.toString().take(160)}") }
        same("revision", r.revision, i.revision); same("context", r.context, i.context); same("scene", r.scene, i.scene)
        same("result", r.result, i.result); same("awaitingAck", r.awaitingResultAck, i.awaitingResultAck); same("history", r.history, i.history)
        same("combatSummaries", r.combatSummaries, i.combatSummaries); same("adventureInfo", r.adventureInfo, i.adventureInfo)
        same("narrativeLeader", r.narrativeLeader, i.narrativeLeader)
        same("partnerVoted(R)", r.partnerVoted, i.ownVote != null); same("partnerVoted(I)", i.partnerVoted, r.ownVote != null)
        same("combat presence", r.combat == null, i.combat == null)
        val rc = r.combat; val ic = i.combat
        if (rc != null && ic != null) {
            same("combatId", rc.combatId, ic.combatId); same("attempt", rc.attemptId, ic.attemptId); same("turn", rc.turnNumber, ic.turnNumber)
            same("phase", rc.phase, ic.phase); same("initiative", rc.initiative, ic.initiative); same("enemies", rc.enemies, ic.enemies)
            for ((own, other) in listOf(rc to ic, ic to rc)) {
                val p = other.partner; val h = own.ownHero
                same("partner.hp", p.hp, h.hp); same("partner.guard", p.guard, h.guard); same("partner.sparks", p.sparks, h.sparks)
                same("partner.ultimate", p.ultimateState to p.ultimateTurnsRemaining, h.ultimateState to h.ultimateTurnsRemaining)
                same("partner.hand", p.handView.map { listOf(it.memberPhysicalIds, it.cardType, it.rank, it.inspired, it.inTransit) },
                    h.hand.map { listOf(it.members.map { m -> m.id }, it.cardType, it.rank, it.inspired, it.inTransit) })
                same("partner.pings", p.pings, own.ownPlan.pings); same("partner.promotion", p.promotionRequest, own.ownPlan.promotionRequest)
                same("partner.confirmed", p.planConfirmed, own.ownPlan.isConfirmed)
            }
            if (rc.phase == CombatPhase.AWAITING_EXCESS_DISCARD && (rc.mustDiscard == ic.mustDiscard))
                stats.anomaly("DISCARD_OWNER_AMBIGUOUS", "${tag()} ${rc.mustDiscard}/${ic.mustDiscard}")
        }
        val rp = r.playback; val ip = i.playback
        if (rp != null && ip != null) {
            same("playback.id", rp.resultId, ip.resultId); same("playback.endEnemies", rp.end.enemies, ip.end.enemies)
            same("playback.endHp", rp.end.ownHero.hp, ip.end.partner.hp)
        }
        // A seat's own projection must never carry the partner's full hand abilities.
        for ((v, partner) in listOf(r to room.adventure.activeCombat?.ilsa, i to room.adventure.activeCombat?.rhen)) {
            if (partner == null || v.combat == null) continue
            val json = RemoteProtocol.json.encodeToString(v.combat!!.partner)
            if (json.contains("abilityId") || json.contains("drawPile")) stats.anomaly("PARTNER_STRUCT_LEAK", tag())
        }
    }

    /** Every option the UI shows as available must pass server validation; options shown as unavailable should not. */
    private fun checkDisplayedOptions(room: StoredRoom, v: RemoteRoomView) {
        val state = room.adventure.activeCombat ?: return
        val combat = v.combat ?: return
        if (v.awaitingResultAck || state.phase != CombatPhase.PLANNING || combat.ownPlan.isConfirmed || combat.ownHero.isFallen) return
        val hero = v.hero; val plan = combat.ownPlan; val svc = transport.service
        val open = plan.normalizedPaidActions().indexOfFirst { it.verb == ActionVerb.PASS }
        fun legal(label: String, candidate: HeroTurnPlan) {
            stats.inc("options.shownLegal")
            svc.rejectionFor(state, hero, candidate)?.let { stats.anomaly("SHOWN_LEGAL_REJECTED $label: $it", "${tag()} ${RemoteProtocol.json.encodeToString(candidate).take(500)}") }
        }
        fun illegal(label: String, reason: String?, candidate: HeroTurnPlan) {
            // The card's own slot is reported for an already scheduled card: re-writing it is the same plan.
            if (candidate == plan) { stats.inc("options.shownIllegal.samePlan"); return }
            stats.inc("options.shownIllegal")
            if (svc.rejectionFor(state, hero, candidate) == null) stats.anomaly("SHOWN_ILLEGAL_ACCEPTED $label (UI: ${reason})", "${tag()} ${RemoteProtocol.json.encodeToString(candidate).take(400)}")
        }
        for (e in combat.cardEvaluations) {
            val stack = stackOf(combat, e.physicalCardId)
            val slot = e.nextOpenPaidSlotIndex
            if (slot != null) {
                val targets: List<ActionTarget> = when {
                    e.promotionTargetPreviews.any { it.isEligible } -> e.promotionTargetPreviews.filter { it.isEligible }.map { ActionTarget.PromotionTargets(listOf(it.physicalCardId)) }
                    stack?.abilityId == CardAbilityId.VEU_ESPELHADO -> e.allyTargetHeroIds.ifEmpty { listOf(hero) }.map { ActionTarget.HeroTarget(it) }
                    stack?.abilityId == CardAbilityId.POSTURA_LEAO || stack?.abilityId == CardAbilityId.ELO_INSPIRACAO -> listOf(ActionTarget.None)
                    else -> e.enemyTargetPreviews.map { ActionTarget.EnemyTarget(it.enemyId) }.ifEmpty { listOf(ActionTarget.None) }
                }
                for (t in targets) {
                    val cand = withSlot(plan, slot, PlannedAction(ActionVerb.PLAY, e.physicalCardId, t))
                    if (e.canPlay) legal("PLAY ${stack?.abilityId}", cand) else illegal("PLAY ${stack?.abilityId}", e.playInvalidReasonPt, cand)
                }
                val bridge = withSlot(plan, slot, PlannedAction(ActionVerb.BRIDGE, e.physicalCardId, ActionTarget.HeroTarget(hero.partner())))
                if (e.canSendBridge) legal("BRIDGE", bridge) else if (e.isBridgeCard) illegal("BRIDGE", e.bridgeInvalidReasonPt, bridge)
                for (d in e.paidMoveDestinations.ifEmpty { e.moveDestinations }) {
                    val cand = withSlot(plan, slot, PlannedAction(ActionVerb.PAID_MOVE, e.physicalCardId, ActionTarget.MoveDestination(d.moveTarget)))
                    if (e.canPaidMove) legal("PAID_MOVE", cand) else illegal("PAID_MOVE", e.paidMoveInvalidReasonPt, cand)
                }
            }
            for (d in e.moveDestinations) {
                val cand = plan.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, e.physicalCardId, ActionTarget.MoveDestination(d.moveTarget)))
                if (e.canFreeMove) legal("FREE_MOVE", cand) else if (plan.freeMove == null) illegal("FREE_MOVE", e.freeMoveInvalidReasonPt, cand)
            }
            val discard = plan.copy(freeDiscardPhysicalCardId = e.physicalCardId)
            if (e.canFreeDiscard) legal("FREE_DISCARD", discard) else illegal("FREE_DISCARD", e.freeDiscardInvalidReasonPt, discard)
        }
        for (m in combat.mergeOpportunities) {
            val action = PlannedAction(if (m.canUseFreeMove) ActionVerb.FREE_MOVE else ActionVerb.PAID_MOVE, m.originPhysicalCardId, ActionTarget.MoveDestination(m.moveTarget))
            if (m.canUseFreeMove && plan.freeMove == null) legal("MERGE_FREE", plan.copy(freeMove = action))
            else if (!m.canUseFreeMove && open >= 0) legal("MERGE_PAID", withSlot(plan, open, action))
        }
        if (open >= 0 && plan.paidActions.none { it.verb == ActionVerb.ULTIMATE }) for (en in combat.enemies.filter { it.hp > 0 }) {
            val cand = withSlot(plan, open, PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(en.instanceId)))
            if (combat.ownHero.ultimateState == UltimateState.READY) legal("ULTIMATE", cand) else illegal("ULTIMATE", "ultimateState=${combat.ownHero.ultimateState}", cand)
        }
    }

    private val attackAbilities = listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.INVESTIDA_RUBRA)

    /** Non-interference: changing only secrets hidden from [observer] must not change a single byte of its projection. */
    private fun checkNonInterference(room: StoredRoom, observer: HeroId) {
        stats.inc("privacy.checks")
        val c = room.adventure.activeCombat
        val partner = observer.partner()
        var adv = room.adventure.copy(seed = room.adventure.seed xor 0x2545F491L,
            rng = room.adventure.rng.copy(currentState = room.adventure.rng.currentState xor 0x9E3779B9L))
        if (c != null) {
            var m = c.copy(rng = c.rng.copy(currentState = c.rng.currentState xor 0x7F4A7C15L),
                rhen = c.rhen.copy(drawPile = c.rhen.drawPile.shuffled(rnd)), ilsa = c.ilsa.copy(drawPile = c.ilsa.drawPile.shuffled(rnd)))
            // Partner's secret plan content (pings / Elo request / confirmed flag are public by design).
            m = m.updatePlan(partner) { p -> p.copy(freeMove = null, paidActions = List(3) { PlannedAction.pass() }, freeDiscardPhysicalCardId = null) }
            // Partner's hidden attack identities (type/rank/IDs are public; the ability is not).
            m = m.updateHero(partner) { h -> h.copy(hand = h.hand.map { st ->
                if (st.cardType == CardType.ATTACK && st.members.all { it.owner == partner }) {
                    val other = attackAbilities.filter { it != st.abilityId }.random(rnd)
                    st.copy(abilityId = other, members = st.members.map { it.copy(abilityId = other) })
                } else st }) }
            adv = adv.copy(activeCombat = m)
        }
        val mutated = room.copy(adventure = adv)
        val svc = transport.service
        val a = enc(svc.projectFor(room, observer)); val b = enc(svc.projectFor(mutated, observer))
        if (c != null && rnd.nextDouble() < 0.05) {
            // Detector self-test: a public change (partner guard) must be visible.
            val pub = room.copy(adventure = room.adventure.copy(activeCombat = c.updateHero(partner) { it.copy(guard = it.guard + 1) }))
            if (enc(svc.projectFor(pub, observer)) == a) stats.anomaly("PRIVACY_DETECTOR_BLIND", tag()) else stats.inc("privacy.selfTest.ok")
        }
        if (a != b) {
            val diff = jsonDiff(a, b)
            val field = diff.firstOrNull()?.substringBefore(":")?.replace(Regex("\\[\\d+]"), "[]") ?: "?"
            stats.anomaly("PRIVACY_NONINTERFERENCE $field", "${tag()} observer=$observer phase=${c?.phase} ${diff.joinToString(" | ")}")
        }
    }
}
