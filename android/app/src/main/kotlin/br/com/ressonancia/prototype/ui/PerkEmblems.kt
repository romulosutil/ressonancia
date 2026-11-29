package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import kotlin.math.ceil
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyPerk
import br.com.ressonancia.core.content.PerkAffinity
import br.com.ressonancia.core.model.JourneyPerkId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The drawn sigil of a blessing (provas-e-bencaos-0.5 section 3): one distinct, simple vector per emblem key, coloured by affinity. */
internal enum class PerkEmblemShape { FLAME, FROST_EYE, HAMMER_ANVIL, HEART, BRIDGE, CRYSTAL, SPARK, SHIELD, LINK, STEAM, BRIDGE_SHIELD, LANTERN, SEAL }

/** [JourneyPerk.emblemKey] -> sigil. Unknown keys (a future blessing without art) fall back to a plain seal. */
internal fun perkEmblemShape(emblemKey: String): PerkEmblemShape = when (emblemKey) {
    "perk_brasa_rancorosa" -> PerkEmblemShape.FLAME
    "perk_olhar_do_inverno" -> PerkEmblemShape.FROST_EYE
    "perk_martelo_e_bigorna" -> PerkEmblemShape.HAMMER_ANVIL
    "perk_vigor_do_elo" -> PerkEmblemShape.HEART
    "perk_ponte_incandescente" -> PerkEmblemShape.BRIDGE
    "perk_cristal_quebradico" -> PerkEmblemShape.CRYSTAL
    "perk_centelha_desperta" -> PerkEmblemShape.SPARK
    "perk_escudo_do_alvorecer" -> PerkEmblemShape.SHIELD
    "perk_elo_reforcado" -> PerkEmblemShape.LINK
    "perk_gelo_e_brasa" -> PerkEmblemShape.STEAM
    "perk_ponte_protetora" -> PerkEmblemShape.BRIDGE_SHIELD
    "perk_luz_fatua" -> PerkEmblemShape.LANTERN
    else -> PerkEmblemShape.SEAL
}

internal val RhenEmber = Color(0xFFE8663D)
internal val IlsaFrost = Color(0xFF8CCBEB)
internal val DuoGold = Color(0xFFE2B954)

/** Rhen ember-red, Ilsa frost-blue, the pair gold. */
internal fun perkAffinityColor(affinity: PerkAffinity): Color = when (affinity) {
    PerkAffinity.RHEN -> RhenEmber
    PerkAffinity.ILSA -> IlsaFrost
    PerkAffinity.DUPLA -> DuoGold
}

/** "Bênção de Rhen" / "de Ilsa" / "da dupla". */
internal fun perkAffinityLabelPt(affinity: PerkAffinity): String = when (affinity) {
    PerkAffinity.RHEN -> "Bênção de Rhen"
    PerkAffinity.ILSA -> "Bênção de Ilsa"
    PerkAffinity.DUPLA -> "Bênção da dupla"
}

@Composable
internal fun PerkEmblem(perk: JourneyPerk, size: Dp, modifier: Modifier = Modifier, describe: Boolean = true) {
    val tint = perkAffinityColor(perk.affinity)
    val shape = perkEmblemShape(perk.emblemKey)
    Spacer(modifier.size(size).then(if (describe) Modifier.semantics { contentDescription = "Emblema: ${perk.namePt}" } else Modifier)
        .drawWithCache {
            val bounds = this.size
            val image = ImageBitmap(ceil(bounds.width).toInt().coerceAtLeast(1), ceil(bounds.height).toInt().coerceAtLeast(1))
            CanvasDrawScope().draw(this, layoutDirection, Canvas(image), bounds) { drawPerkMedallion(shape, tint) }
            onDrawBehind { drawImage(image) }
        })
}

@Composable
internal fun PerkEmblem(id: JourneyPerkId, size: Dp, modifier: Modifier = Modifier, describe: Boolean = true) =
    PerkEmblem(JourneyBalance.perk(id), size, modifier, describe)

/** A dark round medallion with a metal rim and the sigil in the affinity colour. */
internal fun DrawScope.drawPerkMedallion(shape: PerkEmblemShape, tint: Color) {
    val radius = size.minDimension / 2
    val r = radius * .83f
    val c = center
    drawCircle(Brush.radialGradient(listOf(tint, tint.copy(alpha = .53f), Color.Transparent), c, radius), radius, c)
    drawCircle(Brush.radialGradient(listOf(androidx.compose.ui.graphics.lerp(tint, Color.DarkGray, .5f), Color(0xFF2D2A32), Color(0xFF0E151D)), c - Offset(.23f * r, .38f * r), r * 1.5f), r, c)
    drawCircle(Brush.linearGradient(listOf(tint, Color(0xFFFFE5B5), tint, Color(0xFF3D2923), tint), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)),
        r - r * .06f, c, style = Stroke(r * .1f))
    drawCircle(tint.copy(alpha = .12f), r * .78f, c)
    drawSigil(shape, tint, c, r * .62f)
}

