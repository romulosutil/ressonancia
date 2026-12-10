package br.com.ressonancia.server

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.Executors

class RoomServiceTest {
    private val tokens = mapOf(HeroId.RHEN to "a".repeat(64), HeroId.ILSA to "b".repeat(64))
    private fun id() = UUID.randomUUID().toString()
    private fun registration(hero: HeroId = HeroId.RHEN) = RoomRegistration(id(), hero)
    private fun service(store: RoomStore = RoomStore(Files.createTempDirectory("remote-test"))) = RoomService(store,
        object : SecureRandom() { override fun nextLong(): Long = 20261019L })
    private fun pair(s: RoomService): String {
        val room = s.create(tokens.getValue(HeroId.RHEN), registration())
        s.join(room.code, tokens.getValue(HeroId.ILSA), registration(HeroId.ILSA))
        return room.code
    }
    private fun send(s: RoomService, code: String, hero: HeroId, kind: RemoteCommandKind,
        plan: HeroTurnPlan? = null, option: String? = null, card: String? = null): RemoteRoomView {
        val view = s.view(code, tokens.getValue(hero))
        return s.command(code, tokens.getValue(hero), RemoteCommand(id(), view.context, view.revision, kind,
            plan, option, card, view.result?.resultId))
    }
    private fun combat(s: RoomService, code: String, route: String = "opt_rota_vila") {
        send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = route)
        send(s, code, HeroId.ILSA, RemoteCommandKind.VOTE, option = route)
    }
    private fun expect(code: String, block: () -> Unit) {
        try { block(); fail("Expected $code") } catch (e: RoomException) { assertEquals(code, e.code) }
    }

    @Test fun registrationRetriesAndSeatAuthenticationSurviveRestart() {
        val store = RoomStore(Files.createTempDirectory("remote-restart"))
        var s = service(store)
        val reg = registration(HeroId.ILSA)
        val owner = "c".repeat(64)
        val first = s.create(owner, reg)
        assertEquals(first, s.create(owner, reg))
        val joined = s.join(first.code, tokens.getValue(HeroId.RHEN), registration())
        assertEquals(HeroId.RHEN, joined.hero)
        assertEquals(joined, s.join(first.code, tokens.getValue(HeroId.RHEN), registration()))
        expect("ROOM_FULL") { s.join(first.code, "d".repeat(64), registration()) }
        expect("UNAUTHORIZED") { s.view(first.code, "e".repeat(64)) }
        s = service(store)
        assertEquals(first.code, s.create(owner, reg).code)
        assertEquals(joined, s.view(first.code, tokens.getValue(HeroId.RHEN)))
        val disk = Files.readString(store.directory.resolve("${first.code}.json"))
        assertFalse(disk.contains(owner)); assertFalse(disk.contains(tokens.getValue(HeroId.RHEN)))
    }

    @Test fun versionsAndInputsAreRejectedBeforeCreatingAnything() {
        val store = RoomStore(Files.createTempDirectory("remote-version")); val s = service(store)
        expect("VERSION") { s.create(tokens.getValue(HeroId.RHEN), registration().copy(protocolVersion = 99)) }
        expect("VERSION") { s.create(tokens.getValue(HeroId.RHEN), registration().copy(rulesetVersion = "old")) }
        expect("UNAUTHORIZED") { s.create("short", registration()) }
        assertTrue(store.loadAll().isEmpty())
    }

    @Test fun votesAreHiddenAndLeaderBreaksTieOnlyAfterBothVote() {
        val s = service(); val code = pair(s)
        send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        val ilsa = s.view(code, tokens.getValue(HeroId.ILSA))
        assertTrue(ilsa.partnerVoted); assertNull(ilsa.ownVote); assertNull(ilsa.combat)
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = "opt_rota_rastros") }
        val result = send(s, code, HeroId.ILSA, RemoteCommandKind.VOTE, option = "opt_rota_rastros")
        assertEquals(listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), result.combat!!.enemies.map { it.kind })
        assertEquals(HeroId.RHEN, result.narrativeLeader)
    }

    @Test fun wireProjectionDoesNotLeakFutureDeckPartnerAbilitiesPlansOrRng() {
        val s = service(); val code = pair(s); combat(s, code)
        val rhen = s.view(code, tokens.getValue(HeroId.RHEN))
        val ilsa = s.view(code, tokens.getValue(HeroId.ILSA))
        val action = PlannedAction(ActionVerb.FREE_MOVE, ilsa.combat!!.ownHero.hand.last().primaryPhysicalId,
            ActionTarget.MoveDestination(MoveTarget.ToStart))
        send(s, code, HeroId.ILSA, RemoteCommandKind.DRAFT, plan = ilsa.combat!!.ownPlan.copy(freeMove = action))
        val projected = s.view(code, tokens.getValue(HeroId.RHEN))
        val json = RemoteProtocol.json.encodeToString(projected)
        listOf("PRISAO_CRISTAL", "ELO_INSPIRACAO", "VEU_ESPELHADO", "currentState", "initialSeed", "\"rng\"", "freeMove").forEach {
            // The observer's own freeMove field is null and allowed; partner plans are structurally absent.
            if (it != "freeMove") assertFalse("leaked $it", json.contains(it))
        }
        assertTrue(projected.combat!!.ownHero.drawPile.isEmpty())
        assertEquals(rhen.combat!!.preview, projected.combat!!.preview)
        val partnerJson = RemoteProtocol.json.encodeToString(projected.combat!!.partner)
        assertFalse(partnerJson.contains("abilityId")); assertFalse(partnerJson.contains("paidActions"))
        projected.combat!!.partner.handView.flatMap { it.memberPhysicalIds }.forEach { assertTrue(it.matches(Regex("[a-f0-9-]{36}"))) }
    }

    @Test fun stalePlanWrongHeroDuplicateCardAndIllegalFreeMoveAreRejected() {
        val s = service(); val code = pair(s); combat(s, code)
        val view = s.view(code, tokens.getValue(HeroId.RHEN)); val c = view.combat!!
        expect("INVALID") { send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM, plan = HeroTurnPlan(HeroId.ILSA)) }
        val play = PlannedAction(ActionVerb.PLAY, c.ownHero.hand.first().primaryPhysicalId)
        expect("INVALID") { send(s, code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = c.ownPlan.copy(paidActions = listOf(play, play, PlannedAction.pass()))) }
        expect("INVALID") { send(s, code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = c.ownPlan.copy(paidActions = listOf(PlannedAction(ActionVerb.FREE_MOVE), PlannedAction.pass(), PlannedAction.pass()))) }
        // My own later change makes my older view stale (a partner-only change no longer does: see StaleRevisionTest).
        send(s, code, HeroId.RHEN, RemoteCommandKind.DRAFT, plan = c.ownPlan.copy(pings = listOf(PingType.entries.first())))
        expect("STALE") { s.command(code, tokens.getValue(HeroId.RHEN), RemoteCommand(id(), view.context, view.revision, RemoteCommandKind.CONFIRM)) }
        assertFalse(s.view(code, tokens.getValue(HeroId.RHEN)).combat!!.ownPlan.isConfirmed)
    }

    @Test fun twoConfirmationsUseExactEngineAndRetryCannotDuplicateEffects() {
        val store = RoomStore(Files.createTempDirectory("remote-exact")); var s = service(store); val code = pair(s); combat(s, code)
        val start = store.loadAll().single().adventure.activeCombat!!
        val rhen = BotPlanner.plan(start, HeroId.RHEN).copy(isConfirmed = false, botPolicyVersion = null)
        val ilsa = BotPlanner.plan(start, HeroId.ILSA).copy(isConfirmed = false, botPolicyVersion = null)
        send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM, rhen)
        val v = s.view(code, tokens.getValue(HeroId.ILSA))
        val command = RemoteCommand(id(), v.context, v.revision, RemoteCommandKind.CONFIRM, ilsa)
        val resolved = s.command(code, tokens.getValue(HeroId.ILSA), command)
        assertEquals(resolved, s.command(code, tokens.getValue(HeroId.ILSA), command))
        val stored = store.loadAll().single()
        val expected = GameEngine.resolveTurn(start, rhen.copy(isConfirmed = true), ilsa.copy(isConfirmed = true), resolved.result!!.resultId)
        assertEquals(expected.nextState, stored.adventure.activeCombat)
        assertEquals(1, stored.history.size)
        s = service(store)
        assertEquals(resolved, s.command(code, tokens.getValue(HeroId.ILSA), command))
        expect("CONFLICT") { s.command(code, tokens.getValue(HeroId.ILSA), command.copy(optionId = "changed-payload")) }
        assertEquals(1, store.loadAll().single().history.size)
    }

    @Test fun failedDurableCommitLeavesStateAndReceiptUnchangedAndRetrySucceeds() {
        var fail = false
        val store = object : RoomStore(Files.createTempDirectory("remote-failure")) {
            override fun save(room: StoredRoom) { if (fail) throw java.io.IOException("disk full"); super.save(room) }
        }
        val s = service(store); val code = pair(s); combat(s, code)
        send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM)
        val v = s.view(code, tokens.getValue(HeroId.ILSA))
        val command = RemoteCommand(id(), v.context, v.revision, RemoteCommandKind.CONFIRM)
        val before = Files.readAllBytes(store.directory.resolve("$code.json"))
        fail = true
        try { s.command(code, tokens.getValue(HeroId.ILSA), command); fail("expected storage failure") } catch (_: java.io.IOException) { }
        assertEquals(v, s.view(code, tokens.getValue(HeroId.ILSA)))
        assertArrayEquals(before, Files.readAllBytes(store.directory.resolve("$code.json")))
        fail = false
        val after = s.command(code, tokens.getValue(HeroId.ILSA), command)
        assertNotNull(after.result); assertEquals(1, after.history.size)
    }

    @Test fun concurrentConfirmationsFromOneViewBothCountAndResolveOnlyOnce() {
        val store = RoomStore(Files.createTempDirectory("remote-concurrent")); val s = service(store); val code = pair(s); combat(s, code)
        val view = s.view(code, tokens.getValue(HeroId.RHEN))
        val pool = Executors.newFixedThreadPool(2)
        try {
            // Same turn, same old revision: the partner's private confirmation no longer invalidates mine.
            val outcomes = HeroId.entries.map { hero -> pool.submit<RemoteRoomView> {
                s.command(code, tokens.getValue(hero), RemoteCommand(id(), view.context, view.revision, RemoteCommandKind.CONFIRM))
            } }.map { it.get() }
            assertEquals(1, outcomes.count { it.result != null })
            val stored = store.loadAll().single()
            assertEquals(1, stored.history.size); assertEquals(view.revision + 2, stored.revision)
        } finally { pool.shutdownNow() }
    }

    @Test fun resultBarrierRequiresBothPlayersAndOldContextCannotAffectNextTurn() {
        val s = service(); val code = pair(s); combat(s, code)
        val old = s.view(code, tokens.getValue(HeroId.RHEN))
        send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM)
        send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM)
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM) }
        send(s, code, HeroId.RHEN, RemoteCommandKind.ACK_RESULT)
        assertTrue(s.view(code, tokens.getValue(HeroId.ILSA)).awaitingResultAck)
        send(s, code, HeroId.ILSA, RemoteCommandKind.ACK_RESULT)
        assertFalse(s.view(code, tokens.getValue(HeroId.RHEN)).awaitingResultAck)
        expect("STALE") { s.command(code, tokens.getValue(HeroId.RHEN), RemoteCommand(id(), old.context, old.revision, RemoteCommandKind.CONFIRM)) }
    }

    @Test fun completeBothRoutesThroughAuthenticatedHttpClientsWithRestartAndConservedCards() {
        for (route in listOf("opt_rota_vila", "opt_rota_rastros")) {
            val store = RoomStore(Files.createTempDirectory("remote-campaign"))
            var s = service(store)
            var server = RemoteServer(s, port = 0, requestLimit = 10000).also { it.start() }
            try {
                var clients = tokens.mapValues { RemoteHttpClient("http://127.0.0.1:${server.port}", it.value) }
                val first = clients.getValue(HeroId.RHEN).create(registration())
                val code = first.code
                clients.getValue(HeroId.ILSA).join(code, registration())
                var iterations = 0
                var restarted = false
                while (true) {
                    check(iterations++ < 150)
                    val state = store.loadAll().single()
                    val view = clients.getValue(HeroId.RHEN).view(code)
                    if (view.scene.sceneId == AdventureNodeId.ENCERRAMENTO && view.combat == null) break
                    fun issue(hero: HeroId, kind: RemoteCommandKind, plan: HeroTurnPlan? = null, option: String? = null, card: String? = null) {
                        val client = clients.getValue(hero); val v = client.view(code)
                        val command = RemoteCommand(id(), v.context, v.revision, kind, plan, option, card, v.result?.resultId)
                        val response = client.command(code, command)
                        assertEquals(response, client.command(code, command)) // Lost response retry.
                    }
                    if (view.awaitingResultAck) {
                        for (hero in HeroId.entries) if (!clients.getValue(hero).view(code).ownResultAck) issue(hero, RemoteCommandKind.ACK_RESULT)
                    } else if (view.combat == null) {
                        val option = when (view.scene.sceneId) {
                            AdventureNodeId.TAVERNA_DO_ELO -> route
                            AdventureNodeId.FOGUEIRA -> "opt_fogueira_ponte"
                            else -> "opt_iniciar_kael"
                        }
                        for (hero in HeroId.entries) issue(hero, RemoteCommandKind.VOTE, option = option)
                    } else {
                        val combat = state.adventure.activeCombat!!
                        val physical = listOf(combat.rhen, combat.ilsa).flatMap { h -> h.hand.flatMap { it.members } + h.drawPile + h.discardPile + h.exilePile.map { it.physicalCard } }
                        assertEquals(24, physical.size); assertEquals(24, physical.map { it.id }.distinct().size)
                        assertEquals(12, physical.count { it.owner == HeroId.RHEN }); assertEquals(12, physical.count { it.owner == HeroId.ILSA })
                        when (combat.phase) {
                            CombatPhase.PLANNING -> {
                                for (hero in listOf(HeroId.ILSA, HeroId.RHEN)) {
                                    val current = store.loadAll().single().adventure.activeCombat!!
                                    if (!current.planFor(hero).isConfirmed) issue(hero, RemoteCommandKind.CONFIRM,
                                        BotPlanner.plan(current, hero).copy(isConfirmed = false, botPolicyVersion = null))
                                }
                            }
                            CombatPhase.AWAITING_EXCESS_DISCARD -> {
                                val hero = combat.pendingExcessDiscardHero!!
                                issue(hero, RemoteCommandKind.DISCARD, card = GameEngine.chooseBotExcessDiscardStack(combat.hero(hero).hand).primaryPhysicalId)
                            }
                            CombatPhase.VICTORY -> issue(HeroId.ILSA, RemoteCommandKind.ADVANCE)
                            CombatPhase.DEFEAT -> fail("Campaign lost $route")
                        }
                    }
                    if (!restarted && view.result != null) {
                        server.close(); s = service(store); server = RemoteServer(s, port = 0, requestLimit = 10000).also { it.start() }
                        clients = tokens.mapValues { RemoteHttpClient("http://127.0.0.1:${server.port}", it.value) }
                        assertEquals(view.code, clients.getValue(HeroId.ILSA).view(code).code)
                        restarted = true
                    }
                }
                assertTrue(restarted)
                val final = store.loadAll().single()
                assertEquals(2, final.adventure.combatSummaries.size)
                assertTrue(final.adventure.combatSummaries.all { it.victory })
                assertEquals(final.history.map { it.resultId }.distinct().size, final.history.size)
            } finally { server.close() }
        }
    }

    @Test fun mandatoryDiscardBelongsToDesignatedHeroAndCanBeRetriedOnce() {
        val store = RoomStore(Files.createTempDirectory("remote-discard")); var s = service(store)
        val code = pair(s); combat(s, code)
        val room = store.loadAll().single(); val original = room.adventure.activeCombat!!
        val all = original.rhen.hand.flatMap { it.members } + original.rhen.drawPile
        val hand = all.take(7).map { HandStack(it.abilityId, it.cardType, CardRank.BRONZE, listOf(it)) }
        val fixture = original.copy(phase = CombatPhase.AWAITING_EXCESS_DISCARD, pendingExcessDiscardHero = HeroId.RHEN,
            rhen = original.rhen.copy(hand = hand, drawPile = all.drop(7)))
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = fixture)))
        s = service(store)
        expect("CONFLICT") { send(s, code, HeroId.ILSA, RemoteCommandKind.DISCARD, card = hand.first().primaryPhysicalId) }
        val view = s.view(code, tokens.getValue(HeroId.RHEN))
        assertTrue(view.combat!!.mustDiscard)
        val command = RemoteCommand(id(), view.context, view.revision, RemoteCommandKind.DISCARD, physicalCardId = hand.first().primaryPhysicalId)
        val result = s.command(code, tokens.getValue(HeroId.RHEN), command)
        assertEquals(result, s.command(code, tokens.getValue(HeroId.RHEN), command))
        val expected = GameEngine.resolveMandatoryExcessDiscard(fixture, HeroId.RHEN, hand.first().primaryPhysicalId, command.requestId)
        assertEquals(expected.nextState, store.loadAll().single().adventure.activeCombat)
        // Only a private discard happened: no blank result, no reading barrier (PT1-1).
        assertTrue(result.history.isEmpty()); assertFalse(result.awaitingResultAck)
    }

    @Test fun fallenHeroNeedsNoConfirmationAndDefeatRetryPreservesOwners() {
        val store = RoomStore(Files.createTempDirectory("remote-fallen")); var s = service(store)
        val code = pair(s); combat(s, code)
        val room = store.loadAll().single(); val original = room.adventure.activeCombat!!
        val fallen = original.copy(rhen = original.rhen.copy(hp = 0), planRhen = HeroTurnPlan(HeroId.RHEN, isConfirmed = true))
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = fallen)))
        s = service(store)
        expect("CONFLICT") { send(s, code, HeroId.RHEN, RemoteCommandKind.CONFIRM) }
        val result = send(s, code, HeroId.ILSA, RemoteCommandKind.CONFIRM)
        assertNotNull(result.result)
        val defeat = original.copy(phase = CombatPhase.DEFEAT, rhen = original.rhen.copy(hp = 0), ilsa = original.ilsa.copy(hp = 0))
        store.save(room.copy(adventure = room.adventure.copy(activeCombat = defeat)))
        s = service(store)
        val retry = send(s, code, HeroId.RHEN, RemoteCommandKind.RETRY)
        assertEquals("attempt_2", retry.combat!!.attemptId)
        assertEquals(RulesetCatalogue.defaultRuleset.rhenMaxHp, retry.combat!!.ownHero.hp)
        val next = store.loadAll().single().adventure.activeCombat!!
        assertEquals(original.rng.initialSeed, next.rng.initialSeed)
        val cards = listOf(next.rhen, next.ilsa).flatMap { h -> h.hand.flatMap { it.members } + h.drawPile }
        assertEquals(24, cards.map { it.id }.distinct().size)
        assertEquals(12, cards.count { it.owner == HeroId.RHEN })
        assertTrue(cards.all { it.id.matches(Regex("[a-f0-9-]{36}")) })
    }

    @Test fun receiptsStayBoundedUnder60KbAcross300DraftsAndRecentRetriesSurviveRestart() {
        val store = RoomStore(Files.createTempDirectory("remote-300-drafts"))
        var s = service(store)
        val code = pair(s)
        combat(s, code)
        var committedDrafts = 0
        var lastDraftCmd: RemoteCommand? = null
        var lastDraftHero = HeroId.RHEN
        var turns = 0
        while (committedDrafts < 300) {
            val room = store.loadAll().single()
            val c = room.adventure.activeCombat!!
            when (c.phase) {
                CombatPhase.VICTORY -> {
                    send(s, code, HeroId.RHEN, RemoteCommandKind.ADVANCE)
                    // Start next combat if on campfire/scene
                    val v = s.view(code, tokens.getValue(HeroId.RHEN))
                    if (v.combat == null && v.scene.options.isNotEmpty()) {
                        val opt = v.scene.options.first().optionId
                        send(s, code, HeroId.RHEN, RemoteCommandKind.VOTE, option = opt)
                        send(s, code, HeroId.ILSA, RemoteCommandKind.VOTE, option = opt)
                    }
                    continue
                }
                CombatPhase.DEFEAT -> {
                    send(s, code, HeroId.RHEN, RemoteCommandKind.RETRY)
                    continue
                }
                CombatPhase.AWAITING_EXCESS_DISCARD -> {
                    val h = c.pendingExcessDiscardHero!!
                    send(s, code, h, RemoteCommandKind.DISCARD, card = GameEngine.chooseBotExcessDiscardStack(c.hero(h).hand).primaryPhysicalId)
                    continue
                }
                CombatPhase.PLANNING -> {
                    val draftsThisTurn = minOf(15, 300 - committedDrafts)
                    repeat(draftsThisTurn) { i ->
                        val hero = if (i % 2 == 0) HeroId.RHEN else HeroId.ILSA
                        if (!store.loadAll().single().adventure.activeCombat!!.hero(hero).isFallen) {
                            val v = s.view(code, tokens.getValue(hero))
                            val ping = PingType.entries[(turns + i) % PingType.entries.size]
                            val nextPings = if (v.combat!!.ownPlan.pings == listOf(ping)) emptyList() else listOf(ping)
                            val cmd = RemoteCommand(id(), v.context, v.revision, RemoteCommandKind.DRAFT,
                                v.combat!!.ownPlan.copy(pings = nextPings))
                            s.command(code, tokens.getValue(hero), cmd)
                            lastDraftCmd = cmd
                            lastDraftHero = hero
                            committedDrafts++
                        }
                    }
                    if (committedDrafts < 300) {
                        for (h in HeroId.entries) {
                            val cur = store.loadAll().single().adventure.activeCombat!!
                            if (!cur.hero(h).isFallen && !cur.planFor(h).isConfirmed) {
                                send(s, code, h, RemoteCommandKind.CONFIRM, HeroTurnPlan(h))
                            }
                        }
                        if (s.view(code, tokens.getValue(HeroId.RHEN)).awaitingResultAck) {
                            send(s, code, HeroId.RHEN, RemoteCommandKind.ACK_RESULT)
                            send(s, code, HeroId.ILSA, RemoteCommandKind.ACK_RESULT)
                        }
                        turns++
                    }
                }
            }
        }
        val stored = store.loadAll().single()
        val diskBytes = Files.size(store.directory.resolve("$code.json"))
        assertTrue("receipts should stay bounded, was ${stored.receipts.size}", stored.receipts.size <= RoomService.PRIOR_RECEIPT_WINDOW + 20)
        // Mid-combat (with lastResolution kept for "Rever último turno"), disk size stays flat instead of growing linearly (~210 KB unbounded).
        assertTrue("mid-combat disk size $diskBytes B should stay bounded (< 80 KB)", diskBytes < 80 * 1024)
        val expectedView = s.view(code, tokens.getValue(lastDraftHero))
        // Restart server from disk and verify recent retry is idempotent and altered payload conflicts.
        s = service(store)
        assertEquals(expectedView, s.command(code, tokens.getValue(lastDraftHero), lastDraftCmd!!))
        expect("CONFLICT") {
            s.command(code, tokens.getValue(lastDraftHero), lastDraftCmd!!.copy(optionId = "tampered"))
        }
        // Leaving combat (ADVANCE) clears lastResolution, keeping the room file strictly under 60 KB even after 300+ drafts.
        val combatNow = store.loadAll().single().adventure.activeCombat!!
        store.save(store.loadAll().single().copy(adventure = store.loadAll().single().adventure.copy(
            activeCombat = combatNow.copy(phase = CombatPhase.VICTORY, enemies = combatNow.enemies.map { it.copy(hp = 0) }))))
        s = service(store)
        val advanceView = s.view(code, tokens.getValue(HeroId.RHEN))
        val advanceCmd = RemoteCommand(id(), advanceView.context, advanceView.revision, RemoteCommandKind.ADVANCE)
        s.command(code, tokens.getValue(HeroId.RHEN), advanceCmd)
        val diskAfterAdvance = Files.size(store.directory.resolve("$code.json"))
        assertTrue("disk size after leaving combat ($diskAfterAdvance B) must be < 60 KB", diskAfterAdvance < 60 * 1024)
        // Partner's duplicate ADVANCE tap from the same stage remains idempotent even after pruning.
        val partnerAdvance = RemoteCommand(id(), advanceView.context, advanceView.revision, RemoteCommandKind.ADVANCE)
        assertEquals(s.view(code, tokens.getValue(HeroId.ILSA)), s.command(code, tokens.getValue(HeroId.ILSA), partnerAdvance))
    }

    @Test fun historyCapsAt50LastResolutionClearsOnAdvanceAndRetryAndPlaybackIsCached() {
        val store = RoomStore(Files.createTempDirectory("remote-history-cap"))
        val s = service(store)
        val code = pair(s)
        combat(s, code)
        var resolvedTurns = 0
        while (resolvedTurns < 55) {
            val room = store.loadAll().single()
            val c = room.adventure.activeCombat!!
            when (c.phase) {
                CombatPhase.DEFEAT -> {
                    val beforeRetry = store.loadAll().single()
                    assertNotNull(beforeRetry.lastResolution)
                    send(s, code, HeroId.RHEN, RemoteCommandKind.RETRY)
                    assertNull(store.loadAll().single().lastResolution)
                }
                CombatPhase.VICTORY -> {
                    // Reset to defeat to keep accumulating turns in the same room up to 55
                    store.save(room.copy(adventure = room.adventure.copy(activeCombat = c.copy(phase = CombatPhase.DEFEAT,
                        rhen = c.rhen.copy(hp = 0), ilsa = c.ilsa.copy(hp = 0)))))
                    val reloaded = service(store)
                    reloaded.command(code, tokens.getValue(HeroId.RHEN),
                        RemoteCommand(id(), reloaded.view(code, tokens.getValue(HeroId.RHEN)).context,
                            reloaded.view(code, tokens.getValue(HeroId.RHEN)).revision, RemoteCommandKind.RETRY))
                    break
                }
                CombatPhase.AWAITING_EXCESS_DISCARD -> {
                    val h = c.pendingExcessDiscardHero!!
                    send(s, code, h, RemoteCommandKind.DISCARD, card = GameEngine.chooseBotExcessDiscardStack(c.hero(h).hand).primaryPhysicalId)
                }
                CombatPhase.PLANNING -> {
                    for (h in HeroId.entries) {
                        val cur = store.loadAll().single().adventure.activeCombat!!
                        if (!cur.hero(h).isFallen && !cur.planFor(h).isConfirmed) {
                            send(s, code, h, RemoteCommandKind.CONFIRM, HeroTurnPlan(h))
                        }
                    }
                    resolvedTurns++
                    // Verify playback caching across repeated polls for the same resolved turn
                    val buildsBefore = s.playbackBuildCount
                    val firstPoll = s.view(code, tokens.getValue(HeroId.RHEN))
                    assertNotNull(firstPoll.playback)
                    repeat(5) { assertEquals(firstPoll.playback, s.view(code, tokens.getValue(HeroId.RHEN)).playback) }
                    assertEquals("playback should build at most once per hero per turn", buildsBefore + 1, s.playbackBuildCount)
                    if (s.view(code, tokens.getValue(HeroId.RHEN)).awaitingResultAck) {
                        send(s, code, HeroId.RHEN, RemoteCommandKind.ACK_RESULT)
                        send(s, code, HeroId.ILSA, RemoteCommandKind.ACK_RESULT)
                    }
                    val currentHistory = store.loadAll().single().history
                    assertTrue("history exceeded 50: ${currentHistory.size}", currentHistory.size <= RoomService.MAX_HISTORY)
                }
            }
        }
        assertTrue("resolved enough turns: $resolvedTurns", resolvedTurns >= 55)
        assertEquals(RoomService.MAX_HISTORY, store.loadAll().single().history.size)

        // Verify ADVANCE clears lastResolution to null as well.
        val roomNow = store.loadAll().single()
        val combatNow = roomNow.adventure.activeCombat!!
        assertNotNull(roomNow.lastResolution)
        store.save(roomNow.copy(adventure = roomNow.adventure.copy(
            activeCombat = combatNow.copy(phase = CombatPhase.VICTORY, enemies = combatNow.enemies.map { it.copy(hp = 0) }))))
        val reloaded = service(store)
        send(reloaded, code, HeroId.RHEN, RemoteCommandKind.ADVANCE)
        assertNull(store.loadAll().single().lastResolution)
    }
}
