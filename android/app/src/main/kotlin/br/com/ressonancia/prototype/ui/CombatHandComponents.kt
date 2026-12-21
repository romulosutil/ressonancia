package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitDragOrCancellation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.MoveDestinationOption
import kotlin.math.roundToInt

/**
 * Approved overlapping 6-card fan hand (§6.1 of direcao_de_arte.md, §12 of GDD 5.0, tela-combate-textos-v5.png).
 * Preserves strict left-to-right logical adjacency, highlights index 0 as the Bridge edge,
 * and adapts cleanly to 320dp, 360dp, and 414dp logical widths as well as < 6 or > 6 cards.
 */
@Composable
internal fun OverlappingSixCardFanHand(
    hand: List<HandStack>,
    rules: RulesetConfig,
    currentPlan: HeroTurnPlan,
    mergeIndices: Set<Int>,
    selectedCardIndex: Int?,
    reducedMotionEnabled: Boolean,
    draggedPhysicalId: String?,
    hovered: CombatDropDestination?,
    hoverValid: Boolean,
    onCardBounds: (String, Rect) -> Unit,
    onDragStart: (String, Rect, Offset) -> Unit,
    onDragDelta: (String, Offset, Long) -> Unit,
    onDragEnd: (String) -> Unit,
    onDragCancel: () -> Unit,
    onCardClick: (Int) -> Unit,
    movePlacement: CombatMovePlacement? = null,
    moveOptions: List<MoveDestinationOption> = emptyList(),
    onPlaceMove: (MoveTarget) -> Unit = {},
    /** Journey (0.3.0): cards armed by the partner, drawn with a glow and the engine's bonus. Empty outside journeys. */
    synergyHints: Map<String, SynergyHint> = emptyMap(),
    motionRunning: Boolean = true
) {
    val world = LocalWorldVisualTheme.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp

    if (hand.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Mão vazia", color = world.muted)
        }
        return
    }

    // Calculate responsive card dimensions and step so all cards fit cleanly in portrait (320dp, 360dp, 414dp+)
    val availableWidth = maxOf(280.dp, screenWidthDp - 20.dp)
    val count = hand.size
    val cardWidth: Dp = when {
        configuration.screenHeightDp <= 680 -> 92.dp
        screenWidthDp <= 330.dp -> 92.dp
        screenWidthDp <= 375.dp -> 100.dp
        else -> 108.dp
    }
    val cardHeight: Dp = cardWidth * 1.5f

    val stepX: Dp = if (count <= 1) {
        0.dp
    } else {
        val rawStep = (availableWidth - cardWidth) / (count - 1)
        // Temporary hands above six still fit the measured width; list mode offers wider targets.
        rawStep.coerceAtMost(cardWidth - 8.dp)
    }
    val totalFanWidth = cardWidth + stepX * (count - 1)
    val insertion = (hovered as? CombatDropDestination.Hand)?.target
    val landing = if (insertion != null && draggedPhysicalId != null) {
        stepX * handInsertionIndex(hand, draggedPhysicalId, insertion) + cardWidth / 2
    } else null
    val trayTint = if (insertion != null && !hoverValid) world.danger else world.accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight + 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .width(totalFanWidth)
                .height(cardHeight + 12.dp)
                .handTrayDepth(trayTint, landing, hoverValid)
        ) {
            val centerIdx = (count - 1) / 2f
            val arrangement = if (insertion != null && hoverValid && draggedPhysicalId != null)
                handArrangementForInsertion(hand, draggedPhysicalId, insertion) else hand
            for ((index, stack) in hand.withIndex()) {
                key(stack.primaryPhysicalId) {
                    var ownCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    val latestStart by rememberUpdatedState(onDragStart)
                    val latestDelta by rememberUpdatedState(onDragDelta)
                    val latestEnd by rememberUpdatedState(onDragEnd)
                    val latestCancel by rememberUpdatedState(onDragCancel)
                    val visualIndex = arrangement.indexOfFirst { it.primaryPhysicalId == stack.primaryPhysicalId }.coerceAtLeast(0)
                    val relativeToCenter = visualIndex - centerIdx
                    val rotationDeg = (relativeToCenter * 1.2f).coerceIn(-3f, 3f)
                    val arcOffsetY = (kotlin.math.abs(relativeToCenter) * 3.5f).dp
                    val isSelected = selectedCardIndex == index
                    val isBridgeEdge = index == 0
                    val hasMergeOpportunity = index in mergeIndices

                    val plannedBadge = plannedBadgeForStack(stack, currentPlan)
                    val targetLift = when {
                        isSelected -> (-18).dp
                        plannedBadge != null -> (-7).dp
                        hasMergeOpportunity -> (-5).dp
                        else -> 0.dp
                    }
                    val animatedLift = handMotion(targetLift, Dp.VectorConverter, spring(.82f, 520f), motionRunning, reducedMotionEnabled)
                    val animatedX = handMotion(stepX * visualIndex, Dp.VectorConverter, spring(.88f, 480f), motionRunning, reducedMotionEnabled)

                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale = handMotion(
                        if (pressed && !reducedMotionEnabled) .96f else 1f, Float.VectorConverter,
                        spring(.64f, 650f), motionRunning, reducedMotionEnabled
                    )
                    val animatedRotation = handMotion(
                        if (isSelected) 0f else rotationDeg, Float.VectorConverter,
                        spring(.85f, 500f), motionRunning, reducedMotionEnabled
                    )
                    val stackSignature = stack.rank.stars * 10 + stack.members.size
                    var lastSignature by remember { mutableIntStateOf(stackSignature) }
                    val mergePulse = remember { Animatable(1f) }
                    LaunchedEffect(stackSignature, motionRunning, reducedMotionEnabled) {
                        if (stackSignature > lastSignature && !reducedMotionEnabled && motionRunning) {
                            mergePulse.snapTo(1.16f)
                            mergePulse.animateTo(1f, spring(dampingRatio = .52f, stiffness = 420f))
                        } else if (reducedMotionEnabled) {
                            mergePulse.snapTo(1f)
                        }
                        lastSignature = stackSignature
                    }
                    val lift = remember(animatedLift) { { (-animatedLift.value.value / 18f).coerceIn(0f, 1f) } }
                    val slope = if (relativeToCenter > 0f) 1f else -1f
                    // Input coordinates belong to an untransformed wrapper. Rotating only the
                    // illustration prevents local drag deltas from drifting in screen space.
                    Box(Modifier
                        .offset { IntOffset(animatedX.value.roundToPx(), (arcOffsetY + animatedLift.value + 8.dp).roundToPx()) }
                        .size(cardWidth, cardHeight)
                        .zIndex(if (isSelected) 20f else index.toFloat())
                        .onGloballyPositioned {
                            ownCoordinates = it
                            onCardBounds(stack.primaryPhysicalId, it.boundsInRoot())
                        }

                    ) {
                        Box(Modifier.fillMaxSize().graphicsLayer {
                            val angle = if (reducedMotionEnabled) 0f else lift()
                            rotationZ = animatedRotation.value
                            rotationX = 7f * angle
                            rotationY = 9f * angle * slope
                            cameraDistance = (size.height * 5f).coerceAtLeast(1f)
                            scaleX = pressScale.value * mergePulse.value
                            scaleY = pressScale.value * mergePulse.value
                            alpha = if (draggedPhysicalId == stack.primaryPhysicalId) .12f else 1f
                            shadowElevation = (3.dp + 12.dp * angle).toPx()
                            cardLiftShadow()
                        }) {
                            FanCardItem(
                                stack = stack, rules = rules, positionIndex = index, totalCards = count,
                                hasMergeOpportunity = hasMergeOpportunity,
                                isSelected = isSelected, plannedBadge = plannedBadge,
                                cardWidth = cardWidth, cardHeight = cardHeight
                            )
                            synergyHints[stack.primaryPhysicalId]?.let { hint ->
                                SynergyGlowOverlay(hint, Modifier.fillMaxSize())
                            }
                        }
                        // Only the exposed strip is a hit target. A full-card center lies
                        // under its neighbour on narrow screens and used to select that
                        // neighbour. Keep these strips stable even when a face is lifted.
                        Box(Modifier.width(if (index == count - 1) cardWidth else stepX)
                            .fillMaxHeight().testTag("hand-card:${stack.primaryPhysicalId}")
                            .semantics { contentDescription = "${RulesetCatalogue.cardDefinition(stack.abilityId, rules).namePt}, ${stack.rank.displayName}, ${roleLabel(stack.cardType)}" +
                                (if (isBridgeEdge) ". Borda da Ponte" else "") +
                                (synergyHints[stack.primaryPhysicalId]?.let { ". ${it.fullLabel}" } ?: "") }
                        .pointerInput(stack.primaryPhysicalId) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                                    ?: return@awaitEachGesture
                                ownCoordinates?.takeIf { it.isAttached }?.let {
                                    latestStart(stack.primaryPhysicalId, it.boundsInRoot(), it.localToRoot(start.position))
                                }
                                var change = awaitDragOrCancellation(start.id)
                                while (change != null && change.pressed) {
                                    val move = change
                                    move.consume()
                                    ownCoordinates?.takeIf { it.isAttached }?.let {
                                        latestDelta(stack.primaryPhysicalId, it.localToRoot(move.position), move.uptimeMillis)
                                    }
                                    change = awaitDragOrCancellation(move.id)
                                }
                                // A native cancel reaches Compose as a consumed release. Only a real lift may plan a move.
                                if (change?.changedToUp() == true) latestEnd(stack.primaryPhysicalId)
                                else latestCancel()
                            }
                        }
                        .clickable(interactionSource = interaction, indication = LocalIndication.current) { onCardClick(index) }
                        )
                    }
                }
            }
            // Choices live at the insertion points, not in a dialog of position names.
            if (movePlacement != null) moveOptions.forEach { option ->
                val gap = when (val target = option.moveTarget) {
                    MoveTarget.ToStart -> 0
                    is MoveTarget.AfterAnchor -> hand.indexOfFirst { it.containsPhysicalId(target.anchorPhysicalCardId) } + 1
                }
                val x = (stepX * gap - 10.dp).coerceIn(0.dp, (totalFanWidth - 28.dp).coerceAtLeast(0.dp))
                Box(Modifier.offset(x = x).width(28.dp).height(cardHeight + 14.dp).zIndex(35f)
                    .testTag("hand-insert:$gap")
                    .clickable { onPlaceMove(option.moveTarget) }
                    .semantics { contentDescription = "Inserir ${if (gap == 0) "no início" else "após carta $gap"}${if (option.triggersMerge) ", funde" else ""}" },
                    contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.width(3.dp).fillMaxHeight().background(
                        if (option.triggersMerge) world.accent else world.text.copy(alpha = .65f)))
                    Text(if (option.triggersMerge) "✦" else "▼", color = world.background,
                        fontSize = 17.sp, fontWeight = FontWeight.Black,
                        modifier = Modifier.background(world.accent, CircleShape).padding(3.dp))
                }
            }

        }
    }
}

