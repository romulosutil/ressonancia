package br.com.ressonancia.prototype.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.TurnResolutionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal val LocalReplayArtwork = staticCompositionLocalOf<ReplayArtwork?> { null }
internal val LocalPreparedReplayArtwork = staticCompositionLocalOf<PreparedReplayArtwork?> { null }

internal class PreparedReplayArtwork(
    val resultId: String,
    val viewer: HeroId,
    val artwork: ReplayArtwork
) {
    var ready by mutableStateOf(false)
}

@Composable
internal fun prepareSavedReplayArtwork(
    resources: Resources,
    assets: WorldVisualAssets,
    result: TurnResolutionResult,
    viewer: HeroId
): PreparedReplayArtwork {
    val prepared = remember(resources, assets, result.resultId, viewer) {
        PreparedReplayArtwork(result.resultId, viewer, ReplayArtwork(resources))
    }
    LaunchedEffect(prepared) {
        withContext(Dispatchers.IO) {
            val frames = CombatPresentation.frames(result)
            prepared.artwork.prepare(assets, frames, techniqueCutInsByFrame(frames).values, viewer)
        }
        prepared.ready = true
    }
    return prepared
}

/** Reuses the replay's smaller card images across the hands, effects and technique banners. */
internal class ReplayArtwork internal constructor(
    private val images: ArtworkCache<Int, Bitmap>,
    private val decode: (resource: Int) -> Bitmap?
) {
    constructor(resources: Resources) : this(
        images = LruArtworkCache(IMAGE_CACHE_BUDGET_BYTES) { _, value -> value.allocationByteCount },
        decode = { resource ->
            BitmapFactory.decodeResource(resources, resource, BitmapFactory.Options().apply {
                inSampleSize = 2
                inScaled = false
            })
        }
    )

    private val imageFlight = SingleFlight<Int, Bitmap?>()

    fun cachedBitmap(resource: Int): Bitmap? = images.get(resource)

    fun bitmap(resource: Int): Bitmap? =
        imageFlight.execute(resource, cached = { images.get(resource) }) {
            val decoded = decode(resource) ?: return@execute null
            images.put(resource, decoded)
            decoded
        }

    suspend fun prepare(assets: WorldVisualAssets, frames: List<BattleFrame>, cutIns: Collection<TechniqueCutInCue>, viewer: HeroId) {
        val resourceIds = linkedSetOf<Int>()
        for (frame in frames) {
            for (state in listOf(frame.before, frame.after)) {
                for (stack in state.hero(viewer).hand) {
                    if (assets.cardArtCrop(stack.abilityId) == null) resourceIds += assets.cardArtRes(stack.abilityId, stack.rank)
                }
            }
            if (!frame.isFeatured || frame.concealsHandCardFor(viewer)) continue
            val card = frame.card ?: continue
            val id = card.abilityId ?: continue
            if (assets.cardArtCrop(id) != null) continue
            resourceIds += assets.cardArtRes(id, card.rank)
            frame.artRankBefore?.let { resourceIds += assets.cardArtRes(id, it) }
            for (input in frame.mergeInputs) {
                input.abilityId?.let { resourceIds += assets.cardArtRes(it, input.rank) }
            }
        }
        for (cue in cutIns) resourceIds += cue.artResource(assets)
        for (resource in resourceIds) {
            currentCoroutineContext().ensureActive()
            bitmap(resource)?.prepareToDraw()
        }
    }

    internal companion object {
        const val IMAGE_CACHE_BUDGET_BYTES = 24 * 1024 * 1024
    }
}

@Composable
internal fun replayCardArtPainter(resource: Int, crop: ArtCrop?): Painter {
    val artwork = LocalReplayArtwork.current
    if (crop != null || artwork == null) return worldArtPainter(resource, crop)
    val cached = artwork.cachedBitmap(resource)
    var loaded by remember(artwork, resource) { mutableStateOf(cached) }
    val resolved = cached ?: loaded
    if (resolved == null) {
        LaunchedEffect(artwork, resource) {
            val decoded = withContext(Dispatchers.IO) { artwork.bitmap(resource) }
            if (decoded != null) loaded = decoded
        }
    }
    return remember(resolved) {
        resolved?.let { BitmapPainter(it.asImageBitmap()) } ?: EmptyBattlePainter
    }
}
