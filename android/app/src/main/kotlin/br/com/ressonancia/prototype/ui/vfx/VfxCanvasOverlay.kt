package br.com.ressonancia.prototype.ui.vfx

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.prototype.ui.BATTLE_IMPACT
import br.com.ressonancia.prototype.ui.GameDisplayFont
import br.com.ressonancia.prototype.ui.LocalWorldVisualTheme
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Camada transparente sobreposta à arena de combate para renderizar partículas,
 * fitas Bézier 2.5D e shaders AGSL a 60 fps sem bloquear interações de toque.
 */
@Composable
internal fun VfxCanvasOverlay(
    cue: VfxCue,
    progress: () -> Float,
    flash: () -> Float,
    modifier: Modifier = Modifier
) {
    val sharedKit = LocalVfxRenderKit.current
    val density = LocalDensity.current.density
    val sprites = if (sharedKit != null) null else rememberVfxSprites()
    val kit = sharedKit ?: remember(density, sprites) { VfxRenderKit(density, sprites) }
    Canvas(modifier = modifier) {
        drawVfxCue(cue.copy(progress = progress(), flashStrength = flash()), kit)
    }
}

/**
 * Overlay dedicado aos números flutuantes estilizados (Dano, Guarda, Cura e Bloqueado)
 * com física de mola subamortecida e arco ascendente sutil.
 */
@Composable
internal fun VfxFloatingNumbersOverlay(
    numbers: List<VfxFloatingNumber>,
    target: Offset,
    progress: () -> Float,
    reducedMotion: Boolean,
    artWidth: Dp,
    viewportTopPx: Float,
    viewportBottomPx: Float,
    modifier: Modifier = Modifier
) {
    if (numbers.isEmpty()) return
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current
    val fontScale = density.fontScale.coerceAtLeast(1f)
    val popupWidth = minOf(126.dp * fontScale, artWidth * .62f)
    val halfWidthPx = with(density) { popupWidth.toPx() } / 2f
    val lineCount = numbers.size
    val popupHeight = 25.dp * (fontScale * lineCount)
    val popupHeightPx = with(density) { popupHeight.toPx() }
    val artWidthPx = with(density) { artWidth.toPx() }
    val risePx = minOf(
        with(density) { 28.dp.toPx() },
        (viewportBottomPx - viewportTopPx - popupHeightPx).coerceAtLeast(0f) * 0.68f
    )
    val margin = with(density) { 8.dp.toPx() }
    val popMargin = popupHeightPx * .10f + margin
    val minY = viewportTopPx + popupHeightPx / 2f + risePx + popMargin
    val maxY = viewportBottomPx - popupHeightPx / 2f - popMargin
    val anchor = Offset(
        x = target.x.coerceIn(halfWidthPx * 1.2f + margin, maxOf(halfWidthPx * 1.2f + margin, artWidthPx - halfWidthPx * 1.2f - margin)),
        y = (target.y - popupHeightPx / 2f - margin).coerceIn(
            minOf(minY, maxY).coerceAtLeast(viewportTopPx),
            maxY.coerceAtLeast(viewportTopPx)
        )
    )

    val annotated = remember(numbers) {
        buildAnnotatedString {
            numbers.forEachIndexed { index, item ->
                if (index > 0) append('\n')
                val color = when (item.kind) {
                    VfxPopupKind.DAMAGE -> VfxPalette.DamageText
                    VfxPopupKind.GUARD_LOST -> VfxPalette.GuardText
                    VfxPopupKind.GUARD_GAINED -> VfxPalette.GuardGainText
                    VfxPopupKind.HEAL -> VfxPalette.HealText
                    VfxPopupKind.BLOCKED -> VfxPalette.BlockedText
                }
                withStyle(SpanStyle(color = color)) {
                    append(item.text)
                }
            }
        }
    }

    val primaryKind = numbers.first().kind
    val shadowColor = when (primaryKind) {
        VfxPopupKind.DAMAGE -> VfxPalette.DamageGlow
        VfxPopupKind.GUARD_LOST, VfxPopupKind.GUARD_GAINED -> VfxPalette.GuardGlow
        VfxPopupKind.HEAL -> VfxPalette.HealGlow
        VfxPopupKind.BLOCKED -> VfxPalette.TextOutline
    }
    val peakEmphasis = numbers.maxOf { it.emphasis }

    Box(modifier = modifier) {
        val halo = remember(shadowColor) {
            Brush.radialGradient(0f to Color(0xCC10090B), .50f to shadowColor.copy(alpha = .28f),
                1f to Color.Transparent, center = Offset.Zero, radius = 1f)
        }
        Canvas(Modifier.matchParentSize()) {
            val t = if (reducedMotion) 0f else ((progress() - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)).coerceIn(0f, 1f)
            val rise = if (reducedMotion) 0f else risePx * vfxEaseOutCubic(t)
            drawUnitRadial(halo, anchor - Offset(0f, rise), halfWidthPx * .91f,
                popupHeightPx * .78f, .88f - t * .40f)
        }
        Text(
            text = annotated,
            color = world.text,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            fontFamily = GameDisplayFont,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(
                shadow = Shadow(
                    color = VfxPalette.TextOutline,
                    offset = Offset(1.2f, 2.2f),
                    blurRadius = 6f
                )
            ),
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (anchor.x - popupWidth.toPx() / 2f).roundToInt(),
                        y = (anchor.y - popupHeight.toPx() / 2f).roundToInt()
                    )
                }
                .size(popupWidth, popupHeight)
                .graphicsLayer {
                    if (!reducedMotion) {
                        val t = ((progress() - BATTLE_IMPACT) / (1f - BATTLE_IMPACT)).coerceIn(0f, 1f)
                        val spring = vfxSpringPop(t)
                        val riseCurve = vfxEaseOutCubic(t)
                        translationY = -risePx * riseCurve
                        translationX = sin(t * kotlin.math.PI.toFloat()) * 4.dp.toPx() *
                            if (primaryKind == VfxPopupKind.DAMAGE) 1f else -0.5f
                        val popBoost = (1f + peakEmphasis) * (0.76f + 0.34f * spring)
                        scaleX = popBoost.coerceIn(0.82f, 1.18f)
                        scaleY = scaleX
                        alpha = if (t < 0.72f) 1f else (1f - (t - 0.72f) / 0.28f * 0.55f).coerceIn(0.45f, 1f)
                    } else {
                        shadowElevation = 0f
                    }
                }
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                }
                .testTag("impact-feedback")
        )

    }
}

