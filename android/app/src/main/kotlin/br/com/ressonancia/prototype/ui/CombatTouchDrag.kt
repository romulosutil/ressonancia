package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import br.com.ressonancia.core.model.HandStack
import br.com.ressonancia.core.model.MoveTarget
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.PlayTargetKind
import br.com.ressonancia.core.rules.MoveDestinationOption

/** Transient presentation state. No engine state changes until a legal drop is confirmed. */
internal data class CombatCardDrag(
    val physicalId: String,
    val sourceBounds: Rect,
    val pointerStart: Offset,
    val displacement: Offset = Offset.Zero,
    val horizontalSpeed: Float = 0f,
    val sampleTimeMs: Long? = null
) {
    val pointerPosition: Offset get() = pointerStart + displacement

    fun follow(pointerInRoot: Offset, timeMs: Long? = null): CombatCardDrag {
        val interval = (timeMs?.let { ms -> sampleTimeMs?.let { ms - it } } ?: 16L).coerceAtLeast(1)
        val velocity = (pointerInRoot.x - pointerPosition.x) * 1_000f / interval
        return copy(displacement = pointerInRoot - pointerStart,
            horizontalSpeed = .42f * horizontalSpeed + .58f * velocity, sampleTimeMs = timeMs)
    }
}

/**
 * Scoped drag state holder for [CombatPlanningScreen]. High-frequency pointer and release
 * animation state stays isolated here while discrete signals are exposed via [derivedStateOf]
 * so sibling combat sections do not recompose on pointer moves or release frames.
 */
@Stable
internal class CombatDragSessionState(
    val releaseMotion: Animatable<Float, AnimationVector1D> = Animatable(1f)
) {
    var cardDrag by mutableStateOf<CombatCardDrag?>(null)
    var releasedDrag by mutableStateOf<Pair<CombatCardDrag, Offset>?>(null)
    var releaseAccepted by mutableStateOf(false)
    var dragGeometry by mutableStateOf<Map<String, Rect>>(emptyMap())
    val targetBounds = mutableStateMapOf<String, Rect>()
    val cardBounds = mutableStateMapOf<String, Rect>()

    val draggedPhysicalId: String? by derivedStateOf { cardDrag?.physicalId }
    val visualDragPhysicalId: String? by derivedStateOf { (cardDrag ?: releasedDrag?.first)?.physicalId }
    val visualDragSourceBounds: Rect? by derivedStateOf { (cardDrag ?: releasedDrag?.first)?.sourceBounds }
    val isDragging: Boolean by derivedStateOf { cardDrag != null }
    val inArenaDuringDrag: Boolean by derivedStateOf {
        val drag = cardDrag
        drag != null && drag.pointerPosition.y < (targetBounds["hand"]?.top ?: Float.MAX_VALUE)
    }

    fun startDrag(physicalId: String, sourceBounds: Rect, pointerStart: Offset) {
        releasedDrag = null
        releaseAccepted = false
        dragGeometry = cardBounds.toMap()
        cardDrag = CombatCardDrag(physicalId, sourceBounds, pointerStart)
    }

    fun updateDrag(physicalId: String, pointerInRoot: Offset, timeMs: Long? = null) {
        cardDrag?.takeIf { it.physicalId == physicalId }?.let {
            cardDrag = it.follow(pointerInRoot, timeMs)
        }
    }

    fun finishDrag(drag: CombatCardDrag, destinationPoint: Offset, accepted: Boolean) {
        releaseAccepted = accepted
        releasedDrag = drag to destinationPoint
        cardDrag = null
    }

    fun cancelDrag() {
        cardDrag?.let {
            releasedDrag = it to it.sourceBounds.topLeft
            releaseAccepted = false
        }
        cardDrag = null
    }

    fun clear() {
        cardDrag = null
        releasedDrag = null
        releaseAccepted = false
        dragGeometry = emptyMap()
    }

    fun clearDragIfMissing(planningHand: List<HandStack>) {
        val activeDrag = cardDrag
        if (activeDrag != null && planningHand.none { it.containsPhysicalId(activeDrag.physicalId) }) {
            cardDrag = null
        }
    }

    fun resolveDropDestination(
        drag: CombatCardDrag,
        planningHand: List<HandStack>,
        enemyPaintOrder: List<String>,
        hitSlopPx: Float,
        validDragDestinations: Set<CombatDropDestination>?
    ): CombatDropDestination = findCombatDropDestination(
        pointer = drag.pointerPosition,
        sourcePhysicalId = drag.physicalId,
        hand = planningHand,
        targetBounds = targetBounds,
        cardBounds = dragGeometry.ifEmpty { cardBounds },
        enemyPaintOrder = enemyPaintOrder,
        hitSlopPx = hitSlopPx,
        arenaBounds = targetBounds["arena"],
        validDestinations = validDragDestinations
    )
}

