package br.com.ressonancia.prototype.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.prototype.remote.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.UUID

/** Real HTTP backend + the same arena, hand and playback used offline. */
class RemoteRoomInteractionTest {
    @get:Rule val compose = createComposeRule()
    private val url = InstrumentationRegistry.getArguments().getString("remoteServerUrl") ?: "http://10.0.2.2:18080"
    private val alias = InstrumentationRegistry.getArguments().getString("remoteServerAlias") ?: url
    private fun id() = UUID.randomUUID().toString()
    private fun token() = id().replace("-", "") + id().replace("-", "")
    private fun folder() = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "remote-ui-${id()}").apply { mkdirs() }
    private fun main(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
    private fun settled(vm: RemoteViewModel, condition: () -> Boolean) {
        compose.waitUntil(25000) { !vm.state.value.busy && condition() }
    }
    private fun issue(client: RemoteHttpClient, code: String, kind: RemoteCommandKind, plan: HeroTurnPlan? = null, option: String? = null): RemoteRoomView {
        val view = client.view(code)
        return client.command(code, RemoteCommand(id(), view.context, view.revision, kind, plan, option, resultId = view.result?.resultId))
    }
    private fun prefs(): RessonanciaViewModel = RessonanciaViewModel(SaveRepository(folder()))
    private fun pair(hero: HeroId = HeroId.RHEN): Triple<RemoteSession, RemoteHttpClient, RemoteHttpClient> {
        val registration = RoomRegistration(id(), hero)
        val ownToken = token()
        val own = RemoteHttpClient(url, ownToken)
        val room = own.create(registration)
        val other = RemoteHttpClient(url, token())
        other.join(room.code, RoomRegistration(id()))
        issue(own, room.code, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        issue(other, room.code, RemoteCommandKind.VOTE, option = "opt_rota_vila")
        return Triple(RemoteSession(url, ownToken, registration, room.code, true), own, other)
    }

    @Test fun realArenaPlansCardByTouchAndPlaysConfirmedDamageAcrossTwoClients() {
        val repo = RemoteSessionRepository(folder())
        lateinit var vm: RemoteViewModel
        lateinit var settings: RessonanciaViewModel
        main { vm = RemoteViewModel(repo); settings = prefs() }
        compose.setContent { RessonanciaTheme { RemoteRoomScreen(vm, settings, {}) } }
        compose.onNodeWithTag("remote-server").performScrollTo().performTextReplacement(url)
        compose.onNodeWithTag("remote-create").performScrollTo().performClick()
        settled(vm) { vm.state.value.room != null }
        val code = vm.state.value.room!!.code
        // The lobby creates a journey room (protocol 3); the partner joins it as Ilsa.
        assertTrue(vm.state.value.room!!.journey != null)
        val other = RemoteHttpClient(url, token())
        other.join(code, RoomRegistration.journey(id(), HeroId.ILSA))
        main { vm.reconnect() }
        settled(vm) { vm.state.value.room?.partnerJoined == true }
        val option = br.com.ressonancia.core.content.JourneyCatalogue.world1.act(0).options.first().optionId
        compose.onNodeWithTag("journey-scene").assertExists()
        compose.onNodeWithTag("scene-option:$option").performScrollTo().performClick()
        compose.onNodeWithTag("journey-confirm:$option").performClick()
        settled(vm) { vm.state.value.room?.ownVote != null }
        assertTrue(other.view(code).partnerVoted)
        assertNull(other.view(code).ownVote)
        issue(other, code, RemoteCommandKind.VOTE, option = option)
        main { vm.reconnect() }
        // Deck step: each seat confirms its own deck (this phone through the deck screen, the partner by command).
        settled(vm) { vm.state.value.room?.journey?.phase == JourneyPhase.DECK }
        compose.onNodeWithTag("deck-confirm").performClick()
        settled(vm) { vm.state.value.room?.journey?.deckConfirmed?.contains(HeroId.RHEN) == true }
        compose.onNodeWithTag("remote-journey-wait").assertExists()
        val partnerView = other.view(code)
        other.command(code, RemoteCommand(id(), partnerView.context, partnerView.revision, RemoteCommandKind.DECK,
            deck = br.com.ressonancia.core.content.CollectionCatalogue.baseAbilities(HeroId.ILSA), owned = emptyList()))
        main { vm.reconnect() }
        settled(vm) { vm.state.value.room?.combat != null }
        val before = vm.state.value.room!!.combat!!
        val attack = before.ownHero.hand.first { it.cardType == CardType.ATTACK || it.cardType == CardType.BRIDGE }
        val enemy = before.enemies.first()
        compose.onNodeWithTag("combat-hand").assertExists()
        compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").assertExists()
        compose.onNodeWithTag("hand-card:${attack.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithTag("enemy-sprite:${enemy.instanceId}").performClick()
        settled(vm) { vm.state.value.room?.combat?.ownPlan?.paidActions?.firstOrNull()?.verb == ActionVerb.PLAY }
        assertEquals(attack.primaryPhysicalId, vm.state.value.room!!.combat!!.ownPlan.paidActions.first().originPhysicalCardId)
        capture("real-arena-rhen-attack-planned")
        compose.onNodeWithTag("combat-confirm").performClick()
        settled(vm) { vm.state.value.room?.combat?.ownPlan?.isConfirmed == true }
        val otherView = other.view(code).combat!!
        val otherCard = otherView.ownHero.hand.first { it.cardType in listOf(CardType.CONTROL, CardType.BRIDGE, CardType.GUARD) }
        val target = if (otherCard.cardType == CardType.GUARD) ActionTarget.HeroTarget(HeroId.RHEN) else ActionTarget.EnemyTarget(enemy.instanceId)
        issue(other, code, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.ILSA, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, otherCard.primaryPhysicalId, target), PlannedAction.pass(), PlannedAction.pass())))
        val result = try {
            compose.mainClock.autoAdvance = false
            main { vm.reconnect() }
            compose.waitUntil(25000) {
                compose.mainClock.advanceTimeByFrame()
                !vm.state.value.busy && vm.state.value.room?.playback != null && vm.state.value.room?.awaitingResultAck == true
            }
            val turnPlayback = vm.state.value.room!!.playback!!
            assertTrue(turnPlayback.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().sumOf { it.hpLost } > 0)
            assertEquals(1, vm.state.value.room!!.history.size)
            compose.mainClock.advanceTimeBy(200)
            compose.onNodeWithTag("battle-playback").assertExists()
            capture("real-confirmed-playback")
            if (compose.onAllNodesWithText("Pular animação").fetchSemanticsNodes().isNotEmpty()) {
                compose.onNodeWithText("Pular animação").performClick()
                compose.mainClock.advanceTimeByFrame()
            }
            turnPlayback
        } finally {
            compose.mainClock.autoAdvance = true
        }
        settled(vm) { (vm.state.value.session?.playbackStepIndex ?: 0) >= result.steps.size }
        val manualBtn = hasText("Próximo turno") or hasText("Vitória · Continuar") or hasText("Escolher descarte")
        if (compose.onAllNodes(manualBtn).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNode(manualBtn).performClick()
        }
        settled(vm) { vm.state.value.room?.ownResultAck == true }
        issue(other, code, RemoteCommandKind.ACK_RESULT)
        main { vm.reconnect() }
        settled(vm) { vm.state.value.room?.awaitingResultAck == false }
        assertEquals(2, vm.state.value.room!!.combat!!.turnNumber)
        lateinit var restored: RemoteViewModel
        main { restored = RemoteViewModel(repo); restored.reconnect() }
        settled(restored) { restored.state.value.room != null }
        assertEquals(repo.load()!!.token, restored.state.value.session!!.token)
        assertEquals(result.resultId, restored.state.value.room!!.history.single().resultId)
    }

    @Test fun editAddressRecoversPendingCreationWithoutRemovingCredential() {
        val repo = RemoteSessionRepository(folder())
        val initial = RemoteSession("http://127.0.0.1:1", token(), RoomRegistration(id(), protocolVersion = 1))
        repo.save(initial)
        lateinit var vm: RemoteViewModel
        lateinit var settings: RessonanciaViewModel
        main { vm = RemoteViewModel(repo); settings = prefs(); vm.reconnect() }
        settled(vm) { vm.state.value.connectionIssue != null }
        compose.setContent { RessonanciaTheme { RemoteRoomScreen(vm, settings, {}) } }
        compose.onNodeWithTag("remote-connection").performScrollTo().performClick()
        compose.onNodeWithTag("remote-edit-server").performTextReplacement(url)
        compose.onNodeWithTag("remote-save-server").performScrollTo().performClick()
        settled(vm) { vm.state.value.room != null && !vm.state.value.editingServer }
        val recovered = repo.load()!!
        assertEquals(initial.token, recovered.token)
        assertEquals(initial.registration.copy(protocolVersion = RemoteProtocol.CLASSIC_VERSION), recovered.registration)
        assertEquals(url, recovered.baseUrl)
        assertTrue(recovered.registered)
        compose.onNodeWithTag("remote-room").assertExists()
        capture("address-recovered-room-code")
    }

    @Test fun occupiedRoomAddressChangeAuthenticatesSeatAndReplaysPendingDraftOnce() {
        val (created, own, _) = pair()
        val view = own.view(created.code!!)
        val draft = view.combat!!.ownPlan.copy(pings = listOf(PingType.ATTACK))
        val pending = RemoteCommand(id(), view.context, view.revision, RemoteCommandKind.DRAFT, draft)
        val initial = created.copy(baseUrl = "http://127.0.0.1:1", pendingCommand = pending, draft = draft,
            draftContext = view.context, playbackResultId = "previous-result", playbackStepIndex = 4, readResultId = "read-result")
        val repo = RemoteSessionRepository(folder()).also { it.save(initial) }
        lateinit var vm: RemoteViewModel
        main { vm = RemoteViewModel(repo); vm.reconnect() }
        settled(vm) { vm.state.value.connectionIssue != null }
        main { vm.editServer(true); vm.changeServer(alias) }
        settled(vm) { vm.state.value.connected && !vm.state.value.editingServer }
        val changed = repo.load()!!
        assertEquals(initial.token, changed.token); assertEquals(initial.code, changed.code)
        assertEquals(initial.registration, changed.registration)
        assertEquals(initial.playbackResultId, changed.playbackResultId)
        assertEquals(4, changed.playbackStepIndex); assertEquals(initial.readResultId, changed.readResultId)
        assertEquals(alias, changed.baseUrl); assertNull(changed.pendingCommand)
        assertEquals(listOf(PingType.ATTACK), vm.state.value.room!!.combat!!.ownPlan.pings)
        assertEquals(vm.state.value.room, RemoteHttpClient(alias, changed.token).command(changed.code!!, pending))
        main { vm.editServer(true); vm.changeServer("http://127.0.0.1:1") }
        settled(vm) { vm.state.value.connected && vm.state.value.message != null }
        assertEquals(alias, repo.load()!!.baseUrl)
        assertEquals(initial.token, repo.load()!!.token)
        assertTrue(vm.state.value.editingServer)
    }

    @Test fun lostConfirmationResponseRestoresOneAnimatedResultAndOneTurn() {
        val (initial, own, other) = pair(HeroId.ILSA)
        val code = initial.code!!
        issue(other, code, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.RHEN))
        val before = own.view(code)
        val command = RemoteCommand(id(), before.context, before.revision, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.ILSA))
        val repo = RemoteSessionRepository(folder()).also { it.save(initial.copy(pendingCommand = command)) }
        val committed = own.command(code, command)
        lateinit var vm: RemoteViewModel
        main { vm = RemoteViewModel(repo); vm.reconnect() }
        settled(vm) { vm.state.value.room != null }
        assertEquals(committed, vm.state.value.room)
        assertNotNull(vm.state.value.room!!.playback)
        assertEquals(1, vm.state.value.room!!.history.size)
        assertNull(repo.load()!!.pendingCommand)
        val wire = RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), other.view(code))
        assertFalse(wire.contains("PRISAO_CRISTAL")); assertFalse(wire.contains("initialSeed"))
    }

    @Test fun passingEmptyPlanRequiresAnExplicitDecisionInRealArena() {
        val (session, own, _) = pair()
        val repo = RemoteSessionRepository(folder()).also { it.save(session) }
        lateinit var vm: RemoteViewModel
        lateinit var settings: RessonanciaViewModel
        main { vm = RemoteViewModel(repo); settings = prefs(); vm.reconnect() }
        settled(vm) { vm.state.value.room != null }
        compose.setContent { RessonanciaTheme { RemoteRoomScreen(vm, settings, {}) } }
        compose.onNodeWithTag("combat-confirm").performClick()
        compose.onNodeWithText("Passar sem jogar?").assertExists()
        assertFalse(own.view(session.code!!).combat!!.ownPlan.isConfirmed)
        compose.onNodeWithText("Voltar às cartas").performClick()
        assertFalse(own.view(session.code!!).combat!!.ownPlan.isConfirmed)
        compose.onNodeWithTag("combat-confirm").performClick()
        compose.onNodeWithText("Passar este turno").performClick()
        settled(vm) { vm.state.value.room?.combat?.ownPlan?.isConfirmed == true }
    }

    @Test fun ilsaUsesRealHandAndTargetAndHerPlayedEffectEntersAnimation() {
        val (session, own, other) = pair(HeroId.ILSA)
        val repo = RemoteSessionRepository(folder()).also { it.save(session) }
        lateinit var vm: RemoteViewModel
        lateinit var settings: RessonanciaViewModel
        main { vm = RemoteViewModel(repo); settings = prefs(); vm.reconnect() }
        settled(vm) { vm.state.value.room != null }
        compose.setContent { RessonanciaTheme { RemoteRoomScreen(vm, settings, {}) } }
        compose.onNodeWithTag("remote-connection").performClick()
        compose.onNodeWithTag("remote-edit-server").assertExists()
        capture("server-editor-inside-gameplay")
        compose.onNodeWithText("Voltar ao jogo").performClick()
        val before = vm.state.value.room!!.combat!!
        val card = before.ownHero.hand.first { it.cardType != CardType.INSPIRATION }
        compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
        if (card.cardType == CardType.GUARD) compose.onNodeWithTag("battle-hero:RHEN").performClick()
        else compose.onNodeWithTag("enemy-sprite:${before.enemies.first().instanceId}").performClick()
        settled(vm) { vm.state.value.room?.combat?.ownPlan?.paidActions?.firstOrNull()?.verb == ActionVerb.PLAY }
        capture("real-arena-ilsa-card-planned")
        compose.onNodeWithTag("combat-confirm").performClick()
        settled(vm) { vm.state.value.room?.combat?.ownPlan?.isConfirmed == true }
        val rhen = other.view(session.code!!).combat!!
        val attack = rhen.ownHero.hand.first { it.cardType == CardType.ATTACK || it.cardType == CardType.BRIDGE }
        issue(other, session.code!!, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, attack.primaryPhysicalId, ActionTarget.EnemyTarget(rhen.enemies.first().instanceId)),
            PlannedAction.pass(), PlannedAction.pass())))
        try {
            compose.mainClock.autoAdvance = false
            main { vm.reconnect() }
            compose.waitUntil(25000) {
                compose.mainClock.advanceTimeByFrame()
                !vm.state.value.busy && vm.state.value.room?.playback != null
            }
            val playback = vm.state.value.room!!.playback!!
            assertTrue(playback.events.filterIsInstance<CombatDomainEvent.ActionExecuted>().any {
                it.heroId == HeroId.ILSA && it.verb == ActionVerb.PLAY && it.abilityId == card.abilityId })
            compose.mainClock.advanceTimeBy(200)
            compose.onNodeWithTag("battle-playback").assertExists()
        } finally {
            compose.mainClock.autoAdvance = true
        }
        assertEquals(session.token, repo.load()!!.token)
        assertFalse(own.view(session.code!!).history.isEmpty())
    }

    @Test fun crossedResultAcknowledgementsRebaseAndReleaseTheNextTurnOnce() {
        val (initial, own, other) = pair(HeroId.ILSA)
        val code = initial.code!!
        issue(other, code, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.RHEN))
        val result = issue(own, code, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.ILSA))
        val ack = RemoteCommand(id(), result.context, result.revision, RemoteCommandKind.ACK_RESULT, resultId = result.result!!.resultId)
        val repo = RemoteSessionRepository(folder()).also { it.save(initial.copy(pendingCommand = ack,
            readResultId = ack.resultId, playbackResultId = ack.resultId, playbackStepIndex = 3)) }
        issue(other, code, RemoteCommandKind.ACK_RESULT) // Own ACK now has the older revision.
        lateinit var vm: RemoteViewModel
        main { vm = RemoteViewModel(repo); vm.reconnect() }
        settled(vm) { vm.state.value.room?.awaitingResultAck == false }
        val resumed = vm.state.value.room!!
        assertTrue(resumed.ownResultAck)
        assertEquals(2, resumed.combat!!.turnNumber)
        assertEquals(1, resumed.history.size)
        assertEquals(ack.resultId, resumed.history.single().resultId)
        assertNull(repo.load()!!.pendingCommand)
        assertEquals(initial.token, repo.load()!!.token)
        assertEquals(3, repo.load()!!.playbackStepIndex)
    }

    @Test fun legacyReadMarkerWithoutPendingAckAutomaticallyRecoversWithoutReplaying() {
        val (initial, own, other) = pair(HeroId.ILSA)
        val code = initial.code!!
        issue(other, code, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.RHEN))
        val result = issue(own, code, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.ILSA))
        issue(other, code, RemoteCommandKind.ACK_RESULT)
        val repo = RemoteSessionRepository(folder()).also { it.save(initial.copy(readResultId = result.result!!.resultId)) }
        lateinit var vm: RemoteViewModel
        lateinit var settings: RessonanciaViewModel
        main { vm = RemoteViewModel(repo); settings = prefs() }
        compose.setContent { RessonanciaTheme { RemoteRoomScreen(vm, settings, {}) } }
        settled(vm) { vm.state.value.room?.awaitingResultAck == false }
        compose.onNodeWithTag("battle-playback").assertDoesNotExist()
        compose.onNodeWithTag("combat-hand").assertExists()
        assertEquals(2, own.view(code).combat!!.turnNumber)
        assertEquals(1, own.view(code).history.size)
        capture("legacy-read-recovered-next-turn")
    }

    @Test fun crossedPlanConfirmationsResolveOnceWithoutAskingToConfirmAgain() {
        val (initial, own, other) = pair()
        val before = own.view(initial.code!!)
        val confirmation = RemoteCommand(id(), before.context, before.revision, RemoteCommandKind.CONFIRM, before.combat!!.ownPlan)
        val repo = RemoteSessionRepository(folder()).also { it.save(initial.copy(pendingCommand = confirmation)) }
        issue(other, initial.code!!, RemoteCommandKind.CONFIRM, HeroTurnPlan(HeroId.ILSA))
        lateinit var vm: RemoteViewModel
        main { vm = RemoteViewModel(repo); vm.reconnect() }
        settled(vm) { vm.state.value.room?.awaitingResultAck == true }
        assertNull(vm.state.value.message)
        assertEquals(1, vm.state.value.room!!.history.size)
        assertNull(repo.load()!!.pendingCommand)
        assertEquals(2, vm.state.value.room!!.combat!!.turnNumber)
        assertTrue(vm.state.value.room!!.playback!!.events.none { it is CombatDomainEvent.ActionFailed })
    }

    @Test fun lostReplyKeepsArenaAndRequestAndAutomaticallyRecoversWhenServerReturns() {
        val (initial, own, _) = pair()
        RoomRelay(own, initial.code!!).use { relay ->
            val repo = RemoteSessionRepository(folder()).also { it.save(initial.copy(baseUrl = relay.baseUrl)) }
            lateinit var vm: RemoteViewModel
            lateinit var settings: RessonanciaViewModel
            main { vm = RemoteViewModel(repo); settings = prefs(); vm.reconnect() }
            settled(vm) { vm.state.value.connected }
            compose.setContent { RessonanciaTheme { RemoteRoomScreen(vm, settings, {}) } }
            val draft = vm.state.value.room!!.combat!!.ownPlan.copy(pings = listOf(PingType.DEFEND))
            relay.loseNextCommandReply = true
            main { vm.submitDraft(draft) }
            settled(vm) { !vm.state.value.connected && vm.state.value.connectionIssue != null }
            val pending = repo.load()!!.pendingCommand!!
            assertEquals(listOf(PingType.DEFEND), own.view(initial.code!!).combat!!.ownPlan.pings)
            compose.onNodeWithTag("combat-hand").assertExists()
            compose.onNodeWithTag("remote-status").assertIsDisplayed()
            compose.onNode(hasText("Reconectando") and hasAnyAncestor(hasTestTag("remote-status"))).assertExists()
            compose.onNodeWithTag("combat-confirm").assertIsNotEnabled()
            capture("connection-lost-arena-preserved")
            val card = vm.state.value.room!!.combat!!.ownHero.hand.first()
            compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
            compose.onNodeWithContentDescription("Ler carta e opções").performClick()
            compose.onNodeWithText("Escolher para este turno").assertDoesNotExist()
            compose.onNodeWithContentDescription("Fechar").performClick()
            compose.onNodeWithContentDescription("Cancelar seleção").performClick()
            assertEquals(initial.token, repo.load()!!.token)
            assertEquals(pending, repo.load()!!.pendingCommand)
            relay.offline = false // No click: the screen's foreground refresh must recover it.
            settled(vm) { vm.state.value.connected && vm.state.value.session?.pendingCommand == null }
            compose.onNodeWithTag("remote-status").assertDoesNotExist()
            compose.onNodeWithTag("combat-confirm").assertIsEnabled()
            assertEquals(draft, vm.state.value.room!!.combat!!.ownPlan)
            assertEquals(vm.state.value.room, own.command(initial.code!!, pending))
            capture("connection-restored-same-plan")
        }
    }

    /** Test-only relay can lose a committed response; the authoritative server stays isolated. */
    private class RoomRelay(private val client: RemoteHttpClient, private val code: String) : AutoCloseable {
        private val socket = java.net.ServerSocket(0, 10, java.net.InetAddress.getByName("127.0.0.1"))
        val baseUrl = "http://127.0.0.1:${socket.localPort}"
        @Volatile var offline = false
        @Volatile var loseNextCommandReply = false
        private val worker = kotlin.concurrent.thread(isDaemon = true, name = "room-test-relay") {
            while (!socket.isClosed) {
                val connection = try { socket.accept() } catch (_: java.io.IOException) { break }
                connection.use { s ->
                    s.soTimeout = 5000
                    val reader = s.getInputStream().bufferedReader(Charsets.UTF_8)
                    val request = reader.readLine() ?: return@use
                    var length = 0
                    while (true) {
                        val line = reader.readLine() ?: return@use
                        if (line.isEmpty()) break
                        if (line.startsWith("Content-Length:", true)) length = line.substringAfter(':').trim().toInt()
                    }
                    val body = CharArray(length)
                    var read = 0
                    while (read < length) { val n = reader.read(body, read, length - read); if (n < 0) break; read += n }
                    val command = if (request.startsWith("POST")) RemoteProtocol.json.decodeFromString<RemoteCommand>(String(body)) else null
                    var status = if (offline) 503 else 200
                    val response = if (offline) "{\"code\":\"UNAVAILABLE\",\"message\":\"test interruption\"}" else try {
                        val view = if (command != null) client.command(code, command) else client.view(code)
                        if (command != null && loseNextCommandReply) { loseNextCommandReply = false; offline = true; return@use }
                        RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), view)
                    } catch (e: RemoteHttpException) {
                        status = e.status
                        RemoteProtocol.json.encodeToString(RemoteError.serializer(), e.error)
                    }
                    val bytes = response.toByteArray(Charsets.UTF_8)
                    s.getOutputStream().write(("HTTP/1.1 $status Response\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
                    s.getOutputStream().write(bytes)
                }
            }
        }
        override fun close() { socket.close(); worker.join(1000) }
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        // UiAutomation may otherwise read the compositor's preceding frame after a re-layout.
        android.os.SystemClock.sleep(250)
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(ctx.getExternalFilesDir(null), "remote-gameplay-evidence").apply { mkdirs() }
        // Include dialog windows too; a Compose root capture may select the arena behind them.
        val image = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        try { File(folder, "$name.png").outputStream().use { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { image.recycle() }
    }
}
