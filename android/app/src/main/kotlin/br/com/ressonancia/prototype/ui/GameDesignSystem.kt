package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.vfx.paintedRoleIconRes

/** Quiet geometry leaves the painted metal silhouette and engraving in charge. */
object GameShapes {
    val Panel: CornerBasedShape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
    val Card: CornerBasedShape = androidx.compose.foundation.shape.RoundedCornerShape(5.dp)
    val Button: CornerBasedShape = androidx.compose.foundation.shape.RoundedCornerShape(5.dp)
    val Dialog: CornerBasedShape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
}

/**
 * Colour tokens of the UI kit that do not depend on the world (world pigments stay in [WorldVisualTheme]).
 */
internal object GameColorTokens {
    /**
     * Outer rim of every card face (hand, queue, reader, playback, collection, deck). Aged gold, a step darker and less saturated than the
     * frame's polished metal, so the silhouette reads as one metal piece on the dark arena and on light parchment alike. It replaced the
     * painted near-black ink line and the dark backing that showed around the frame (the "black mark"). Selection keeps its own cream
     * inner border ([GameCardFace] `selected`) and the accent frame of the deck screen, both distinct from this rim.
     */
    val CardRim = Color(0xFFB08D57)

    /** Colour of the elevation shadow under a lifted or flying card: warm umber instead of the default black rectangle. */
    val CardLiftShadow = Color(0xFF5A3A16)
}

/**
 * Elevation shadow of a lifted/flying card face: follows the card's rounded silhouette (not the layer's rectangle, which drew a dark
 * box around the frame) and uses the warm [GameColorTokens.CardLiftShadow].
 */
internal fun GraphicsLayerScope.cardLiftShadow() {
    shape = GameShapes.Card
    clip = false
    ambientShadowColor = GameColorTokens.CardLiftShadow
    spotShadowColor = GameColorTokens.CardLiftShadow
}

internal fun rankStars(rank: CardRank): String = rank.displayName