/** Per-physical-card memoization cache for synchronous card option evaluations within a turn plan snapshot. */
@Stable
internal class CombatCardEvaluationCache(
    private val evaluator: (HandStack) -> CardActionEvaluation
) {
    private val cache = HashMap<String, CardActionEvaluation>()

    fun get(stack: HandStack): CardActionEvaluation =
        cache.getOrPut(stack.primaryPhysicalId) { evaluator(stack) }
}

internal fun dragTiltPitch(drag: CombatCardDrag, density: Float): Float =
    (drag.displacement.y / (96f * density)).coerceIn(-1f, 1f)

internal fun dragTiltYaw(drag: CombatCardDrag, density: Float): Float =
    (.28f * drag.displacement.x / (84f * density) +
        .72f * drag.horizontalSpeed / (970f * density)).coerceIn(-1f, 1f)

internal fun dragCardLift(drag: CombatCardDrag, density: Float, reduced: Boolean): Float {
    if (reduced) return .22f
    val pitch = dragTiltPitch(drag, density)
    val yaw = dragTiltYaw(drag, density)
    return ((abs(pitch) + abs(yaw) * .25f) * .76f + .24f).coerceAtMost(1f)
}

internal sealed interface CombatDropDestination {
    data class Hand(val target: MoveTarget) : CombatDropDestination
    data class Slot(val index: Int) : CombatDropDestination // -1 means the free M slot
    data class Enemy(val instanceId: String) : CombatDropDestination
    data object Self : CombatDropDestination
    data object Partner : CombatDropDestination
    data object Outside : CombatDropDestination
}

/** Snaps only the visual arc. The pointer and the original hit boxes still decide the drop. */
internal fun combatAimPoint(
    destination: CombatDropDestination?,
    targetBounds: Map<String, Rect>,
    handBounds: Map<String, Rect>,
    pointer: Offset
): Offset = when (destination) {
    is CombatDropDestination.Enemy -> targetBounds["enemy:${destination.instanceId}"]?.center
    is CombatDropDestination.Slot -> targetBounds["slot:${destination.index}"]?.center
    CombatDropDestination.Partner -> targetBounds["partner"]?.center
    CombatDropDestination.Self -> targetBounds["self"]?.center
    is CombatDropDestination.Hand -> when (val target = destination.target) {
        MoveTarget.ToStart -> targetBounds["hand"]?.let { Offset(it.left + 9f, it.center.y) }
        is MoveTarget.AfterAnchor -> handBounds[target.anchorPhysicalCardId]?.let { Offset(it.right, it.center.y) }
    }
    else -> null
} ?: pointer

