package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.roundToInt

/** Captures the compositor output without asking the paused Compose test clock to redraw. */
internal fun deviceScreenshot(): Bitmap {
    val bitmap = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()) {
        "A tela de teste não pôde ser capturada"
    }
    if (bitmap.config == Bitmap.Config.ARGB_8888) return bitmap
    return checkNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false))
}

internal fun SemanticsNodeInteraction.captureFromDisplay(): Bitmap {
    val node = fetchSemanticsNode()
    val origin = node.layoutInfo.coordinates.localToScreen(Offset.Zero)
    val screen = deviceScreenshot()
    val left = origin.x.roundToInt().coerceIn(0, screen.width - 1)
    val top = origin.y.roundToInt().coerceIn(0, screen.height - 1)
    val width = node.size.width.coerceIn(1, screen.width - left)
    val height = node.size.height.coerceIn(1, screen.height - top)
    return Bitmap.createBitmap(screen, left, top, width, height)
}
