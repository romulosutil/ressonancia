package br.com.ressonancia.prototype.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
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

internal object EmptyBattlePainter : Painter() {
    override val intrinsicSize: Size = Size.Unspecified
    override fun DrawScope.onDraw() = Unit
}

private val TransparentPlaceholderImageBitmap: ImageBitmap by lazy {
    Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Keeps the same bitmaps while the fight moves from planning to replay and then to the outcome. */
internal class BattleArtwork internal constructor(
    private val images: ArtworkCache<Int, Bitmap>,
    private val bakedDioramas: ArtworkCache<String, Bitmap>,
    private val decode: (resource: Int, sampleSize: Int) -> Bitmap?
) {
    constructor(resources: Resources) : this(
        images = LruArtworkCache(IMAGE_CACHE_BUDGET_BYTES) { _, value -> value.allocationByteCount },
        bakedDioramas = LruArtworkCache(DIORAMA_CACHE_BUDGET_BYTES) { _, value -> value.allocationByteCount },
        decode = { resource, sampleSize ->
            if (sampleSize > 1) {
                BitmapFactory.decodeResource(
                    resources,
                    resource,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )
            } else {
                BitmapFactory.decodeResource(resources, resource)
            }
        }
    )

    private val shaders = WeakHashMap<Bitmap, BitmapShader>()
    private val imageFlight = SingleFlight<Int, Bitmap?>()
    private val dioramaFlight = SingleFlight<String, Bitmap>()

    fun cachedBitmap(resource: Int): Bitmap? = images.get(resource)

    fun bitmap(resource: Int, sampleSize: Int = preferredSampleSize(resource)): Bitmap? =
        imageFlight.execute(resource, cached = { images.get(resource) }) {
            val decoded = decode(resource, sampleSize) ?: return@execute null
            images.put(resource, decoded)
            decoded
        }

    fun bitmapShader(bitmap: Bitmap): BitmapShader = synchronized(shaders) {
        shaders.getOrPut(bitmap) { BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    }

    fun cachedDiorama(cacheKey: String): Bitmap? = bakedDioramas.get(cacheKey)

    fun getOrBakeDiorama(cacheKey: String, create: () -> Bitmap): Bitmap =
        dioramaFlight.execute(cacheKey, cached = { bakedDioramas.get(cacheKey) }) {
            val created = create()
            bakedDioramas.put(cacheKey, created)
            created
        }

    internal companion object {
        const val IMAGE_CACHE_BUDGET_BYTES = 112 * 1024 * 1024
        const val DIORAMA_CACHE_BUDGET_BYTES = 24 * 1024 * 1024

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

internal fun battleArtworkPrewarmOrder(
    assets: WorldVisualAssets,
    combat: CombatState,
    journeySceneId: String?,
    replay: TurnResolutionResult?
): Set<Int> {
    val background = assets.combatBackdropRes(combat.enemies, journeySceneId)
    val enemies = combat.enemies.map { it.kind to it.isPhase2 }.distinct()
    val enteringPhaseTwo = replay?.events?.any { it is CombatDomainEvent.BossPhase2Entered } == true
    val dioramaPlan = br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer.planFor(background, combat.enemies, combat.combatId)
    return buildSet {
        if (dioramaPlan != null) {
            add(dioramaPlan.skyRes)
            add(dioramaPlan.floorRes)
            dioramaPlan.decals.forEach { add(it.resId) }
            dioramaPlan.horizonProps.forEach { add(it.resId) }
            dioramaPlan.midProps.forEach { add(it.resId) }
            dioramaPlan.nearFrames.forEach { add(it.resId) }
        }
        add(VolteriaBackdrop.ofRes(background)?.combatPainting ?: background)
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
        for (hero in HeroId.entries) add(assets.heroPortraitRes(hero))
        addAll(br.com.ressonancia.prototype.ui.vfx.VFX_SPRITE_DRAWABLE_RES)
        addAll(br.com.ressonancia.prototype.ui.vfx.ROLE_ICON_PAINTED_RES)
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
        battleArtworkPrewarmOrder(assets, combat, journeySceneId, replay)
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
    val artwork = LocalBattleArtwork.current ?: return ImageBitmap.imageResource(resource)
    val cached = artwork.cachedBitmap(resource)?.asImageBitmap()
    var loaded by remember(artwork, resource) { mutableStateOf(cached) }
    val resolved = cached ?: loaded
    if (resolved == null) {
        LaunchedEffect(artwork, resource) {
            val decoded = withContext(Dispatchers.IO) { artwork.bitmap(resource)?.asImageBitmap() }
            if (decoded != null) loaded = decoded
        }
    }
    return resolved ?: TransparentPlaceholderImageBitmap
}

@Composable
internal fun battleBitmapPainter(resource: Int): Painter {
    val artwork = LocalBattleArtwork.current ?: return painterResource(resource)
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