@Composable
internal fun CombatDragAim(
    start: Offset,
    endProvider: () -> Offset,
    valid: Boolean,
    reduced: Boolean,
    tint: Color,
    modifier: Modifier
) {
    val density = LocalDensity.current.density
    val path = remember { Path() }
    val ribbon = remember { Path() }
    val core = remember(density) { Stroke(1.5f * density, cap = StrokeCap.Round) }
    val moteHalo = remember(tint) {
        Brush.radialGradient(
            0f to Color(0xFFFFF6DC).copy(alpha = 0.85f),
            0.35f to tint.copy(alpha = 0.45f),
            1f to Color.Transparent,
            center = Offset.Zero,
            radius = 1f
        )
    }
    val reticleRing = remember(tint) {
        Brush.radialGradient(
            0.00f to Color(0xFFFFF6DC).copy(alpha = 0.35f),
            0.40f to tint.copy(alpha = 0.14f),
            0.70f to tint.copy(alpha = 0.65f),
            0.84f to Color(0xFFFFF6DC).copy(alpha = 0.72f),
            0.94f to tint.copy(alpha = 0.18f),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = 1f
        )
    }
    val pulse = if (valid && !reduced) rememberInfiniteTransition(label = "target-ring")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(480), RepeatMode.Reverse), label = "target-ring-light") else null
    Canvas(modifier) {
        val end = endProvider()
        val delta = end - start
        val dist = delta.getDistance()
        if (dist < 16.dp.toPx()) return@Canvas
        val bow = minOf(56.dp.toPx(), .34f * dist)
        val crest = start + delta * .51f - Offset(0f, bow)
        path.rewind()
        path.moveTo(start.x, start.y)
        path.quadraticTo(crest.x, crest.y, end.x, end.y)

        // Fita Bézier afilada (fina na origem, fluida até a mira).
        ribbon.rewind()
        val segments = 16
        val maxHalfW = (if (valid) 4.5f else 2.6f) * density
        for (i in 0..segments) {
            val t = i / segments.toFloat()
            val inv = 1f - t
            val pt = start * (inv * inv) + crest * (2f * inv * t) + end * (t * t)
            val tx = 2f * inv * (crest.x - start.x) + 2f * t * (end.x - crest.x)
            val ty = 2f * inv * (crest.y - start.y) + 2f * t * (end.y - crest.y)
            val len = kotlin.math.hypot(tx, ty).coerceAtLeast(1f)
            val normal = Offset(-ty / len, tx / len)
            val hw = maxHalfW * kotlin.math.sin((0.12f + 0.88f * t) * kotlin.math.PI.toFloat() * 0.78f)
            val edge = pt + normal * hw
            if (i == 0) ribbon.moveTo(edge.x, edge.y) else ribbon.lineTo(edge.x, edge.y)
        }
        for (i in segments downTo 0) {
            val t = i / segments.toFloat()
            val inv = 1f - t
            val pt = start * (inv * inv) + crest * (2f * inv * t) + end * (t * t)
            val tx = 2f * inv * (crest.x - start.x) + 2f * t * (end.x - crest.x)
            val ty = 2f * inv * (crest.y - start.y) + 2f * t * (end.y - crest.y)
            val len = kotlin.math.hypot(tx, ty).coerceAtLeast(1f)
            val normal = Offset(-ty / len, tx / len)
            val hw = maxHalfW * kotlin.math.sin((0.12f + 0.88f * t) * kotlin.math.PI.toFloat() * 0.78f)
            val edge = pt - normal * hw
            ribbon.lineTo(edge.x, edge.y)
        }
        ribbon.close()

        drawPath(ribbon, tint, alpha = if (valid) .44f else .18f, blendMode = BlendMode.Screen)
        drawPath(path, if (valid) Color(0xFFFFF6DC) else tint, alpha = if (valid) .72f else .32f, style = core, blendMode = BlendMode.Plus)

        if (!reduced) for (i in 1..6) {
            val t = i / 7f
            val back = 1f - t
            val point = start * (back * back) + crest * (2f * back * t) + end * (t * t)
            val r = (if (i % 2 == 0) 5.5.dp else 3.8.dp).toPx()
            translate(point.x, point.y) {
                scale(r, r, Offset.Zero) {
                    drawCircle(moteHalo, 1f, Offset.Zero, alpha = if (valid) .82f else .38f, blendMode = BlendMode.Screen)
                }
            }
        }
        if (valid) {
            val phase = pulse?.value ?: 0f
            val rx = (28f + 4f * phase).dp.toPx()
            val ry = (11f + 1.5f * phase).dp.toPx()
            translate(end.x, end.y) {
                scale(rx, ry, Offset.Zero) {
                    drawCircle(reticleRing, 1f, Offset.Zero, alpha = .88f, blendMode = BlendMode.Screen)
                }
            }
            val coreR = 7.dp.toPx()
            translate(end.x, end.y) {
                scale(coreR, coreR * 0.55f, Offset.Zero) {
                    drawCircle(moteHalo, 1f, Offset.Zero, alpha = .90f, blendMode = BlendMode.Plus)
                }
            }
        }
    }
}

