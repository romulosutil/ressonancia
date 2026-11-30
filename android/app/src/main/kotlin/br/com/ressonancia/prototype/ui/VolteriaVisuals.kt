package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.prototype.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Voltéria without new art (0.6.0 Etapa 4, B4.9): its palette (cartas-mundos §2.2), its world theme, the act backdrops drawn in Compose
 * (gradient and neon lines, no text) and the tint of the enemy skins over their profile's sprites. Brasa (#F28A38) and Luz do Elo
 * (#FFD879) stay the heroes' own: nothing here uses them. Presentation only; the engine never reads any of it.
 */
internal object VolteriaPalette {
    val Indigo = Color(0xFF1B1F3B)
    val Cyan = Color(0xFF3FD6E0)
    val Magenta = Color(0xFFD9479A)
    val Chrome = Color(0xFF9AA6B2)
    val Asphalt = Color(0xFF2E3440)
}

/**
 * The world theme of Voltéria: the indigo and asphalt surfaces, chrome for the quiet text, cyan as the accent and magenta as the second
 * colour. The card role colours, the ranks and the gold of the rewards are the heroes' and the profile's, so they stay Solvarra's.
 */
val VolteriaVisualTheme = SolvarraVisualTheme.copy(
    name = "Voltéria",
    background = VolteriaPalette.Indigo,
    surface = lerp(VolteriaPalette.Indigo, VolteriaPalette.Asphalt, .55f).copy(alpha = .94f),
    muted = VolteriaPalette.Chrome,
    accent = VolteriaPalette.Cyan,
    secondary = VolteriaPalette.Magenta
)

/** The world theme of era [eraId]: Voltéria's for the future, Solvarra's for the Presente (and anything else). */
internal fun worldThemeForEra(eraId: String?): WorldVisualTheme =
    if (eraId == EraCatalogue.FUTURO_VOLTERIA) VolteriaVisualTheme else SolvarraVisualTheme

/** The era of the act a journey is in, or null (classic adventures, unknown definitions). */
internal fun AdventureState.journeyEraId(): String? {
    val j = journey ?: return null
    val definition = JourneyCatalogue.definitionOrNull(j.definitionId) ?: return null
    return definition.eraIdOf(j.actIndex.coerceIn(definition.acts.indices))
}

/**
 * The five act backdrops of Voltéria (B4.9), one per scene of [SiteCatalogue][br.com.ressonancia.core.content.SiteCatalogue]. [res] is a
 * flat vector that only identifies the backdrop where the screens pass drawable ids around; every screen draws it in Compose
 * ([backdropPainter], [drawVolteriaBackdrop]). Each keeps its site's anchor (eras-e-economia §3.2) as a line drawing.
 */
internal enum class VolteriaBackdrop(val sceneId: String, val res: Int, val combatPainting: Int) {
    /** Distrito Velho: the station roof, the rails, rain on neon and the round square with the well. */
    ESTACAO("volteria_estacao", R.drawable.bg_volteria_estacao, R.drawable.arena_volteria_estacao),
    /** Avenida de Neon: the viaduct's arch over the dry riverbed, signs on the buildings. */
    AVENIDA_NEON("volteria_avenida_neon", R.drawable.bg_volteria_avenida_neon, R.drawable.arena_volteria_avenida_neon),
    /** Oficina de Maia: the bench under the patched awning, a string of lights. */
    OFICINA_MAIA("volteria_oficina_maia", R.drawable.bg_volteria_oficina_maia, R.drawable.arena_volteria_oficina_maia),
    /** Torre de Transmissão: the silhouette of the stairs, the lattice tower and the three antenna rings. */
    TORRE_TRANSMISSAO("volteria_torre_transmissao", R.drawable.bg_volteria_torre_transmissao, R.drawable.arena_volteria_torre_transmissao),
    /** Coração da Rede: the ring. */
    CORACAO_REDE("volteria_coracao_rede", R.drawable.bg_volteria_coracao_rede, R.drawable.arena_volteria_coracao_rede);

    companion object {
        /** Where the floor starts, as a fraction of the height, when no feet line is known. */
        const val HORIZON = .62f

        fun ofScene(sceneId: String): VolteriaBackdrop? = entries.firstOrNull { it.sceneId == sceneId }
        fun ofRes(res: Int): VolteriaBackdrop? = entries.firstOrNull { it.res == res }
    }
}

/** A backdrop of Voltéria as a [Painter] (for `Image(..., contentScale = Crop)`), drawn in Compose at any size. */
internal class VolteriaBackdropPainter(private val backdrop: VolteriaBackdrop) : Painter() {
    override val intrinsicSize: Size = Size(1080f, 1920f)
    override fun DrawScope.onDraw() = drawVolteriaBackdrop(backdrop, size.height * VolteriaBackdrop.HORIZON)
}

/** The painter of a backdrop resource: Voltéria uses its painted 2:3 arena directly, any other uses the resource itself. */
@Composable
internal fun backdropPainter(res: Int): Painter {
    val volteria = VolteriaBackdrop.ofRes(res)
    return painterResource(volteria?.combatPainting ?: res)
}

private fun DrawScope.neon(color: Color, start: Offset, end: Offset, width: Float, glow: Float = .22f) {
    drawLine(color.copy(alpha = glow), start, end, width * 4f, StrokeCap.Round)
    drawLine(color, start, end, width, StrokeCap.Round)
}

private fun DrawScope.neonPath(path: Path, color: Color, width: Float, glow: Float = .22f) {
    drawPath(path, color.copy(alpha = glow), style = Stroke(width * 4f, cap = StrokeCap.Round))
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
}

/**
 * Draws [backdrop] over the whole draw area with the floor starting at [horizonY] (px). Deterministic: no clock and no randomness, so a
 * screenshot of the same screen is always the same.
 */
internal fun DrawScope.drawVolteriaBackdrop(backdrop: VolteriaBackdrop, horizonY: Float, projectFloor: Boolean = true) {
    val w = size.width
    val h = size.height
    val horizon = horizonY.coerceIn(h * .2f, h * .9f)
    val line = (w / 270f).coerceAtLeast(1f)
    val p = VolteriaPalette
    val skyTop = when (backdrop) {
        VolteriaBackdrop.AVENIDA_NEON -> lerp(p.Indigo, p.Magenta, .22f)
        VolteriaBackdrop.CORACAO_REDE -> lerp(p.Indigo, Color.Black, .35f)
        else -> lerp(p.Indigo, Color.Black, .2f)
    }
    drawRect(Brush.verticalGradient(listOf(skyTop, p.Indigo, lerp(p.Indigo, p.Asphalt, .6f)), 0f, horizon), Offset.Zero, Size(w, horizon))
    drawRect(Brush.verticalGradient(listOf(p.Asphalt, lerp(p.Asphalt, Color.Black, .55f)), horizon, h), Offset(0f, horizon), Size(w, h - horizon))
    // The wet floor: lines running to the vanishing point and rungs closer together toward the horizon.
    if (projectFloor) {
        val vanish = Offset(w / 2f, horizon)
        for (i in -6..6) drawLine(p.Cyan.copy(alpha = .14f), vanish, Offset(w / 2f + i * w * .22f, h), line)
        for (k in 1..6) {
            val y = horizon + (h - horizon) * (k * k) / 36f
            drawLine(p.Cyan.copy(alpha = .10f + .02f * k), Offset(0f, y), Offset(w, y), line)
        }
    }
    when (backdrop) {
        VolteriaBackdrop.ESTACAO -> {
            // Rain on neon.
            for (i in 0 until 46) {
                val x = w * ((i * 37 % 100) / 100f)
                val y = horizon * ((i * 53 % 97) / 97f)
                drawLine(p.Chrome.copy(alpha = .18f), Offset(x, y), Offset(x - w * .015f, y + h * .035f), line * .8f)
            }
            // The station roof and its pillars.
            val roof = Path().apply {
                moveTo(w * .04f, horizon - h * .02f)
                quadraticTo(w * .5f, horizon - h * .5f, w * .96f, horizon - h * .02f)
            }
            neonPath(roof, p.Cyan, line * 1.6f)
            for (x in listOf(.16f, .84f)) neon(p.Chrome, Offset(w * x, horizon - h * .2f), Offset(w * x, horizon), line)
            // The rails, toward the vanishing point.
            neon(p.Magenta, Offset(w * .3f, h), Offset(w * .47f, horizon), line * 1.4f)
            neon(p.Magenta, Offset(w * .7f, h), Offset(w * .53f, horizon), line * 1.4f)
            // The round square with the stone well (the site's anchor).
            val c = Offset(w * .5f, horizon + (h - horizon) * .28f)
            drawOval(p.Chrome.copy(alpha = .55f), Offset(c.x - w * .2f, c.y - h * .025f), Size(w * .4f, h * .05f), style = Stroke(line * 1.4f))
            drawOval(p.Cyan.copy(alpha = .7f), Offset(c.x - w * .05f, c.y - h * .008f), Size(w * .1f, h * .016f), style = Stroke(line * 1.6f))
            neon(p.Cyan, Offset(0f, horizon), Offset(w, horizon), line)
        }
        VolteriaBackdrop.AVENIDA_NEON -> {
            // Buildings with their signs.
            for (i in 0 until 7) {
                val left = w * (i / 7f)
                val top = horizon - h * (.16f + ((i * 29) % 11) / 40f)
                drawRect(lerp(p.Asphalt, Color.Black, .35f), Offset(left, top), Size(w / 7f - line * 2, horizon - top))
                val sign = if (i % 2 == 0) p.Magenta else p.Cyan
                neon(sign, Offset(left + w * .04f, top + h * .03f), Offset(left + w * .04f, top + h * .03f + h * .08f), line * 1.4f)
            }
            // The viaduct's arch over the dry riverbed (the site's anchor) and its deck.
            val arch = Path().apply {
                moveTo(-w * .05f, horizon + h * .02f)
                quadraticTo(w * .5f, horizon - h * .34f, w * 1.05f, horizon + h * .02f)
            }
            neonPath(arch, p.Cyan, line * 2f)
            neon(p.Chrome, Offset(0f, horizon - h * .12f), Offset(w, horizon - h * .12f), line * 1.2f)
            // The dry riverbed.
            val bed = horizon + (h - horizon) * .35f
            neon(p.Chrome.copy(alpha = .6f), Offset(0f, bed), Offset(w, bed - h * .02f), line)
            neon(p.Chrome.copy(alpha = .6f), Offset(0f, bed + h * .06f), Offset(w, bed + h * .04f), line)
            neon(p.Magenta, Offset(0f, horizon), Offset(w, horizon), line)
        }
        VolteriaBackdrop.OFICINA_MAIA -> {
            // The patched awning over the bench (the site's anchor).
            val awning = Path().apply {
                moveTo(w * .14f, horizon - h * .2f); lineTo(w * .86f, horizon - h * .2f)
                lineTo(w * .78f, horizon - h * .3f); lineTo(w * .22f, horizon - h * .3f); close()
            }
            drawPath(awning, p.Magenta.copy(alpha = .16f))
            neonPath(awning, p.Chrome, line * 1.2f, glow = .12f)
            neon(p.Chrome, Offset(w * .2f, horizon - h * .2f), Offset(w * .2f, horizon), line)
            neon(p.Chrome, Offset(w * .8f, horizon - h * .2f), Offset(w * .8f, horizon), line)
            neon(p.Cyan, Offset(w * .26f, horizon - h * .07f), Offset(w * .74f, horizon - h * .07f), line * 1.8f)
            // A string of lights.
            for (i in 0..12) {
                val t = i / 12f
                val x = w * (.05f + .9f * t)
                val y = horizon - h * .38f + h * .06f * (1f - (2 * t - 1) * (2 * t - 1))
                drawCircle(p.Cyan.copy(alpha = .25f), line * 5f, Offset(x, y))
                drawCircle(p.Cyan, line * 1.8f, Offset(x, y))
            }
            neon(p.Cyan, Offset(0f, horizon), Offset(w, horizon), line)
        }
        VolteriaBackdrop.TORRE_TRANSMISSAO -> {
            // The silhouette of the stairs (the site's anchor), climbing to the tower.
            val stairs = Path().apply {
                moveTo(0f, horizon)
                for (step in 0 until 8) {
                    val x = w * (.05f + step * .05f)
                    val y = horizon - h * (.02f + step * .025f)
                    lineTo(x, y); lineTo(x + w * .05f, y)
                }
                lineTo(w * .45f, horizon); close()
            }
            drawPath(stairs, lerp(p.Asphalt, Color.Black, .45f))
            neonPath(stairs, p.Chrome.copy(alpha = .7f), line, glow = .1f)
            // The lattice tower.
            val top = Offset(w * .6f, h * .14f)
            neon(p.Chrome, Offset(w * .48f, horizon), top, line * 1.4f)
            neon(p.Chrome, Offset(w * .72f, horizon), top, line * 1.4f)
            for (k in 1..6) {
                val f = k / 7f
                val y = horizon + (top.y - horizon) * f
                val half = w * .12f * (1f - f)
                drawLine(p.Chrome.copy(alpha = .5f), Offset(top.x - half, y), Offset(top.x + half, y), line)
            }
            // Three antenna rings, out of tune.
            listOf(p.Cyan to .16f, p.Magenta to .11f, p.Chrome to .06f).forEachIndexed { i, (color, r) ->
                drawOval(color.copy(alpha = .25f), Offset(top.x - w * r, top.y - h * r * .18f - i * h * .004f), Size(w * r * 2, h * r * .36f), style = Stroke(line * 5f))
                drawOval(color, Offset(top.x - w * r, top.y - h * r * .18f - i * h * .004f), Size(w * r * 2, h * r * .36f), style = Stroke(line * 1.4f))
            }
            neon(p.Cyan, Offset(0f, horizon), Offset(w, horizon), line)
        }
        VolteriaBackdrop.CORACAO_REDE -> {
            // The ring (the site's anchor) at the heart of the Rede, with its spokes.
            val c = Offset(w * .5f, horizon - h * .22f)
            val r = w * .32f
            drawCircle(Brush.radialGradient(listOf(p.Magenta.copy(alpha = .35f), Color.Transparent), c, r * 1.6f), r * 1.6f, c)
            for (i in 0 until 16) {
                val a = i * 2 * PI.toFloat() / 16
                drawLine(p.Chrome.copy(alpha = .22f), Offset(c.x + cos(a) * r * .3f, c.y + sin(a) * r * .3f),
                    Offset(c.x + cos(a) * r * 1.5f, c.y + sin(a) * r * 1.5f), line)
            }
            drawCircle(p.Magenta.copy(alpha = .25f), r, c, style = Stroke(line * 9f))
            drawCircle(p.Magenta, r, c, style = Stroke(line * 2.4f))
            drawCircle(p.Cyan.copy(alpha = .25f), r * .72f, c, style = Stroke(line * 6f))
            drawCircle(p.Cyan, r * .72f, c, style = Stroke(line * 1.6f))
            neon(p.Magenta, Offset(0f, horizon), Offset(w, horizon), line)
        }
    }
}

/**
 * The tint of an enemy skin of Voltéria over its profile's painting (B4.9): a duotone from [dark] (the shadows) to [light] (the
 * highlights), with the emissive layer in [glow] and the Carga ring in [ring], so no ember of Solvarra shows on a creature of the future.
 */
data class EnemyTint(val dark: Color, val light: Color, val glow: Color, val ring: Color) {
    /** The duotone as a colour filter: luminance mapped from [dark] to [light], alpha kept. */
    val colorFilter: ColorFilter by lazy {
        fun row(d: Float, l: Float): FloatArray {
            val span = (l - d) * 1.08f
            return floatArrayOf(.2126f * span, .7152f * span, .0722f * span, 0f, d * 255f)
        }
        ColorFilter.colorMatrix(ColorMatrix(row(dark.red, light.red) + row(dark.green, light.green) + row(dark.blue, light.blue) +
            floatArrayOf(0f, 0f, 0f, 1f, 0f)))
    }
}

/** [delegate] drawn through [filter] (an enemy painting in its era's tint where the screen only takes a [Painter]). */
internal class TintedPainter(private val delegate: Painter, private val filter: ColorFilter) : Painter() {
    override val intrinsicSize: Size get() = delegate.intrinsicSize
    override fun DrawScope.onDraw() {
        with(delegate) { draw(size, colorFilter = filter) }
    }
}

/** The tint of each skin of Voltéria (by kind); a kind without one keeps its painting as it is. */
internal object VolteriaEnemyTints {
    private val p = VolteriaPalette
    val byKind: Map<EnemyKind, EnemyTint> = mapOf(
        EnemyKind.DRONE_VARREDURA to EnemyTint(Color(0xFF1E2946), Color(0xFF9DF6FF), glow = p.Cyan, ring = p.Cyan),
        EnemyKind.SEGURANCA_CROMADO to EnemyTint(Color(0xFF232C3D), Color(0xFFE3EEF8), glow = p.Cyan, ring = p.Cyan),
        EnemyKind.EXECUTOR_CROMO to EnemyTint(Color(0xFF261E42), Color(0xFFF2E6FA), glow = p.Magenta, ring = p.Magenta),
        EnemyKind.AURORA_PERPETUA to EnemyTint(Color(0xFF28193E), Color(0xFFFFB8E6), glow = p.Cyan, ring = p.Magenta)
    )
}