/** Raised medallions share the painted frame's warm metal and retain live rank/type. */
@Composable
internal fun CardRankCrest(rank: CardRank, ultimate: Boolean = false, small: Boolean = false) {
    val world = LocalWorldVisualTheme.current
    val metal = world.rank(rank)
    Box(Modifier.size(if (small) 24.dp else 34.dp)
        .semantics { contentDescription = if (ultimate) "Supremo" else "Rank ${rank.displayName}" }
        .background(world.background, androidx.compose.foundation.shape.CircleShape)
        .border(1.dp, metal, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
        Text(if (ultimate) "U" else rank.displayName, color = metal,
            fontSize = if (small) 6.sp else 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun CardRoleSeal(type: CardType, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    RoleIcon(type, modifier.background(Brush.radialGradient(listOf(world.role(type).copy(alpha = .7f), world.background)),
        androidx.compose.foundation.shape.CircleShape)
        .border(.8.dp, Brush.linearGradient(listOf(world.gold, world.bronze, world.gold)), androidx.compose.foundation.shape.CircleShape)
        .padding(4.dp), world.text)
}

/** Maximum contrast for text on filled controls, independent of world pigments. */
internal fun contentOn(color: Color): Color =
    if (color.luminance() > .179f) Color.Black else Color.White

/** Ornaments are drawn inside the measured bounds, preserving layout and input. */
internal fun Modifier.gameFrame(
    tint: Color,
    shape: Shape = GameShapes.Panel,
    selected: Boolean = false,
    detailed: Boolean = true,
    brush: Brush? = null
): Modifier = drawWithCache {
    val stroke = if (selected) 1.8.dp.toPx() else 1.dp.toPx()
    val inset = stroke / 2
    val frameSize = Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f))
    val outline = shape.createOutline(frameSize, layoutDirection, this)
    val metal = brush ?: Brush.linearGradient(listOf(
        tint.copy(alpha = tint.alpha * if (selected) 1f else .85f), tint.copy(alpha = tint.alpha * .30f), tint.copy(alpha = tint.alpha * .65f)),
        Offset.Zero, Offset(size.width, size.height))
    val innerInset = 3.5.dp.toPx()
    val innerSize = Size((size.width - innerInset * 2).coerceAtLeast(0f), (size.height - innerInset * 2).coerceAtLeast(0f))
    val inner = shape.createOutline(innerSize, layoutDirection, this)
    val ornament = detailed && size.width >= 64.dp.toPx() && size.height >= 56.dp.toPx()
    onDrawWithContent {
        drawContent()
        translate(inset, inset) { drawOutline(outline, metal, style = Stroke(stroke)) }
        if (ornament) {
            translate(innerInset, innerInset) { drawOutline(inner, tint.copy(alpha = tint.alpha * .18f), style = Stroke(.5.dp.toPx())) }
            val cut = 10.dp.toPx()
            val reach = 17.dp.toPx().coerceAtMost(size.width * .12f)
            drawLine(tint.copy(alpha = .9f), Offset(cut, 1.5.dp.toPx()), Offset(cut + reach, 1.5.dp.toPx()), .8.dp.toPx())
            drawLine(tint.copy(alpha = .7f), Offset(size.width - cut - reach, size.height - 1.5.dp.toPx()),
                Offset(size.width - cut, size.height - 1.5.dp.toPx()), .8.dp.toPx())
        }
    }
}

internal fun roleLabel(type: CardType): String = when (type) {
    CardType.ATTACK -> "Ataque"
    CardType.POSTURE -> "Postura"
    CardType.GUARD -> "Guarda"
    CardType.CONTROL -> "Controle"
    CardType.INSPIRATION -> "Inspiração"
    CardType.BRIDGE -> "Ponte"
    CardType.ULTIMATE -> "Supremo"
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun RoleIcon(type: CardType, modifier: Modifier = Modifier, tint: Color = LocalWorldVisualTheme.current.text) {
    Image(
        painter = battleBitmapPainter(paintedRoleIconRes(type)),
        contentDescription = roleLabel(type),
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

/** One face for the fan, queue, reader and playback. Tiny thumbnails omit type names. */
@Composable
internal fun GameCardFace(card: BattleCardVisual, modifier: Modifier = Modifier,
    compact: Boolean = false, concealed: Boolean = false, selected: Boolean = false,
    stateLabel: String? = null,
    /** False leaves the plaque without the live title (the deck screen writes the name, readable, under the card). */
    showTitle: Boolean = true,
    /**
     * 0.7.0 E1 (promoção e fusão no playback): nível que a carta tinha antes de subir. Com [artBlend] abaixo de 1 a arte desse nível
     * fica embaixo e a do nível atual entra por cima ([cardArtLayers]). Null = sem troca, uma arte só.
     */
    artFromRank: CardRank? = null,
    /** Opacidade da arte do nível atual sobre a de [artFromRank]: 0 = só a anterior, 1 = só a atual. */
    artBlend: Float = 1f,
    /**
     * DS-5: the face sits in the hand's fan, where only its left strip shows. The painted role icon grows [FAN_ROLE_ICON_SCALE] and hangs
     * from a small tab in the role's colour (the border keeps the rank's metal). Geometry and touch areas of the fan do not change.
     */
    fanStrip: Boolean = false) {
    val theme = LocalWorldVisualTheme.current
    val type = when {
        card.ultimate -> CardType.ULTIMATE
        card.publicCardType != null || concealed -> card.publicCardType
        else -> card.abilityId?.let { RulesetCatalogue.cardDefinition(it, card.rules).cardType } ?: CardType.ULTIMATE
    }
    val visibleName = if (concealed) "Carta da dupla" else card.name
    // Arte do nível da carta (base quando o nível não tem arte própria, ou fora do combate: BattleCardVisual.baseArt).
    val visibleAbility = card.abilityId.takeUnless { concealed }
    val artLayers = visibleAbility?.let { id ->
        cardArtLayers({ rank -> theme.assets.cardArtRes(id, rank) }, card.artRank, artFromRank.takeUnless { card.baseArt }, artBlend)
    }
    val artCrop = visibleAbility?.let { theme.assets.cardArtCrop(it) }
    val art = artLayers?.let { replayCardArtPainter(it.topRes, artCrop) } ?: theme.assets.heroPainter(card.heroId)
    // Uma carta escondida do parceiro não mostra ilustração: a do nível anterior nem é carregada.
    val previousArt = artLayers?.underRes?.takeUnless { concealed }?.let { replayCardArtPainter(it, artCrop) }
    BoxWithConstraints(modifier.semantics { contentDescription = "$visibleName, ${card.rank.displayName}" }, contentAlignment = Alignment.Center) {
      val faceWidth = minOf(maxWidth, maxHeight / 1.5f)
      BoxWithConstraints(Modifier.size(faceWidth, faceWidth * 1.5f)) {
        val tiny = maxWidth < 34.dp
        val small = maxWidth < 64.dp
        val large = maxWidth >= 180.dp
        // Approved Solvarra face: painted frame, one functional medallion and live horizontal title.
        val cardWidth = maxWidth
        val cardHeight = maxHeight
        // The dark backing sits only behind the art window: across the whole face it showed through the frame's transparent margin as a
        // dark band around every card (with the painted ink line, the "black mark"). Outside the frame silhouette the card is now clear.
        Box(Modifier.offset(x = cardWidth * .045f, y = cardHeight * .045f).size(cardWidth * .91f, cardHeight * .78f)
            .background(theme.background)) {
            if (!concealed) {
                // Troca de arte na promoção: a do nível anterior embaixo, a nova por cima, na mesma janela e com o mesmo recorte.
                if (previousArt != null) Image(previousArt, null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize().testTag("card-art-previous"))
                Image(art, "$visibleName · ilustração",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    alpha = if (previousArt != null) artLayers?.topAlpha ?: 1f else 1f,
                    modifier = Modifier.fillMaxSize()
                        .testTag("card-art:${card.abilityId?.name ?: "ULTIMATE"}"))
            } else Image(theme.assets.heroPainter(card.heroId), null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = .24f,
                alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
        }
        if (card.rank == CardRank.GOLD) {
            Spacer(Modifier.fillMaxSize().drawWithCache {
                val strokeW = (size.width * 0.036f).coerceAtLeast(1.5.dp.toPx())
                val inset = strokeW * 0.55f
                val corner = (size.width * 0.06f).coerceAtLeast(3.dp.toPx())
                val topLeft = Offset(inset, inset)
                val rectSize = Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f))
                val cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
                val brush = Brush.linearGradient(GoldCardBorderColors)
                val stroke = Stroke(width = strokeW)
                onDrawBehind {
                    drawRoundRect(
                        brush = brush,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = cornerRadius,
                        style = stroke
                    )
                }
            })
        }
        Image(battleBitmapPainter(theme.assets.cardFrameRes),
            if (card.ultimate) "Supremo" else "Rank ${card.rank.displayName}",
            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
            colorFilter = paintedRankFilter(card.rank),
            modifier = Modifier.fillMaxSize().testTag("card-rank:${card.physicalIds.firstOrNull() ?: card.name}"))
        // Outer rim: distinct metal colour per rank so Bronze, Silver and Gold read immediately.
        theme.assets.cardFrameRimRes?.let { rim ->
            Image(battleBitmapPainter(rim), null, contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                colorFilter = rankRimColorFilter(card.rank), modifier = Modifier.fillMaxSize().testTag("card-rim"))
        }
        if (selected) Box(Modifier.fillMaxSize().padding(2.dp).border(2.dp, theme.text, GameShapes.Card)
            .semantics { contentDescription = "Carta selecionada" })
        if (!tiny) {
            val roleScale = if (fanStrip) FAN_ROLE_ICON_SCALE else 1f
            // DS-5: the role tab, a small ribbon in the role's colour hanging from the top edge behind the icon (fan only).
            if (type != null && fanStrip) Box(Modifier.offset(x = cardWidth * .052f)
                .size(cardWidth * (.138f * roleScale + .028f), cardHeight * (.067f + .092f * roleScale + .014f))
                .background(theme.role(type).copy(alpha = .86f),
                    androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                .testTag("card-role-tab:${card.physicalIds.firstOrNull() ?: card.name}"))
            if (type != null) RoleIcon(type, Modifier.offset(x = cardWidth * .066f, y = cardHeight * .067f)
                .size(cardWidth * .138f * roleScale, cardHeight * .092f * roleScale)
                .testTag("card-role:${card.physicalIds.firstOrNull() ?: card.name}"), theme.text)
            if (!card.ultimate) {
                CardRankGems(
                    rank = card.rank,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = -cardWidth * .068f, y = cardHeight * .067f)
                        .size(width = cardWidth * .36f, height = cardHeight * .085f)
                        .testTag("card-rank-gems:${card.physicalIds.firstOrNull() ?: card.name}")
                )
            }
            if (!small && showTitle) Box(Modifier.offset(x = cardWidth * .12f, y = cardHeight * .801f)
                .size(cardWidth * .76f, cardHeight * .12f).clipToBounds(), contentAlignment = Alignment.Center) {
                FittedCardTitle(if (concealed) type?.let(::roleLabel) ?: visibleName else visibleName, large)
            }
            if (!stateLabel.isNullOrEmpty() && !small) Text(stateLabel, color = theme.onParchment,
                fontSize = if (large) 11.sp else 8.sp, lineHeight = if (large) 14.sp else 10.sp,
                modifier = Modifier.align(Alignment.Center).background(theme.accent, GameShapes.Card).padding(horizontal = 4.dp, vertical = 2.dp))
        }
      }
    }
}

/** DS-5: how much bigger the painted role icon is on the fan's exposed strip (about 20%). */
internal const val FAN_ROLE_ICON_SCALE = 1.2f

/**
 * DS-5: a fan card writes its name only when the whole plaque shows (the last card, on top of the others, or the lifted selected one).
 * A covered card leaves the plaque empty instead of a name cut mid-word: the catalogue has no short name, so the name is omitted there
 * (the painted role icon and the art identify it; TalkBack still reads the full name).
 */
internal fun fanCardShowsTitle(index: Int, count: Int, selected: Boolean): Boolean = selected || index >= count - 1

/** Outer rim tint per rank so Bronze, Silver and Gold are immediately distinguishable on the fan. */
internal fun rankRimColor(rank: CardRank): Color = when (rank) {
    CardRank.BRONZE -> Color(0xFF6E3B22)
    CardRank.SILVER -> Color(0xFFD2E4F2)
    CardRank.GOLD -> Color(0xFFFFD84D)
}

private val BronzeRankRimFilter: ColorFilter = ColorFilter.tint(rankRimColor(CardRank.BRONZE))
private val SilverRankRimFilter: ColorFilter = ColorFilter.tint(rankRimColor(CardRank.SILVER))
private val GoldRankRimFilter: ColorFilter = ColorFilter.tint(rankRimColor(CardRank.GOLD))

internal fun rankRimColorFilter(rank: CardRank): ColorFilter = when (rank) {
    CardRank.BRONZE -> BronzeRankRimFilter
    CardRank.SILVER -> SilverRankRimFilter
    CardRank.GOLD -> GoldRankRimFilter
}

private val GoldCardBorderColors = listOf(
    Color(0x66FFF0A8),
    Color(0x38FFD84D),
    Color(0x55FFB938)
)

private val GoldGemGlowColors = listOf(Color(0x99FFF5B8), Color.Transparent)
private val GemShadowColor = Color(0xCC0D0E14)

private class GoldGemGlow(val center: Offset, val brush: Brush)

@Composable
private fun CardRankGems(rank: CardRank, modifier: Modifier = Modifier) {
    val fill = when (rank) {
        CardRank.BRONZE -> Color(0xFFC87444)
        CardRank.SILVER -> Color(0xFFEAF4FC)
        CardRank.GOLD -> Color(0xFFFFE97D)
    }
    val edge = when (rank) {
        CardRank.BRONZE -> Color(0xFF421E0E)
        CardRank.SILVER -> Color(0xFF4D667B)
        CardRank.GOLD -> Color(0xFF8A5800)
    }
    Spacer(modifier.drawWithCache {
        val count = rank.stars
        val r = (size.height * 0.44f).coerceAtMost(size.width / 7f).coerceAtLeast(1.5f)
        val step = r * 2.15f
        val startX = size.width - r
        val cy = size.height * 0.5f
        val glowRadius = r * 1.9f
        val shadowStroke = Stroke(width = (r * 0.45f).coerceAtLeast(1f))
        val edgeStroke = Stroke(width = (r * 0.22f).coerceAtLeast(0.75f))
        val diamonds = List(count) { i ->
            val cx = startX - i * step
            Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.85f, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.85f, cy)
                close()
            }
        }
        val goldGlows = if (rank == CardRank.GOLD) {
            List(count) { i ->
                val center = Offset(startX - i * step, cy)
                GoldGemGlow(
                    center = center,
                    brush = Brush.radialGradient(
                        GoldGemGlowColors,
                        center = center,
                        radius = glowRadius
                    )
                )
            }
        } else {
            emptyList()
        }
        onDrawBehind {
            for (i in 0 until count) {
                if (goldGlows.isNotEmpty()) {
                    val glow = goldGlows[i]
                    drawCircle(
                        brush = glow.brush,
                        radius = glowRadius,
                        center = glow.center
                    )
                }
                val diamond = diamonds[i]
                drawPath(diamond, GemShadowColor, style = shadowStroke)
                drawPath(diamond, fill)
                drawPath(diamond, edge, style = edgeStroke)
            }
        }
    })
}

private val GoldPaintedRankFilter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    1.14f, .08f, .00f, 0f, 10f,
    .04f, 1.04f, .00f, 0f, 6f,
    .00f, .00f, .78f, 0f, -12f,
    0f, 0f, 0f, 1f, 0f
)))