/** The cast shadow stays behind the lifted face and is never part of its hit box. */
internal fun Modifier.dragCardShadow(lift: () -> Float, opacity: () -> Float): Modifier = drawWithCache {
    val penumbra = Brush.radialGradient(
        listOf(Color(0xBB100A12), Color(0x8A2A1B17), Color.Transparent), Offset.Zero, 1f
    )
    val contact = Brush.radialGradient(
        listOf(Color(0xD00A080B), Color(0x541B1014), Color.Transparent), Offset.Zero, 1f
    )
    val x = size.width * .55f
    onDrawBehind {
        val spread = lift().coerceIn(0f, 1f)
        val y = size.height * .92f + (3f + spread * 12f).dp.toPx()
        val alpha = opacity().coerceIn(0f, 1f)
        translate(x, y) {
            scale(size.width * (.63f + spread * .12f), size.height * (.25f + .10f * spread), Offset.Zero) {
                drawCircle(penumbra, 1f, Offset.Zero, alpha)
            }
            scale(size.width * .43f, size.height * .16f, Offset.Zero) {
                drawCircle(contact, 1f, Offset.Zero, alpha * (1f - .34f * spread))
            }
        }
    }
}

/** Thin rounded rail and illuminated corner marks, aligned with the face during tilt. */
internal fun Modifier.dragCardEdge(tint: Color, ready: Boolean): Modifier = drawWithCache {
    val inset = 1.6.dp.toPx()
    val corner = 4.dp.toPx()
    val reach = minOf(12.dp.toPx(), size.width * .22f)
    val right = size.width - inset
    val bottom = size.height - inset
    val rail = Stroke(.75.dp.toPx())
    val trim = Stroke(1.65.dp.toPx(), cap = StrokeCap.Round)
    val glint = Brush.linearGradient(
        listOf(Color(0xFFFFEDC5), tint, tint.copy(alpha = .7f), Color(0xFFF7DA9E)),
        Offset.Zero, Offset(size.width, size.height)
    )
    val brackets = Path().apply {
        moveTo(inset, inset + reach)
        lineTo(inset, inset + corner)
        quadraticTo(inset, inset, inset + corner, inset)
        lineTo(inset + reach, inset)
        moveTo(right - reach, inset)
        lineTo(right - corner, inset)
        quadraticTo(right, inset, right, inset + corner)
        lineTo(right, inset + reach)
        moveTo(right, bottom - reach)
        lineTo(right, bottom - corner)
        quadraticTo(right, bottom, right - corner, bottom)
        lineTo(right - reach, bottom)
        moveTo(inset + reach, bottom)
        lineTo(inset + corner, bottom)
        quadraticTo(inset, bottom, inset, bottom - corner)
        lineTo(inset, bottom - reach)
    }
    val railSize = Size((right - inset).coerceAtLeast(0f), (bottom - inset).coerceAtLeast(0f))
    onDrawWithContent {
        drawContent()
        drawRoundRect(tint, Offset(inset, inset), railSize, CornerRadius(corner),
            alpha = if (ready) .8f else .32f, style = rail)
        drawPath(brackets, glint, alpha = if (ready) 1f else .72f, style = trim)
    }
}