/** O mesmo valor fica em tela ao interromper a composição para abrir opções ou Histórico. */
@Composable
private fun <T> handMotion(
    target: T,
    converter: TwoWayConverter<T, AnimationVector1D>,
    spec: AnimationSpec<T>,
    running: Boolean,
    reduced: Boolean
): Animatable<T, AnimationVector1D> {
    val motion = remember { Animatable(target, converter) }
    LaunchedEffect(target, running, reduced) {
        if (reduced) motion.snapTo(target)
        else if (running) motion.animateTo(target, spec)
    }
    return motion
}

internal fun plannedBadgeForStack(stack: HandStack, plan: HeroTurnPlan): String? {
    val badges = mutableListOf<String>()
    val freeMoveOrigin = plan.freeMove?.originPhysicalCardId
    if (freeMoveOrigin != null && stack.containsPhysicalId(freeMoveOrigin)) {
        badges.add("M")
    }
    for ((idx, paid) in plan.normalizedPaidActions().withIndex()) {
        val originId = paid.originPhysicalCardId
        if (paid.verb != ActionVerb.PASS && originId != null && stack.containsPhysicalId(originId)) {
            badges.add("#${idx + 1}")
        }
    }
    val freeDiscardId = plan.freeDiscardPhysicalCardId
    if (freeDiscardId != null && stack.containsPhysicalId(freeDiscardId)) {
        badges.add("Desc.")
    }
    return if (badges.isEmpty()) null else badges.joinToString("+")
}

