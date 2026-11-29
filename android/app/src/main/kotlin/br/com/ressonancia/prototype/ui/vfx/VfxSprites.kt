package br.com.ressonancia.prototype.ui.vfx

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import br.com.ressonancia.prototype.R
import br.com.ressonancia.core.model.CardType
import br.com.ressonancia.prototype.ui.BattleArtwork
import br.com.ressonancia.prototype.ui.LocalBattleArtwork
import kotlin.math.roundToInt

/**
 * Sprites 2D pintados de VFX carregados uma única vez e desenhados sem alocações por frame.
 */
internal class VfxSprites(
    val flameSlash: ImageBitmap,
    val emberBurst: ImageBitmap,
    val iceShatter: ImageBitmap,
    val bossCleave: ImageBitmap,
    val beastClaw: ImageBitmap,
    val seismicImpact: ImageBitmap,
    val hitSparks: ImageBitmap,
    val arcaneAura: ImageBitmap
)

internal val VFX_SPRITE_DRAWABLE_RES: List<Int> = listOf(
    R.drawable.vfx_flame_slash,
    R.drawable.vfx_ember_burst,
    R.drawable.vfx_ice_shatter,
    R.drawable.vfx_boss_cleave,
    R.drawable.vfx_beast_claw,
    R.drawable.vfx_seismic_impact,
    R.drawable.vfx_hit_sparks,
    R.drawable.vfx_arcane_aura
)

internal val ROLE_ICON_PAINTED_RES: List<Int> = listOf(
    R.drawable.ic_role_attack_painted,
    R.drawable.ic_role_defense_painted,
    R.drawable.ic_role_control_painted,
    R.drawable.ic_role_inspiration_painted,
    R.drawable.ic_role_bridge_painted
)

internal fun paintedRoleIconRes(type: CardType): Int = when (type) {
    CardType.ATTACK -> R.drawable.ic_role_attack_painted
    CardType.POSTURE, CardType.GUARD -> R.drawable.ic_role_defense_painted
    CardType.CONTROL -> R.drawable.ic_role_control_painted
    CardType.INSPIRATION, CardType.ULTIMATE -> R.drawable.ic_role_inspiration_painted
    CardType.BRIDGE -> R.drawable.ic_role_bridge_painted
}

internal fun loadVfxSprites(resources: Resources, artwork: BattleArtwork? = null): VfxSprites? = runCatching {
    fun decode(resId: Int): ImageBitmap {
        val bmp = artwork?.bitmap(resId)
            ?: BitmapFactory.decodeResource(resources, resId)
            ?: error("Falha ao decodificar sprite VFX: $resId")
        return bmp.asImageBitmap()
    }
    VfxSprites(
        flameSlash = decode(R.drawable.vfx_flame_slash),
        emberBurst = decode(R.drawable.vfx_ember_burst),
        iceShatter = decode(R.drawable.vfx_ice_shatter),
        bossCleave = decode(R.drawable.vfx_boss_cleave),
        beastClaw = decode(R.drawable.vfx_beast_claw),
        seismicImpact = decode(R.drawable.vfx_seismic_impact),
        hitSparks = decode(R.drawable.vfx_hit_sparks),
        arcaneAura = decode(R.drawable.vfx_arcane_aura)
    )
}.getOrNull()

@Composable
internal fun rememberVfxSprites(): VfxSprites? {
    val resources = LocalContext.current.resources
    val artwork = LocalBattleArtwork.current
    return remember(resources, artwork) { loadVfxSprites(resources, artwork) }
}

/** Desenha um sprite VFX centrado em [center] com rotação, espelhamento e tinta opcionais. */
internal fun DrawScope.drawVfxSprite(
    image: ImageBitmap,
    center: Offset,
    widthPx: Float,
    heightPx: Float = widthPx,
    rotationDeg: Float = 0f,
    flipX: Float = 1f,
    flipY: Float = 1f,
    alpha: Float = 1f,
    blendMode: BlendMode = BlendMode.SrcOver,
    tint: Color? = null
) {
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    val w = widthPx.roundToInt()
    val h = heightPx.roundToInt()
    if (clampedAlpha <= 0.005f || w <= 1 || h <= 1) return
    val filter = tint?.let { ColorFilter.tint(it, BlendMode.Modulate) }
    translate(center.x, center.y) {
        rotate(rotationDeg, Offset.Zero) {
            scale(flipX, flipY, Offset.Zero) {
                drawImage(
                    image = image,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(image.width, image.height),
                    dstOffset = IntOffset(-w / 2, -h / 2),
                    dstSize = IntSize(w, h),
                    alpha = clampedAlpha,
                    colorFilter = filter,
                    blendMode = blendMode,
                    filterQuality = FilterQuality.Medium
                )
            }
        }
    }
}

/**
 * Desenha um sprite de corte/golpe com revelação progressiva [sweep] (0f..1f) ao longo do eixo local X,
 * preservando textura pictórica e pontas afiladas do asset pintado.
 */
internal fun DrawScope.drawVfxSweepSprite(
    image: ImageBitmap,
    center: Offset,
    widthPx: Float,
    heightPx: Float = widthPx,
    sweep: Float = 1f,
    rotationDeg: Float = 0f,
    flipX: Float = 1f,
    flipY: Float = 1f,
    alpha: Float = 1f,
    blendMode: BlendMode = BlendMode.SrcOver,
    tint: Color? = null
) {
    val clampedSweep = sweep.coerceIn(0f, 1f)
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    val w = widthPx.roundToInt()
    val h = heightPx.roundToInt()
    if (clampedSweep <= 0.02f || clampedAlpha <= 0.005f || w <= 1 || h <= 1) return
    val halfW = w * 0.5f
    val halfH = h * 0.5f
    val filter = tint?.let { ColorFilter.tint(it, BlendMode.Modulate) }
    translate(center.x, center.y) {
        rotate(rotationDeg, Offset.Zero) {
            scale(flipX, flipY, Offset.Zero) {
                clipRect(
                    left = -halfW,
                    top = -halfH,
                    right = -halfW + w * clampedSweep,
                    bottom = halfH
                ) {
                    drawImage(
                        image = image,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(image.width, image.height),
                        dstOffset = IntOffset(-w / 2, -h / 2),
                        dstSize = IntSize(w, h),
                        alpha = clampedAlpha,
                        colorFilter = filter,
                        blendMode = blendMode,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
        }
    }
}
