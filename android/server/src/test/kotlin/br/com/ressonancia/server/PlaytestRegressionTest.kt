package br.com.ressonancia.server

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Regression tests for the PT1 playtest findings (PT1-1, -2, -3, -4, -6, -7 and S1). */
class PlaytestRegressionTest {
    private val tokens = mapOf(HeroId.RHEN to "a".repeat(64), HeroId.ILSA to "b".repeat(64))
    private fun id() = UUID.randomUUID().toString()
    private fun reg(hero: HeroId = HeroId.RHEN) = RoomRegistration(id(), hero)
    private fun service(store: RoomStore) = RoomService(store, object : SecureRandom() { override fun nextLong(): Long = 20261019L })
    private fun tempStore(name: String) = RoomStore(Files.createTempDirectory(name))
    private fun pair(s: RoomService): String {
        val code = s.create(tokens.getValue(HeroId.RHEN), reg()).code
        s.join(code, tokens.getValue(HeroId.ILSA), reg(HeroId.ILSA)); return code
    }
    private fun view(s: RoomService, code: String, hero: HeroId) = s.view(code, tokens.getValue(hero))
    private fun send(s: RoomService, code: String, hero: HeroId, kind: RemoteCommandKind, plan: HeroTurnPlan? = null,
                     option: String? = null, card: String? = null, from: RemoteRoomView = view(s, code, hero)) =
        s.command(code, tokens.getValue(hero), RemoteCommand(id(), from.context, from.revision, kind, plan, option, card, from.result?.resultId))
    private fun combat(s: RoomService, code: String) {
        send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        send(s, code, HeroId.ILSA, RemoteCommandKind.VOTE, option = "opt_rota_vila")
    }
    private fun expect(code: String, block: () -> Unit): RoomException {
        try { block() } catch (e: RoomException) { assertEquals(code, e.code); return e }
        fail("Expected $code"); throw IllegalStateException()
    }
    private fun botPlan(store: RoomStore, hero: HeroId) =
        BotPlanner.plan(store.loadAll().single().adventure.activeCombat!!, hero).copy(isConfirmed = false, botPolicyVersion = null)

