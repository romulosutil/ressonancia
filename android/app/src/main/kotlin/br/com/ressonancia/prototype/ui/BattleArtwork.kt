package br.com.ressonancia.prototype.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Shader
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
import br.com.ressonancia.prototype.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.WeakHashMap

internal val LocalBattleArtwork = staticCompositionLocalOf<BattleArtwork?> { null }

/** Keeps the same bitmaps while the fight moves from planning to replay and then to the outcome. */
internal class BattleArtwork(private val resources: Resources) {
    private val images = object : LruCache<Int, Bitmap>(112 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount
    }
    private val shaders = WeakHashMap<Bitmap, BitmapShader>()
    private val bakedDioramas = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    fun bitmap(resource: Int, sampleSize: Int = preferredSampleSize(resource)): Bitmap? {
        images.get(resource)?.let { return it }
        val decoded = if (sampleSize > 1) {
            BitmapFactory.decodeResource(resources, resource, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        } else {
            BitmapFactory.decodeResource(resources, resource)
        } ?: return null
        return synchronized(images) {
            images.get(resource) ?: decoded.also { images.put(resource, it) }
        }
    }

    fun bitmapShader(bitmap: Bitmap): BitmapShader = synchronized(shaders) {
        shaders.getOrPut(bitmap) { BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    }

    fun getOrBakeDiorama(cacheKey: String, create: () -> Bitmap): Bitmap {
        bakedDioramas.get(cacheKey)?.let { return it }
        val created = create()
        return synchronized(bakedDioramas) {
            bakedDioramas.get(cacheKey)?.also { existing ->
                if (existing !== created) created.recycle()
            } ?: created.also { bakedDioramas.put(cacheKey, it) }
        }
    }

    private companion object {
        // Somente texturas 9-slice proporcionais e máscaras suaves de brilho (nunca imagens com ArtCrop em pixels).
        val downsampledResources: Set<Int> by lazy {
            buildSet {
                add(R.drawable.ui_solvarra_slate)
                add(R.drawable.ui_solvarra_button)
                add(R.drawable.ui_solvarra_parchment)
                add(R.drawable.ui_solvarra_card_frame_approved)
                add(R.drawable.ui_solvarra_card_frame_rim)
                for (spec in EnemyVisualRegistry.all) {
                    for (pose in spec.poses.values) {
                        pose.glowRes?.let(::add)
                    }
                }
            }
        }

        fun preferredSampleSize(resource: Int): Int = if (resource in downsampledResources) 2 else 1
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
    val resources = remember(assets, background, combat.combatId, enemies, enteringPhaseTwo) {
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
            val dioramaPlan = br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer.planFor(background, combat.enemies, combat.combatId)
            if (dioramaPlan != null) {
                add(dioramaPlan.skyRes)
                add(dioramaPlan.floorRes)
                dioramaPlan.decals.forEach { add(it.resId) }
                dioramaPlan.horizonProps.forEach { add(it.resId) }
                dioramaPlan.midProps.forEach { add(it.resId) }
                dioramaPlan.nearFrames.forEach { add(it.resId) }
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
