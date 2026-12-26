package br.com.ressonancia.prototype.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.model.ActionVerb
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.ui.vfx.VfxPalette
import br.com.ressonancia.prototype.ui.vfx.vfxActiveCardGoldPulse
import br.com.ressonancia.prototype.ui.vfx.vfxEaseOutBack

internal fun BattleFrame.revealsBattleCard(): Boolean = when (val cue = event) {
    is CombatDomainEvent.DamageDealtToEnemy, is CombatDomainEvent.GuardGainedByHero -> true
    is CombatDomainEvent.ActionExecuted -> cue.verb == ActionVerb.PLAY || cue.verb == ActionVerb.ULTIMATE
    else -> false
}

@Composable
internal fun BattleTurnBanner(frame: BattleFrame, viewer: HeroId, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    val actor = frame.card?.heroId?.takeIf { frame.revealsBattleCard() && !frame.concealsHandCardFor(viewer) }
    val bannerHeight = maxOf(24.dp, 17.dp * LocalDensity.current.fontScale + 7.dp)
    Box(modifier.fillMaxWidth().height(bannerHeight), contentAlignment = Alignment.Center) {
        if (actor != null) Text(
            "${actor.displayName} · ${if (actor == viewer) "Em ação" else "Com você"}",
            color = world.accent, fontFamily = GameDisplayFont, fontWeight = FontWeight.Bold,
            fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(min = 142.dp)
                .intentPlate(world.background, world.outline).padding(horizontal = 12.dp, vertical = 3.dp)
                .testTag("battle-card-actor")
        )
    }
}

/** Reproduz as cartas físicas no centro do palco, entre o piso e a faixa de turno. */
@Composable
internal fun BattleCardSlot(
    frame: BattleFrame,
    viewer: HeroId,
    reduced: Boolean,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    onCardBounds: ((Rect?) -> Unit)? = null
) {
    val activeCard = frame.card?.physicalIds
    AnimatedContent(
        targetState = frame,
        contentKey = { it.card?.physicalIds },
        transitionSpec = { gameSceneTransition(reduced, 120, 1) },
        modifier = modifier,
        label = "battle-active-card"
    ) { visibleFrame ->
        val isCurrent = visibleFrame.card?.physicalIds == activeCard
        BattleCardFrame(visibleFrame, viewer, reduced, if (isCurrent) progress else { { 1f } },
            Modifier.fillMaxSize().departingScene(isCurrent),
            onCardBounds.takeIf { isCurrent })
    }
}

