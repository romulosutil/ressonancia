package br.com.ressonancia.prototype.ui.diorama

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import br.com.ressonancia.prototype.ui.ArenaLighting
import br.com.ressonancia.prototype.ui.BattleArtwork
import br.com.ressonancia.prototype.ui.BattleLayer
import br.com.ressonancia.prototype.ui.EnemySceneTuning
import br.com.ressonancia.prototype.ui.HorizonAtmosphere
import br.com.ressonancia.prototype.ui.LitEnemyPainter
import br.com.ressonancia.prototype.ui.LocalBattleArtwork
import br.com.ressonancia.prototype.ui.LocalWorldVisualTheme
import br.com.ressonancia.prototype.ui.aerialVeil
import br.com.ressonancia.prototype.ui.battleBitmapPainter
import br.com.ressonancia.prototype.ui.battleBitmapResource
import br.com.ressonancia.prototype.ui.drawArenaLightEllipse
import br.com.ressonancia.prototype.ui.drawEnemyCastShadow
import br.com.ressonancia.prototype.ui.vfx.SpriteLightShaderHolder
import android.os.Build
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

internal fun resolveDioramaBakeGroundY(
    groundY: Float,
    heightPx: Int,
    waitForGroundBaseline: Boolean
): Int? {
    if (waitForGroundBaseline && groundY <= 0f) return null
    val effectiveGround = if (groundY > 0f) groundY else heightPx * 0.56f
    return (effectiveGround / 16f).roundToInt() * 16
}

/**
 * Passada 0 (estática): rasteriza céu, piso contínuo 100% altura, decals e marcos de horizonte 1× por luta
 * num bitmap offscreen capado em 1080 px de largura. Zero alocações por quadro em 60 fps.
 */
@Composable
internal fun DioramaStaticBackdrop(
    plan: DioramaScenePlan,
    label: String?,
    groundY: Float,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = true,
    waitForGroundBaseline: Boolean = false,
    camera: () -> Offset = { Offset.Zero }
) {
    val worldBackground = LocalWorldVisualTheme.current.background
    val resources = LocalContext.current.resources
    val artwork = LocalBattleArtwork.current
    val density = LocalDensity.current.density

    Box(
        modifier
            .testTag("combat-background")
            .background(plan.mood.vignetteColor)
            .semantics { if (label != null) contentDescription = label }
            .graphicsLayer {
                val travel = if (reducedMotion) Offset.Zero else camera()
                scaleX = 1f + 0.011f * travel.y
                scaleY = scaleX
                translationX = (3.5f * travel.x).dp.toPx()
            }
    ) {
        BakedDioramaBackdropCanvas(
            plan = plan,
            groundY = groundY,
            worldBackground = worldBackground,
            resources = resources,
            artwork = artwork,
            density = density,
            waitForGroundBaseline = waitForGroundBaseline
        )
        HorizonAtmosphere(plan.mood.lighting, null, groundY, 0.72f, reducedMotion)
    }
}

