package br.com.ressonancia.prototype.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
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
internal class ReplayArtwork(private val resources: Resources) {
    private val images = object : LruCache<Int, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount
    }

    fun cachedBitmap(resource: Int): Bitmap? = images.get(resource)

    fun bitmap(resource: Int): Bitmap? {
        cachedBitmap(resource)?.let { return it }
        val decoded = BitmapFactory.decodeResource(resources, resource, BitmapFactory.Options().apply {
            inSampleSize = 2
            inScaled = false
        }) ?: return null
        return synchronized(images) {
            images.get(resource) ?: decoded.also { images.put(resource, it) }
        }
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
}

@Composable
internal fun replayCardArtPainter(resource: Int, crop: ArtCrop?): Painter {
    val artwork = LocalReplayArtwork.current
    val painter = remember(artwork, resource, crop) {
        if (crop == null) artwork?.bitmap(resource)?.let { BitmapPainter(it.asImageBitmap()) } else null
    }
    return painter ?: worldArtPainter(resource, crop)
}