@Composable
private fun BattleCardFrame(
    frame: BattleFrame,
    viewer: HeroId,
    reduced: Boolean,
    progress: () -> Float,
    modifier: Modifier,
    onCardBounds: ((Rect?) -> Unit)?
) {
    val card = frame.card
    if (card == null) {
        SideEffect { onCardBounds?.invoke(null) }
        return
    }
    val event = frame.event
    val rankChange = event is CombatDomainEvent.HandMerged || event is CombatDomainEvent.CardPromoted
    val show = rankChange || when (event) {
        is CombatDomainEvent.ActionExecuted -> event.verb != ActionVerb.PASS
        is CombatDomainEvent.DamageDealtToEnemy, is CombatDomainEvent.BridgeTransferred,
        is CombatDomainEvent.CardDrawn, is CombatDomainEvent.GuardGainedByHero -> true
        else -> false
    }
    if (!show || (card.abilityId == null && !card.ultimate && card.publicCardType == null)) {
        SideEffect { onCardBounds?.invoke(null) }
        return
    }
    val reportBounds = rememberUpdatedState(onCardBounds)
    DisposableEffect(Unit) { onDispose { reportBounds.value?.invoke(null) } }
    val concealed = frame.concealsHandCardFor(viewer)
    val impact = remember(progress, reduced, rankChange) {
        derivedStateOf(structuralEqualityPolicy()) { rankChange && (reduced || progress() >= BATTLE_IMPACT) }
    }.value
    val density = LocalDensity.current
    val vfxSprites = br.com.ressonancia.prototype.ui.vfx.rememberVfxSprites()
    val ink = remember(density.density, vfxSprites) { BattleImpactInk(density.density, vfxSprites) }
    val tint = if (rankChange) rankMetal(card.rank) else heroSignature(card.heroId).tint
    BoxWithConstraints(modifier.testTag("battle-card-slot"), contentAlignment = Alignment.Center) {
        val faceHeight = minOf(maxHeight * .88f, maxWidth * 1.36f)
        val faceWidth = faceHeight / 1.5f
        Box(Modifier.size(faceWidth, faceHeight).onGloballyPositioned { reportBounds.value?.invoke(it.battleLayoutRect()) })
        if (impact) Canvas(Modifier.matchParentSize()) {
            drawRankArrival(center, Size(faceWidth.toPx(), faceHeight.toPx()), tint, progress(), reduced, ink)
        }
        if (event is CombatDomainEvent.HandMerged && !impact && frame.mergeInputs.isNotEmpty()) {
            frame.mergeInputs.forEachIndexed { index, input ->
                val side = index - (frame.mergeInputs.size - 1) / 2f
                GameCardFace(input, Modifier.size(faceWidth, faceHeight).graphicsLayer {
                    val flight = battleFlightProgress(progress())
                    translationX = side * size.width * .79f * (1f - flight)
                    translationY = size.height * .22f * (1f - flight)
                    scaleX = .60f + .32f * flight
                    scaleY = scaleX
                    rotationZ = side * 14f * (1f - flight)
                }, concealed = concealed)
            }
        } else {
            val visible = if (event is CombatDomainEvent.CardPromoted && !impact) card.copy(rank = event.fromRank) else card
            val highlightCard = frame.revealsBattleCard() || rankChange
            GameCardFace(visible, Modifier.size(faceWidth, faceHeight)
                .vfxActiveCardGoldPulse(
                    active = highlightCard,
                    progress = progress,
                    accentTint = if (rankChange) rankMetal(card.rank) else VfxPalette.CardGold,
                    reducedMotion = reduced
                )
                .graphicsLayer {
                    if (!reduced) {
                        val p = progress()
                        val rawEntry = (p / BATTLE_REVEAL_END).coerceIn(0f, 1f)
                        val entry = if (rankChange) FastOutSlowInEasing.transform(rawEntry) else vfxEaseOutBack(rawEntry, 1.25f)
                        translationY = size.height * .16f * (1f - rawEntry)
                        scaleX = if (rankChange) rankUpScale(p, false).coerceAtMost(1.04f) else (.82f + .18f * entry).coerceIn(.78f, 1.07f)
                        scaleY = scaleX
                        rotationZ = -5f * (1f - rawEntry)
                        rotationY = if (rankChange) battleRankFlip(p) else 0f
                        cameraDistance = 320.dp.toPx()
                        alpha = .40f + .60f * rawEntry
                    }
                }
                .then(if (rankChange && !reduced) Modifier.rankSpecular(progress, tint) else Modifier)
                .testTag(if (rankChange) "battle-rank-card" else "battle-effect-card"),
                concealed = concealed,
                artFromRank = if (rankChange) frame.artRankBefore else null,
                artBlend = if (rankChange) rankUpArtBlend(progress(), reduced) else 1f)
        }
    }
}

private fun Modifier.rankSpecular(progress: () -> Float, metal: Color): Modifier = drawWithCache {
    val sheen = Brush.linearGradient(
        0f to Color.Transparent, .41f to metal.copy(alpha = .17f),
        .54f to VfxPalette.CardGoldHot.copy(alpha = .68f), 1f to Color.Transparent,
        start = Offset.Zero, end = Offset(size.width * .36f, size.height * .14f)
    )
    onDrawWithContent {
        drawContent()
        val t = ((progress() - BATTLE_IMPACT) / .26f).coerceIn(0f, 1f)
        if (t > 0f && t < 1f) {
            val sweep = (t * 1.46f - .46f) * size.width
            translate(sweep, 0f) {
                drawRect(sheen, topLeft = Offset(-sweep, 0f), size = size, blendMode = BlendMode.Screen)
            }
        }
    }
}
