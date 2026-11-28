package br.com.ressonancia.prototype.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.HeroId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val TECHNIQUE_CUT_IN_DURATION_MS = 700L
internal const val TECHNIQUE_CUT_IN_ENTRY_MS = 180f

/** Anúncio visual (R6, B9) de uma técnica de pacote resolvendo no playback. Sem ID de carta na UI. */
internal data class TechniqueCutInCue(
    val ordinal: Int,
    val heroId: HeroId,
    val namePt: String,
    val rank: CardRank,
    val abilityId: CardAbilityId?
) {
    val ultimate: Boolean get() = abilityId == null

    fun artResource(assets: WorldVisualAssets): Int =
        abilityId?.let { assets.cardArtRes(it, rank) } ?: assets.heroPortraitRes(heroId)
}

/**
 * Mapeia cada índice de [BattleFrame] em destaque que abre a resolução de uma técnica de pacote (`isTechniquePack = true` e
 * `rules.techniqueCutIn = true`) para o anúncio único correspondente. Golpes múltiplos e ataques em área anunciam apenas no primeiro
 * frame em destaque daquela jogada.
 */
internal fun techniqueCutInsByFrame(frames: List<BattleFrame>): Map<Int, TechniqueCutInCue> {
    if (frames.isEmpty()) return emptyMap()
    val cues = linkedMapOf<Int, TechniqueCutInCue>()
    var activePlayCard: BattleCardVisual? = null
    var emittedForActivePlay = false
    var nextOrdinal = 1
    for (frame in frames) {
        when (val ev = frame.event) {
            is CombatDomainEvent.ActionExecuted -> {
                if (ev.verb == ActionVerb.PLAY || ev.verb == ActionVerb.ULTIMATE) {
                    activePlayCard = frame.card
                    emittedForActivePlay = false
                } else {
                    activePlayCard = null
                    emittedForActivePlay = false
                }
            }
            is CombatDomainEvent.TurnStarted,
            is CombatDomainEvent.CombatEnded -> {
                activePlayCard = null
                emittedForActivePlay = false
            }
            else -> Unit
        }
        val playCard = activePlayCard
        if (emittedForActivePlay || !frame.isFeatured || playCard == null) continue
        // The announcement follows the confirmed action, never the rank of a hidden card in hand.
        val ability = playCard.abilityId
        val technique = ability != null && playCard.rules.techniqueCutIn &&
            RulesetCatalogue.cardDefinition(ability, playCard.rules).isTechniquePack
        if (playCard.ultimate || technique) {
            cues[frame.index] = TechniqueCutInCue(
                ordinal = nextOrdinal++, heroId = playCard.heroId, namePt = playCard.name,
                rank = playCard.rank, abilityId = ability.takeUnless { playCard.ultimate }
            )
            emittedForActivePlay = true
        }
    }
    return cues
}

/**
 * Cut-in não bloqueante sobre a arena (solo, dupla e replay). Com movimento reduzido liga apenas um rótulo estático sem animação.
 * Nunca intercepta toques nem exige som.
 */
private val techniqueArtShape = GenericShape { size, _ ->
    moveTo(size.width * .30f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
internal fun TechniqueCutInBanner(
    cue: TechniqueCutInCue,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    entry: () -> Float = { 1f },
    exit: () -> Float = { 0f }
) {
    val world = LocalWorldVisualTheme.current
    val heroAccent = heroSignature(cue.heroId).tint
    val metal = rankMetal(cue.rank)
    val res = cue.artResource(world.assets)
    val resources = LocalContext.current.resources
    val artwork = LocalReplayArtwork.current
    val cached = remember(res, artwork) { artwork?.cachedBitmap(res)?.asImageBitmap() }
    val crop by produceState<ImageBitmap?>(cached, resources, res, artwork, reducedMotion) {
        if (!reducedMotion && value == null) value = withContext(Dispatchers.IO) {
            (artwork?.bitmap(res) ?: BitmapFactory.decodeResource(resources, res, BitmapFactory.Options().apply {
                inSampleSize = 2
                inScaled = false
            }))?.asImageBitmap()
        }
    }
    val plate = Color(0xFF141A25)
    val artShade = remember { Brush.horizontalGradient(listOf(plate, Color(0x22141A25), Color.Transparent)) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (!reducedMotion) {
                    val appear = 1f - (1f - entry()) * (1f - entry())
                    alpha = appear * (1f - exit())
                    translationX = (-26f * (1f - appear) + 32f * exit()).dp.toPx()
                }
            }
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            }
            .testTag("technique-cut-in"),
    ) {
        Box(Modifier.matchParentSize().drawWithCache {
            val bevel = 12.dp.toPx()
            val lines = Path()
            for (i in 0 until 12) {
                val y = size.height * (.08f + i * .088f)
                val x = (i % 4) * size.width * .09f
                lines.moveTo(x, y)
                lines.lineTo(x + size.width * (.24f + (i % 3) * .13f), y - bevel * 1.1f)
            }
            val gradient = Brush.linearGradient(listOf(Color(0xFF261A17), plate, Color(0xFF101822)),
                Offset.Zero, Offset(size.width, size.height))
            val darkStroke = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx())
            val edgeStroke = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx())
            val strip = Path().apply {
                moveTo(bevel, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width - bevel, size.height)
                lineTo(0f, size.height)
                close()
            }
            onDrawBehind {
                val sweep = if (reducedMotion) 0f else 1f - entry()
                drawPath(strip, gradient)
                drawPath(strip, Color(0xE0191212), style = darkStroke)
                drawPath(strip, metal, alpha = .82f, style = edgeStroke)
                if (!reducedMotion) drawPath(lines, heroAccent, alpha = .10f + .32f * sweep, style = edgeStroke)
            }
        })
        if (!reducedMotion) {
            Box(Modifier.matchParentSize().padding(end = 9.dp)) {
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.41f).fillMaxHeight()
                    .clip(techniqueArtShape).graphicsLayer {
                        translationX = (1f - entry()) * 24.dp.toPx() + exit() * 14.dp.toPx()
                    }) {
                    crop?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter) }
                    Box(Modifier.matchParentSize().background(artShade))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(if (reducedMotion) 1f else .70f)
                .padding(start = 19.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${cue.heroId.displayName} · ${if (cue.ultimate) "Supremo" else cue.rank.displayName}",
                color = metal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.background(Color(0xFF222332), GameShapes.Button).padding(horizontal = 5.dp)
            )
            Text(
                text = cue.namePt,
                color = world.text,
                fontSize = 17.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont,
                softWrap = true,
                modifier = Modifier.testTag("technique-cut-in-name")
            )
        }
    }
}
