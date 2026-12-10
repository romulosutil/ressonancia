package br.com.ressonancia.server

import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.HeroTurnPlan
import br.com.ressonancia.core.model.PingType
import br.com.ressonancia.core.remote.RemoteCommand
import br.com.ressonancia.core.remote.RemoteCommandKind
import br.com.ressonancia.core.remote.RemoteRoomView
import br.com.ressonancia.core.remote.RoomRegistration
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.nio.file.Files
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class RoomServiceConcurrencyTest {
    private val tokens = mapOf(HeroId.RHEN to "a".repeat(64), HeroId.ILSA to "b".repeat(64))
    private fun id() = UUID.randomUUID().toString()
    private fun registration(hero: HeroId = HeroId.RHEN, requestId: String = id()) = RoomRegistration(requestId, hero)
    private fun service(store: RoomStore) = RoomService(store,
        object : SecureRandom() { override fun nextLong(): Long = 20261019L })

    private fun setupCombatRoom(s: RoomService): String {
        val code = s.create(tokens.getValue(HeroId.RHEN), registration()).code
        s.join(code, tokens.getValue(HeroId.ILSA), registration(HeroId.ILSA))
        for (hero in HeroId.entries) {
            val view = s.view(code, tokens.getValue(hero))
            s.command(code, tokens.getValue(hero), RemoteCommand(id(), view.context, view.revision,
                RemoteCommandKind.VOTE, optionId = "opt_rota_vila"))
        }
        return code
    }

    @Test
    fun blockedSaveInRoomBDoesNotBlockViewOrCommandInRoomAOrViewInRoomB() {
        val roomBSaveEntered = CountDownLatch(1)
        val releaseRoomBSave = CountDownLatch(1)
        val blockedRoomCode = AtomicReference<String?>(null)
        val store = object : RoomStore(Files.createTempDirectory("remote-cross-room")) {
            override fun save(room: StoredRoom) {
                if (room.code == blockedRoomCode.get()) {
                    roomBSaveEntered.countDown()
                    assertTrue("Timed out waiting to release Room B save", releaseRoomBSave.await(10, TimeUnit.SECONDS))
                }
                super.save(room)
            }
        }
        val s = service(store)
        val roomA = setupCombatRoom(s)
        val roomB = setupCombatRoom(s)

        val viewABefore = s.view(roomA, tokens.getValue(HeroId.RHEN))
        val viewBBefore = s.view(roomB, tokens.getValue(HeroId.RHEN))
        blockedRoomCode.set(roomB)

        val pool = Executors.newFixedThreadPool(2)
        try {
            val roomBCommand = pool.submit<RemoteRoomView> {
                s.command(roomB, tokens.getValue(HeroId.RHEN), RemoteCommand(
                    id(), viewBBefore.context, viewBBefore.revision, RemoteCommandKind.DRAFT,
                    plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.entries.first()))
                ))
            }
            assertTrue("Room B did not enter store.save", roomBSaveEntered.await(5, TimeUnit.SECONDS))

            // While Room B is blocked inside RoomStore.save:
            // 1. Room A view() completes immediately without blocking.
            val viewAWhileBlocked = pool.submit<RemoteRoomView> {
                s.view(roomA, tokens.getValue(HeroId.RHEN))
            }.get(2, TimeUnit.SECONDS)
            assertEquals(viewABefore.revision, viewAWhileBlocked.revision)

            // 2. Room A command() (including its own store.save) completes immediately without blocking.
            val cmdAWhileBlocked = pool.submit<RemoteRoomView> {
                s.command(roomA, tokens.getValue(HeroId.RHEN), RemoteCommand(
                    id(), viewABefore.context, viewABefore.revision, RemoteCommandKind.DRAFT,
                    plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.entries.first()))
                ))
            }.get(2, TimeUnit.SECONDS)
            assertEquals(viewABefore.revision + 1, cmdAWhileBlocked.revision)

            // 3. Room B view() ALSO completes lock-free and returns the pre-commit snapshot.
            val viewBWhileBlocked = pool.submit<RemoteRoomView> {
                s.view(roomB, tokens.getValue(HeroId.RHEN))
            }.get(2, TimeUnit.SECONDS)
            assertEquals(viewBBefore.revision, viewBWhileBlocked.revision)

            // Release Room B's save and verify the committed state becomes visible.
            releaseRoomBSave.countDown()
            val roomBAfter = roomBCommand.get(5, TimeUnit.SECONDS)
            assertEquals(viewBBefore.revision + 1, roomBAfter.revision)
            assertEquals(roomBAfter.revision, s.view(roomB, tokens.getValue(HeroId.RHEN)).revision)
        } finally {
            releaseRoomBSave.countDown()
            pool.shutdownNow()
        }
    }

    @Test
    fun commandsInDistinctRoomsRunStoreSaveInParallel() {
        val barrier = CyclicBarrier(2)
        val armed = AtomicBoolean(false)
        val store = object : RoomStore(Files.createTempDirectory("remote-parallel-save")) {
            override fun save(room: StoredRoom) {
                if (armed.get()) {
                    // Both rooms must reach save() simultaneously; any global lock would time out here.
                    barrier.await(5, TimeUnit.SECONDS)
                }
                super.save(room)
            }
        }
        val s = service(store)
        val roomA = setupCombatRoom(s)
        val roomB = setupCombatRoom(s)
        val viewA = s.view(roomA, tokens.getValue(HeroId.RHEN))
        val viewB = s.view(roomB, tokens.getValue(HeroId.RHEN))
        armed.set(true)

        val pool = Executors.newFixedThreadPool(2)
        try {
            val fA = pool.submit<RemoteRoomView> {
                s.command(roomA, tokens.getValue(HeroId.RHEN), RemoteCommand(
                    id(), viewA.context, viewA.revision, RemoteCommandKind.DRAFT,
                    plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.entries.first()))
                ))
            }
            val fB = pool.submit<RemoteRoomView> {
                s.command(roomB, tokens.getValue(HeroId.RHEN), RemoteCommand(
                    id(), viewB.context, viewB.revision, RemoteCommandKind.DRAFT,
                    plan = HeroTurnPlan(HeroId.RHEN, pings = listOf(PingType.entries.first()))
                ))
            }
            assertEquals(viewA.revision + 1, fA.get(10, TimeUnit.SECONDS).revision)
            assertEquals(viewB.revision + 1, fB.get(10, TimeUnit.SECONDS).revision)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun concurrentCreatesEnforceCapacityUniqueCodesIdempotencyAndRollback() {
        // 1. Concurrent creates never exceed MAX_ROOMS and never duplicate codes.
        val s1 = service(RoomStore(Files.createTempDirectory("remote-cap-concurrent")))
        val pool = Executors.newFixedThreadPool(8)
        try {
            val totalAttempts = RoomService.MAX_ROOMS + 20
            val startGate = CountDownLatch(1)
            val futures = (0 until totalAttempts).map { i ->
                pool.submit<Result<String>> {
                    startGate.await(5, TimeUnit.SECONDS)
                    runCatching { s1.create("%064x".format(i), registration()).code }
                }
            }
            startGate.countDown()
            val results = futures.map { it.get(30, TimeUnit.SECONDS) }
            val createdCodes = results.mapNotNull { it.getOrNull() }
            val failures = results.mapNotNull { it.exceptionOrNull() }
            assertEquals(RoomService.MAX_ROOMS, createdCodes.size)
            assertEquals(RoomService.MAX_ROOMS, createdCodes.distinct().size)
            assertEquals(20, failures.size)
            assertTrue(failures.all { it is RoomException && it.code == "CAPACITY" && it.status == 409 })

            // 2. Concurrent duplicate creationId while first save is in-flight resolves to the same room.
            val saveEntered = CountDownLatch(1)
            val releaseSave = CountDownLatch(1)
            val failNext = AtomicBoolean(false)
            val blockNext = AtomicBoolean(true)
            val store2 = object : RoomStore(Files.createTempDirectory("remote-create-idempotent")) {
                override fun save(room: StoredRoom) {
                    if (blockNext.compareAndSet(true, false)) {
                        saveEntered.countDown()
                        assertTrue(releaseSave.await(10, TimeUnit.SECONDS))
                    }
                    if (failNext.get()) throw IOException("simulated disk failure")
                    super.save(room)
                }
            }
            val s2 = service(store2)
            val ownerToken = tokens.getValue(HeroId.RHEN)
            val sharedReg = registration(HeroId.RHEN, requestId = id())
            val firstCreate = pool.submit<RemoteRoomView> { s2.create(ownerToken, sharedReg) }
            assertTrue(saveEntered.await(5, TimeUnit.SECONDS))
            val duplicateCreate = pool.submit<RemoteRoomView> { s2.create(ownerToken, sharedReg) }
            releaseSave.countDown()
            val v1 = firstCreate.get(5, TimeUnit.SECONDS)
            val v2 = duplicateCreate.get(5, TimeUnit.SECONDS)
            assertEquals(v1.code, v2.code)
            assertEquals(1, store2.loadAll().size)

            // 3. Failed save rolls back reservation so retry with same creationId succeeds and capacity is not leaked.
            failNext.set(true)
            val retryReg = registration(HeroId.ILSA, requestId = id())
            val retryToken = tokens.getValue(HeroId.ILSA)
            try {
                s2.create(retryToken, retryReg)
                fail("Expected IOException")
            } catch (_: IOException) { }
            failNext.set(false)
            val recovered = s2.create(retryToken, retryReg)
            assertEquals(HeroId.ILSA, recovered.hero)
            assertEquals(2, store2.loadAll().size)
        } finally {
            pool.shutdownNow()
        }
    }
}
