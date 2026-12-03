package br.com.ressonancia.prototype.ui

import android.graphics.BitmapShader
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.vfx.SpriteLightShaderHolder
import br.com.ressonancia.prototype.ui.vfx.spriteLightShader

/** A pintura identifica a luz. Vila e ruínas compartilham o material do chão. */
internal enum class ArenaLighting(val tint: Color, val sourceX: Float) {
    VILLAGE(Color(0xFFF4C58F), .24f),
    ROAD(Color(0xFFFFC077), .24f),
    CINDERS(Color(0xFFFFAC68), .24f),
    RUINS(Color(0xFFACCBDB), .31f),
    RUINS_EMBER(Color(0xFFE6B89C), .28f),
    RUINS_ECLIPSE(Color(0xFF8EBCE0), .68f),
    ARCANE(VolteriaPalette.Cyan, .73f);

    val castDirection get() = if (sourceX < .5f) 1f else -1f

    companion object {
        fun of(resource: Int) = when {
            VolteriaBackdrop.ofRes(resource) != null -> ARCANE
            resource == R.drawable.bg_kael_arena_v2 || resource == R.drawable.bg_kael_combat -> CINDERS
            resource == R.drawable.bg_ato4_ruinas_sentinela || resource == R.drawable.bg_rastros_combat -> RUINS
            resource == R.drawable.bg_ato2_estrada_brasas -> ROAD
            else -> VILLAGE
        }
    }
}

internal fun aerialVeil(depth: Float) = .025f + (1f - depth.coerceIn(0f, 1f)) * .095f

/** Uma passagem sobre a própria textura, inclusive nas poses espelhadas e nas skins de Voltéria. */
internal class LitEnemyPainter(
    image: ImageBitmap,
    lighting: ArenaLighting,
    depth: Float,
    mirror: Float,
    reflection: Color?,
    shaderHolder: SpriteLightShaderHolder? = null,
    bitmapShader: BitmapShader? = null
) : Painter() {
    override val intrinsicSize = Size(image.width.toFloat(), image.height.toFloat())
    private val width = intrinsicSize.width
    private val height = intrinsicSize.height
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val texture = bitmapShader ?: BitmapShader(image.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val direction = lighting.castDirection * mirror
    private val air = aerialVeil(depth)
    private val bright = reflection?.let { lerp(lighting.tint, it, .67f) } ?: lighting.tint
    private val sideWash = LinearGradient(
        if (direction > 0f) 0f else width, height * .15f,
        if (direction > 0f) width else 0f, height * .78f,
        bright.copy(alpha = air + if (reflection == null) .14f else .30f).toArgb(),
        lighting.tint.copy(alpha = air).toArgb(), Shader.TileMode.CLAMP
    )
    private val fallback = ComposeShader(texture, sideWash, PorterDuff.Mode.SRC_ATOP)
    private val relit = if (Build.VERSION.SDK_INT >= 33) {
        if (shaderHolder != null) shaderHolder.configure(texture, width, height, direction, air, lighting.tint, reflection)
        else runCatching { spriteLightShader(texture, width, height, direction, air, lighting.tint, reflection) }.getOrNull()
    } else null

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        ink.colorFilter = colorFilter?.asAndroidColorFilter()
        return true
    }

    override fun applyAlpha(alpha: Float): Boolean {
        ink.alpha = (alpha * 255f).toInt()
        return true
    }

    override fun DrawScope.onDraw() {
        val canvas = drawContext.canvas.nativeCanvas
        ink.shader = if (canvas.isHardwareAccelerated) relit ?: fallback else fallback
        scale(size.width / width, size.height / height, Offset.Zero) {
            canvas.drawRect(0f, 0f, width, height, ink)
        }
    }
}