/** The sigil alone, centred at [c] in a box of half-side [h]. */
internal fun DrawScope.drawSigil(shape: PerkEmblemShape, tint: Color, c: Offset, h: Float) {
    val light = androidx.compose.ui.graphics.lerp(tint, Color.White, .55f)
    val stroke = Stroke(h * .16f, cap = StrokeCap.Round)
    fun p(x: Float, y: Float) = Offset(c.x + x * h, c.y + y * h)
    when (shape) {
        PerkEmblemShape.FLAME -> {
            drawPath(flamePath(c, h), tint)
            drawPath(flamePath(Offset(c.x, c.y + h * .3f), h * .5f), light)
        }
        PerkEmblemShape.FROST_EYE -> {
            val eye = Path().apply {
                moveTo(p(-1f, 0f).x, p(-1f, 0f).y)
                quadraticTo(c.x, c.y - h * 1.05f, c.x + h, c.y)
                quadraticTo(c.x, c.y + h * 1.05f, c.x - h, c.y)
                close()
            }
            drawPath(eye, tint, style = stroke)
            for (i in 0 until 6) {
                val a = i * PI.toFloat() / 3f
                drawLine(light, c, Offset(c.x + cos(a) * h * .42f, c.y + sin(a) * h * .42f), h * .1f, StrokeCap.Round)
            }
        }
        PerkEmblemShape.HAMMER_ANVIL -> {
            val anvil = Path().apply {
                moveTo(p(-.95f, .25f).x, p(-.95f, .25f).y); lineTo(p(.95f, .25f).x, p(.95f, .25f).y)
                lineTo(p(.55f, .55f).x, p(.55f, .55f).y); lineTo(p(.35f, .55f).x, p(.35f, .55f).y)
                lineTo(p(.55f, .95f).x, p(.55f, .95f).y); lineTo(p(-.55f, .95f).x, p(-.55f, .95f).y)
                lineTo(p(-.35f, .55f).x, p(-.35f, .55f).y); lineTo(p(-.6f, .55f).x, p(-.6f, .55f).y); close()
            }
            drawPath(anvil, tint)
            drawLine(light, p(-.55f, .05f), p(.35f, -.85f), h * .16f, StrokeCap.Round)
            rotateAbout(c = p(.35f, -.65f), degrees = 45f) {
                drawRoundRect(light, Offset(p(.35f, -.65f).x - h * .45f, p(.35f, -.65f).y - h * .2f), Size(h * .9f, h * .4f), CornerRadius(h * .08f))
            }
        }
        PerkEmblemShape.HEART -> {
            val heart = Path().apply {
                moveTo(c.x, c.y + h * .9f)
                cubicTo(c.x - h * 1.3f, c.y + h * .05f, c.x - h * .75f, c.y - h * 1.0f, c.x, c.y - h * .38f)
                cubicTo(c.x + h * .75f, c.y - h * 1.0f, c.x + h * 1.3f, c.y + h * .05f, c.x, c.y + h * .9f)
                close()
            }
            drawPath(heart, tint)
            drawLine(light, p(-.2f, -.1f), p(.2f, -.1f), h * .12f, StrokeCap.Round)
            drawLine(light, p(0f, -.3f), p(0f, .1f), h * .12f, StrokeCap.Round)
        }
        PerkEmblemShape.BRIDGE, PerkEmblemShape.BRIDGE_SHIELD -> {
            drawArc(tint, 180f, 180f, false, Offset(c.x - h * .9f, c.y - h * .35f), Size(h * 1.8f, h * 1.3f), style = stroke)
            drawLine(tint, p(-1f, .3f), p(1f, .3f), h * .16f, StrokeCap.Round)
            drawLine(tint, p(-.55f, .3f), p(-.55f, .85f), h * .14f, StrokeCap.Round)
            drawLine(tint, p(.55f, .3f), p(.55f, .85f), h * .14f, StrokeCap.Round)
            if (shape == PerkEmblemShape.BRIDGE) drawPath(flamePath(Offset(c.x, c.y - h * .05f), h * .42f), light)
            else drawPath(shieldPath(Offset(c.x, c.y - h * .05f), h * .4f), light)
        }
        PerkEmblemShape.CRYSTAL -> {
            val shard = Path().apply {
                moveTo(c.x, c.y - h); lineTo(c.x + h * .45f, c.y - h * .2f); lineTo(c.x + h * .2f, c.y + h)
                lineTo(c.x - h * .3f, c.y + h * .85f); lineTo(c.x - h * .45f, c.y - h * .25f); close()
            }
            drawPath(shard, tint)
            drawLine(light, p(0f, -1f), p(-.05f, .9f), h * .07f)
            drawLine(Color(0xFF0E151D), p(-.4f, .1f), p(.05f, .25f), h * .08f)
            drawLine(Color(0xFF0E151D), p(.05f, .25f), p(.3f, .05f), h * .08f)
        }
        PerkEmblemShape.SPARK -> {
            val star = Path().apply {
                for (i in 0 until 8) {
                    val a = -PI.toFloat() / 2 + i * PI.toFloat() / 4
                    val rr = if (i % 2 == 0) h else h * .3f
                    val pt = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
                close()
            }
            drawPath(star, tint)
            drawCircle(light, h * .18f, c)
            drawCircle(tint, h * .1f, p(.75f, -.7f)); drawCircle(tint, h * .08f, p(-.7f, .75f))
        }
        PerkEmblemShape.SHIELD -> {
            for (i in 0 until 5) {
                val a = PI.toFloat() * (1.15f + i * .175f)
                drawLine(light, Offset(c.x + cos(a) * h * .8f, c.y - h * .2f + sin(a) * h * .8f),
                    Offset(c.x + cos(a) * h * 1.05f, c.y - h * .2f + sin(a) * h * 1.05f), h * .1f, StrokeCap.Round)
            }
            drawPath(shieldPath(Offset(c.x, c.y + h * .1f), h * .78f), tint)
            drawLine(light, p(0f, -.45f), p(0f, .65f), h * .08f)
        }
        PerkEmblemShape.LINK -> {
            rotateAbout(c, -35f) {
                drawRoundRect(tint, Offset(c.x - h * .95f, c.y - h * .38f), Size(h * 1.15f, h * .76f), CornerRadius(h * .38f), style = stroke)
                drawRoundRect(light, Offset(c.x - h * .2f, c.y - h * .38f), Size(h * 1.15f, h * .76f), CornerRadius(h * .38f), style = stroke)
            }
        }
        PerkEmblemShape.STEAM -> {
            // Ice below, ember rising through it as three wisps of steam.
            val ice = Path().apply {
                moveTo(p(-.8f, .95f).x, p(-.8f, .95f).y); lineTo(p(-.45f, .35f).x, p(-.45f, .35f).y); lineTo(p(-.1f, .95f).x, p(-.1f, .95f).y); close()
            }
            drawPath(ice, IlsaFrost)
            drawPath(flamePath(Offset(c.x + h * .45f, c.y + h * .55f), h * .42f), RhenEmber)
            for (i in -1..1) {
                val x0 = c.x + i * h * .45f
                val wisp = Path().apply {
                    moveTo(x0, c.y + h * .2f)
                    cubicTo(x0 - h * .3f, c.y - h * .1f, x0 + h * .3f, c.y - h * .4f, x0, c.y - h * .9f)
                }
                drawPath(wisp, tint, style = Stroke(h * .12f, cap = StrokeCap.Round))
            }
        }
        PerkEmblemShape.LANTERN -> {
            drawCircle(Brush.radialGradient(listOf(light.copy(alpha = .8f), Color.Transparent), p(0f, .15f), h * .95f), h * .95f, p(0f, .15f))
            drawArc(tint, 180f, 180f, false, Offset(c.x - h * .25f, c.y - h * 1.0f), Size(h * .5f, h * .45f), style = Stroke(h * .1f))
            drawRoundRect(tint, Offset(c.x - h * .5f, c.y - h * .78f), Size(h, h * .2f), CornerRadius(h * .06f))
            drawRoundRect(tint, Offset(c.x - h * .45f, c.y - h * .58f), Size(h * .9f, h * 1.25f), CornerRadius(h * .18f), style = Stroke(h * .12f))
            drawPath(flamePath(Offset(c.x, c.y + h * .3f), h * .4f), light)
            drawRoundRect(tint, Offset(c.x - h * .5f, c.y + h * .67f), Size(h, h * .2f), CornerRadius(h * .06f))
        }
        PerkEmblemShape.SEAL -> {
            drawCircle(tint, h * .8f, c, style = stroke)
            drawCircle(light, h * .25f, c)
        }
    }
}

/** A flame centred at [c], about 2*[h] tall. */
internal fun flamePath(c: Offset, h: Float): Path = Path().apply {
    moveTo(c.x, c.y - h)
    cubicTo(c.x + h * .25f, c.y - h * .45f, c.x + h * .8f, c.y - h * .2f, c.x + h * .55f, c.y + h * .45f)
    quadraticTo(c.x + h * .35f, c.y + h * .95f, c.x, c.y + h * .95f)
    quadraticTo(c.x - h * .35f, c.y + h * .95f, c.x - h * .55f, c.y + h * .45f)
    cubicTo(c.x - h * .75f, c.y - h * .05f, c.x - h * .2f, c.y - h * .2f, c.x, c.y - h)
    close()
}

internal fun shieldPath(c: Offset, h: Float): Path = Path().apply {
    moveTo(c.x - h * .8f, c.y - h * .75f)
    lineTo(c.x + h * .8f, c.y - h * .75f)
    lineTo(c.x + h * .75f, c.y + h * .1f)
    quadraticTo(c.x + h * .55f, c.y + h * .7f, c.x, c.y + h)
    quadraticTo(c.x - h * .55f, c.y + h * .7f, c.x - h * .75f, c.y + h * .1f)
    close()
}

private inline fun DrawScope.rotateAbout(c: Offset, degrees: Float, crossinline block: DrawScope.() -> Unit) =
    rotate(degrees, c) { block() }
