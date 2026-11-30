package br.com.ressonancia.prototype.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.CombatState
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.TurnResolutionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal val LocalBattleArtwork = staticCompositionLocalOf<BattleArtwork?> { null }

/** Keeps the same bitmaps while the fight moves from planning to replay and then to the outcome. */
internal class BattleArtwork(private val resources: Resources) {
    private val images = object : LruCache<Int, Bitmap>(64 * 1024 * 1024) {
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
internal fun prepareBattleArtwork(
    artwork: BattleArtwork,
    assets: WorldVisualAssets,
    combat: CombatState?,
    journeySceneId: String?,
    replay: TurnResolutionResult?
): Boolean {
    if (combat == null) return false
    val background = assets.combatBackdropRes(combat.enemies, journeySceneId)
    val enemies = combat.enemies.map { it.kind to it.isPhase2 }.distinct()
    val enteringPhaseTwo = replay?.events?.any { it is CombatDomainEvent.BossPhase2Entered } == true
    val resources = remember(assets, background, enemies, enteringPhaseTwo) {
        buildSet {
            fun addPose(spec: EnemyVisualSpec, pose: EnemyPose) {
                val art = spec.art(pose)
                add(art.spriteRes)
                art.glowRes?.let(::add)
            }
            for ((kind, phaseTwo) in enemies) {
                val spec = assets.enemyVisualSpec(kind)
                addPose(spec, if (phaseTwo) EnemyPose.FASE2_ESPERA else EnemyPose.ESPERA)
                addPose(spec, if (phaseTwo) EnemyPose.FASE2_PREPARO else EnemyPose.PREPARO)
                addPose(spec, EnemyPose.GOLPE)
                if (!phaseTwo) addPose(spec, EnemyPose.FERIDO)
                if (enteringPhaseTwo && spec.role == EnemyRole.CHEFE) {
                    addPose(spec, EnemyPose.FASE2_ESPERA)
                    addPose(spec, EnemyPose.FASE2_PREPARO)
                }
            }
            add(assets.cardFrameRes)
            assets.cardFrameRimRes?.let(::add)
            add(assets.primaryButtonRes)
            add(assets.slatePanelRes)
            add(VolteriaBackdrop.ofRes(background)?.combatPainting ?: background)
            if (br.com.ressonancia.prototype.ui.diorama.DioramaRuinsCatalogue.isRuinsBackdrop(background)) {
                addAll(br.com.ressonancia.prototype.ui.diorama.DioramaRuinsCatalogue.drawableResSet)
            }
            for (hero in HeroId.entries) add(assets.heroPortraitRes(hero))
            addAll(br.com.ressonancia.prototype.ui.vfx.VFX_SPRITE_DRAWABLE_RES)
            addAll(br.com.ressonancia.prototype.ui.vfx.ROLE_ICON_PAINTED_RES)
        }
    }
    val prepared = remember(artwork, resources) { mutableStateOf(false) }
    LaunchedEffect(prepared) {
        withContext(Dispatchers.IO) {
            for (resource in resources) {
                ensureActive()
                artwork.bitmap(resource)?.prepareToDraw()
            }
        }
        prepared.value = true
    }
    return prepared.value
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