private val SilverPaintedRankFilter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    .24f, .78f, .08f, 0f, -6f,
    .25f, .82f, .10f, 0f, -6f,
    .28f, .84f, .16f, 0f, -6f,
    0f, 0f, 0f, 1f, 0f
)))

private val BronzePaintedRankFilter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    .56f, .16f, .04f, 0f, 0f,
    .12f, .34f, .05f, 0f, -8f,
    .05f, .10f, .20f, 0f, -8f,
    0f, 0f, 0f, 1f, 0f
)))

/** Match distinct metal treatments per rank, filtering only the frame, never the art. */
internal fun paintedRankFilter(rank: CardRank): ColorFilter = when (rank) {
    CardRank.GOLD -> GoldPaintedRankFilter
    CardRank.SILVER -> SilverPaintedRankFilter
    CardRank.BRONZE -> BronzePaintedRankFilter
}

/** Measure live text inside the plaque; font scaling cannot push it into the filigree. */
@Composable
private fun FittedCardTitle(title: String, large: Boolean) {
    val world = LocalWorldVisualTheme.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val bounds = with(density) { Constraints(maxWidth = maxWidth.roundToPx(), maxHeight = maxHeight.roundToPx()) }
        val fittedStyle = remember(title, large, bounds, density, world.text, measurer) {
            val base = androidx.compose.ui.text.TextStyle(color = world.text, fontFamily = GameDisplayFont,
                fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false))
            val preferred = if (large) 16 else 12
            val size = (preferred downTo 3).firstOrNull { value ->
                !measurer.measure(title, base.copy(fontSize = value.sp, lineHeight = (value * 1.12f).sp),
                    maxLines = 1, softWrap = false, constraints = bounds).hasVisualOverflow
            } ?: 3
            base.copy(fontSize = size.sp, lineHeight = (size * 1.12f).sp)
        }
        Text(title, style = fittedStyle, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().testTag("card-title"))
    }
}