/** Geometry is measured from rendered targets. IDs, not visual indices, identify anchors. */
internal fun findCombatDropDestination(
    pointer: Offset,
    sourcePhysicalId: String,
    hand: List<HandStack>,
    targetBounds: Map<String, Rect>,
    cardBounds: Map<String, Rect>,
    enemyPaintOrder: List<String> = emptyList(),
    hitSlopPx: Float = 0f,
    arenaBounds: Rect? = null,
    validDestinations: Set<CombatDropDestination>? = null
): CombatDropDestination {
    for (slot in -1..2) {
        if (targetBounds["slot:$slot"]?.contains(pointer) == true) return CombatDropDestination.Slot(slot)
    }
    // Overlapping enemy boxes (two wolves are wider than their lanes): the sprite painted on top wins; without
    // draw-order data, the enemy whose box centre is nearest to the pointer wins. Never the map iteration order.
    val enemyHits = targetBounds.filter { (key, bounds) -> key.startsWith("enemy:") && bounds.contains(pointer) }
    if (enemyHits.isNotEmpty()) {
        val best = enemyHits.entries.maxWithOrNull(
            compareBy<Map.Entry<String, Rect>> { enemyPaintOrder.indexOf(it.key.removePrefix("enemy:")) }
                .thenBy { -(it.value.center - pointer).getDistanceSquared() }
                .thenBy { it.key }
        )!!
        return CombatDropDestination.Enemy(best.key.removePrefix("enemy:"))
    }
    for ((key, bounds) in targetBounds) {
        if (!bounds.contains(pointer)) continue
        when {
            key == "partner" -> return CombatDropDestination.Partner
            key == "self" -> return CombatDropDestination.Self
        }
    }
    if (targetBounds["hand"]?.contains(pointer) == true) {
        val remaining = hand.filterNot { it.containsPhysicalId(sourcePhysicalId) }
        if (remaining.isEmpty()) return CombatDropDestination.Outside
        val next = remaining.indexOfFirst { stack ->
            val card = cardBounds[stack.primaryPhysicalId]
            card != null && pointer.x < card.center.x
        }
        return if (next <= 0 && next != -1) {
            CombatDropDestination.Hand(MoveTarget.ToStart)
        } else {
            val anchor = if (next == -1) remaining.last() else remaining[next - 1]
            CombatDropDestination.Hand(MoveTarget.AfterAnchor(anchor.primaryPhysicalId))
        }
    }

    if (hitSlopPx > 0f) {
        val expandedEnemies = targetBounds.filter { (key, bounds) ->
            if (!key.startsWith("enemy:")) return@filter false
            val dest = CombatDropDestination.Enemy(key.removePrefix("enemy:"))
            (validDestinations == null || dest in validDestinations) && bounds.inflate(hitSlopPx).contains(pointer)
        }
        if (expandedEnemies.isNotEmpty()) {
            val best = expandedEnemies.entries.minWithOrNull(
                compareBy<Map.Entry<String, Rect>> { (it.value.center - pointer).getDistanceSquared() }
                    .thenBy { -enemyPaintOrder.indexOf(it.key.removePrefix("enemy:")) }
                    .thenBy { it.key }
            )!!
            return CombatDropDestination.Enemy(best.key.removePrefix("enemy:"))
        }
        val allyHits = buildList {
            targetBounds["partner"]?.takeIf {
                (validDestinations == null || CombatDropDestination.Partner in validDestinations) &&
                    it.inflate(hitSlopPx).contains(pointer)
            }?.let { add(CombatDropDestination.Partner to it) }
            targetBounds["self"]?.takeIf {
                (validDestinations == null || CombatDropDestination.Self in validDestinations) &&
                    it.inflate(hitSlopPx).contains(pointer)
            }?.let { add(CombatDropDestination.Self to it) }
        }
        if (allyHits.isNotEmpty()) {
            return allyHits.minBy { (_, rect) -> (rect.center - pointer).getDistanceSquared() }.first
        }
    }

    if (arenaBounds != null && validDestinations != null && arenaBounds.contains(pointer)) {
        val combatTargets = validDestinations.filter {
            it is CombatDropDestination.Enemy || it == CombatDropDestination.Self || it == CombatDropDestination.Partner
        }
        if (combatTargets.size == 1) return combatTargets.single()
        val enemyTargets = combatTargets.filterIsInstance<CombatDropDestination.Enemy>()
        if (enemyTargets.isNotEmpty()) {
            val upperArena = pointer.y <= arenaBounds.bottom - arenaBounds.height * 0.14f
            if (enemyTargets.size == 1 && (CombatDropDestination.Partner !in combatTargets || upperArena)) {
                return enemyTargets.single()
            }
            if (enemyTargets.size > 1) {
                val nearest = enemyTargets.minByOrNull { target ->
                    val centerX = targetBounds["enemy:${target.instanceId}"]?.center?.x ?: Float.MAX_VALUE
                    abs(centerX - pointer.x)
                }
                if (nearest != null) return nearest
            }
        }
    }

    return CombatDropDestination.Outside
}