    // ------------------------------------------------------------------ PT1-7
    @Test fun pt1_7_partnerPrivateDraftsNoLongerMakeMyConfirmStale() {
        val store = tempStore("ra-pt17"); val s = service(store); val code = pair(s); combat(s, code)
        val held = view(s, code, HeroId.ILSA)
        val bot = botPlan(store, HeroId.RHEN).copy(pings = emptyList(), promotionRequest = null)
        repeat(3) { i ->
            send(s, code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = bot.copy(paidActions = bot.paidActions.mapIndexed { j, a -> if (j <= i) a else PlannedAction.pass() }))
        }
        // Three partner drafts later, Ilsa's untouched view is still accepted.
        val confirmed = send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM, from = held)
        assertTrue(confirmed.combat!!.ownPlan.isConfirmed)
        assertEquals(held.revision + 4, confirmed.revision)
        // The partner then confirms from his last own revision (before Ilsa's confirmation): resolves exactly once.
        val resolved = s.command(code, tokens.getValue(HeroId.RHEN), RemoteCommand(id(), held.context, held.revision + 3, RemoteCommandKind.CONFIRM))
        assertNotNull(resolved.result); assertEquals(1, store.loadAll().single().history.size)
    }

    @Test fun pt1_7_ownLaterChangeOrStageChangeStillStale() {
        val store = tempStore("ra-pt17b"); val s = service(store); val code = pair(s); combat(s, code)
        val held = view(s, code, HeroId.RHEN)
        send(s, code, HeroId.ILSA, RemoteCommandKind.DRAFT, plan = HeroTurnPlan(HeroId.ILSA, pings = listOf(PingType.entries.first())))
        send(s, code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = held.combat!!.ownPlan.copy(pings = listOf(PingType.entries.first())))
        send(s, code, HeroId.ILSA, RemoteCommandKind.DRAFT, plan = HeroTurnPlan(HeroId.ILSA))
        // Rhen himself changed something after `held`: strict STALE.
        expect("STALE") { send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM, from = held) }
        // Stage change (turn resolved and both read): old context is STALE.
        val turn = view(s, code, HeroId.RHEN)
        send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM); send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM)
        send(s, code, HeroId.RHEN, RemoteCommandKind.ACK_RESULT); send(s, code, HeroId.ILSA, RemoteCommandKind.ACK_RESULT)
        expect("STALE") { send(s, code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = HeroTurnPlan(HeroId.RHEN), from = turn) }
    }

    @Test fun pt1_7_partnerVoteAndPartnerReadingDoNotInvalidateMine() {
        val store = tempStore("ra-pt17c"); val s = service(store); val code = pair(s)
        val ilsaScene = view(s, code, HeroId.ILSA)
        send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        val voted = send(s, code, HeroId.ILSA, RemoteCommandKind.VOTE, option = "opt_rota_vila", from = ilsaScene)
        assertNotNull(voted.combat)
        send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM); send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM)
        val ilsaResult = view(s, code, HeroId.ILSA)
        send(s, code, HeroId.RHEN, RemoteCommandKind.ACK_RESULT)
        val closed = send(s, code, HeroId.ILSA, RemoteCommandKind.ACK_RESULT, from = ilsaResult)
        assertFalse(closed.awaitingResultAck)
    }

    @Test fun pt1_7_joinAndLegacyReceiptsKeepStrictRevision() {
        val store = tempStore("ra-pt17d"); var s = service(store)
        val created = s.create(tokens.getValue(HeroId.RHEN), reg())
        s.join(created.code, tokens.getValue(HeroId.ILSA), reg(HeroId.ILSA))
        // The join changed the room without a receipt: a pre-join view stays STALE.
        expect("STALE") { send(s, created.code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_vila", from = created) }
        combat(s, created.code)
        val held = view(s, created.code, HeroId.ILSA)
        send(s, created.code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.entries.first())))
        // Rooms written before 0.2.3 have receipts without revision: never relaxed.
        val room = store.loadAll().single()
        store.save(room.copy(receipts = room.receipts.map { CommandReceipt(it.hero, it.command) }))
        s = service(store)
        expect("STALE") { send(s, created.code, HeroId.ILSA, RemoteCommandKind.CONFIRM, from = held) }
    }

    @Test fun pt1_7_concurrentInterleavedDraftsFromStaleViewsNeverStale() {
        val store = tempStore("ra-pt17e"); val s = service(store); val code = pair(s); combat(s, code)
        val pool = Executors.newFixedThreadPool(2)
        val stale = java.util.concurrent.atomic.AtomicInteger()
        try {
            HeroId.entries.map { hero -> pool.submit {
                var held = view(s, code, hero)
                repeat(30) { i ->
                    val plan = HeroTurnPlan(hero, pings = if (i % 2 == 0) listOf(PingType.entries.first()) else emptyList())
                    try { held = send(s, code, hero, RemoteCommandKind.DRAFT, plan = plan, from = held) }
                    catch (e: RoomException) { if (e.code == "STALE") stale.incrementAndGet() else throw e }
                }
            } }.forEach { it.get(60, TimeUnit.SECONDS) }
            assertEquals(0, stale.get())
            val confirms = HeroId.entries.map { hero -> pool.submit<RemoteRoomView> { send(s, code, hero, RemoteCommandKind.CONFIRM, from = view(s, code, hero)) } }
                .map { it.get(60, TimeUnit.SECONDS) }
            assertEquals(1, confirms.count { it.result != null })
            assertEquals(1, store.loadAll().single().history.size)
        } finally { pool.shutdownNow() }
    }

    // ------------------------------------------------------------------ PT1-6
    @Test fun pt1_6_bothPressContinueOrRepeatAndBothSucceedOnce() {
        val store = tempStore("ra-pt16"); var s = service(store); val code = pair(s); combat(s, code)
        val room = store.loadAll().single(); val c = room.adventure.activeCombat!!
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = c.copy(phase = CombatPhase.VICTORY, enemies = c.enemies.map { it.copy(hp = 0) }))))
        s = service(store)
        val rv = view(s, code, HeroId.RHEN); val iv = view(s, code, HeroId.ILSA)
        val advanced = send(s, code, HeroId.RHEN, RemoteCommandKind.ADVANCE, from = rv)
        val secondCommand = RemoteCommand(id(), iv.context, iv.revision, RemoteCommandKind.ADVANCE)
        val second = s.command(code, tokens.getValue(HeroId.ILSA), secondCommand)
        assertEquals(second, s.command(code, tokens.getValue(HeroId.ILSA), secondCommand))
        expect("CONFLICT") { s.command(code, tokens.getValue(HeroId.ILSA), secondCommand.copy(optionId = "outro-conteudo")) }
        assertEquals(advanced.revision, second.revision); assertEquals(advanced.context, second.context)
        assertEquals(1, store.loadAll().single().receipts.count { it.command.kind == RemoteCommandKind.ADVANCE })
        // An ADVANCE from a stage that never advanced is still STALE.
        expect("STALE") { s.command(code, tokens.getValue(HeroId.ILSA), RemoteCommand(id(), "other/stage", 0, RemoteCommandKind.ADVANCE)) }

        val store2 = tempStore("ra-pt16b"); var s2 = service(store2); val code2 = pair(s2); combat(s2, code2)
        val r2 = store2.loadAll().single(); val c2 = r2.adventure.activeCombat!!
        store2.save(r2.copy(adventure = r2.adventure.copy(activeCombat = c2.copy(phase = CombatPhase.DEFEAT, rhen = c2.rhen.copy(hp = 0), ilsa = c2.ilsa.copy(hp = 0)))))
        s2 = service(store2)
        val a = view(s2, code2, HeroId.RHEN); val b = view(s2, code2, HeroId.ILSA)
        val retried = send(s2, code2, HeroId.ILSA, RemoteCommandKind.RETRY, from = b)
        val again = send(s2, code2, HeroId.RHEN, RemoteCommandKind.RETRY, from = a)
        assertEquals(retried.revision, again.revision); assertEquals("attempt_2", again.combat!!.attemptId)
    }

    // ------------------------------------------------------------------ PT1-3
    @Test fun pt1_3_badRoomFilesAreIsolatedAndAnswerClearly() {
        val dir = Files.createTempDirectory("ra-pt13"); val s = service(RoomStore(dir))
        val good = pair(s)
        val old = s.create("c".repeat(64), reg(HeroId.ILSA)).code
        val broken = s.create("d".repeat(64), reg(HeroId.ILSA)).code
        val oldFile = dir.resolve("$old.json")
        val obj = RemoteProtocol.json.parseToJsonElement(Files.readString(oldFile)).jsonObject
        val adv = obj.getValue("adventure").jsonObject.toMutableMap().also { it["rulesetVersion"] = JsonPrimitive("ruleset-antigo") }
        Files.writeString(oldFile, JsonObject(obj.toMutableMap().also { it["adventure"] = JsonObject(adv) }).toString())
        val oldBytes = Files.readAllBytes(oldFile)
        Files.writeString(dir.resolve("$broken.json"), "{")
        val restarted = service(RoomStore(dir))
        assertEquals(good, view(restarted, good, HeroId.RHEN).code)
        val e1 = expect("ROOM_UNAVAILABLE") { restarted.view(old, "c".repeat(64)) }
        assertEquals(410, e1.status); assertTrue(e1.message.contains("versão das regras"))
        assertArrayEquals(oldBytes, Files.readAllBytes(oldFile)) // Kept intact for a future migration.
        val e2 = expect("ROOM_UNAVAILABLE") { restarted.view(broken, "d".repeat(64)) }
        assertTrue(e2.message.contains("danificado"))
        assertFalse(Files.exists(dir.resolve("$broken.json"))); assertTrue(Files.exists(dir.resolve("$broken.json.invalid")))
        // Still reserved and explained after another restart.
        expect("ROOM_UNAVAILABLE") { service(RoomStore(dir)).view(broken, "d".repeat(64)) }
    }

    // ------------------------------------------------------------------ PT1-1
    @Test fun pt1_1_privateDiscardHasNoBlankReadingBarrier() {
        val store = tempStore("ra-pt11"); var s = service(store); val code = pair(s); combat(s, code)
        val room = store.loadAll().single(); val original = room.adventure.activeCombat!!
        val all = original.rhen.hand.flatMap { it.members } + original.rhen.drawPile
        val hand = all.take(7).map { HandStack(it.abilityId, it.cardType, CardRank.BRONZE, listOf(it)) }
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = original.copy(phase = CombatPhase.AWAITING_EXCESS_DISCARD,
            pendingExcessDiscardHero = HeroId.RHEN, rhen = original.rhen.copy(hand = hand, drawPile = all.drop(7))))))
        s = service(store)
        val after = send(s, code, HeroId.RHEN, RemoteCommandKind.DISCARD, card = hand.last().primaryPhysicalId)
        assertFalse(after.awaitingResultAck); assertNull(after.result); assertTrue(after.history.isEmpty())
        assertEquals(CombatPhase.PLANNING, after.combat!!.phase)
        val ilsa = view(s, code, HeroId.ILSA)
        assertFalse(ilsa.awaitingResultAck)
        assertTrue(send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM, from = ilsa).combat!!.ownPlan.isConfirmed)
    }

    // ------------------------------------------------------------------ PT1-2
    @Test fun pt1_2_playbackOnlyWhereItCanBeShownAndNoOpDraftIsNotRewritten() {
        var saves = 0
        val store = object : RoomStore(Files.createTempDirectory("ra-pt12")) { override fun save(room: StoredRoom) { saves++; super.save(room) } }
        val s = service(store); val code = pair(s); combat(s, code)
        val before = view(s, code, HeroId.RHEN)
        val savesBefore = saves
        val noOp = RemoteCommand(id(), before.context, before.revision, RemoteCommandKind.DRAFT, before.combat!!.ownPlan)
        val same = s.command(code, tokens.getValue(HeroId.RHEN), noOp)
        assertEquals(savesBefore, saves); assertEquals(before.revision, same.revision)
        assertEquals(same, s.command(code, tokens.getValue(HeroId.RHEN), noOp))
        expect("CONFLICT") { s.command(code, tokens.getValue(HeroId.RHEN), noOp.copy(optionId = "outro-conteudo")) }
        assertNull(before.playback) // No resolution yet.
        send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM, botPlan(store, HeroId.RHEN))
        val resolved = send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM, botPlan(store, HeroId.ILSA))
        assertNotNull(resolved.playback)
        val acked = send(s, code, HeroId.RHEN, RemoteCommandKind.ACK_RESULT)
        assertTrue(acked.ownResultAck); assertNull(acked.playback) // Reading done: waiting screen needs no playback.
        assertNotNull(view(s, code, HeroId.ILSA).playback)          // Partner still has to watch it.
        send(s, code, HeroId.ILSA, RemoteCommandKind.ACK_RESULT)
        // Both read: kept for "Rever último turno" in the same attempt; same result id for both seats.
        assertEquals(resolved.playback!!.resultId, view(s, code, HeroId.RHEN).playback!!.resultId)
        assertNotNull(view(s, code, HeroId.RHEN).result)
    }

    @Test fun pt1_2_receiptsKeepDigestNotPlanAndLegacyReceiptsStayIdempotent() {
        val store = tempStore("ra-receipt"); var s = service(store); val code = pair(s); combat(s, code)
        val v = view(s, code, HeroId.RHEN)
        val draft = RemoteCommand(id(), v.context, v.revision, RemoteCommandKind.DRAFT, botPlan(store, HeroId.RHEN))
        val first = s.command(code, tokens.getValue(HeroId.RHEN), draft)
        val receipt = store.loadAll().single().receipts.last()
        assertNull(receipt.command.plan); assertNotNull(receipt.digest)
        assertEquals(first, s.command(code, tokens.getValue(HeroId.RHEN), draft))
        expect("CONFLICT") { s.command(code, tokens.getValue(HeroId.RHEN), draft.copy(plan = HeroTurnPlan(HeroId.RHEN))) }
        // A room saved by 0.2.2 (full command, no digest) keeps answering resends of the same ID.
        val room = store.loadAll().single()
        store.save(room.copy(receipts = room.receipts.dropLast(1) + CommandReceipt(HeroId.RHEN, draft)))
        s = service(store)
        assertEquals(first.combat, s.command(code, tokens.getValue(HeroId.RHEN), draft).combat)
        expect("CONFLICT") { s.command(code, tokens.getValue(HeroId.RHEN), draft.copy(plan = HeroTurnPlan(HeroId.RHEN))) }
    }

    @Test fun pt1_2_httpCompressesForClientsThatAskAndOnlyThem() {
        val store = tempStore("ra-gzip"); val s = service(store); val code = pair(s); combat(s, code)
        RemoteServer(s, port = 0).use { server ->
            server.start()
            fun get(gzip: Boolean): Triple<String?, ByteArray, Int> {
                val conn = URI("http://127.0.0.1:${server.port}/v1/rooms/$code").toURL().openConnection() as HttpURLConnection
                try {
                    conn.setRequestProperty("Authorization", "Bearer ${tokens.getValue(HeroId.RHEN)}")
                    if (gzip) conn.setRequestProperty("Accept-Encoding", "gzip")
                    val raw = conn.inputStream.use { it.readBytes() }
                    return Triple(conn.getHeaderField("Content-Encoding"), raw, conn.responseCode)
                } finally { conn.disconnect() }
            }
            val (plainEnc, plain, _) = get(false)
            val (gzEnc, gz, status) = get(true)
            assertNull(plainEnc); assertEquals("gzip", gzEnc); assertEquals(200, status)
            val inflated = java.util.zip.GZIPInputStream(gz.inputStream()).use { it.readBytes() }
            assertArrayEquals(plain, inflated)
            assertTrue("gzip ${gz.size} vs ${plain.size}", gz.size * 4 < plain.size)
            // The app's own client (no Accept-Encoding on the JVM) still decodes plain JSON.
            assertEquals(code, RemoteHttpClient("http://127.0.0.1:${server.port}", tokens.getValue(HeroId.RHEN)).view(code).code)
        }
    }

    // ------------------------------------------------------------------ PT1-4 and S1
    @Test fun pt1_4_capacityIsAClearNonTransientRejection() {
        val s = service(tempStore("ra-pt14"))
        repeat(RoomService.MAX_ROOMS) { s.create("%064x".format(it), reg()) }
        val e = expect("CAPACITY") { s.create("f".repeat(64), reg()) }
        assertEquals(409, e.status); assertTrue(e.message.contains("limite de salas"))
    }

    @Test fun s1_unexpectedErrorIs500InternalAndStorageFailureStays503() {
        var failure: Exception? = null
        val store = object : RoomStore(Files.createTempDirectory("ra-s1")) {
            override fun save(room: StoredRoom) { failure?.let { throw it }; super.save(room) }
        }
        val s = service(store)
        RemoteServer(s, port = 0).use { server ->
            server.start()
            val client = RemoteHttpClient("http://127.0.0.1:${server.port}", tokens.getValue(HeroId.RHEN))
            failure = IllegalStateException("bug")
            val bug = assertThrows(RemoteHttpException::class.java) { client.create(reg()) }
            assertEquals(500, bug.status); assertEquals("INTERNAL", bug.error.code); assertFalse(bug.error.message.contains("bug"))
            failure = java.io.IOException("disk full")
            val disk = assertThrows(RemoteHttpException::class.java) { client.create(reg()) }
            assertEquals(503, disk.status); assertEquals("UNAVAILABLE", disk.error.code)
            failure = null
            repeat(RoomService.MAX_ROOMS) { s.create("%064x".format(it), reg()) }
            val full = assertThrows(RemoteHttpException::class.java) { client.create(reg()) }
            assertEquals(409, full.status); assertEquals("CAPACITY", full.error.code)
        }
    }

    // ------------------------------------------------------------------ measurement (not an assertion of numbers)
    @Test fun measurePollBytesBeforeAndAfter() {
        val store = tempStore("ra-measure"); val s = service(store); val code = pair(s)
        val playbackFor = RoomService::class.java.getDeclaredMethod("playbackFor", TurnResolutionResult::class.java, HeroId::class.java).also { it.isAccessible = true }
        var before = 0L; var after = 0L; var gzipAfter = 0L; var polls = 0; var maxRoom = 0
        fun gz(bytes: ByteArray) = java.io.ByteArrayOutputStream().also { o -> java.util.zip.GZIPOutputStream(o).use { it.write(bytes) } }.size()
        fun poll() = HeroId.entries.forEach { h ->
            val v = view(s, code, h)
            val room = store.loadAll().single()
            val old = v.copy(playback = room.lastResolution?.let { playbackFor.invoke(s, it, h) as RemotePlayback })
            val now = RemoteProtocol.json.encodeToString(v).toByteArray()
            before += RemoteProtocol.json.encodeToString(old).length; after += now.size; gzipAfter += gz(now); polls++
        }
        var guard = 0
        while (guard++ < 400) {
            poll()
            val room = store.loadAll().single(); val adv = room.adventure
            maxRoom = maxOf(maxRoom, RemoteProtocol.json.encodeToString(room).length)
            if (adv.currentNode == AdventureNodeId.ENCERRAMENTO && adv.activeCombat == null) break
            val v = view(s, code, HeroId.RHEN)
            when {
                v.awaitingResultAck -> HeroId.entries.forEach { if (!view(s, code, it).ownResultAck) { send(s, code, it, RemoteCommandKind.ACK_RESULT); poll() } }
                v.combat == null -> HeroId.entries.forEach { send(s, code, it, RemoteCommandKind.VOTE, option = when (v.scene.sceneId) {
                    AdventureNodeId.TAVERNA_DO_ELO -> "opt_rota_rastros"; AdventureNodeId.FOGUEIRA -> "opt_fogueira_ponte"; else -> "opt_iniciar_kael" }) }
                else -> when (adv.activeCombat!!.phase) {
                    CombatPhase.PLANNING -> HeroId.entries.forEach { h -> val c = store.loadAll().single().adventure.activeCombat!!
                        if (!c.planFor(h).isConfirmed) send(s, code, h, RemoteCommandKind.CONFIRM, BotPlanner.plan(c, h).copy(isConfirmed = false, botPolicyVersion = null)) }
                    CombatPhase.AWAITING_EXCESS_DISCARD -> { val h = adv.activeCombat!!.pendingExcessDiscardHero!!
                        send(s, code, h, RemoteCommandKind.DISCARD, card = GameEngine.chooseBotExcessDiscardStack(adv.activeCombat!!.hero(h).hand).primaryPhysicalId) }
                    CombatPhase.VICTORY -> send(s, code, HeroId.ILSA, RemoteCommandKind.ADVANCE)
                    CombatPhase.DEFEAT -> send(s, code, HeroId.ILSA, RemoteCommandKind.RETRY)
                }
            }
        }
        val text = "polls=$polls JSON médio antes=${before / polls} B depois=${after / polls} B (-${100 - after * 100 / before}%); " +
            "gzip depois=${gzipAfter / polls} B (-${100 - gzipAfter * 100 / before}% vs antes); sala máx=$maxRoom B"
        val out = Path.of("build/playtest").also { Files.createDirectories(it) }.resolve("measure.txt")
        Files.writeString(out, text + "\n"); println(text)
        assertTrue(after <= before)
    }
}
