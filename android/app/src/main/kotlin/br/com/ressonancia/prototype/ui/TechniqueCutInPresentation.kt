package br.com.ressonancia.prototype.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.HeroId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val TECHNIQUE_CUT_IN_DURATION_MS = 740L
internal const val TECHNIQUE_CUT_IN_COMPACT_DURATION_MS = 520L
internal const val TECHNIQUE_CUT_IN_ENTRY_MS = 180f

/** Anúncio visual de carta jogada, Supremo ou especial de inimigo resolvendo no playback. */
internal data class TechniqueCutInCue(
    val ordinal: Int,
    val heroId: HeroId,
    val namePt: String,
    val rank: CardRank,
    val abilityId: CardAbilityId?,
    val summaryPt: String? = null,
    val enemyKind: EnemyKind? = null,
    val enemyNamePt: String? = null
) {
    val ultimate: Boolean get() = abilityId == null && enemyKind == null
    val isEnemySpecial: Boolean get() = enemyKind != null
    val isHeroHighlight: Boolean get() = !isEnemySpecial && (ultimate || rank == CardRank.GOLD)

    fun artResource(assets: WorldVisualAssets): Int = when {
        enemyKind != null -> assets.enemyPortraitRes(enemyKind)
        abilityId != null -> assets.cardArtRes(abilityId, rank)
        else -> assets.heroPortraitRes(heroId)
    }
}

/**
 * Mapeia cada ação jogada (`ActionVerb.PLAY` e `ActionVerb.ULTIMATE` em todas as cartas e eras, com destaque extra para Ouro/Supremo)
 * e golpes especiais de inimigos para o primeiro [BattleFrame] em destaque daquela sequência.
 */
