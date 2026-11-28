package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Render-time nine-slice: corner engraving stays the same size as a panel grows. */
@Composable
internal fun Modifier.paintedMaterial(resource: Int, parchment: Boolean = false, button: Boolean = false, alpha: Float = 1f): Modifier {
    val bitmap = battleBitmapResource(resource)
    return drawWithCache {
        val top = (bitmap.height * if (button) .13f else if (parchment) .105f else .04f).roundToInt()
        val bottom = (bitmap.height * if (button) .83f else if (parchment) .90f else .93f).roundToInt()
        val side = (bitmap.width * if (button) .20f else .14f).roundToInt()
        val cap = ((bottom - top) * .21f).roundToInt()
        val cornerX = (if (button) 24.dp.toPx() else 13.dp.toPx()).coerceAtMost(size.width / 3)
        val cornerY = (if (button) 12.dp.toPx() else 13.dp.toPx()).coerceAtMost(size.height / 3)
        val sx = intArrayOf(0, side, bitmap.width - side, bitmap.width)
        val sy = intArrayOf(top, top + cap, bottom - cap, bottom)
        val dx = intArrayOf(0, cornerX.roundToInt(), (size.width - cornerX).roundToInt(), size.width.roundToInt())
        val dy = intArrayOf(0, cornerY.roundToInt(), (size.height - cornerY).roundToInt(), size.height.roundToInt())
        onDrawBehind {
            for (row in 0..2) for (col in 0..2) {
                val target = IntSize(dx[col + 1] - dx[col], dy[row + 1] - dy[row])
                if (target.width > 0 && target.height > 0) drawImage(bitmap,
                    srcOffset = IntOffset(sx[col], sy[row]), srcSize = IntSize(sx[col + 1] - sx[col], sy[row + 1] - sy[row]),
                    dstOffset = IntOffset(dx[col], dy[row]), dstSize = target, alpha = alpha)
            }
        }
    }
}

@Composable
internal fun ParchmentPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val world = LocalWorldVisualTheme.current
    Column(modifier.paintedMaterial(world.assets.parchmentPanelRes, parchment = true)
        .padding(horizontal = 18.dp, vertical = 16.dp), content = content)
}