/** Enemy ids from bottom to top as the battlefield paints them (ground depth, then slot order). */
internal fun enemyPaintOrder(enemies: List<EnemyCombatState>): List<String> =
    enemies.withIndex()
        .sortedWith(compareBy({ enemyGroundPose(it.index, enemies.size).zIndex }, { it.index }))
        .map { it.value.instanceId }

internal sealed interface CombatDragCommand {
    data class Plan(val action: PlannedAction, val slotIndex: Int? = null) : CombatDragCommand
    data class PlaceMove(val verb: ActionVerb, val slotIndex: Int? = null) : CombatDragCommand
    data class ChooseTarget(val slotIndex: Int) : CombatDragCommand
    data class OpenDetails(val slotIndex: Int? = null) : CombatDragCommand
}

internal data class CombatDragChoice(val label: String, val command: CombatDragCommand)
internal data class CombatMovePlacement(val physicalId: String, val verb: ActionVerb, val slotIndex: Int? = null)

/** Visual-only arrangement. Anchors retain physical identity; no rules are executed here. */
internal fun handInsertionIndex(hand: List<HandStack>, physicalId: String, target: MoveTarget): Int {
    val remaining = hand.filterNot { it.containsPhysicalId(physicalId) }
    return when (target) {
        MoveTarget.ToStart -> 0
        is MoveTarget.AfterAnchor -> remaining.indexOfFirst { it.containsPhysicalId(target.anchorPhysicalCardId) }
            .let { if (it < 0) remaining.size else it + 1 }
    }
}

internal fun handArrangementForInsertion(hand: List<HandStack>, physicalId: String, target: MoveTarget): List<HandStack> {
    val source = hand.firstOrNull { it.containsPhysicalId(physicalId) } ?: return hand
    return hand.filterNot { it == source }.toMutableList().apply {
        add(handInsertionIndex(hand, physicalId, target).coerceIn(0, size), source)
    }
}

