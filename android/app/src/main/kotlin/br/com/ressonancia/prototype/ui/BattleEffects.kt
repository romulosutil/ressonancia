package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.ui.vfx.VfxCanvasOverlay
import br.com.ressonancia.prototype.ui.vfx.VfxCompletionOverlay
import br.com.ressonancia.prototype.ui.vfx.VfxEffectKind
import br.com.ressonancia.prototype.ui.vfx.VfxEngine
import br.com.ressonancia.prototype.ui.vfx.VfxFloatingNumbersOverlay
import kotlin.math.*

internal class BattleOverlayAnchors {
    val bounds = mutableStateMapOf<String, Rect>()
    var viewport by mutableStateOf(Rect.Zero)
    var arena by mutableStateOf(Rect.Zero)
    var floorY by mutableStateOf<Float?>(null)
}

internal fun LayoutCoordinates.battleLayoutRect(): Rect =
    Rect(positionInRoot(), Size(size.width.toFloat(), size.height.toFloat()))

internal fun battleAnchorInViewport(anchor: Offset, viewportOrigin: Offset): Offset = anchor - viewportOrigin

@Composable
internal fun BoxScope.BattleReplayEffects(
    anchors: BattleOverlayAnchors,
    frame: BattleFrame?,
    progress: () -> Float,
    reduced: Boolean,
    hitCount: Int,
    completionVictory: Boolean?,
    motionRunning: Boolean,
    edgeToEdge: Boolean = false
) {
    val viewport = anchors.viewport
    if (viewport.isEmpty || anchors.arena.isEmpty) return
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val safeTop = if (edgeToEdge) insets.getTop(density).toFloat() else 0f
    val safeBottom = viewport.height - if (edgeToEdge) insets.getBottom(density).toFloat() else 0f
    val floorY = (anchors.floorY ?: anchors.arena.bottom) - viewport.top
    if (frame != null) {
        BattleEffects(frame, progress, anchors.bounds, viewport, anchors.arena, floorY, reduced, hitCount, safeTop, safeBottom)
    } else if (completionVictory != null) {
        VfxCompletionOverlay(completionVictory, reduced, motionRunning,
            modifier = Modifier.matchParentSize().zIndex(BattleLayer.IMPACT).testTag("battle-completion-vfx"),
            floorYFraction = floorY / viewport.height)
    }
}