@Composable
internal fun FanCardItem(
    stack: HandStack,
    rules: RulesetConfig,
    positionIndex: Int,
    totalCards: Int,
    hasMergeOpportunity: Boolean,
    isSelected: Boolean,
    plannedBadge: String?,
    cardWidth: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val owner = stack.members.first().owner
    GameCardFace(
        BattleCardVisual(stack.abilityId, stack.rank, owner, stack.members.map { it.id }, rules = rules),
        modifier.size(cardWidth, cardHeight).semantics {
            contentDescription = "Carta ${positionIndex + 1} de $totalCards: ${RulesetCatalogue.cardDefinition(stack.abilityId, rules).namePt}, ${stack.rank.displayName}, ${roleLabel(stack.cardType)}"
        }, selected = isSelected,
        // DS-5: bigger painted role icon with a role-coloured tab on the exposed strip; no name cut by the next card.
        fanStrip = true,
        showTitle = fanCardShowsTitle(positionIndex, totalCards, isSelected),
        stateLabel = when {
            stack.inTransit -> "Em trânsito"
            stack.inspired -> "Inspirada"
            plannedBadge != null -> plannedBadge
            hasMergeOpportunity && isSelected -> "Pode fundir"
            else -> null
        }
    )
}

@Composable
internal fun AccessibleHandListSection(
    hand: List<HandStack>,
    rules: RulesetConfig,
    currentPlan: HeroTurnPlan,
    mergeIndices: Set<Int>,
    onCardClick: (Int) -> Unit,
    synergyHints: Map<String, SynergyHint> = emptyMap()
) {
    val world = LocalWorldVisualTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 170.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for ((idx, stack) in hand.withIndex()) {
            val def = RulesetCatalogue.cardDefinition(stack.abilityId, rules)
            val badge = plannedBadgeForStack(stack, currentPlan)
            val canMerge = idx in mergeIndices
            val synergy = synergyHints[stack.primaryPhysicalId]
            GameSurface(
                color = world.surface,
                shape = GameShapes.Panel,
                border = BorderStroke(
                    width = if (canMerge || synergy != null) 1.5.dp else 1.dp,
                    color = if (synergy != null) world.gold else if (canMerge) world.accent else world.rank(stack.rank)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCardClick(idx) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}. ${rankStars(stack.rank)} ${def.namePt}" +
                            if (idx == 0) " [Borda Ponte]" else "",
                        color = world.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (synergy != null) Text(synergy.shortLabel, color = world.gold, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                            modifier = Modifier.semantics { contentDescription = synergy.fullLabel })
                        if (canMerge) Text("Funde", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        if (stack.inspired) Text("Inspirada", color = world.accent, fontSize = 11.sp)
                        if (stack.inTransit) Text("Em trânsito", color = world.secondary, fontSize = 11.sp)
                        if (badge != null) Text(badge, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}