/** Prefer the free move for a direct hand gesture unless it breaks an already-planned action that paid move preserves. */
internal fun directCombatDragChoices(
    choices: List<CombatDragChoice>,
    destination: CombatDropDestination,
    options: CardActionEvaluation? = null
): List<CombatDragChoice> {
    if (destination is CombatDropDestination.Slot && destination.index == -1) {
        return if (choices.isEmpty()) emptyList() else listOf(
            CombatDragChoice("Encaixe na mão", CombatDragCommand.PlaceMove(ActionVerb.FREE_MOVE))
        )
    }
    if (destination is CombatDropDestination.Slot && destination.index >= 0) {
        val plays = choices.filter {
            it.command is CombatDragCommand.OpenDetails ||
                (it.command as? CombatDragCommand.Plan)?.action?.verb == ActionVerb.PLAY
        }
        if (plays.size > 1) return listOf(CombatDragChoice("Toque no alvo", CombatDragCommand.ChooseTarget(destination.index)))
        if (plays.isNotEmpty()) return plays
        val moves = choices.mapNotNull { it.command as? CombatDragCommand.Plan }
            .filter { it.action.verb == ActionVerb.PAID_MOVE }
        return if (moves.isNotEmpty()) listOf(CombatDragChoice("Encaixe na mão",
            CombatDragCommand.PlaceMove(ActionVerb.PAID_MOVE, destination.index))) else choices
    }
    if (destination !is CombatDropDestination.Hand) return choices
    val freeOpt = options?.moveDestinations?.firstOrNull { it.moveTarget == destination.target }
    val paidOpt = options?.let(::paidDestinations)?.firstOrNull { it.moveTarget == destination.target }
    if (freeOpt != null && freeOpt.breaksOwnActionPt != null && paidOpt != null && paidOpt.breaksOwnActionPt == null) {
        val paid = choices.filter { (it.command as? CombatDragCommand.Plan)?.action?.verb == ActionVerb.PAID_MOVE }
        if (paid.isNotEmpty()) return paid
    }
    val free = choices.filter { (it.command as? CombatDragCommand.Plan)?.action?.verb == ActionVerb.FREE_MOVE }
    return free.ifEmpty { choices }
}

/** Paid moves read the hand right before their slot; older payloads only carry moveDestinations. */
internal fun paidDestinations(options: CardActionEvaluation): List<MoveDestinationOption> =
    options.paidMoveDestinations.ifEmpty { options.moveDestinations }

private fun moveWarningTag(option: MoveDestinationOption): String =
    option.breaksOwnActionPt?.let { " · $it" } ?: ""

/**
 * Uses legal options from the core; a drop cannot invent a move anchor or a target. What a play aims at comes from the card's ops at the
 * rank of its action slot ([CardPlayTargets], with [config] = the ruleset of the fight): an enemy (Ataques, Pontes, Runa da Fissura even
 * without damage), a chosen hero (Véu Bronze/Prata), the partner (Elo Bronze), the partner's cards (promotion) or who plays (Postura,
 * Bigorna Firme). Sending to the pair is offered for any BRIDGE card the core allows ([CardActionEvaluation.canSendBridge]).
 */