/**
 * Camada de celebração visual executada ao concluir a sequência do turno ou vencer a luta.
 */
@Composable
internal fun VfxCompletionOverlay(
    victory: Boolean,
    reducedMotion: Boolean,
    motionRunning: Boolean,
    modifier: Modifier = Modifier,
    floorYFraction: Float = 0.86f
) {
    val clockState = remember(victory) { mutableFloatStateOf(if (reducedMotion || !motionRunning) 0.35f else 0f) }
    var finished by remember(victory) { mutableStateOf(false) }
    LaunchedEffect(victory, reducedMotion, motionRunning) {
        if (reducedMotion || !motionRunning) {
            if (victory) clockState.floatValue = 0.35f
            return@LaunchedEffect
        }
        if (finished) return@LaunchedEffect
        val cycleMs = if (victory) 2800f else 900f
        var previous = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - previous) / 1_000_000f
            previous = now
            if (victory) {
                clockState.floatValue = (clockState.floatValue + dt / cycleMs) % 1f
            } else {
                val next = (clockState.floatValue + dt / cycleMs).coerceAtMost(1f)
                clockState.floatValue = next
                if (next >= 1f) {
                    finished = true
                    break
                }
            }
        }
    }
    if (!victory && !reducedMotion && finished) return
    val sharedKit = LocalVfxRenderKit.current
    val density = LocalDensity.current.density
    val sprites = if (sharedKit != null) null else rememberVfxSprites()
    val kit = sharedKit ?: remember(density, sprites) { VfxRenderKit(density, sprites) }
    Canvas(modifier = modifier) {
        val groundY = size.height * floorYFraction
        val center = Offset(size.width * 0.5f, groundY * .57f)
        val cue = VfxCue(
            kind = if (victory) VfxEffectKind.VICTORY_CELEBRATION else VfxEffectKind.SEQUENCE_COMPLETE,
            origin = center,
            target = center,
            groundOriginY = groundY,
            groundTargetY = groundY,
            progress = clockState.floatValue,
            reducedMotion = reducedMotion,
            seed = if (victory) 777 else 333
        )
        drawVfxCue(cue, kit)
    }
}
