package br.com.ressonancia.prototype.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HeroId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal val LocalBattleArtwork = staticCompositionLocalOf<BattleArtwork?> { null }

/** Keeps the same bitmaps while the fight moves from planning to replay and then to the outcome. */
internal class BattleArtwork(private val resources: Resources) {
    private val images = object : LruCache<Int, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount
    }

    fun bitmap(resource: Int): Bitmap? {
        images.get(resource)?.let { return it }
        val decoded = BitmapFactory.decodeResource(resources, resource) ?: return null
        return synchronized(images) {
            images.get(resource) ?: decoded.also { images.put(resource, it) }
        }
    }
}

@Composable
internal fun PrepareBattleArtwork(
    artwork: BattleArtwork,
    assets: WorldVisualAssets,
    combat: CombatState?,
    journeySceneId: String?
) {
    if (combat == null) return
    val background = assets.combatBackdropRes(combat.enemies, journeySceneId)
    val visiblePoses = combat.enemies.distinctBy { it.kind to it.isPhase2 }.map { enemy ->
        assets.enemyVisualSpec(enemy.kind).art(if (enemy.isPhase2) EnemyPose.FASE2_ESPERA else EnemyPose.ESPERA)
    }
    val resources = buildSet {
        add(assets.cardFrameRes)
        assets.cardFrameRimRes?.let(::add)
        add(assets.primaryButtonRes)
        add(assets.slatePanelRes)
        if (VolteriaBackdrop.ofRes(background) == null) add(background)
        for (hero in HeroId.entries) add(assets.heroPortraitRes(hero))
        for (pose in visiblePoses) {
            add(pose.spriteRes)
            pose.glowRes?.let(::add)
        }
    }
    LaunchedEffect(artwork, resources) {
        withContext(Dispatchers.IO) {
            for (resource in resources) {
                ensureActive()
                artwork.bitmap(resource)?.prepareToDraw()
            }
        }
    }
}

@Composable
internal fun battleBitmapResource(resource: Int): ImageBitmap {
    val artwork = LocalBattleArtwork.current
    val bitmap = remember(artwork, resource) { artwork?.bitmap(resource)?.asImageBitmap() }
    return bitmap ?: ImageBitmap.imageResource(resource)
}

@Composable
internal fun battleBitmapPainter(resource: Int): Painter {
    val artwork = LocalBattleArtwork.current
    val painter = remember(artwork, resource) { artwork?.bitmap(resource)?.let { BitmapPainter(it.asImageBitmap()) } }
    return painter ?: painterResource(resource)
}
