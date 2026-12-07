package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ícones vetoriais mínimos de interface (A1): substituem caracteres Unicode mantendo o traço uniforme entre aparelhos. */
internal enum class UiGlyph {
    CHECK,
    RADIO_UNSELECTED,
    HELP_QUESTION,
    CHEVRON_RIGHT,
    LEVEL_UP_ARROW,
    PLAY,
    PAUSE
}

@Composable
internal fun UiGlyphIcon(
    glyph: UiGlyph,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Dp = 1.8.dp
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = strokeWidthDp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            UiGlyph.CHECK -> {
                val path = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.74f)
                    lineTo(w * 0.82f, h * 0.28f)
                }
                drawPath(path, tint, style = stroke)
            }
            UiGlyph.RADIO_UNSELECTED -> {
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.38f,
                    style = Stroke(width = strokeWidth * 0.85f)
                )
            }
            UiGlyph.HELP_QUESTION -> {
                val path = Path().apply {
                    moveTo(w * 0.32f, h * 0.34f)
                    cubicTo(w * 0.32f, h * 0.14f, w * 0.68f, h * 0.14f, w * 0.68f, h * 0.34f)
                    cubicTo(w * 0.68f, h * 0.46f, w * 0.50f, h * 0.48f, w * 0.50f, h * 0.60f)
                }
                drawPath(path, tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = (strokeWidth * 0.65f).coerceAtLeast(1.2f),
                    center = Offset(w * 0.50f, h * 0.79f)
                )
            }
            UiGlyph.CHEVRON_RIGHT -> {
                val path = Path().apply {
                    moveTo(w * 0.36f, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.36f, h * 0.78f)
                }
                drawPath(path, tint, style = stroke)
            }
            UiGlyph.LEVEL_UP_ARROW -> {
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.84f, h * 0.78f)
                    lineTo(w * 0.16f, h * 0.78f)
                    close()
                }
                drawPath(path, tint)
            }
            UiGlyph.PLAY -> {
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.20f)
                    lineTo(w * 0.78f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.80f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            UiGlyph.PAUSE -> {
                val barStroke = strokeWidth * 1.15f
                drawLine(
                    color = tint,
                    start = Offset(w * 0.34f, h * 0.22f),
                    end = Offset(w * 0.34f, h * 0.78f),
                    strokeWidth = barStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.66f, h * 0.22f),
                    end = Offset(w * 0.66f, h * 0.78f),
                    strokeWidth = barStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