/** Projects confirmed events into positions measured from the stage and logical hands. */
@Composable
private fun BoxScope.BattleEffects(
    frame: BattleFrame, motionProgress: () -> Float, bounds: Map<String, Rect>, root: Rect, arena: Rect, floorY: Float,
    reduced: Boolean, hitCount: Int, safeTop: Float, safeBottom: Float
) {
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current
    val flash = LocalBattleImpactFlash.current
    val event = frame.event
    val origin = root.topLeft
    val card = frame.card
    val actor = card?.heroId ?: frame.step.actorHeroId ?: HeroId.ILSA
    val impact by remember(motionProgress, reduced) { derivedStateOf { reduced || motionProgress() >= BATTLE_IMPACT } }
    fun center(key: String, fallback: Offset): Offset = bounds[key]?.center?.let { battleAnchorInViewport(it, origin) } ?: fallback
    fun handCenter(state: CombatState, heroId: HeroId, ids: List<String>, fallback: Offset): Offset {
        val hand = state.hero(heroId).hand
        val index = hand.indexOfFirst { stack -> stack.members.any { it.id in ids } }
        val lane = bounds["hand:${heroId.name}"] ?: return fallback
        return if (index < 0) fallback else battleHandCardCenter(lane, hand.size, index, density.density) - origin
    }

    val viewport = Modifier.matchParentSize()
    val w = root.width
    val h = root.height
    val arenaCenter = arena.center - origin
    val actorPoint = center("portrait:" + actor.name, center("hero:" + actor.name, Offset(w / 2, h * .84f)))
    val cardBounds = bounds["card:active"]
    val cardAnchor = cardBounds?.center?.minus(origin)
    val cardLaunch = cardBounds?.topCenter?.minus(origin)
    val handPoint = card?.let { handCenter(frame.before, it.heroId, it.physicalIds, actorPoint) } ?: actorPoint
    val enemyId = when (event) {
        is CombatDomainEvent.DelayedStrikeMarked -> event.targetEnemyId
        is CombatDomainEvent.DelayedStrikeDetonated -> event.targetEnemyId
        is CombatDomainEvent.MultiHitOverflow -> event.toEnemyId
        is CombatDomainEvent.DamageDealtToHero -> event.sourceEnemyId
        is CombatDomainEvent.StatusAppliedToEnemy -> event.enemyId
        is CombatDomainEvent.GuardGainedByEnemy -> event.enemyId
        is CombatDomainEvent.GuardRemovedBeforeHit -> event.targetEnemyId
        else -> frame.step.targetEnemyId
    }
    val enemyTarget = enemyId?.let { center("enemy:$it", arenaCenter) } ?: arenaCenter
    val enemyFooting = enemyId?.let { bounds["enemy:$it"] }?.let { box ->
        Offset(box.center.x, box.bottom - with(density) { BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp.toPx() }) - origin
    }
    val targetHero = when (event) {
        is CombatDomainEvent.GuardGainedByHero -> event.heroId
        is CombatDomainEvent.DamageDealtToHero -> event.targetHeroId
        is CombatDomainEvent.BridgeTransferred -> event.toHero
        is CombatDomainEvent.CardPromoted -> event.targetHeroId
        else -> frame.step.targetHeroId
    }
    val heroTarget = targetHero?.let { center("hero:" + it.name, actorPoint) } ?: actorPoint
    val isMove = event is CombatDomainEvent.ActionExecuted &&
        (event.verb == ActionVerb.FREE_MOVE || event.verb == ActionVerb.PAID_MOVE)
    val posture = event is CombatDomainEvent.ActionExecuted && event.verb == ActionVerb.PLAY && card != null &&
        card.abilityId?.let { RulesetCatalogue.cardDefinition(it, card.rules).cardType } == CardType.POSTURE
    val target = when (event) {
        is CombatDomainEvent.BridgeTransferred -> handCenter(frame.after, event.toHero, event.memberIds, heroTarget)
        is CombatDomainEvent.CardPromoted, is CombatDomainEvent.HandMerged -> cardAnchor ?: heroTarget
        is CombatDomainEvent.DamageDealtToHero, is CombatDomainEvent.GuardGainedByHero -> heroTarget
        is CombatDomainEvent.CombatEnded -> if (event.victory) arenaCenter else enemyTarget
        is CombatDomainEvent.ActionExecuted -> when {
            isMove -> handCenter(frame.after, event.heroId, card?.physicalIds.orEmpty(), handPoint)
            posture -> actorPoint
            else -> enemyTarget
        }
        else -> enemyTarget
    }
    val status = (event as? CombatDomainEvent.StatusAppliedToEnemy)?.statusNamePt
    val signature = when {
        status?.startsWith("Congelar") == true || status == "Estilhaçar" -> BattleSignature.CRYSTAL
        status == "Chamuscar" -> BattleSignature.EMBER
        status?.startsWith("Atordoar") == true -> BattleSignature.MARK
        else -> battleSignature(frame)
    }
    val color = when {
        event is CombatDomainEvent.DamageDealtToHero -> world.attack
        else -> signature.tint
    }
    val rhen = center("portrait:RHEN", center("hero:RHEN", Offset(w * .25f, h * .82f)))
    val ilsa = center("portrait:ILSA", center("hero:ILSA", Offset(w * .75f, h * .82f)))
    val guard = posture || event is CombatDomainEvent.GuardGainedByHero || event is CombatDomainEvent.GuardGainedByEnemy
    val absorbs = frame.step.damageToGuard > 0
    // Both heroes' lights meet on the enemy: the Ressonância Dupla and the Quebra em Dupla (5.0-J.5).
    val resonance = (event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true || event is CombatDomainEvent.EnemyBlowBroken
    val showsImpact = (frame.isHit || event is CombatDomainEvent.EnemyBlowBroken || event is CombatDomainEvent.BridgeTransferred || isMove || guard ||
        event is CombatDomainEvent.DelayedStrikeMarked || event is CombatDomainEvent.DelayedStrikeDetonated ||
        event is CombatDomainEvent.MultiHitOverflow || event is CombatDomainEvent.CardPromoted || event is CombatDomainEvent.HandMerged ||
        event is CombatDomainEvent.CombatEnded || status != null)

    if (showsImpact) {
        val vfxSprites = br.com.ressonancia.prototype.ui.vfx.rememberVfxSprites()
        val ink = remember(density.density, vfxSprites) { BattleImpactInk(density.density, vfxSprites) }
        val reveal = frame.revealsBattleCard()
        val sourceHand = if (reveal) cardLaunch ?: actorPoint else handPoint
        val from = when {
            event is CombatDomainEvent.MultiHitOverflow -> center("enemy:${event.fromEnemyId}", enemyTarget)
            event is CombatDomainEvent.DamageDealtToHero -> enemyTarget
            event is CombatDomainEvent.BridgeTransferred -> handCenter(frame.before, event.fromHero, event.memberIds,
                center("hand:" + event.fromHero.name, actorPoint))
            event is CombatDomainEvent.CardPromoted -> ilsa
            resonance -> rhen
            else -> sourceHand
        }
        val groundOriginY = when (event) {
            is CombatDomainEvent.DamageDealtToHero -> enemyFooting?.y ?: enemyTarget.y
            else -> maxOf(from.y, floorY)
        }
        val groundTargetY = when (event) {
            is CombatDomainEvent.DamageDealtToHero -> floorY
            is CombatDomainEvent.CombatEnded -> floorY
            else -> enemyFooting?.y ?: (target.y + with(density) { 18.dp.toPx() })
        }
        val vfxCue = remember(frame, from, target, groundOriginY, groundTargetY, resonance, ilsa, hitCount, reduced) {
            VfxEngine.cueForFrame(
                frame = frame,
                origin = from,
                target = target,
                groundOriginY = groundOriginY,
                groundTargetY = groundTargetY,
                secondaryOrigin = if (resonance) ilsa else null,
                progress = 0f,
                hitCount = hitCount,
                reducedMotion = reduced
            )
        }

        if (vfxCue != null && (vfxCue.cameraStrike == null || impact && !reduced)) {
            val cueModifier = if (vfxCue.cameraStrike != null) viewport.testTag("battle-camera-impact") else viewport
            VfxCanvasOverlay(vfxCue, motionProgress, flash, cueModifier.zIndex(BattleLayer.IMPACT))
        }

        val needsLegacyOverlay = vfxCue == null || (absorbs && event !is CombatDomainEvent.DamageDealtToHero)
        if (needsLegacyOverlay) {
            Canvas(viewport.zIndex(BattleLayer.IMPACT)) {
                val progress = motionProgress()
                val pulse = if (reduced) .76f else battleImpactPulse(progress)
                if (isMove) {
                    val phase = battleFlightProgress(progress)
                    val cursor = if (reduced) target else battleFlightPoint(sourceHand, target, progress, 18.dp.toPx())
                    val strength = if (reduced) .72f else .35f + sin(phase * PI.toFloat()) * .65f
                    drawFantasyDust(cursor + Offset(0f, 20.dp.toPx()), 30.dp.toPx(), phase, strength, world.gold, ink.elemental)
                } else if (vfxCue == null) {
                    if (progress >= BATTLE_IMPACT || reduced) {
                        drawBattleImpact(signature, color, target, from, progress, reduced,
                            if (reduced) 1 else hitCount, false, ink, enemyFooting)
                    } else if (frame.isHit) {
                        val cursor = battleEffectProgress(progress, reveal)
                        val tip = battleFlightPoint(from, target, cursor)
                        val trail = battleFlightPoint(from, target, (cursor - .16f).coerceAtLeast(0f))
                        drawBattleTrail(signature, color, trail, tip, ink)
                    }
                    if (!reduced && frame.isHit) drawDirectionalImpactFlash(target, from, color, flash(), ink)
                }
                if (absorbs && (progress >= BATTLE_IMPACT || reduced) && vfxCue?.kind != VfxEffectKind.GUARD_SHIELD) {
                    drawGuardArrival(target, world.defense, pulse * .82f, reduced, ink)
                }
            }
        }
    }

    val floatingNumbers = remember(frame) {
        VfxEngine.floatingNumbersFor(frame)
    }
    if (impact && floatingNumbers.isNotEmpty()) {
        VfxFloatingNumbersOverlay(
            numbers = floatingNumbers,
            target = if (event is CombatDomainEvent.DamageDealtToHero) {
                bounds["hero:" + event.targetHeroId.name]?.topCenter?.minus(origin) ?: target
            } else target,
            progress = motionProgress,
            reducedMotion = reduced,
            artWidth = with(density) { w.toDp() },
            viewportTopPx = safeTop,
            viewportBottomPx = safeBottom,
            modifier = viewport.zIndex(BattleLayer.NUMBERS)
        )
    }
}
