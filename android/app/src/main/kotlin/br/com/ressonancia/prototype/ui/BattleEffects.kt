package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import kotlin.math.*

/** Projects confirmed events into positions measured from the stage and logical hands. */
@Composable
internal fun BoxScope.BattleEffects(
    frame: BattleFrame, motionProgress: () -> Float, bounds: Map<String, Rect>, origin: Offset,
    reduced: Boolean, viewer: HeroId, hitCount: Int
) {
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current
    val flash = LocalBattleImpactFlash.current
    val event = frame.event
    val card = frame.card
    val actor = card?.heroId ?: frame.step.actorHeroId ?: HeroId.ILSA
    val concealed = frame.concealsHandCardFor(viewer)
    val impact by remember(motionProgress, reduced) { derivedStateOf { reduced || motionProgress() >= BATTLE_IMPACT } }
    val revealSettled by remember(motionProgress, reduced) {
        derivedStateOf { reduced || motionProgress() >= BATTLE_REVEAL_END }
    }
    fun center(key: String, fallback: Offset): Offset = bounds[key]?.center?.minus(origin) ?: fallback
    fun handCenter(state: CombatState, heroId: HeroId, ids: List<String>, fallback: Offset): Offset {
        val hand = state.hero(heroId).hand
        val index = hand.indexOfFirst { stack -> stack.members.any { it.id in ids } }
        val lane = bounds["hand:${heroId.name}"] ?: return fallback
        return if (index < 0) fallback else battleHandCardCenter(lane, hand.size, index, density.density) - origin
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val actorPoint = center("hero:${actor.name}", Offset(w / 2, h * .84f))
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
        val enemyTarget = enemyId?.let { center("enemy:$it", Offset(w / 2, h * .4f)) } ?: Offset(w / 2, h * .4f)
        val enemyFooting = enemyId?.let { bounds["enemy:$it"] }?.let { box ->
            Offset(box.center.x, box.bottom - with(density) { BossStageTuning.SPRITE_FLOOR_PADDING_DP.dp.toPx() }) - origin
        }
        val targetHero = when (event) {
            is CombatDomainEvent.GuardGainedByHero -> event.heroId
            is CombatDomainEvent.DamageDealtToHero -> event.targetHeroId
            is CombatDomainEvent.BridgeTransferred -> event.toHero
            else -> frame.step.targetHeroId
        }
        val heroTarget = targetHero?.let { center("hero:${it.name}", actorPoint) } ?: actorPoint
        val rankChange = event is CombatDomainEvent.HandMerged || event is CombatDomainEvent.CardPromoted
        val labelsTop = if (rankChange) frame.before.enemies.minOfOrNull {
            bounds["enemy-label:${it.instanceId}"]?.top?.minus(origin.y) ?: h
        } ?: h else h
        val nominalHeight = if (event is CombatDomainEvent.HandMerged) 130.dp else 115.dp
        val rankLimit = (labelsTop - with(density) { 9.dp.toPx() }).coerceAtLeast(1f)
        val rankBelowHud = rankChange && rankLimit < with(density) { 44.dp.toPx() }
        val handTop = (bounds["hand:${HeroId.RHEN.name}"]?.top?.minus(origin.y) ?: (h - with(density) { 70.dp.toPx() }))
            .coerceIn(0f, h)
        // With very tall labels the hand lane has more room than the space above the enemies.
        val rankHeight = if (rankBelowHud) minOf(64.dp, with(density) { (h - handTop).toDp() })
            else minOf(nominalHeight, with(density) { rankLimit.toDp() })
        val rankHeightPx = with(density) { rankHeight.toPx() }
        val rankY = if (rankBelowHud) (h + handTop) / 2 else minOf(h * .48f, rankLimit - rankHeightPx / 2)
        val impactCenter = Offset(w * .5f, rankY)
        val rankWidth = rankHeight * (88f / 130f)
        val rankWidthPx = with(density) { rankWidth.toPx() }
        val isMove = event is CombatDomainEvent.ActionExecuted &&
            (event.verb == ActionVerb.FREE_MOVE || event.verb == ActionVerb.PAID_MOVE)
        val posture = event is CombatDomainEvent.ActionExecuted && event.verb == ActionVerb.PLAY && card != null &&
            card.abilityId?.let { RulesetCatalogue.cardDefinition(it, card.rules).cardType } == CardType.POSTURE
        val target = when (event) {
            is CombatDomainEvent.HandMerged, is CombatDomainEvent.CardPromoted -> impactCenter
            is CombatDomainEvent.BridgeTransferred -> handCenter(frame.after, event.toHero, event.memberIds, heroTarget)
            is CombatDomainEvent.DamageDealtToHero, is CombatDomainEvent.GuardGainedByHero -> heroTarget
            is CombatDomainEvent.ActionExecuted -> when {
                isMove -> handCenter(frame.after, event.heroId, card?.physicalIds.orEmpty(), handPoint)
                posture -> actorPoint
                else -> enemyTarget
            }
            else -> enemyTarget
        }
        val heroesTop = bounds["hero:${HeroId.RHEN.name}"]?.top?.minus(origin.y) ?: h * .76f
        val actorLabelHeight = 32.dp * density.fontScale.coerceAtLeast(1f)
        val actorLabelHeightPx = with(density) { actorLabelHeight.toPx() }
        val cardBottom = (heroesTop - actorLabelHeightPx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)
        val revealHeightPx = min(with(density) { 164.dp.toPx() },
            (cardBottom - with(density) { 8.dp.toPx() }).coerceAtLeast(1f))
        val showcase = Offset(w * .5f, (cardBottom - revealHeightPx / 2).coerceAtLeast(revealHeightPx / 2))
        val status = (event as? CombatDomainEvent.StatusAppliedToEnemy)?.statusNamePt
        val signature = when {
            status?.startsWith("Congelar") == true || status == "Estilhaçar" -> BattleSignature.CRYSTAL
            status == "Chamuscar" -> BattleSignature.EMBER
            status?.startsWith("Atordoar") == true -> BattleSignature.MARK
            else -> battleSignature(frame)
        }
        val color = when {
            rankChange && card != null -> rankMetal(card.rank)
            event is CombatDomainEvent.DamageDealtToHero -> world.attack
            else -> signature.tint
        }
        val rhen = center("hero:${HeroId.RHEN.name}", Offset(w * .25f, h * .82f))
        val ilsa = center("hero:${HeroId.ILSA.name}", Offset(w * .75f, h * .82f))
        val bridgeDepth = with(density) { 44.dp.toPx() }
        val promoter = (event as? CombatDomainEvent.CardPromoted)?.let { if (it.targetHeroId == HeroId.RHEN) ilsa else rhen }
        val guard = posture || event is CombatDomainEvent.GuardGainedByHero || event is CombatDomainEvent.GuardGainedByEnemy
        val absorbs = frame.step.damageToGuard > 0
        val resonance = (event as? CombatDomainEvent.DamageDealtToEnemy)?.isResonance == true
        val showsImpact = frame.isHit || event is CombatDomainEvent.BridgeTransferred || rankChange || isMove || guard ||
            event is CombatDomainEvent.DelayedStrikeMarked || event is CombatDomainEvent.DelayedStrikeDetonated ||
            event is CombatDomainEvent.MultiHitOverflow || status != null
        fun at(point: Offset, width: Dp, height: Dp): Modifier = Modifier.offset {
            IntOffset((point.x - width.toPx() / 2).roundToInt(), (point.y - height.toPx() / 2).roundToInt())
        }.size(width, height)
        fun GraphicsLayerScope.place(point: Offset, width: Dp, height: Dp) {
            translationX = point.x - width.toPx() / 2
            translationY = point.y - height.toPx() / 2
        }

        if (rankChange && card != null) {
            if (event is CombatDomainEvent.HandMerged && !impact) {
                val inputs = frame.mergeInputs.ifEmpty { listOf(card.copy(rank = frame.artRankBefore ?: CardRank.BRONZE)) }
                inputs.forEachIndexed { index, input ->
                    val side = index - (inputs.size - 1) / 2f
                    val spread = Offset(side * rankWidthPx, 0f)
                    val fallback = center("hero:${input.heroId.name}", actorPoint) + spread
                    val from = handCenter(frame.before, input.heroId, input.physicalIds, fallback)
                    GameCardFace(input, Modifier.size(rankWidth, rankHeight).graphicsLayer {
                        val p = motionProgress()
                        val flight = battleFlightProgress(p)
                        place(battleFusionPoint(from, impactCenter, spread, p), rankWidth, rankHeight)
                        cameraDistance = 320.dp.toPx()
                        scaleX = .78f + (RANK_CONTACT_SCALE - .78f) * flight
                        scaleY = scaleX
                        rotationY = battleRankFlip(p, if (side < 0f) -1f else 1f)
                        rotationZ = side * 22f * (1f - flight)
                        shadowElevation = (4.dp + 12.dp * flight).toPx()
                        cardLiftShadow()
                    }, concealed = concealed)
                }
            } else {
                val preview = if (!impact && event is CombatDomainEvent.CardPromoted) card.copy(rank = event.fromRank) else card
                GameCardFace(preview, Modifier.size(rankWidth, rankHeight).graphicsLayer {
                    val p = motionProgress()
                    val point = if (reduced || impact) impactCenter else battleFlightPoint(handPoint, impactCenter, p)
                    place(point, rankWidth, rankHeight)
                    cameraDistance = 320.dp.toPx()
                    scaleX = rankUpScale(p, reduced)
                    scaleY = scaleX
                    rotationY = if (reduced) 0f else battleRankFlip(p)
                    shadowElevation = (if (reduced) 4.dp else 14.dp).toPx()
                    cardLiftShadow()
                }.testTag("battle-rank-card"), concealed = concealed)
            }
        } else if (card != null && (card.abilityId != null || card.ultimate || card.publicCardType != null)) {
            val reveal = !concealed && (event is CombatDomainEvent.DamageDealtToEnemy || event is CombatDomainEvent.GuardGainedByHero ||
                (event is CombatDomainEvent.ActionExecuted && (event.verb == ActionVerb.PLAY || event.verb == ActionVerb.ULTIMATE)))
            val hasFlight = frame.isHit || isMove || event is CombatDomainEvent.BridgeTransferred || guard
            val showCard = when (event) {
                is CombatDomainEvent.ActionExecuted -> event.verb != ActionVerb.PASS
                is CombatDomainEvent.DamageDealtToEnemy, is CombatDomainEvent.BridgeTransferred,
                is CombatDomainEvent.CardDrawn, is CombatDomainEvent.GuardGainedByHero -> true
                else -> false
            }
            if (showCard) {
                val cardHeight = if (reveal) with(density) { revealHeightPx.toDp() } else minOf(136.dp, maxHeight)
                val cardWidth = cardHeight * (112f / 164f)
                GameCardFace(card, Modifier.size(cardWidth, cardHeight).graphicsLayer {
                    val p = motionProgress()
                    val flight = battleFlightProgress(p)
                    val point = when {
                        reveal -> if (reduced) showcase else battleRevealPoint(handPoint, showcase, p)
                        reduced -> target
                        event is CombatDomainEvent.BridgeTransferred -> battleBridgePoint(handPoint, target, p, bridgeDepth)
                        hasFlight -> battleFlightPoint(handPoint, target, p, 18.dp.toPx())
                        else -> showcase
                    }
                    place(point, cardWidth, cardHeight)
                    cameraDistance = 340.dp.toPx()
                    rotationZ = if (reduced || !hasFlight) 0f else -8f * (1f - flight)
                    rotationY = if (reduced || !hasFlight) 0f else -12f * sin(flight * PI.toFloat())
                    scaleX = if (reduced) 1f else 1f + sin(flight * PI.toFloat()) * .14f
                    scaleY = scaleX
                    shadowElevation = if (reduced) 0f else 18.dp.toPx()
                    cardLiftShadow()
                    alpha = if (p > .82f && hasFlight && !reduced) ((.94f - p) / .12f).coerceIn(0f, 1f) else 1f
                }.testTag("battle-effect-card"), concealed = concealed)
                if (reveal && revealSettled) Text(
                    "${card.heroId.displayName}${if (card.heroId != viewer) " · Com você" else " · Em ação"}",
                    color = world.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = at(showcase + Offset(0f, revealHeightPx / 2 + with(density) { 4.dp.toPx() } + actorLabelHeightPx / 2),
                        180.dp, actorLabelHeight)
                        .background(world.background.copy(alpha = .94f), GameShapes.Panel).padding(5.dp).testTag("battle-card-actor")
                )
            }
        }
        if (showsImpact) {
            val ink = remember(density.density) { BattleImpactInk(density.density) }
            val reveal = card != null && !concealed && (event is CombatDomainEvent.DamageDealtToEnemy || event is CombatDomainEvent.GuardGainedByHero)
            val from = when {
                event is CombatDomainEvent.MultiHitOverflow -> center("enemy:${event.fromEnemyId}", enemyTarget)
                event is CombatDomainEvent.DamageDealtToHero -> enemyTarget
                reveal -> showcase
                else -> handPoint
            }
            val emphasized = card?.rank == CardRank.GOLD || card?.ultimate == true
            Canvas(Modifier.fillMaxSize()) {
                val progress = motionProgress()
                val pulse = if (reduced) .76f else battleImpactPulse(progress)
                if (event is CombatDomainEvent.BridgeTransferred) {
                    drawBridgeArc(handPoint, target, progress, bridgeDepth, ink, reduced)
                }
                if (resonance) {
                    drawDuetClimax(rhen, ilsa, target, progress, reduced, ink)
                } else if (isMove) {
                    val phase = battleFlightProgress(progress)
                    val cursor = if (reduced) target else battleFlightPoint(handPoint, target, progress, 18.dp.toPx())
                    val strength = if (reduced) .72f else .35f + sin(phase * PI.toFloat()) * .65f
                    drawFantasyDust(cursor + Offset(0f, 20.dp.toPx()), 30.dp.toPx(), phase, strength, world.gold, ink.elemental)
                } else if (progress >= BATTLE_IMPACT || reduced) {
                    when {
                        rankChange -> drawRankArrival(impactCenter, Size(rankWidthPx, rankHeightPx), color, progress, reduced, ink)
                        guard -> drawGuardArrival(target, world.defense, pulse, reduced, ink)
                        else -> drawBattleImpact(signature, color, target, from, progress, reduced,
                            if (reduced) 1 else hitCount, emphasized, ink, enemyFooting)
                    }
                    if (absorbs) drawGuardArrival(target, world.defense, pulse * .82f, reduced, ink)
                } else if (promoter != null) {
                    drawPromotionThread(promoter, battleFlightPoint(handPoint, target, progress), progress, ink)
                } else if (rankChange) {
                    val gather = battleFlightProgress(progress)
                    drawFantasyDust(impactCenter, (56f - 30f * gather).dp.toPx(), gather, gather, color, ink.elemental)
                } else if (guard && progress > .31f) {
                    drawGuardArrival(target, world.defense, (progress - .31f) * 2.3f, false, ink)
                } else if (frame.isHit || event is CombatDomainEvent.MultiHitOverflow) {
                    val cursor = battleEffectProgress(progress, reveal)
                    val tip = battleFlightPoint(from, target, cursor)
                    val trail = battleFlightPoint(from, target, (cursor - .16f).coerceAtLeast(0f))
                    drawBattleTrail(signature, color, trail, tip, ink)
                }
                if (!reduced && frame.isHit) drawDirectionalImpactFlash(target, from, color, flash(), ink)
            }
        }
        val removed = (event as? CombatDomainEvent.GuardRemovedBeforeHit)?.removedGuard ?: 0
        val received = frame.step.damageToGuard.coerceAtLeast(removed)
        val gained = frame.step.guardGained
        val hp = frame.step.damageToHp
        if (impact && (frame.isHit || gained > 0 || received > 0)) {
            val text = remember(hp, received, gained) {
                buildAnnotatedString {
                    if (hp > 0) withStyle(SpanStyle(color = Color(0xFFFFD5BA))) { append("−$hp Vida") }
                    if (received > 0) {
                        if (hp > 0) append('\n')
                        withStyle(SpanStyle(color = Color(0xFFBBE9FC))) { append("−$received Guarda") }
                    }
                    if (gained > 0) {
                        if (hp > 0 || received > 0) append('\n')
                        withStyle(SpanStyle(color = Color(0xFFC7F4E3))) { append("+$gained Guarda") }
                    }
                    if (hp == 0 && received == 0 && gained == 0) append("Bloqueado")
                }
            }
            val impactScale = density.fontScale.coerceAtLeast(1f)
            val impactWidth = minOf(180.dp * impactScale, maxWidth)
            val halfWidth = with(density) { impactWidth.toPx() } / 2
            val numberPosition = Offset(target.x.coerceIn(halfWidth, maxOf(halfWidth, w - halfWidth)),
                target.y - with(density) { 12.dp.toPx() })
            val emphasis = (if (resonance || card?.ultimate == true) .14f else .07f) +
                ((hp + received).coerceAtMost(36) / 36f) * .09f
            Text(text, color = world.text, fontSize = 21.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(shadow = Shadow(Color(0xFF1A0F13), Offset(1.3f, 2.2f), 6f)),
                modifier = at(numberPosition, impactWidth, 85.dp * impactScale)
                    .graphicsLayer {
                        if (!reduced) {
                            val remaining = battleImpactPulse(motionProgress())
                            val t = 1f - remaining
                            translationY = -(18f * t + 22f * t * (1f - t)).dp.toPx()
                            scaleX = 1f + remaining * emphasis
                            scaleY = scaleX
                        }
                    }.semantics { liveRegion = LiveRegionMode.Polite }.testTag("impact-feedback"))
        }
    }
}
