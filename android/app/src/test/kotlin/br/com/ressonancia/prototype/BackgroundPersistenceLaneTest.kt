package br.com.ressonancia.prototype

import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.BackgroundPersistenceLane
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.DirectPersistenceLane
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.ui.AppScreen
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class BackgroundPersistenceLaneTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    /** Captures callbacks posted to the main thread so tests can pump them deterministically on the test thread. */
    private class ManualMainExecutor : Executor {
        private val queue = ConcurrentLinkedQueue<Runnable>()

        override fun execute(command: Runnable) {
            queue.add(command)
        }

        fun drainAll() {
            while (true) {
                val next = queue.poll() ?: return
                next.run()
            }
        }
    }

    private open class CountingSaveRepository(
        dir: File,
        private val onBeforeWrite: ((SaveSnapshot) -> Unit)? = null
    ) : SaveRepository(dir) {
        val saveThreads = CopyOnWriteArrayList<String>()
        val saveThreadIds = CopyOnWriteArrayList<Long>()
        val saveCommitIds = CopyOnWriteArrayList<String>()
        val fsyncCount = AtomicInteger(0)

        override fun saveAtomic(snapshot: SaveSnapshot): Result<Unit> {
            saveThreads += Thread.currentThread().name
            saveThreadIds += Thread.currentThread().id
            saveCommitIds += snapshot.lastCommitId
            onBeforeWrite?.invoke(snapshot)
            return super.saveAtomic(snapshot)
        }

        override fun syncFileDescriptor(fos: FileOutputStream) {
            fsyncCount.incrementAndGet()
            super.syncFileDescriptor(fos)
        }
    }

    private class ThreadCheckingCollectionRepository(dir: File) : CollectionRepository(dir) {
        val saveThreadIds = CopyOnWriteArrayList<Long>()

        override fun saveAtomic(profile: CollectionProfile): Result<Unit> {
            saveThreadIds += Thread.currentThread().id
            return super.saveAtomic(profile)
        }
    }

    private fun awaitBackgroundCommit(lane: BackgroundPersistenceLane, mainExecutor: ManualMainExecutor) {
        lane.flushPending()
        mainExecutor.drainAll()
    }

    private fun loadGoldenFixture(): Triple<AdventureState, TurnResolutionResult, PlaytestReport> {
        val raw = javaClass.getResourceAsStream("/t2duo/save-023-seed412-ressonancia-pendente.json")!!
            .reader(Charsets.UTF_8).use { it.readText() }
        val json = Json { ignoreUnknownKeys = true }
        val obj: JsonObject = json.parseToJsonElement(raw).jsonObject
        val adv = json.decodeFromJsonElement(AdventureState.serializer(), obj.getValue("adventure"))
        val res = json.decodeFromJsonElement(TurnResolutionResult.serializer(), obj.getValue("pendingAnimationResult"))
        val rep = json.decodeFromJsonElement(PlaytestReport.serializer(), obj.getValue("playtestReport"))
        return Triple(adv, res, rep)
    }

    @Test
    fun `no saveAtomic or collection saveAtomic runs on main thread during combat and journey flow`() {
        val dir = tempFolder.newFolder("bg_no_main_io")
        val mainThreadId = Thread.currentThread().id
        val mainExecutor = ManualMainExecutor()
        val lane = BackgroundPersistenceLane(mainExecutor = mainExecutor, threadName = "test-bg-io")
        val saveRepo = CountingSaveRepository(dir)
        val collectionRepo = ThreadCheckingCollectionRepository(dir)
        val vm = RessonanciaViewModel(
            saveRepository = saveRepo,
            collectionRepository = collectionRepo,
            persistenceLane = lane
        )

        try {
            // 1. Start a local journey
            vm.startNewJourney(GameMode.SOLO_BOT, HeroId.RHEN, 20261019L, JourneyCatalogue.world1)
            awaitBackgroundCommit(lane, mainExecutor)
            assertEquals(AppScreen.ADVENTURE_SCENE, vm.uiState.value.currentScreen)

            // 2. Choose route -> reaches DECK phase
            vm.selectNarrativeOptionInSoloOrConfirm("opt_j1_vila")
            awaitBackgroundCommit(lane, mainExecutor)
            assertEquals(JourneyPhase.DECK, vm.uiState.value.adventure!!.journey!!.phase)

            // 3. Confirm journey deck (writes adventure save AND collection deck choice on IO lane)
            val adv = vm.uiState.value.adventure!!
            val decks = HeroId.entries.associateWith {
                br.com.ressonancia.core.adventure.JourneyDirector.effectiveDeck(adv, it)
            }
            vm.confirmJourneyDeck(decks)
            awaitBackgroundCommit(lane, mainExecutor)
            assertEquals(AppScreen.COMBAT, vm.uiState.value.currentScreen)

            // 4. Plan a ping (transient)
            assertTrue(vm.updateActiveHeroPlan { it.copy(pings = listOf(PingType.ATTACK)) })
            assertEquals(listOf(PingType.ATTACK), vm.uiState.value.activeCombat!!.planRhen.pings)

            // 5. Confirm turn (authoritative)
            vm.confirmActiveHeroPlan()
            awaitBackgroundCommit(lane, mainExecutor)
            val modal = vm.uiState.value.activeTurnResolutionModal
            assertNotNull(modal)

            // 6. Advance playback step & skip to end (transient)
            vm.updateTurnPlaybackStepIndex(1)
            assertEquals(1, vm.uiState.value.activeTurnPlaybackStepIndex)
            vm.skipTurnPlaybackToEnd()
            assertEquals(modal!!.causeAndEffectSteps.size, vm.uiState.value.activeTurnPlaybackStepIndex)

            // 7. Dismiss turn resolution modal (authoritative)
            vm.dismissTurnResolutionModal()
            awaitBackgroundCommit(lane, mainExecutor)
            assertNull(vm.uiState.value.activeTurnResolutionModal)

            // Verify ZERO disk writes ran on the main thread
            assertTrue("Expected SaveRepository.saveAtomic calls", saveRepo.saveThreadIds.isNotEmpty())
            assertTrue(
                "No SaveRepository.saveAtomic call may run on main thread",
                saveRepo.saveThreadIds.none { it == mainThreadId }
            )
            assertTrue(
                "All SaveRepository.saveAtomic calls must run on the background IO thread",
                saveRepo.saveThreads.all { it == "test-bg-io" }
            )
            assertTrue(
                "No CollectionRepository.saveAtomic call may run on main thread",
                collectionRepo.saveThreadIds.none { it == mainThreadId }
            )
        } finally {
            lane.shutdown()
        }
    }

    @Test
    fun `rapid planning and playback updates coalesce and never overwrite subsequent authoritative commit`() {
        val dir = tempFolder.newFolder("bg_coalesce_fifo")
        val mainExecutor = ManualMainExecutor()
        val lane = BackgroundPersistenceLane(
            mainExecutor = mainExecutor,
            threadName = "test-coalesce-io",
            coalesceDelayMs = 0L
        )

        val firstDraftStarted = CountDownLatch(1)
        val releaseFirstDraft = CountDownLatch(1)
        val draftWritesSeen = AtomicInteger(0)

        val saveRepo = CountingSaveRepository(dir) { snapshot ->
            if (snapshot.lastCommitId.startsWith("draft_plan_") && draftWritesSeen.incrementAndGet() == 1) {
                firstDraftStarted.countDown()
                releaseFirstDraft.await(5, TimeUnit.SECONDS)
            }
        }
        val vm = RessonanciaViewModel(saveRepository = saveRepo, persistenceLane = lane)

        try {
            vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 42L)
            awaitBackgroundCommit(lane, mainExecutor)
            vm.selectNarrativeOptionInSoloOrConfirm("vila")
            awaitBackgroundCommit(lane, mainExecutor)

            // Trigger first draft write which blocks the IO thread
            assertTrue(vm.updateActiveHeroPlan { it.copy(pings = listOf(PingType.ATTACK)) })
            assertTrue("First draft write should start on IO thread", firstDraftStarted.await(5, TimeUnit.SECONDS))

            // Fire 10 rapid planning taps while IO thread is busy
            repeat(10) { i ->
                val ping = if (i % 2 == 0) PingType.DEFEND else PingType.ATTACK
                assertTrue(vm.updateActiveHeroPlan { it.copy(pings = listOf(ping)) })
            }
            // Immediately confirm the turn (authoritative commit must supersede pending coalesced drafts)
            vm.confirmActiveHeroPlan()

            // Release the blocked draft write and drain
            releaseFirstDraft.countDown()
            awaitBackgroundCommit(lane, mainExecutor)

            // Coalescing + superseding: only the 1 in-flight draft ran, NOT 11 drafts!
            assertEquals("Pending drafts must be coalesced/superseded by authoritative commit", 1, draftWritesSeen.get())
            assertNotNull("Turn resolution modal must be committed", vm.uiState.value.activeTurnResolutionModal)
            assertEquals(2, vm.uiState.value.activeCombat!!.turnNumber)

            // Reload from disk: authoritative turn result MUST be intact, never overwritten by an older draft
            val reloaded = RessonanciaViewModel(SaveRepository(dir))
            assertNotNull(reloaded.uiState.value.activeTurnResolutionModal)
            assertEquals(2, reloaded.uiState.value.activeCombat!!.turnNumber)

            // Now test rapid playback step advances coalescing + superseding on dismiss
            val stepCount = vm.uiState.value.activeTurnResolutionModal!!.causeAndEffectSteps.size
            assertTrue(stepCount >= 2)
            for (step in 1..stepCount) {
                vm.updateTurnPlaybackStepIndex(step)
            }
            vm.dismissTurnResolutionModal()
            awaitBackgroundCommit(lane, mainExecutor)
            assertNull(vm.uiState.value.activeTurnResolutionModal)

            val reloadedAfterDismiss = RessonanciaViewModel(SaveRepository(dir))
            assertNull("Dismissal must not be overwritten by earlier playback step writes", reloadedAfterDismiss.uiState.value.activeTurnResolutionModal)
        } finally {
            releaseFirstDraft.countDown()
            lane.shutdown()
        }
    }

    @Test
    fun `concurrent double tap during in-flight authoritative commit does not resolve turn twice`() {
        val dir = tempFolder.newFolder("bg_double_tap")
        val mainExecutor = ManualMainExecutor()
        val lane = BackgroundPersistenceLane(mainExecutor = mainExecutor, threadName = "test-doubletap-io")

        val turnWriteEntered = CountDownLatch(1)
        val releaseTurnWrite = CountDownLatch(1)
        val turnWrites = AtomicInteger(0)

        val saveRepo = CountingSaveRepository(dir) { snapshot ->
            if (snapshot.lastCommitId.startsWith("turn_")) {
                if (turnWrites.incrementAndGet() == 1) {
                    turnWriteEntered.countDown()
                    releaseTurnWrite.await(5, TimeUnit.SECONDS)
                }
            }
        }
        val vm = RessonanciaViewModel(saveRepository = saveRepo, persistenceLane = lane)

        try {
            vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 99L)
            awaitBackgroundCommit(lane, mainExecutor)
            vm.selectNarrativeOptionInSoloOrConfirm("vila")
            awaitBackgroundCommit(lane, mainExecutor)
            assertEquals(1, vm.uiState.value.activeCombat!!.turnNumber)

            // First confirm starts authoritative save on IO thread
            vm.confirmActiveHeroPlan()
            assertTrue(turnWriteEntered.await(5, TimeUnit.SECONDS))

            // Second confirm (double tap) and transient plan tap while save is in flight MUST be ignored
            vm.confirmActiveHeroPlan()
            assertFalse(vm.updateActiveHeroPlan { it.copy(pings = listOf(PingType.DEFEND)) })

            releaseTurnWrite.countDown()
            awaitBackgroundCommit(lane, mainExecutor)

            assertEquals("Turn must only be resolved and persisted once", 1, turnWrites.get())
            assertEquals(2, vm.uiState.value.activeCombat!!.turnNumber)
            assertNotNull(vm.uiState.value.activeTurnResolutionModal)
        } finally {
            releaseTurnWrite.countDown()
            lane.shutdown()
        }
    }

    @Test
    fun `fault injection on confirmActiveHeroPlan and dismissTurnResolutionModal preserves uiState and prior save`() {
        val dir = tempFolder.newFolder("bg_fault_injection")
        val mainExecutor = ManualMainExecutor()
        val lane = BackgroundPersistenceLane(mainExecutor = mainExecutor, threadName = "test-fault-io")
        val saveRepo = CountingSaveRepository(dir)
        val vm = RessonanciaViewModel(saveRepository = saveRepo, persistenceLane = lane)

        try {
            vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 123L)
            awaitBackgroundCommit(lane, mainExecutor)
            vm.selectNarrativeOptionInSoloOrConfirm("vila")
            awaitBackgroundCommit(lane, mainExecutor)

            val saveFile = File(dir, "ressonancia_save_v1.json")
            val bytesBeforeConfirm = saveFile.readBytes()
            val stateBeforeConfirm = vm.uiState.value

            // 1. Inject write failure on confirmActiveHeroPlan
            saveRepo.simulateWriteFailure = true
            vm.confirmActiveHeroPlan()
            awaitBackgroundCommit(lane, mainExecutor)

            assertNull("UI must stay on planning state when saveAtomic fails", vm.uiState.value.activeTurnResolutionModal)
            assertEquals(stateBeforeConfirm.activeCombat, vm.uiState.value.activeCombat)
            assertNotNull("Failure toast must be displayed", vm.uiState.value.statusToastMessage)
            assertArrayEquals("Prior valid save file must remain intact", bytesBeforeConfirm, saveFile.readBytes())

            // 2. Clear failure and retry confirmActiveHeroPlan -> must succeed (guard released!)
            saveRepo.simulateWriteFailure = false
            vm.confirmActiveHeroPlan()
            awaitBackgroundCommit(lane, mainExecutor)
            assertNotNull("Retry after fault cleared must succeed", vm.uiState.value.activeTurnResolutionModal)

            val bytesBeforeDismiss = saveFile.readBytes()
            val modalBeforeDismiss = vm.uiState.value.activeTurnResolutionModal

            // 3. Inject failure via writeFailureInjector on dismissTurnResolutionModal
            saveRepo.writeFailureInjector = { IOException("Disco cheio simulado") }
            vm.dismissTurnResolutionModal()
            awaitBackgroundCommit(lane, mainExecutor)

            assertEquals("Modal must remain open when dismiss save fails", modalBeforeDismiss, vm.uiState.value.activeTurnResolutionModal)
            assertNotNull("Failure toast must be displayed on dismiss failure", vm.uiState.value.statusToastMessage)
            assertArrayEquals("Prior valid save file must remain intact on dismiss failure", bytesBeforeDismiss, saveFile.readBytes())

            // 4. Clear injector and retry dismiss -> succeeds
            saveRepo.writeFailureInjector = null
            vm.dismissTurnResolutionModal()
            awaitBackgroundCommit(lane, mainExecutor)
            assertNull(vm.uiState.value.activeTurnResolutionModal)
        } finally {
            lane.shutdown()
        }
    }

    @Test
    fun `lifecycle flushPendingPersistence drains pending playback step index to disk for exact reload`() {
        val dir = tempFolder.newFolder("bg_lifecycle_flush")
        val mainExecutor = ManualMainExecutor()
        val lane = BackgroundPersistenceLane(mainExecutor = mainExecutor, threadName = "test-flush-io")
        val saveRepo = CountingSaveRepository(dir)
        val vm = RessonanciaViewModel(saveRepository = saveRepo, persistenceLane = lane)

        try {
            vm.startNewAdventure(GameMode.SOLO_BOT, HeroId.RHEN, 321L)
            awaitBackgroundCommit(lane, mainExecutor)
            vm.selectNarrativeOptionInSoloOrConfirm("vila")
            awaitBackgroundCommit(lane, mainExecutor)
            vm.confirmActiveHeroPlan()
            awaitBackgroundCommit(lane, mainExecutor)

            val modal = vm.uiState.value.activeTurnResolutionModal!!
            val targetStep = minOf(3, modal.causeAndEffectSteps.size)
            assertTrue(targetStep >= 1)

            // Advance playback steps (transient coalesced writes)
            for (s in 1..targetStep) {
                vm.updateTurnPlaybackStepIndex(s)
            }
            assertEquals(targetStep, vm.uiState.value.activeTurnPlaybackStepIndex)

            // Simulate MainActivity ON_PAUSE / ON_STOP lifecycle flush
            vm.flushPendingPersistence()

            // Reload from disk immediately in a fresh ViewModel
            val reloaded = RessonanciaViewModel(SaveRepository(dir))
            assertNotNull(reloaded.uiState.value.activeTurnResolutionModal)
            assertEquals(targetStep, reloaded.uiState.value.activeTurnPlaybackStepIndex)
        } finally {
            lane.shutdown()
        }
    }

    @Test
    fun `compact JSON shrinks golden fixture, skips unchanged report writes, and keeps report export pretty-printed`() {
        val dir = tempFolder.newFolder("compact_and_report_skip")
        val (adv, res, rep) = loadGoldenFixture()
        val rawFixtureBytes = javaClass.getResourceAsStream("/t2duo/save-023-seed412-ressonancia-pendente.json")!!
            .readBytes().size

        val saveRepo = CountingSaveRepository(dir)
        val snapshot = SaveSnapshot(
            rulesetVersion = adv.rulesetVersion,
            contentVersion = adv.contentVersion,
            lastCommitId = res.resultId,
            savedAtEpochMs = 1L,
            adventure = adv,
            pendingAnimationResult = res,
            pendingPlaybackStepIndex = 2,
            lastCompletedTurnResult = res,
            playtestReport = rep
        )

        // First save writes both save file and report file (2 fsyncs)
        assertTrue(saveRepo.saveAtomic(snapshot).isSuccess)
        assertEquals(2, saveRepo.fsyncCount.get())

        val compactFile = File(dir, "ressonancia_save_v1.json")
        val compactSize = compactFile.length().toInt()
        assertTrue(
            "Compact JSON ($compactSize bytes) must be smaller than pretty-printed fixture ($rawFixtureBytes bytes)",
            compactSize < rawFixtureBytes
        )
        assertFalse("Internal save file must not be pretty-printed", compactFile.readText().contains("\n    "))

        // Second save with identical playtestReport skips report write (only 1 fsync!)
        assertTrue(saveRepo.saveAtomic(snapshot.copy(pendingPlaybackStepIndex = 3)).isSuccess)
        assertEquals("Unchanged report write must be skipped", 3, saveRepo.fsyncCount.get())

        // Verify loading still works cleanly
        val loaded = saveRepo.load()
        assertTrue(loaded is SaveLoadOutcome.Loaded)
        assertEquals(3, (loaded as SaveLoadOutcome.Loaded).snapshot.pendingPlaybackStepIndex)

        // Verify user-facing report export remains pretty-printed
        val exportedJson = ReportExporter.reportJson(rep)
        assertTrue("User-facing exported JSON must remain pretty-printed", exportedJson.contains("\n    "))
    }

    @Test
    fun `benchmark on 224KB golden snapshot shows zero main-thread IO and 4 or fewer fsyncs per turn`() {
        val (goldenAdv, goldenRes, goldenRep) = loadGoldenFixture()
        // Convert golden state to a planning-ready SOLO_BOT combat with the full 224 KB report & combat history
        val baseCombat = goldenAdv.activeCombat!!.copy(
            phase = CombatPhase.PLANNING,
            awaitingPassDeviceScreen = false,
            planRhen = HeroTurnPlan(HeroId.RHEN),
            planIlsa = HeroTurnPlan(HeroId.ILSA)
        )
        val benchAdv = goldenAdv.copy(mode = GameMode.SOLO_BOT, humanHero = HeroId.RHEN, activeCombat = baseCombat)
        val seedSnapshot = SaveSnapshot(
            rulesetVersion = benchAdv.rulesetVersion,
            contentVersion = benchAdv.contentVersion,
            lastCommitId = "bench_seed",
            savedAtEpochMs = 1L,
            adventure = benchAdv,
            pendingAnimationResult = null,
            pendingPlaybackStepIndex = 0,
            lastCompletedTurnResult = goldenRes,
            playtestReport = goldenRep
        )

        // --- BEFORE (synchronous direct lane, every tap & step blocks main thread) ---
        val beforeDir = tempFolder.newFolder("bench_before")
        val beforeRepo = CountingSaveRepository(beforeDir)
        assertTrue(beforeRepo.saveAtomic(seedSnapshot).isSuccess)
        beforeRepo.fsyncCount.set(0)
        beforeRepo.saveThreadIds.clear()

        val beforeVm = RessonanciaViewModel(beforeRepo, persistenceLane = DirectPersistenceLane)
        beforeVm.continueSavedAdventure()

        val beforeStartNs = System.nanoTime()
        // 8 planning taps
        repeat(8) { i ->
            val ping = if (i % 2 == 0) PingType.ATTACK else PingType.DEFEND
            beforeVm.updateActiveHeroPlan { it.copy(pings = listOf(ping)) }
        }
        // Turn confirmation
        beforeVm.confirmActiveHeroPlan()
        val beforeSteps = beforeVm.uiState.value.activeTurnResolutionModal!!.causeAndEffectSteps.size
        // Playback step advances
        for (s in 1..minOf(10, beforeSteps)) {
            beforeVm.updateTurnPlaybackStepIndex(s)
        }
        // Modal dismissal
        beforeVm.dismissTurnResolutionModal()
        val beforeMainThreadMs = (System.nanoTime() - beforeStartNs) / 1_000_000.0
        val beforeFsyncs = beforeRepo.fsyncCount.get()

        // --- AFTER (serialized background IO lane with coalescing + report-skip) ---
        val afterDir = tempFolder.newFolder("bench_after")
        val afterRepo = CountingSaveRepository(afterDir)
        assertTrue(afterRepo.saveAtomic(seedSnapshot).isSuccess)
        afterRepo.fsyncCount.set(0)
        afterRepo.saveThreadIds.clear()

        val mainThreadId = Thread.currentThread().id
        val mainExecutor = ManualMainExecutor()
        val lane = BackgroundPersistenceLane(mainExecutor = mainExecutor, threadName = "bench-bg-io")
        val afterVm = RessonanciaViewModel(afterRepo, persistenceLane = lane)
        afterVm.continueSavedAdventure()

        try {
            var mainThreadCallNs = 0L

            // 8 rapid planning taps on main thread
            val planStart = System.nanoTime()
            repeat(8) { i ->
                val ping = if (i % 2 == 0) PingType.ATTACK else PingType.DEFEND
                afterVm.updateActiveHeroPlan { it.copy(pings = listOf(ping)) }
            }
            // Confirm turn on main thread
            afterVm.confirmActiveHeroPlan()
            mainThreadCallNs += System.nanoTime() - planStart

            // Background IO completes turn save and delivers modal to main thread
            awaitBackgroundCommit(lane, mainExecutor)
            val afterSteps = afterVm.uiState.value.activeTurnResolutionModal!!.causeAndEffectSteps.size
            assertEquals(beforeSteps, afterSteps)

            // Playback step advances + dismiss on main thread
            val playbackStart = System.nanoTime()
            for (s in 1..minOf(10, afterSteps)) {
                afterVm.updateTurnPlaybackStepIndex(s)
            }
            afterVm.dismissTurnResolutionModal()
            mainThreadCallNs += System.nanoTime() - playbackStart

            awaitBackgroundCommit(lane, mainExecutor)
            assertNull(afterVm.uiState.value.activeTurnResolutionModal)

            val afterMainThreadMs = mainThreadCallNs / 1_000_000.0
            val afterFsyncs = afterRepo.fsyncCount.get()
            val afterMainThreadDiskWrites = afterRepo.saveThreadIds.count { it == mainThreadId }

            println(
                "[BENCHMARK 224KB Golden Turn] " +
                    "BEFORE(direct): mainThreadMs=${"%.2f".format(beforeMainThreadMs)}ms, fsyncs=$beforeFsyncs | " +
                    "AFTER(bg-lane): mainThreadMs=${"%.2f".format(afterMainThreadMs)}ms, fsyncs=$afterFsyncs, mainThreadDiskWrites=$afterMainThreadDiskWrites"
            )

            assertEquals("Zero blocking disk I/O calls allowed on main thread", 0, afterMainThreadDiskWrites)
            assertTrue("Expected <= 4 fsyncs per turn in background coalesced mode, got $afterFsyncs", afterFsyncs <= 4)
            assertTrue("Expected background lane fsyncs ($afterFsyncs) < direct mode ($beforeFsyncs)", afterFsyncs < beforeFsyncs)
        } finally {
            lane.shutdown()
        }
    }
}