internal fun legalCombatDragChoices(
    stack: HandStack,
    options: CardActionEvaluation,
    destination: CombatDropDestination,
    plan: HeroTurnPlan,
    heroId: HeroId,
    config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
): List<CombatDragChoice> {
    val physicalId = stack.primaryPhysicalId
    fun freeMove(target: MoveTarget) = CombatDragChoice(
        "Mover com M grátis", CombatDragCommand.Plan(
            PlannedAction(ActionVerb.FREE_MOVE, physicalId, ActionTarget.MoveDestination(target)), -1
        )
    )
    fun paidMove(target: MoveTarget, slot: Int?) = CombatDragChoice(
        "Mover por 1 ação", CombatDragCommand.Plan(
            PlannedAction(ActionVerb.PAID_MOVE, physicalId, ActionTarget.MoveDestination(target)), slot
        )
    )
    fun play(target: ActionTarget, label: String, slot: Int?) = CombatDragChoice(
        label, CombatDragCommand.Plan(PlannedAction(ActionVerb.PLAY, physicalId, target), slot)
    )
    fun bridge(slot: Int?) = CombatDragChoice(
        "Enviar Ponte · 1 ação", CombatDragCommand.Plan(
            PlannedAction(ActionVerb.BRIDGE, physicalId, ActionTarget.HeroTarget(heroId.partner())), slot
        )
    )
    fun plays(slot: Int?): List<CombatDragChoice> {
        if (!options.canPlay) return emptyList()
        return when (CardPlayTargets.kindOf(stack.abilityId, options.rank, config)) {
            PlayTargetKind.CHOSEN_ENEMY, PlayTargetKind.ALL_ENEMIES -> options.enemyTargetPreviews.map { target ->
                // Sincronia / golpe adiado (0.6.0 Etapa 5): the core's values in the label ("Jogar em Drone · 12 · 18 em sincronia · 1 ação").
                play(ActionTarget.EnemyTarget(target.enemyId), "Jogar em ${target.enemyNamePt}${enemyPreviewExtraPt(target)} · 1 ação", slot)
            }
            // A Fallen hero is never offered as Véu target (core lists standing heroes; old payloads: both).
            PlayTargetKind.CHOSEN_HERO -> options.allyTargetHeroIds.ifEmpty { listOf(heroId, heroId.partner()) }.map { target ->
                play(ActionTarget.HeroTarget(target), "Proteger ${target.displayName} · 1 ação", slot)
            }
            PlayTargetKind.PARTNER ->
                listOf(play(ActionTarget.HeroTarget(heroId.partner()), "Inspirar ${heroId.partner().displayName} · 1 ação", slot))
            PlayTargetKind.PROMOTION -> listOf(CombatDragChoice("Escolher cartas para promover", CombatDragCommand.OpenDetails(slot)))
            // Who plays: a Postura (Postura do Leão, Bigorna Firme) on the hero; a Guarda for the whole pair (Véu Ouro) on either hero.
            PlayTargetKind.SELF -> if (stack.cardType == CardType.POSTURE) {
                listOf(play(ActionTarget.HeroTarget(heroId), "Usar postura · 1 ação", slot))
            } else listOf(heroId, heroId.partner()).map { target ->
                play(ActionTarget.HeroTarget(target), "Proteger ${target.displayName} · 1 ação", slot)
            }
        }
    }
    return when (destination) {
        is CombatDropDestination.Hand -> buildList {
            if (options.canFreeMove && options.moveDestinations.any { it.moveTarget == destination.target }) {
                add(freeMove(destination.target))
            }
            if (options.canPaidMove && paidDestinations(options).any { it.moveTarget == destination.target }) {
                add(paidMove(destination.target, null))
            }
        }
        is CombatDropDestination.Slot -> {
            if (destination.index == -1) {
                if (!options.canFreeMove) emptyList()
                else options.moveDestinations.map { option ->
                    freeMove(option.moveTarget).copy(
                        label = "${option.labelPt}${if (option.triggersMerge) " · fusão" else ""} · M grátis${moveWarningTag(option)}"
                    )
                }
            } else {
                val current = plan.normalizedPaidActions()[destination.index]
                if (current.verb != ActionVerb.PASS && current.originPhysicalCardId != physicalId) emptyList()
                else buildList {
                    addAll(plays(destination.index))
                    if (options.canSendBridge) add(bridge(destination.index))
                    if (options.canPaidMove) {
                        addAll(paidDestinations(options).map { option ->
                            paidMove(option.moveTarget, destination.index).copy(
                                label = "${option.labelPt}${if (option.triggersMerge) " · fusão" else ""} · 1 ação${moveWarningTag(option)}"
                            )
                        })
                    }
                }
            }
        }
        is CombatDropDestination.Enemy -> plays(null).filter {
            val action = (it.command as? CombatDragCommand.Plan)?.action
            (action?.target as? ActionTarget.EnemyTarget)?.enemyInstanceId == destination.instanceId
        }
        CombatDropDestination.Self -> plays(null).filter {
            val action = (it.command as? CombatDragCommand.Plan)?.action
            (action?.target as? ActionTarget.HeroTarget)?.heroId == heroId
        }
        CombatDropDestination.Partner -> buildList {
            addAll(plays(null).filter {
                val action = (it.command as? CombatDragCommand.Plan)?.action
                (action?.target as? ActionTarget.HeroTarget)?.heroId == heroId.partner() ||
                    it.command is CombatDragCommand.OpenDetails
            })
            if (options.canSendBridge) add(bridge(null))
        }
        CombatDropDestination.Outside -> emptyList()
    }
}
