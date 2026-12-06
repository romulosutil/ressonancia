package br.com.ressonancia.prototype.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * D4-FIX (0.7.0-beta.2): um rótulo curto que nunca parte uma palavra no meio nem é cortado. Com a fonte do sistema grande (1,3 e 1,5
 * a 360 dp), "Montar deck", "Desbloquear", "Alternativa", os nomes das cartas no deck e "Bronze" não cabiam na largura fixa e o Android
 * quebrava a palavra ("Mont/ar") ou elidia ("Alternativ"). Aqui o texto sai no tamanho pedido sempre que cabe (a 100 % nada muda: o
 * [Text] recebe as mesmas restrições de antes); só quando uma palavra não cabe na largura, ou as linhas passam de [maxLines] ou da
 * altura, o tamanho efetivo **deste** rótulo desce em passos de 5 % até caber (piso [minScale]). O resto da tela segue a fonte do sistema.
 *
 * Não usa `BoxWithConstraints` (subcomposição), porque os botões do jogo medem o conteúdo por tamanho intrínseco. A largura
 * intrínseca máxima informada é a do texto no tamanho pedido, para a largura que o pai dá não depender da escala escolhida (sem
 * oscilação). As restrições chegam na medição; a escala é recomposta uma vez e o quadro intermediário não é desenhado.
 */
@Composable
internal fun WordSafeText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    minScale: Float = MIN_WORD_SAFE_SCALE,
    style: TextStyle = LocalTextStyle.current,
    textModifier: Modifier = Modifier
) {
    val merged = style.merge(TextStyle(fontSize = fontSize, fontWeight = fontWeight, lineHeight = lineHeight,
        textAlign = textAlign ?: TextAlign.Unspecified))
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val audit = LocalWordSafeTextAudit.current
    // Só os máximos importam para caber; os mínimos variam à toa (ex.: largura fixa por intrínseco).
    var limits by remember { mutableStateOf<Constraints?>(null) }
    val composedFor = limits
    val readyFor = remember { mutableStateOf<Constraints?>(null) }
    SideEffect { readyFor.value = composedFor }
    val scale = remember(text, merged, composedFor, maxLines, density, minScale) {
        if (composedFor == null) 1f else {
            var s = 1f
            while (s > minScale + 1e-3f) {
                val layout = measurer.measure(text, merged.scaledBy(s), TextOverflow.Clip, softWrap = true, maxLines = maxLines,
                    constraints = composedFor, density = density)
                if (!layout.hasVisualOverflow && !splitsAWord(text.text, (0 until layout.lineCount).map { layout.getLineEnd(it) })) break
                s -= WORD_SAFE_STEP
            }
            s.coerceAtLeast(minScale)
        }
    }
    val baseSingleLineWidth = remember(text, merged, density) {
        measurer.measure(text, merged, softWrap = false, density = density).size.width
    }
    val policy = object : MeasurePolicy {
        override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
            val normalized = Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
            if (limits != normalized) limits = normalized
            val placeable = measurables.first().measure(constraints)
            return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) =
            maxOf(baseSingleLineWidth, measurables.first().maxIntrinsicWidth(height))
        override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) =
            measurables.first().minIntrinsicWidth(height)
        override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) =
            measurables.first().minIntrinsicHeight(width)
        override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) =
            measurables.first().maxIntrinsicHeight(width)
    }
    Layout(
        content = {
            Text(text, modifier = textModifier, style = merged.scaledBy(scale), color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout -> if (composedFor != null && limits == composedFor) audit?.invoke(WordSafeTextReport(text.text, scale, layout)) })
        },
        // O quadro medido com restrições novas e escala ainda antiga não é desenhado (no máximo um quadro).
        modifier = modifier.drawWithContent {
            val currentReady = readyFor.value
            val currentLimits = limits
            if (currentReady != null && currentLimits == currentReady) drawContent()
        },
        measurePolicy = policy
    )
}

@Composable
internal fun WordSafeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    minScale: Float = MIN_WORD_SAFE_SCALE,
    style: TextStyle = LocalTextStyle.current,
    textModifier: Modifier = Modifier
) = WordSafeText(AnnotatedString(text), modifier, color, fontSize, fontWeight, lineHeight, textAlign, maxLines, minScale, style, textModifier)

internal const val MIN_WORD_SAFE_SCALE = 0.5f
private const val WORD_SAFE_STEP = 0.05f

/** Escala só tamanhos absolutos: um entrelinha em `em` já acompanha o tamanho da fonte. */
private fun TextStyle.scaledBy(scale: Float): TextStyle {
    if (scale == 1f) return this
    val size = if (fontSize.isSp) fontSize else 14.sp
    return copy(fontSize = size * scale, lineHeight = if (lineHeight.isSp) lineHeight * scale else lineHeight)
}

/**
 * Verdadeiro se alguma quebra de linha cai no meio de uma palavra: [lineEnds] são os fins de linha (exclusivos) do layout, e uma
 * quebra legítima termina em espaço ou em `\n` (ou começa num espaço). Puro, para teste em JVM.
 */
internal fun splitsAWord(text: String, lineEnds: List<Int>): Boolean = lineEnds.dropLast(1).any { end ->
    end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace()
}

/** O que cada [WordSafeText] desenhou: o texto, a escala aplicada (1 = tamanho pedido) e o layout final. Só testes leem. */
internal data class WordSafeTextReport(val text: String, val scale: Float, val layout: TextLayoutResult)

/** Gancho de teste: nulo no app; um teste instrumentado o provê para auditar todos os rótulos [WordSafeText] da tela. */
internal val LocalWordSafeTextAudit = staticCompositionLocalOf<((WordSafeTextReport) -> Unit)?> { null }
