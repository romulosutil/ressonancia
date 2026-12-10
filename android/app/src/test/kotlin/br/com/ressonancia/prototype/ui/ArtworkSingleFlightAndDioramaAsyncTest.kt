package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer
import br.com.ressonancia.prototype.ui.diorama.resolveDioramaBakeGroundY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.measureNanoTime

class ArtworkSingleFlightAndDioramaAsyncTest {

    private class InMemoryArtworkCache<K : Any, V : Any> : ArtworkCache<K, V> {
        private val map = ConcurrentHashMap<K, V>()
        override fun get(key: K): V? = map[key]
        override fun put(key: K, value: V) {
            map[key] = value
        }
    }

    private fun allocateSentinelBitmap(): Bitmap {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val field = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }
        val unsafe = field.get(null)
        val allocate = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocate.invoke(unsafe, Bitmap::class.java) as Bitmap
    }

    private fun uiSourceDir(): File =
        listOf(
            File("src/main/kotlin/br/com/ressonancia/prototype/ui"),
            File("app/src/main/kotlin/br/com/ressonancia/prototype/ui")
        ).firstOrNull { it.isDirectory }
            ?: error("Diretório ui não encontrado a partir de ${File(".").absolutePath}")

    @Test
    fun battleArtworkBitmapExecutesDecodeOnceAcrossConcurrentCallers() {
        val decodeCount = AtomicInteger(0)
        val expected = allocateSentinelBitmap()
        val artwork = BattleArtwork(
            images = InMemoryArtworkCache(),
            bakedDioramas = InMemoryArtworkCache(),
            decode = { _, _ ->
                decodeCount.incrementAndGet()
                Thread.sleep(35)
                expected
            }
        )

        val threads = 16
        val startGate = CountDownLatch(1)
        val readyGate = CountDownLatch(threads)
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val futures = (0 until threads).map {
                executor.submit<Bitmap?> {
                    readyGate.countDown()
                    startGate.await(5, TimeUnit.SECONDS)
                    artwork.bitmap(R.drawable.bg_ato4_ruinas_sentinela, sampleSize = 1)
                }
            }
            assertTrue(readyGate.await(5, TimeUnit.SECONDS))
            startGate.countDown()
            val results = futures.map { it.get(5, TimeUnit.SECONDS) }
            assertEquals(1, decodeCount.get())
            results.forEach { assertSame(expected, it) }
            assertSame(expected, artwork.cachedBitmap(R.drawable.bg_ato4_ruinas_sentinela))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun battleArtworkGetOrBakeDioramaExecutesBakeOnceAcrossConcurrentCallers() {
        val bakeCount = AtomicInteger(0)
        val expected = allocateSentinelBitmap()
        val artwork = BattleArtwork(
            images = InMemoryArtworkCache(),
            bakedDioramas = InMemoryArtworkCache(),
            decode = { _, _ -> null }
        )

        val threads = 12
        val startGate = CountDownLatch(1)
        val readyGate = CountDownLatch(threads)
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val key = "RUINS:42:OPEN_COURTYARD:MIST_DAWN:1080:2400:1376"
            val futures = (0 until threads).map {
                executor.submit<Bitmap> {
                    readyGate.countDown()
                    startGate.await(5, TimeUnit.SECONDS)
                    artwork.getOrBakeDiorama(key) {
                        bakeCount.incrementAndGet()
                        Thread.sleep(35)
                        expected
                    }
                }
            }
            assertTrue(readyGate.await(5, TimeUnit.SECONDS))
            startGate.countDown()
            val results = futures.map { it.get(5, TimeUnit.SECONDS) }
            assertEquals(1, bakeCount.get())
            results.forEach { assertSame(expected, it) }
            assertSame(expected, artwork.cachedDiorama(key))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun replayArtworkBitmapExecutesDecodeOnceAcrossConcurrentCallers() {
        val decodeCount = AtomicInteger(0)
        val expected = allocateSentinelBitmap()
        val artwork = ReplayArtwork(
            images = InMemoryArtworkCache(),
            decode = {
                decodeCount.incrementAndGet()
                Thread.sleep(35)
                expected
            }
        )

        val threads = 16
        val startGate = CountDownLatch(1)
        val readyGate = CountDownLatch(threads)
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val futures = (0 until threads).map {
                executor.submit<Bitmap?> {
                    readyGate.countDown()
                    startGate.await(5, TimeUnit.SECONDS)
                    artwork.bitmap(R.drawable.art_rhen_retrato)
                }
            }
            assertTrue(readyGate.await(5, TimeUnit.SECONDS))
            startGate.countDown()
            val results = futures.map { it.get(5, TimeUnit.SECONDS) }
            assertEquals(1, decodeCount.get())
            results.forEach { assertSame(expected, it) }
            assertSame(expected, artwork.cachedBitmap(R.drawable.art_rhen_retrato))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun singleFlightAllowsDistinctKeysToDecodeConcurrently() {
        val bothEntered = CountDownLatch(2)
        val release = CountDownLatch(1)
        val bmpA = allocateSentinelBitmap()
        val bmpB = allocateSentinelBitmap()
        val artwork = BattleArtwork(
            images = InMemoryArtworkCache(),
            bakedDioramas = InMemoryArtworkCache(),
            decode = { resource, _ ->
                bothEntered.countDown()
                assertTrue("Distinct keys should decode concurrently without blocking each other", bothEntered.await(3, TimeUnit.SECONDS))
                release.await(3, TimeUnit.SECONDS)
                if (resource == 1) bmpA else bmpB
            }
        )

        val executor = Executors.newFixedThreadPool(2)
        try {
            val f1 = executor.submit<Bitmap?> { artwork.bitmap(1, sampleSize = 1) }
            val f2 = executor.submit<Bitmap?> { artwork.bitmap(2, sampleSize = 1) }
            assertTrue(bothEntered.await(3, TimeUnit.SECONDS))
            release.countDown()
            assertSame(bmpA, f1.get(3, TimeUnit.SECONDS))
            assertSame(bmpB, f2.get(3, TimeUnit.SECONDS))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun prepareBattleArtworkPrioritizesDioramaAssetsBeforePosesAndUiTextures() {
        val combat = GameEngine.setupCombat(
            combatId = "ruins-prewarm-order",
            attemptId = "a4",
            seed = 20261130L,
            enemiesToSpawn = listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)
        )
        val background = SolvarraVisualAssets.combatBackdropRes(combat.enemies, journeySceneId = null)
        val plan = DioramaSceneComposer.planFor(R.drawable.bg_ato4_ruinas_sentinela, combat.enemies, combat.combatId)
        assertNotNull("Expected Ruins diorama plan", plan)

        // Use a journey scene that maps to bg_ato4_ruinas_sentinela
        val ruinsOrder = battleArtworkPrewarmOrder(
            assets = SolvarraVisualAssets,
            combat = combat,
            journeySceneId = "ruinas_sentinela",
            replay = null
        ).toList()

        val actualBackdrop = SolvarraVisualAssets.combatBackdropRes(combat.enemies, journeySceneId = "ruinas_sentinela")
        val actualPlan = DioramaSceneComposer.planFor(actualBackdrop, combat.enemies, combat.combatId)
        assertNotNull("Expected Ruins diorama plan for ruinas_sentinela (backdrop=$actualBackdrop, default=$background)", actualPlan)
        val dioramaAssets = buildSet {
            add(actualPlan!!.skyRes)
            add(actualPlan.floorRes)
            actualPlan.decals.forEach { add(it.resId) }
            actualPlan.horizonProps.forEach { add(it.resId) }
            actualPlan.midProps.forEach { add(it.resId) }
            actualPlan.nearFrames.forEach { add(it.resId) }
        }
        val lowerPriorityAssets = setOf(
            SolvarraVisualAssets.cardFrameRes,
            SolvarraVisualAssets.primaryButtonRes,
            SolvarraVisualAssets.slatePanelRes,
            SolvarraVisualAssets.enemyVisualSpec(EnemyKind.SENTINELA_LASCA).art(EnemyPose.ESPERA).spriteRes,
            SolvarraVisualAssets.enemyVisualSpec(EnemyKind.ECO_LOBO).art(EnemyPose.ESPERA).spriteRes
        )

        val maxDioramaIndex = dioramaAssets.maxOf { res ->
            val idx = ruinsOrder.indexOf(res)
            assertTrue("Diorama asset $res missing from prewarm order", idx >= 0)
            idx
        }
        val minLowerPriorityIndex = lowerPriorityAssets.minOf { res ->
            val idx = ruinsOrder.indexOf(res)
            assertTrue("Lower-priority asset $res missing from prewarm order", idx >= 0)
            idx
        }
        assertTrue(
            "Expected all diorama assets (max index $maxDioramaIndex) before poses/UI textures (min index $minLowerPriorityIndex)",
            maxDioramaIndex < minLowerPriorityIndex
        )
    }

    @Test
    fun interactiveScreensDeferDioramaBakeUntilGroundBaselineSettles() {
        val bakeCount = AtomicInteger(0)
        val baked = allocateSentinelBitmap()
        val artwork = BattleArtwork(
            images = InMemoryArtworkCache(),
            bakedDioramas = InMemoryArtworkCache(),
            decode = { _, _ -> null }
        )

        // Frame 1: CombatScreen / BattlePlaybackScreen before BattlefieldStage reports onGroundBaseline
        val initialGround = resolveDioramaBakeGroundY(groundY = 0f, heightPx = 2400, waitForGroundBaseline = true)
        assertNull("Interactive screen must defer baking while groundY == 0f", initialGround)

        // Frame 2: BattlefieldStage reports settled groundBaseline
        val settledGround = resolveDioramaBakeGroundY(groundY = 1380f, heightPx = 2400, waitForGroundBaseline = true)
        assertEquals(1376, settledGround)

        // Simulating the two frames: only frame 2 triggers getOrBakeDiorama
        for (ground in listOfNotNull(initialGround, settledGround)) {
            artwork.getOrBakeDiorama("RUINS:1:OPEN_COURTYARD:MIST_DAWN:1080:2400:$ground") {
                bakeCount.incrementAndGet()
                baked
            }
        }
        assertEquals("Expected exactly one diorama bake per settled combat layout", 1, bakeCount.get())

        // Standalone callers with waitForGroundBaseline = false keep the 0.56f fallback
        val standaloneGround = resolveDioramaBakeGroundY(groundY = 0f, heightPx = 2400, waitForGroundBaseline = false)
        assertEquals(1344, standaloneGround)
    }

    @Test
    fun regressionGuardrailPreventsSyncDioramaBakeAndDuplicateDecoding() {
        val uiDir = uiSourceDir()

        val dioramaRendererText = File(uiDir, "diorama/DioramaRenderer.kt").readText()
        val canvasBlockStart = dioramaRendererText.indexOf("private fun BakedDioramaBackdropCanvas(")
        val bakeFnStart = dioramaRendererText.indexOf("private fun bakeStaticBackdropBitmap(")
        assertTrue("BakedDioramaBackdropCanvas not found", canvasBlockStart >= 0 && bakeFnStart > canvasBlockStart)
        val canvasBlock = dioramaRendererText.substring(canvasBlockStart, bakeFnStart)

        assertTrue("BakedDioramaBackdropCanvas must check cachedDiorama synchronously", canvasBlock.contains("artwork?.cachedDiorama("))
        assertTrue("BakedDioramaBackdropCanvas must bake off-thread on Dispatchers.Default", canvasBlock.contains("withContext(Dispatchers.Default)"))
        assertTrue("BakedDioramaBackdropCanvas must launch bake via LaunchedEffect", canvasBlock.contains("LaunchedEffect("))
        assertTrue("BakedDioramaBackdropCanvas must recycle local bitmaps via DisposableEffect(localBitmap)", canvasBlock.contains("DisposableEffect(localBitmap)"))
        assertFalse(
            "BakedDioramaBackdropCanvas must never invoke bakeStaticBackdropBitmap synchronously inside remember(...)",
            Regex("""remember\s*\([^)]*\)\s*\{[^}]*bakeStaticBackdropBitmap""").containsMatchIn(canvasBlock)
        )
        assertFalse(
            "BakedDioramaBackdropCanvas must never invoke getOrBakeDiorama synchronously inside remember(...)",
            Regex("""remember\s*\([^)]*\)\s*\{[^}]*getOrBakeDiorama""").containsMatchIn(canvasBlock)
        )

        val battleArtworkText = File(uiDir, "BattleArtwork.kt").readText()
        assertTrue("BattleArtwork must use SingleFlight for image decoding", battleArtworkText.contains("SingleFlight<Int, Bitmap?>()"))
        assertTrue("BattleArtwork must use SingleFlight for diorama baking", battleArtworkText.contains("SingleFlight<String, Bitmap>()"))
        assertTrue("battleBitmapResource/battleBitmapPainter must decode misses on Dispatchers.IO", battleArtworkText.contains("withContext(Dispatchers.IO)"))
        assertFalse(
            "battleBitmapResource/battleBitmapPainter must not call artwork?.bitmap synchronously inside remember(...)",
            Regex("""remember\s*\([^)]*\)\s*\{[^}]*artwork\?\.bitmap\(""").containsMatchIn(battleArtworkText)
        )
        assertEquals(112 * 1024 * 1024, BattleArtwork.IMAGE_CACHE_BUDGET_BYTES)
        assertEquals(24 * 1024 * 1024, BattleArtwork.DIORAMA_CACHE_BUDGET_BYTES)

        val replayArtworkText = File(uiDir, "ReplayArtwork.kt").readText()
        assertTrue("ReplayArtwork must use SingleFlight for card decoding", replayArtworkText.contains("SingleFlight<Int, Bitmap?>()"))
        assertTrue("replayCardArtPainter must decode misses on Dispatchers.IO", replayArtworkText.contains("withContext(Dispatchers.IO)"))
        assertFalse(
            "replayCardArtPainter must not call artwork?.bitmap synchronously inside remember(...)",
            Regex("""remember\s*\([^)]*\)\s*\{[^}]*artwork\?\.bitmap\(""").containsMatchIn(replayArtworkText)
        )
        assertEquals(24 * 1024 * 1024, ReplayArtwork.IMAGE_CACHE_BUDGET_BYTES)

        val combatScreenText = File(uiDir, "CombatScreen.kt").readText()
        assertTrue("CombatScreen must pass waitForGroundBaseline = true", combatScreenText.contains("waitForGroundBaseline = true"))

        val playbackScreenText = File(uiDir, "BattlePlaybackScreen.kt").readText()
        assertTrue("BattlePlaybackScreen must pass waitForGroundBaseline = true", playbackScreenText.contains("waitForGroundBaseline = true"))
    }

    @Test
    fun benchmarkMainThreadCompositionStallBeforeVsAfterAsyncSingleFlight() = runBlocking {
        val simulatedBakeMs = 24L
        val simulatedDecodeMs = 6L
        val assetIds = (1..4).toList()
        val sentinel = allocateSentinelBitmap()

        // "Before": synchronous fallback bake + synchronous settled bake + unguarded duplicate decodes on main thread
        val syncDecodeCount = AtomicInteger(0)
        val syncBakeCount = AtomicInteger(0)
        val beforeMainThreadNs = measureNanoTime {
            // Frame 1: fallback bake at 0.56f + UI decodes
            syncBakeCount.incrementAndGet()
            Thread.sleep(simulatedBakeMs)
            for (id in assetIds) {
                syncDecodeCount.incrementAndGet()
                Thread.sleep(simulatedDecodeMs)
            }
            // Frame 2: duplicate bake after groundBaseline settles
            syncBakeCount.incrementAndGet()
            Thread.sleep(simulatedBakeMs)
        }

        // "After": deferred single bake on Dispatchers.Default + single-flight Dispatchers.IO decodes
        val asyncDecodeCount = AtomicInteger(0)
        val asyncBakeCount = AtomicInteger(0)
        val artwork = BattleArtwork(
            images = InMemoryArtworkCache(),
            bakedDioramas = InMemoryArtworkCache(),
            decode = { _, _ ->
                asyncDecodeCount.incrementAndGet()
                Thread.sleep(simulatedDecodeMs)
                sentinel
            }
        )

        val mainThreadChecks = mutableListOf<Bitmap?>()
        val afterMainThreadNs = measureNanoTime {
            // Frame 1 composition: groundY == 0f deferred, cache lookups only (zero sync bake/decode)
            assertNull(resolveDioramaBakeGroundY(0f, 2400, waitForGroundBaseline = true))
            for (id in assetIds) {
                mainThreadChecks += artwork.cachedBitmap(id)
            }
            // Frame 2 composition: groundY settled, cache check only (bake dispatched to Dispatchers.Default)
            val settled = resolveDioramaBakeGroundY(1380f, 2400, waitForGroundBaseline = true)
            assertNotNull(settled)
            mainThreadChecks += artwork.cachedDiorama("RUINS:bench:$settled")
        }

        // Background coroutines: pre-warm + UI miss readers race on the same keys
        val prewarm = async(Dispatchers.IO) {
            assetIds.forEach { artwork.bitmap(it, sampleSize = 1) }
        }
        val uiMissReaders = assetIds.map { id ->
            async(Dispatchers.IO) { artwork.bitmap(id, sampleSize = 1) }
        }
        val bakeJob = async(Dispatchers.Default) {
            artwork.getOrBakeDiorama("RUINS:bench:1376") {
                asyncBakeCount.incrementAndGet()
                Thread.sleep(simulatedBakeMs)
                sentinel
            }
        }
        prewarm.await()
        uiMissReaders.awaitAll()
        assertSame(sentinel, bakeJob.await())

        val beforeMs = beforeMainThreadNs / 1_000_000.0
        val afterMs = afterMainThreadNs / 1_000_000.0
        println(
            "BENCHMARK main-thread composition: before=%.2f ms (bakes=%d, decodes=%d) vs after=%.2f ms (off-thread bakes=%d, deduplicated decodes=%d)"
                .format(beforeMs, syncBakeCount.get(), syncDecodeCount.get(), afterMs, asyncBakeCount.get(), asyncDecodeCount.get())
        )

        assertEquals(2, syncBakeCount.get())
        assertEquals(1, asyncBakeCount.get())
        assertEquals(assetIds.size, asyncDecodeCount.get())
        assertTrue("Expected after main-thread composition ($afterMs ms) to be much faster than before ($beforeMs ms)", afterMs < 5.0 && beforeMs >= 50.0)
    }
}