@Composable
private fun BakedDioramaBackdropCanvas(
    plan: DioramaScenePlan,
    groundY: Float,
    worldBackground: Color,
    resources: Resources,
    artwork: BattleArtwork?,
    density: Float,
    waitForGroundBaseline: Boolean = false
) {
    var localBitmap by remember { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(localBitmap) {
        val owned = localBitmap
        onDispose {
            owned?.recycle()
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.coerceAtLeast(1)
        val heightPx = constraints.maxHeight.coerceAtLeast(1)
        val quantizedGround = resolveDioramaBakeGroundY(groundY, heightPx, waitForGroundBaseline)
        val cacheKey = quantizedGround?.let {
            "${plan.biome}:${plan.seed}:${plan.template}:${plan.mood}:$widthPx:$heightPx:$it"
        }

        val cached = remember(cacheKey, artwork) {
            cacheKey?.let { artwork?.cachedDiorama(it)?.asImageBitmap() }
        }
        var asyncBaked by remember(cacheKey, worldBackground, artwork) { mutableStateOf<ImageBitmap?>(null) }
        val baked = cached ?: asyncBaked

        LaunchedEffect(cacheKey, worldBackground, artwork, resources, density) {
            val key = cacheKey ?: return@LaunchedEffect
            val ground = quantizedGround ?: return@LaunchedEffect
            if (artwork != null) {
                if (localBitmap != null) localBitmap = null
                artwork.cachedDiorama(key)?.let {
                    asyncBaked = it.asImageBitmap()
                    return@LaunchedEffect
                }
                val bmp = withContext(Dispatchers.Default) {
                    artwork.getOrBakeDiorama(key) {
                        bakeStaticBackdropBitmap(
                            plan = plan,
                            targetW = widthPx,
                            targetH = heightPx,
                            groundYPx = ground.toFloat(),
                            resources = resources,
                            artwork = artwork,
                            density = density
                        )
                    }
                }
                asyncBaked = bmp.asImageBitmap()
            } else {
                var unownedLocal: Bitmap? = null
                try {
                    val created = withContext(Dispatchers.Default) {
                        bakeStaticBackdropBitmap(
                            plan = plan,
                            targetW = widthPx,
                            targetH = heightPx,
                            groundYPx = ground.toFloat(),
                            resources = resources,
                            artwork = null,
                            density = density
                        ).also { unownedLocal = it }
                    }
                    localBitmap = created
                    unownedLocal = null
                    asyncBaked = created.asImageBitmap()
                } catch (e: CancellationException) {
                    unownedLocal?.recycle()
                    throw e
                }
            }
        }

        val skyTintBrush = remember(plan.mood) {
            Brush.verticalGradient(
                0f to plan.mood.vignetteColor.copy(alpha = 0.52f),
                0.24f to plan.mood.skyWash.copy(alpha = 0.24f),
                0.55f to Color.Transparent
            )
        }
        val floorVignetteBrush = remember(plan.mood) {
            Brush.verticalGradient(
                0.68f to Color.Transparent,
                0.86f to plan.mood.vignetteColor.copy(alpha = 0.42f),
                1.00f to plan.mood.vignetteColor.copy(alpha = 0.78f)
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            if (baked != null) {
                drawImage(
                    image = baked,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                )
            }
            drawRect(skyTintBrush)
            drawRect(floorVignetteBrush)
        }
    }
}

private fun bakeStaticBackdropBitmap(
    plan: DioramaScenePlan,
    targetW: Int,
    targetH: Int,
    groundYPx: Float,
    resources: Resources,
    artwork: BattleArtwork?,
    density: Float
): Bitmap {
    val scaleFactor = min(1f, 1080f / targetW.toFloat())
    val w = (targetW * scaleFactor).roundToInt().coerceAtLeast(64)
    val h = (targetH * scaleFactor).roundToInt().coerceAtLeast(64)
    val floorFrontY = (groundYPx * scaleFactor).coerceIn(h * 0.46f, h * 0.72f)
    // Keep the horizon anchored cleanly in the 24%..36% DS band so 3-enemy scenes never squeeze into the bottom third
    val horizonY = (floorFrontY - 170f * density * scaleFactor).coerceIn(h * 0.24f, h * 0.36f)

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(plan.mood.vignetteColor.toArgb())

    fun loadBmp(resId: Int): Bitmap? = artwork?.bitmap(resId) ?: BitmapFactory.decodeResource(resources, resId)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // 1. Skyplate covering upper viewport down below the horizon
    loadBmp(plan.skyRes)?.let { sky ->
        val skyBottom = (horizonY + h * 0.14f).coerceAtMost(h.toFloat())
        val skyHeight = (w.toFloat() / sky.width.coerceAtLeast(1) * sky.height).coerceAtLeast(skyBottom)
        val matrix = Matrix()
        val sx = w.toFloat() / sky.width.coerceAtLeast(1)
        val sy = skyHeight / sky.height.coerceAtLeast(1)
        if (plan.flipSky) {
            matrix.setScale(-sx, sy)
            matrix.postTranslate(w.toFloat(), 0f)
        } else {
            matrix.setScale(sx, sy)
        }
        canvas.drawBitmap(sky, matrix, paint)
    }

    // 2. Horizon atmospheric veil so distant landmarks blend cleanly
    val fogPaint = Paint().apply {
        shader = android.graphics.LinearGradient(
            0f, horizonY - h * 0.14f,
            0f, horizonY + h * 0.08f,
            intArrayOf(
                Color.Transparent.toArgb(),
                plan.mood.horizonFog.copy(alpha = 0.56f).toArgb(),
                plan.mood.horizonFog.copy(alpha = 0.16f).toArgb()
            ),
            floatArrayOf(0f, 0.55f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), horizonY + h * 0.10f, fogPaint)

    // 3. Continuous stone floor bleeding from horizon all the way to 100% bottom edge (zero dark gap)
    loadBmp(plan.floorRes)?.let { floor ->
        val floorTop = (horizonY - h * 0.06f).coerceAtLeast(0f)
        val floorHeight = (h - floorTop).coerceAtLeast(1f)
        val matrix = Matrix()
        val sx = w.toFloat() / floor.width.coerceAtLeast(1)
        val sy = floorHeight / floor.height.coerceAtLeast(1)
        if (plan.flipFloor) {
            matrix.setScale(-sx, sy)
            matrix.postTranslate(w.toFloat(), floorTop)
        } else {
            matrix.setScale(sx, sy)
            matrix.postTranslate(0f, floorTop)
        }
        paint.colorFilter = PorterDuffColorFilter(
            blendTint(Color.White, plan.mood.floorTint, 0.22f).toArgb(),
            PorterDuff.Mode.MULTIPLY
        )
        canvas.drawBitmap(floor, matrix, paint)
        paint.colorFilter = null
    }

    // 4. Floor decals mapped cleanly into the courtyard depth range
    val rearY = (horizonY + (floorFrontY - horizonY) * 0.25f)
    val unitRefPx = (floorFrontY - rearY).coerceAtLeast(64f * scaleFactor) * 1.15f
    for (decal in plan.decals) {
        val bmp = loadBmp(decal.resId) ?: continue
        val dy = rearY + (floorFrontY - rearY) * decal.depth.coerceIn(0f, 1f)
        val targetWidth = w * 0.36f * decal.scale * (0.85f + 0.15f * decal.depth)
        val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
        val targetHeight = targetWidth * aspect
        val left = w * decal.x - targetWidth / 2f
        val top = dy - targetHeight * decal.anchorFootY
        val matrix = Matrix()
        val sx = targetWidth / bmp.width.coerceAtLeast(1)
        val sy = targetHeight / bmp.height.coerceAtLeast(1)
        if (decal.flipX) {
            matrix.setScale(-sx, sy)
            matrix.postTranslate(left + targetWidth, top)
        } else {
            matrix.setScale(sx, sy)
            matrix.postTranslate(left, top)
        }
        paint.alpha = (decal.alpha * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawBitmap(bmp, matrix, paint)
        paint.alpha = 255
    }

    // 5. Horizon landmarks / distant pillars treated with aerialVeil + mood tint
    for (prop in plan.horizonProps) {
        val bmp = loadBmp(prop.resId) ?: continue
        val targetHeight = (unitRefPx * prop.heightInUnits).coerceIn(h * 0.14f, h * 0.42f)
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
        val targetWidth = targetHeight * aspect
        val footY = horizonY + 18f * density * scaleFactor
        val left = w * prop.x - targetWidth / 2f
        val top = (footY - targetHeight * prop.anchorFootY).coerceAtLeast(h * 0.07f)

        // Soft 3:1 radial contact shadow at landmark base (no hard flat oval edge)
        val shadowRx = targetWidth * 0.38f
        val shadowRy = shadowRx * 0.33f
        val shadowCx = left + targetWidth * 0.5f
        val shadowCy = footY
        val shadowShader = android.graphics.RadialGradient(
            0f, 0f, 1f,
            intArrayOf(
                Color.Black.copy(alpha = 0.34f).toArgb(),
                Color.Black.copy(alpha = 0.14f).toArgb(),
                Color.Transparent.toArgb()
            ),
            floatArrayOf(0f, 0.52f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = shadowShader }
        canvas.save()
        canvas.translate(shadowCx, shadowCy)
        canvas.scale(shadowRx, shadowRy)
        canvas.drawCircle(0f, 0f, 1f, shadowPaint)
        canvas.restore()

        val matrix = Matrix()
        val sx = targetWidth / bmp.width.coerceAtLeast(1)
        val sy = targetHeight / bmp.height.coerceAtLeast(1)
        if (prop.flipX) {
            matrix.setScale(-sx, sy)
            matrix.postTranslate(left + targetWidth, top)
        } else {
            matrix.setScale(sx, sy)
            matrix.postTranslate(left, top)
        }
        val fogMix = aerialVeil(0f) + 0.14f
        val tintColor = blendTint(plan.mood.horizonFog, plan.mood.lighting.tint, 0.35f)
        paint.colorFilter = PorterDuffColorFilter(
            blendTint(Color.White, tintColor, fogMix).toArgb(),
            PorterDuff.Mode.MULTIPLY
        )
        paint.alpha = (prop.alpha * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawBitmap(bmp, matrix, paint)
        paint.colorFilter = null
        paint.alpha = 255
    }

    return out
}

private fun blendTint(base: Color, tint: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - t) + tint.red * t,
        green = base.green * (1f - t) + tint.green * t,
        blue = base.blue * (1f - t) + tint.blue * t,
        alpha = base.alpha
    )
}

/**
 * Passada 1 (dinâmica, Y-sorted): renderiza os props médios do diorama dentro de `enemy-ground-plane`
 * usando a mesma régua 1u, as mesmas linhas rearGroundY..frontGroundY e o mesmo LitEnemyPainter dos NPCs.
 */
@Composable
internal fun BoxScope.DioramaMidPropsLayer(
    plan: DioramaScenePlan,
    artWidth: Dp,
    rearFootY: Dp,
    frontFootY: Dp,
    unitHeightDp: Dp,
    lighting: ArenaLighting,
    reflection: Color?,
    reducedMotion: Boolean,
    cameraStrength: Float,
    cameraFocus: Float,
    effectProgress: () -> Float,
    shakeX: () -> Float,
    shakeY: () -> Float
) {
    val density = LocalDensity.current.density
    val artwork = LocalBattleArtwork.current
    for (prop in plan.midProps) {
        val depth = prop.depth.coerceIn(0f, 1f)
        val scale = EnemySceneTuning.rearScale + depth * (EnemySceneTuning.frontScale - EnemySceneTuning.rearScale)
        val bitmap = battleBitmapResource(prop.resId)
        val mirror = if (prop.flipX) -1f else 1f
        val lightShaderHolder = remember(prop.partId) {
            if (Build.VERSION.SDK_INT >= 33) runCatching { SpriteLightShaderHolder() }.getOrNull() else null
        }
        val bitmapShader = remember(artwork, bitmap) { artwork?.bitmapShader(bitmap.asAndroidBitmap()) }
        val painter = remember(bitmap, lighting, depth, mirror, reflection, lightShaderHolder, bitmapShader) {
            LitEnemyPainter(bitmap, lighting, depth, mirror, reflection, lightShaderHolder, bitmapShader)
        }
        val aspect = painter.intrinsicSize.let {
            if (it.height > 0f) it.width / it.height else 0.7f
        }
        val propHeight = (unitHeightDp * prop.heightInUnits * scale).coerceAtLeast(24.dp)
        val propWidth = propHeight * aspect
        val footY = rearFootY + (frontFootY - rearFootY) * depth
        val x = (artWidth * prop.x - propWidth / 2f).coerceIn(0.dp, (artWidth - propWidth).coerceAtLeast(0.dp))
        val y = footY - propHeight * prop.anchorFootY
        val zOrder = BattleLayer.SPRITES + depth * 0.25f

        Box(
            Modifier
                .offset(x = x, y = y)
                .size(propWidth, propHeight)
                .zIndex(zOrder)
                .testTag("diorama-prop:${prop.partId}")
                .graphicsLayer {
                    val push = if (!reducedMotion && cameraStrength > 0f) {
                        br.com.ressonancia.prototype.ui.arenaCameraPush(effectProgress()) * cameraStrength
                    } else 0f
                    scaleX = 1f + 0.068f * push
                    scaleY = scaleX
                    translationX = (16f * (cameraFocus - 0.5f) * push + shakeX()).dp.toPx()
                    translationY = shakeY().dp.toPx()
                }
                .drawWithCache {
                    val shadow = Brush.radialGradient(
                        0f to Color.Black.copy(alpha = 0.60f),
                        0.50f to Color.Black.copy(alpha = 0.30f),
                        1f to Color.Transparent,
                        center = Offset.Zero,
                        radius = 1f
                    )
                    val bounce = reflection?.let {
                        Brush.radialGradient(listOf(it.copy(alpha = 0.34f), Color.Transparent), Offset.Zero, 1f)
                    }
                    onDrawBehind {
                        val contactY = size.height * prop.anchorFootY
                        val center = Offset(size.width * 0.5f, contactY)
                        val baseRadius = size.width * 0.44f + 3f * density
                        val flat = min(6f * density, baseRadius * 0.24f)
                        drawEnemyCastShadow(shadow, center, size.width, size.height, 0f, 0.72f, lighting.castDirection)
                        if (bounce != null) {
                            drawArenaLightEllipse(bounce, center, baseRadius * 1.15f, flat * 2.2f, 0.75f, BlendMode.Screen)
                        }
                        drawArenaLightEllipse(shadow, center, baseRadius, flat, 0.72f)
                    }
                }
        ) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = mirror }
            )
        }
    }
}

/**
 * Passada 2 (primeiro plano / lente): elementos escurecidos nos cantos inferiores extremos para reforçar
 * profundidade em primeira pessoa sem interceptar toques nem cobrir retratos ou cartas.
 */
@Composable
internal fun BoxScope.DioramaNearFrameLayer(
    plan: DioramaScenePlan,
    reducedMotion: Boolean,
    cameraStrength: Float,
    cameraFocus: Float,
    effectProgress: () -> Float
) {
    val frames = plan.nearFrames
    if (frames.isEmpty()) return
    for (frame in frames) {
        val painter = battleBitmapPainter(frame.resId)
        val isLeft = frame.x < 0.5f
        val widthDp = (76f * frame.scale).dp
        val heightDp = (88f * frame.scale).dp
        Box(
            Modifier
                .align(if (isLeft) androidx.compose.ui.Alignment.BottomStart else androidx.compose.ui.Alignment.BottomEnd)
                .size(widthDp, heightDp)
                .zIndex(BattleLayer.IMPACT)
                .graphicsLayer {
                    val push = if (!reducedMotion && cameraStrength > 0f) {
                        br.com.ressonancia.prototype.ui.arenaCameraPush(effectProgress()) * cameraStrength
                    } else 0f
                    scaleX = 1f + 0.11f * push
                    scaleY = scaleX
                    translationX = (28f * (cameraFocus - 0.5f) * push).dp.toPx()
                    alpha = frame.alpha * 0.88f
                }
        ) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