internal fun techniqueCutInsByFrame(frames: List<BattleFrame>): Map<Int, TechniqueCutInCue> {
    if (frames.isEmpty()) return emptyMap()
    val cues = linkedMapOf<Int, TechniqueCutInCue>()
    var activePlayCard: BattleCardVisual? = null
    var emittedForActivePlay = false
    var lastEnemySpecialKey: String? = null
    var nextOrdinal = 1
    for (frame in frames) {
        when (val ev = frame.event) {
            is CombatDomainEvent.ActionExecuted -> {
                lastEnemySpecialKey = null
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
                lastEnemySpecialKey = null
            }
            else -> Unit
        }
        if (!frame.isFeatured) continue

        val strike = frame.event as? CombatDomainEvent.DamageDealtToHero
        if (strike != null) {
            val attacker = frame.before.enemies.firstOrNull { it.instanceId == strike.sourceEnemyId }
            if (attacker?.currentIntention?.isSpecial == true) {
                val key = "${strike.sourceEnemyId}:${attacker.currentIntention.intentionId}:${strike.sourceNamePt}"
                if (lastEnemySpecialKey != key) {
                    val title = attacker.currentIntention.titlePt.ifBlank { strike.sourceNamePt }
                    val effectLine = frame.step.effectSummaryPt.ifBlank { frame.summaryPt.orEmpty() }.trimEnd('.')
                    cues[frame.index] = TechniqueCutInCue(
                        ordinal = nextOrdinal++,
                        heroId = strike.targetHeroId,
                        namePt = title,
                        rank = CardRank.GOLD,
                        abilityId = null,
                        summaryPt = effectLine.ifBlank { null },
                        enemyKind = attacker.kind,
                        enemyNamePt = attacker.kind.displayName
                    )
                    lastEnemySpecialKey = key
                }
            }
            continue
        }

        val playCard = activePlayCard
        if (emittedForActivePlay || playCard == null) continue
        val ability = playCard.abilityId
        val effectSummary = if (playCard.ultimate) {
            RulesetCatalogue.ultimateDefinition(playCard.heroId, playCard.rules).effectTextPt.trimEnd('.')
        } else if (ability != null) {
            conciseEffectHintPt(ability, playCard.rank, playCard.rules)
        } else {
            frame.summaryPt
        }
        cues[frame.index] = TechniqueCutInCue(
            ordinal = nextOrdinal++,
            heroId = playCard.heroId,
            namePt = playCard.name,
            rank = playCard.rank,
            abilityId = ability.takeUnless { playCard.ultimate },
            summaryPt = effectSummary
        )
        emittedForActivePlay = true
    }
    return cues
}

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
    val highlight = cue.isHeroHighlight
    val enemySpecial = cue.isEnemySpecial
    val heroAccent = if (enemySpecial) world.danger else heroSignature(cue.heroId).tint
    val metal = when {
        enemySpecial -> world.danger
        highlight -> Color(0xFFFFD94A)
        else -> rankMetal(cue.rank)
    }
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
    val plate = if (enemySpecial) Color(0xFF1A1016) else Color(0xFF141A25)
    val artShade = remember(plate) { Brush.horizontalGradient(listOf(plate, plate.copy(alpha = .15f), Color.Transparent)) }
    val gradientColors = when {
        enemySpecial -> listOf(Color(0xFF33141B), Color(0xFF1B1117), Color(0xFF10131C))
        highlight -> listOf(Color(0xFF3A2910), Color(0xFF211A14), Color(0xFF121620))
        else -> listOf(Color(0xFF201A19), plate, Color(0xFF101822))
    }
    val badgeText = when {
        enemySpecial -> "⚠ ${cue.enemyNamePt ?: "INIMIGO"} · ESPECIAL"
        cue.ultimate -> "★ ${cue.heroId.displayName} · SUPREMO"
        cue.rank == CardRank.GOLD -> "★ ${cue.heroId.displayName} · OURO"
        else -> "${cue.heroId.displayName} · ${cue.rank.displayName}"
    }
    val badgeBg = when {
        enemySpecial -> Color(0xFF3C141D)
        highlight -> Color(0xFF38270B)
        else -> Color(0xFF222332)
    }
    val titleFontSp = if (highlight) 18.sp else if (enemySpecial) 16.sp else 15.sp
    val titleLineSp = if (highlight) 21.sp else 18.sp
    val verticalPad = if (highlight || enemySpecial) 8.dp else 5.dp
    val startPad = if (highlight || enemySpecial) 19.dp else 16.dp
    val artWidthFrac = if (highlight) .43f else .36f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (!reducedMotion) {
                    val appear = 1f - (1f - entry()) * (1f - entry())
                    alpha = appear * (1f - exit())
                    translationX = (-26f * (1f - appear) + 32f * exit()).dp.toPx()
                    if (highlight) {
                        val punch = 1f + 0.045f * (1f - appear)
                        scaleX = punch
                        scaleY = punch
                    }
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
            val lineCount = if (highlight) 16 else 10
            for (i in 0 until lineCount) {
                val y = size.height * (.06f + i * (.88f / lineCount))
                val x = (i % 4) * size.width * .09f
                lines.moveTo(x, y)
                lines.lineTo(x + size.width * (.24f + (i % 3) * .13f), y - bevel * 1.1f)
            }
            val gradient = Brush.linearGradient(gradientColors, Offset.Zero, Offset(size.width, size.height))
            val darkStroke = Stroke(5.dp.toPx())
            val edgeStroke = Stroke(if (highlight || enemySpecial) 2.dp.toPx() else 1.4.dp.toPx())
            val innerGlowStroke = Stroke(4.5.dp.toPx())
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
                if (highlight || enemySpecial) {
                    drawPath(strip, metal, alpha = .22f, style = innerGlowStroke)
                }
                drawPath(strip, metal, alpha = if (highlight || enemySpecial) .95f else .75f, style = edgeStroke)
                if (!reducedMotion) {
                    val streakColor = if (highlight) metal else heroAccent
                    drawPath(lines, streakColor, alpha = if (highlight) .18f + .38f * sweep else .09f + .26f * sweep, style = edgeStroke)
                }
            }
        })
        if (!reducedMotion) {
            Box(Modifier.matchParentSize().padding(end = 9.dp)) {
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(artWidthFrac).fillMaxHeight()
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
                .padding(start = startPad, end = 7.dp, top = verticalPad, bottom = verticalPad),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = badgeText,
                color = metal,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (highlight) 1.0.sp else 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.background(badgeBg, GameShapes.Button).padding(horizontal = 6.dp, vertical = 1.dp)
            )
            Text(
                text = cue.namePt,
                color = if (highlight) Color(0xFFFFF4CC) else world.text,
                fontSize = titleFontSp,
                lineHeight = titleLineSp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont,
                softWrap = true,
                modifier = Modifier.testTag("technique-cut-in-name")
            )
            cue.summaryPt?.takeIf { it.isNotBlank() }?.let { summary ->
                Text(
                    text = summary,
                    color = world.text.copy(alpha = .86f),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("technique-cut-in-summary")
                )
            }
        }
    }
}
