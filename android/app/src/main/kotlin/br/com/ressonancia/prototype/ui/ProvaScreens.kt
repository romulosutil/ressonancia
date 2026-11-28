package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.model.PuzzleMove
import br.com.ressonancia.core.model.PuzzleMoveKind
import br.com.ressonancia.core.puzzle.GridPos
import br.com.ressonancia.core.puzzle.PuzzleHint
import br.com.ressonancia.core.puzzle.PuzzleSnapshot
import br.com.ressonancia.core.puzzle.PuzzleTerms
import br.com.ressonancia.core.puzzle.SwampCell
import br.com.ressonancia.core.puzzle.SwampCellView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------------------------------------------
// Provas (0.5.0, provas-e-bencaos-0.5 section 2). Presentation only: every board, legality, charge and outcome comes from the engine's
// PuzzleSnapshot; the screen sends PuzzleMove / undo / reset / finish and never decides a rule.
// ---------------------------------------------------------------------------------------------------------------------------------

/** The two powers of the swamp. */
internal enum class SwampPower { EMBER, FROST }

/** The move a tap on [cell] makes with [power], or null when that power cannot act there. */
internal fun swampMoveFor(cell: SwampCellView, power: SwampPower): PuzzleMove? = when (power) {
    SwampPower.EMBER -> if (cell.canBurn) PuzzleMove.burn(cell.row, cell.col) else null
    SwampPower.FROST -> if (cell.canFreeze) PuzzleMove.freeze(cell.row, cell.col) else null
}

/** The power a cell asks for (Água -> Gelo de Ilsa, Espinheiro -> Brasa de Rhen), so a tap on the "wrong" power still does what is legal. */
internal fun swampPowerFor(cell: SwampCellView): SwampPower? = when {
    cell.canBurn -> SwampPower.EMBER
    cell.canFreeze -> SwampPower.FROST
    else -> null
}

/** What TalkBack reads for a swamp cell, in the words of the Prova's skin ([terms]: the Pântano's, or the Circuito's in Voltéria). */
internal fun swampCellDescriptionPt(cell: SwampCellView, power: SwampPower, terms: PuzzleTerms = PuzzleTerms.PRESENTE): String = buildString {
    append("Linha ${cell.row + 1}, coluna ${cell.col + 1}: ")
    append(when {
        cell.isStart -> terms.startPt
        cell.isExit -> terms.exitPt
        cell.isRelic -> "${terms.relicCellPt}, ${terms.cellNamePt(cell.type)}"
        else -> terms.cellNamePt(cell.type)
    })
    if (cell.reachable) append(", no caminho iluminado")
    when {
        cell.canBurn -> {
            append(". ${terms.emberPowerPt} ${terms.burnVerbPt} ${terms.burnTargetPt}")
            if (cell.meltsIfBurned.isNotEmpty()) append("; ${terms.neighboursUndonePt(cell.meltsIfBurned.size)}")
        }
        cell.canFreeze -> append(". ${terms.frostPowerPt} ${terms.freezeVerbPt} ${terms.freezeTargetPt}")
    }
    if (power == SwampPower.EMBER && cell.canBurn && cell.meltsIfBurned.isNotEmpty()) append(if (terms == PuzzleTerms.PRESENTE) " (atenção ao vapor)" else " (atenção ao vizinho)")
}

/** The status line under the swamp board, in the words of the Prova's skin. */
internal fun swampStatusPt(snapshot: PuzzleSnapshot): String {
    val t = snapshot.terms
    return when {
        snapshot.pathExists && snapshot.relicReachable -> "Caminho aberto, com a relíquia ligada à ${t.startPt}!"
        snapshot.pathExists && snapshot.relicStillPossible -> "Caminho aberto. A relíquia ainda pode vir junto."
        snapshot.pathExists -> "Caminho aberto até a ${t.exitPt}."
        !snapshot.exitStillPossible -> "Sem passagem com as cargas que restam: desfaça ou recomece."
        else -> "Ligue a ${t.startPt} à ${t.exitPt}. ${t.orderTipPt}"
    }
}

/**
 * Presentation-only route through the lit cells (the engine already says which cells connect to the start): a shortest orthogonal path
 * from [from] to [to] over reachable cells, for the glowing trail. Empty when there is none.
 */
internal fun swampTrail(snapshot: PuzzleSnapshot, from: GridPos, to: GridPos): List<GridPos> {
    val lit = snapshot.cells.filter { it.reachable }.map { GridPos(it.row, it.col) }.toSet()
    if (from !in lit || to !in lit) return emptyList()
    val previous = HashMap<GridPos, GridPos?>()
    previous[from] = null
    val queue = ArrayDeque(listOf(from))
    while (queue.isNotEmpty()) {
        val p = queue.removeFirst()
        if (p == to) break
        for (n in p.neighbours()) if (n in lit && n !in previous) { previous[n] = p; queue.addLast(n) }
    }
    if (to !in previous) return emptyList()
    val path = ArrayList<GridPos>()
    var at: GridPos? = to
    while (at != null) { path += at; at = previous[at] }
    return path.reversed()
}

/** "Rangidos" of the seals: how cracked the stone is, 0..1 (presentation of turnsUsed / turnLimit). */
internal fun sealsCrackFraction(snapshot: PuzzleSnapshot): Float =
    if (snapshot.turnLimit <= 0) 0f else (snapshot.turnsUsed.toFloat() / snapshot.turnLimit).coerceIn(0f, 1f)

/** Shortest signed step count from [from] to [to] on a ring of 6 (for the rotation animation). */
internal fun ringStepDelta(from: Int, to: Int): Int {
    val d = Math.floorMod(to - from, 6)
    return if (d > 3) d - 6 else d
}

/** "selo no topo" / "selo a 2 passos no sentido horário" (an offset k = k steps clockwise from the top); [seal]: the skin's mark. */
internal fun sealPositionPt(offset: Int, seal: String = PuzzleTerms.PRESENTE.sealPt): String {
    val k = Math.floorMod(offset, 6)
    return when {
        k == 0 -> "$seal no topo"
        k <= 3 -> "$seal a $k passo${if (k > 1) "s" else ""} no sentido horário"
        else -> "$seal a ${6 - k} passo${if (6 - k > 1) "s" else ""} no sentido anti-horário"
    }
}

private val RingColors = listOf(RhenEmber, DuoGold, IlsaFrost)
private val RingShortNames = listOf("Brasa", "Elo", "Gelo")
private val PathGlow = Color(0xFFFFD879)

/**
 * The Prova of the current act (step PUZZLE): the act's art dimmed, the narrator, the board and the controls. [onHint] returns the
 * partner's suggestion (the engine's utility AI; null = nothing to say).
 */
@Composable
internal fun ProvaScreen(
    adventure: AdventureState,
    onMove: (PuzzleMove) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onFinish: (Boolean) -> Unit,
    onReturnHome: () -> Unit,
    narration: NarrationHooks = NarrationHooks(),
    onHint: () -> PuzzleHint? = { JourneyDirector.currentPuzzle(adventure, withHint = true)?.hint },
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    val puzzle = journey.puzzle ?: return
    // B4.6/B4.9: a Prova of Voltéria draws its board in the era's palette (circuit, antennas), with the Prova's own words.
    val volteriaLook = adventure.journeyEraId() == br.com.ressonancia.core.content.EraCatalogue.FUTURO_VOLTERIA
    val snapshot = remember(puzzle, adventure.mode) { JourneyDirector.currentPuzzle(adventure, withHint = false) } ?: return
    val act = JourneyDirector.currentAct(adventure)
    val reduced = narration.reducedMotion
    val failed = snapshot.mustGiveUp
    val sceneKey = "${adventure.adventureId}:prova:${journey.actIndex}:${snapshot.kind.code}:${if (failed) "falha" else "intro"}"
    val shake = remember { Animatable(0f) }
    val sfx = LocalEnemySfx.current
    LaunchedEffect(failed) {
        if (failed) {
            sfx("sfx_boss_heavy_hit")
            if (!reduced) {
                shake.snapTo(0f)
                shake.animateTo(1f, tween(720, easing = LinearEasing))
                shake.snapTo(0f)
            }
        }
    }
    val shakeDp = if (shake.value in 0.001f..0.999f) sin(shake.value * PI.toFloat() * 9f) * 7f * (1f - shake.value) else 0f

    Box(Modifier.fillMaxSize().background(world.background).testTag("prova-screen").graphicsLayer { translationX = shakeDp.dp.toPx() }) {
        Image(backdropPainter(world.assets.journeySceneBackgroundRes(act.sceneId)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            world.background.copy(alpha = .70f), world.background.copy(alpha = .80f), world.background.copy(alpha = .95f)))))
        if (snapshot.kind == PuzzleKind.PANTANO && !volteriaLook) MistLayer(reduced, Modifier.fillMaxSize())
        if (failed) Box(Modifier.fillMaxSize().background(Color(0x33A0261C)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Prova · ${journeyActHeaderPt(adventure)}", color = world.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(snapshot.titlePt, color = world.accent, fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() }.testTag("prova-title"))
                }
                JourneyPerkStrip(journey.perks)
                TextButton(onClick = onReturnHome, modifier = Modifier.heightIn(min = 48.dp)) { Text("Início") }
            }
            // B4.10: a Prova of Voltéria has no voice; its scene shows as the caption alone.
            JourneyNarratorBar(sceneKey, journeyNarrationClipId(adventure), narration,
                captionOnlyPt = remember(adventure) { AdventureEngine.currentValidatedScene(adventure).narrativeTextPt })
            when (snapshot.kind) {
                PuzzleKind.PANTANO -> SwampProvaContent(snapshot, adventure.mode == GameMode.LOCAL_DUO, reduced, onMove, onUndo, onReset, onFinish, onHint,
                    onPlaySoundCue, volteriaLook)
                PuzzleKind.SELOS -> SealsProvaContent(snapshot, reduced, onMove, onFinish, onHint, onPlaySoundCue, volteriaLook)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Travessia do Pântano
// ---------------------------------------------------------------------------------------------------------------------------------

@Composable
internal fun ColumnScope.SwampProvaContent(
    snapshot: PuzzleSnapshot,
    duo: Boolean,
    reducedMotion: Boolean,
    onMove: (PuzzleMove) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onFinish: (Boolean) -> Unit,
    onHint: () -> PuzzleHint?,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    /** Voltéria's circuit look (B4.9) instead of the swamp's. */
    volteriaLook: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    var power by rememberSaveable { mutableStateOf(SwampPower.EMBER) }
    var hint by remember(snapshot.moves.size) { mutableStateOf<PuzzleHint?>(null) }
    var confirmGiveUp by remember { mutableStateOf(false) }
    val status = swampStatusPt(snapshot)
    val pathGlow = provaPathGlow(volteriaLook)
    // The tools sit in a column beside the board (the 5-column board leaves that width free): at 360x640 dp a tools row under the
    // board left the 6 rows only 43 dp each; beside it the cells reach the 48 dp touch target.
    Box(Modifier.fillMaxWidth().weight(1f)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SwampBoardView(snapshot, power, hint?.move, reducedMotion, Modifier.weight(1f).fillMaxHeight(), volteriaLook) { cell ->
                val chosen = swampMoveFor(cell, power) ?: swampPowerFor(cell)?.let { other -> power = other; swampMoveFor(cell, other) }
                if (chosen != null) {
                    onPlaySoundCue(if (chosen.kind == PuzzleMoveKind.BURN) PlaybackSoundCue.ATTACK else PlaybackSoundCue.CONTROL)
                    onMove(chosen)
                }
            }
            Column(Modifier.width(88.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ProvaToolButton("Desfazer", snapshot.canUndo, Modifier.fillMaxWidth().testTag("prova-undo")) { onPlaySoundCue(PlaybackSoundCue.SELECT); onUndo() }
                ProvaToolButton("Recomeçar", snapshot.canReset, Modifier.fillMaxWidth().testTag("prova-reset")) { onPlaySoundCue(PlaybackSoundCue.SELECT); onReset() }
                ProvaToolButton(if (duo) "Dica (opcional)" else "Pedir dica", true, Modifier.fillMaxWidth().testTag("prova-hint"), maxLines = 2) {
                    onPlaySoundCue(PlaybackSoundCue.SELECT); hint = onHint()
                }
            }
        }
        hint?.let { HintBubble(it, Modifier.align(Alignment.TopCenter).padding(top = 2.dp)) { hint = null } }
    }
    Text(status, color = if (snapshot.pathExists) pathGlow else world.text, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2,
        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("swamp-status").semantics { liveRegion = LiveRegionMode.Polite })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PowerButton(HeroId.RHEN, snapshot.terms.emberPowerPt, snapshot.emberCharges, snapshot.emberChargesMax, power == SwampPower.EMBER, RhenEmber, ember = true,
            modifier = Modifier.weight(1f).testTag("swamp-power:ember")) { power = SwampPower.EMBER }
        PowerButton(HeroId.ILSA, snapshot.terms.frostPowerPt, snapshot.iceCharges, snapshot.iceChargesMax, power == SwampPower.FROST, IlsaFrost, ember = false,
            modifier = Modifier.weight(1f).testTag("swamp-power:frost")) { power = SwampPower.FROST }
    }
    FinishRow(snapshot, onFinish, onPlaySoundCue) { confirmGiveUp = true }
    if (confirmGiveUp) GiveUpDialog(snapshot, onDismiss = { confirmGiveUp = false }) { confirmGiveUp = false; onFinish(true) }
}

@Composable
private fun SwampBoardView(
    snapshot: PuzzleSnapshot,
    power: SwampPower,
    hinted: PuzzleMove?,
    reducedMotion: Boolean,
    modifier: Modifier,
    volteriaLook: Boolean = false,
    onTap: (SwampCellView) -> Unit
) {
    val pathGlow = provaPathGlow(volteriaLook)
    val relicGlow = if (volteriaLook) VolteriaPalette.Magenta else DuoGold
    val clock = if (reducedMotion) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "swamp")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(2800, easing = LinearEasing)), label = "swamp-clock")
    val start = snapshot.cells.firstOrNull { it.isStart }?.let { GridPos(it.row, it.col) }
    val exit = snapshot.cells.firstOrNull { it.isExit }?.let { GridPos(it.row, it.col) }
    val relic = snapshot.cells.firstOrNull { it.isRelic }?.let { GridPos(it.row, it.col) }
    val exitTrail = remember(snapshot.cells) { if (snapshot.pathExists && start != null && exit != null) swampTrail(snapshot, start, exit) else emptyList() }
    val relicTrail = remember(snapshot.cells) { if (snapshot.relicReachable && start != null && relic != null) swampTrail(snapshot, start, relic) else emptyList() }
    val trailProgress = remember { Animatable(0f) }
    LaunchedEffect(exitTrail.isNotEmpty(), relicTrail.isNotEmpty()) {
        if (exitTrail.isEmpty() && relicTrail.isEmpty()) trailProgress.snapTo(0f)
        else if (reducedMotion) trailProgress.snapTo(1f)
        else { trailProgress.snapTo(0f); trailProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val cell: Dp = minOf(maxWidth / snapshot.cols.coerceAtLeast(1), maxHeight / snapshot.rows.coerceAtLeast(1))
        Box(Modifier.size(cell * snapshot.cols, cell * snapshot.rows)
            .background(if (volteriaLook) VolteriaPalette.Indigo.copy(alpha = .9f) else Color(0xCC0B1218), RoundedCornerShape(8.dp))
            .border(1.5.dp, if (volteriaLook) Brush.linearGradient(listOf(VolteriaPalette.Cyan.copy(alpha = .8f), VolteriaPalette.Asphalt,
                VolteriaPalette.Magenta.copy(alpha = .6f))) else Brush.linearGradient(listOf(DuoGold.copy(alpha = .8f), Color(0xFF5E4A2C), DuoGold.copy(alpha = .6f))),
                RoundedCornerShape(8.dp))
            .testTag("swamp-board")
            .semantics { contentDescription = "${snapshot.terms.boardNamePt} de ${snapshot.cols} por ${snapshot.rows} casas" }) {
            Column {
                for (r in 0 until snapshot.rows) Row {
                    for (c in 0 until snapshot.cols) {
                        val view = snapshot.cells[r * snapshot.cols + c]
                        val isHinted = hinted != null && hinted.kind != PuzzleMoveKind.ROTATE && hinted.row == r && hinted.col == c
                        key(r, c) { SwampTile(view, power, isHinted, reducedMotion, cell, { clock.value }, snapshot.terms, volteriaLook) { onTap(view) } }
                    }
                }
            }
            if (exitTrail.isNotEmpty() || relicTrail.isNotEmpty()) Canvas(Modifier.matchParentSize()) {
                val px = size.width / snapshot.cols
                if (relicTrail.size > 1) drawTrail(relicTrail, px, relicGlow, trailProgress.value, px * .1f)
                if (exitTrail.size > 1) drawTrail(exitTrail, px, pathGlow, trailProgress.value, px * .14f)
            }
        }
    }
}

private fun DrawScope.drawTrail(trail: List<GridPos>, cell: Float, color: Color, progress: Float, width: Float) {
    val points = trail.map { Offset((it.col + .5f) * cell, (it.row + .5f) * cell) }
    val total = (points.size - 1) * progress
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val f = (total - (i - 1)).coerceIn(0f, 1f)
            if (f <= 0f) break
            val a = points[i - 1]; val b = points[i]
            lineTo(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
        }
    }
    drawPath(path, color.copy(alpha = .22f), style = Stroke(width * 3f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    drawPath(path, color.copy(alpha = .85f), style = Stroke(width, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

private enum class TileFx { FREEZE, BURN, MELT }

@Composable
private fun SwampTile(
    view: SwampCellView,
    power: SwampPower,
    hinted: Boolean,
    reducedMotion: Boolean,
    tileSize: Dp,
    clock: () -> Float,
    terms: PuzzleTerms = PuzzleTerms.PRESENTE,
    volteriaLook: Boolean = false,
    onTap: () -> Unit
) {
    var previous by remember { mutableStateOf(view.type) }
    var fx by remember { mutableStateOf<TileFx?>(null) }
    val fxProgress = remember { Animatable(1f) }
    LaunchedEffect(view.type) {
        if (view.type != previous) {
            fx = when {
                previous == SwampCell.WATER && view.type == SwampCell.ICE -> TileFx.FREEZE
                previous == SwampCell.THORN && view.type == SwampCell.ASH -> TileFx.BURN
                previous == SwampCell.ICE && view.type == SwampCell.WATER -> TileFx.MELT
                else -> null
            }
            previous = view.type
            if (reducedMotion || fx == null) fxProgress.snapTo(1f)
            else { fxProgress.snapTo(0f); fxProgress.animateTo(1f, tween(560, easing = FastOutSlowInEasing)) }
        }
    }
    val actionable = view.canBurn || view.canFreeze
    val steamWarning = power == SwampPower.EMBER && view.canBurn && view.meltsIfBurned.isNotEmpty()
    val seed = (view.row * 31 + view.col * 17) % 97 / 97f
    val pop = if (fx == TileFx.FREEZE && fxProgress.value < 1f) 1f + sin(fxProgress.value * PI.toFloat()) * .12f else 1f
    Box(Modifier.size(tileSize)
        .semantics { contentDescription = swampCellDescriptionPt(view, power, terms); if (actionable) stateDescription = "Pode agir aqui" }
        .then(if (actionable) Modifier.clickable(role = Role.Button, onClick = onTap) else Modifier)
        .testTag("swamp-cell:${view.row}:${view.col}")) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = pop; scaleY = pop }) {
            val t = clock()
            if (volteriaLook) drawCircuitTile(view, t, seed) else drawSwampTile(view, t, seed)
            if (view.reachable && view.type.passable) drawRoundRect(provaPathGlow(volteriaLook).copy(alpha = .16f), Offset(size.width * .04f, size.height * .04f),
                Size(size.width * .92f, size.height * .92f), CornerRadius(size.width * .12f))
            if (actionable) {
                val tint = if (view.canBurn) RhenEmber else IlsaFrost
                drawRoundRect(tint.copy(alpha = .55f), Offset(size.width * .06f, size.height * .06f), Size(size.width * .88f, size.height * .88f),
                    CornerRadius(size.width * .12f), style = Stroke(size.width * .03f))
            }
            if (steamWarning) drawSteamBadge(Offset(size.width * .78f, size.height * .22f), size.width * .17f, Color(0xFFF4EDDC))
            if (hinted) drawRoundRect(provaPathGlow(volteriaLook).copy(alpha = .5f + .4f * sin(t * 2 * PI.toFloat()).let { abs(it) }), Offset(size.width * .03f, size.height * .03f),
                Size(size.width * .94f, size.height * .94f), CornerRadius(size.width * .14f), style = Stroke(size.width * .07f))
            val p = fxProgress.value
            if (p < 1f) when (fx) {
                TileFx.FREEZE -> {
                    // Crystallizing: a shine sweeps across the new ice.
                    val x = size.width * (-.3f + 1.6f * p)
                    drawLine(Color.White.copy(alpha = .8f * (1f - p)), Offset(x, 0f), Offset(x - size.width * .4f, size.height), size.width * .12f)
                }
                TileFx.BURN -> {
                    // Ember burst: sparks flying out of the burnt thorn.
                    for (i in 0 until 8) {
                        val a = i * PI.toFloat() / 4 + seed
                        val d = size.width * (.12f + .45f * p)
                        drawCircle(lerp(Color(0xFFFFE08A), RhenEmber, p).copy(alpha = 1f - p), size.width * .05f * (1.2f - p),
                            Offset(center.x + cos(a) * d, center.y + sin(a) * d))
                    }
                    drawCircle(RhenEmber.copy(alpha = .45f * (1f - p)), size.width * (.2f + .3f * p), center)
                }
                TileFx.MELT -> {
                    // Steam puff rising off the melted ice.
                    for (i in 0 until 3) drawCircle(Color.White.copy(alpha = .45f * (1f - p)), size.width * (.12f + .1f * i + .15f * p),
                        Offset(center.x + (i - 1) * size.width * .18f, center.y - size.height * .35f * p))
                }
                null -> Unit
            }
        }
    }
}

/** The painted look of one swamp cell (stone slabs, dark water with ripples, crystalline ice, brambles, ash, deep mud). */
private fun DrawScope.drawSwampTile(view: SwampCellView, t: Float, seed: Float) {
    val w = size.width
    val h = size.height
    val inset = w * .04f
    val tl = Offset(inset, inset)
    val sz = Size(w - inset * 2, h - inset * 2)
    val corner = CornerRadius(w * .12f)
    when (view.type) {
        SwampCell.STONE -> {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFF9A9384), Color(0xFF6A6457), Color(0xFF4F4A40)), tl, Offset(w, h)), tl, sz, corner)
            drawRoundRect(Color.White.copy(alpha = .16f), tl, sz, corner, style = Stroke(w * .035f))
            drawLine(Color(0xFF3A362F), Offset(w * (.2f + seed * .3f), h * .3f), Offset(w * (.45f + seed * .2f), h * .55f), w * .025f)
            drawLine(Color(0xFF3A362F), Offset(w * (.45f + seed * .2f), h * .55f), Offset(w * .7f, h * (.62f + seed * .2f)), w * .02f)
        }
        SwampCell.WATER -> {
            drawRoundRect(Brush.radialGradient(listOf(Color(0xFF2F6470), Color(0xFF123038), Color(0xFF0A1A20)), center, w * .75f), tl, sz, corner)
            for (i in 0 until 2) {
                val phase = (t + i * .5f + seed) % 1f
                drawCircle(Color(0xFFBFE6EE).copy(alpha = .35f * (1f - phase)), w * (.08f + .32f * phase),
                    Offset(w * (.35f + seed * .3f), h * (.4f + (1 - seed) * .2f)), style = Stroke(w * .025f))
            }
        }
        SwampCell.ICE -> {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFFEAF8FF), Color(0xFFA6D8F0), Color(0xFF6FA9CC)), tl, Offset(w, h)), tl, sz, corner)
            val facet = Color.White.copy(alpha = .7f)
            drawLine(facet, Offset(w * .5f, h * .12f), Offset(w * .3f, h * .55f), w * .025f)
            drawLine(facet, Offset(w * .3f, h * .55f), Offset(w * .55f, h * .88f), w * .02f)
            drawLine(facet, Offset(w * .3f, h * .55f), Offset(w * .82f, h * .45f), w * .02f)
            drawLine(Color(0xFF4F87AA).copy(alpha = .6f), Offset(w * .55f, h * .88f), Offset(w * .82f, h * .45f), w * .02f)
            drawRoundRect(Color.White.copy(alpha = .55f), tl, sz, corner, style = Stroke(w * .03f))
        }
        SwampCell.THORN -> {
            drawRoundRect(Brush.radialGradient(listOf(Color(0xFF3B4A2A), Color(0xFF1C2414)), center, w * .7f), tl, sz, corner)
            val bramble = Color(0xFF7A5B33)
            for (i in 0 until 3) {
                val y = h * (.28f + i * .22f)
                val vine = Path().apply {
                    moveTo(w * .12f, y + seed * h * .05f)
                    cubicTo(w * .35f, y - h * .18f, w * .6f, y + h * .18f, w * .88f, y - seed * h * .05f)
                }
                drawPath(vine, bramble, style = Stroke(w * .05f, cap = StrokeCap.Round))
                for (k in 1..3) {
                    val x = w * (.12f + k * .19f)
                    drawLine(Color(0xFFC9A46A), Offset(x, y), Offset(x + w * .06f, y - h * .09f), w * .022f, StrokeCap.Round)
                }
            }
            drawCircle(Color(0xFFB0342C), w * .04f, Offset(w * (.3f + seed * .4f), h * .7f))
        }
        SwampCell.ASH -> {
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFF55504B), Color(0xFF34302D)), tl, Offset(w, h)), tl, sz, corner)
            for (i in 0 until 7) {
                val fx = ((seed * 13 + i * .37f) % 1f)
                val fy = ((seed * 7 + i * .61f) % 1f)
                drawCircle(Color(0xFFB9B2A8).copy(alpha = .5f), w * .025f, Offset(w * (.12f + fx * .76f), h * (.12f + fy * .76f)))
            }
            val glow = .35f + .35f * sin((t + seed) * 2 * PI.toFloat())
            drawCircle(RhenEmber.copy(alpha = glow.coerceIn(0f, 1f)), w * .035f, Offset(w * .62f, h * .66f))
            drawCircle(RhenEmber.copy(alpha = (.7f - glow).coerceIn(0f, 1f)), w * .028f, Offset(w * .3f, h * .4f))
        }
        SwampCell.MUD -> {
            drawRoundRect(Brush.radialGradient(listOf(Color(0xFF3F2C1C), Color(0xFF20150D)), center, w * .75f), tl, sz, corner)
            drawCircle(Color(0xFF17100A), w * .16f, Offset(w * (.32f + seed * .2f), h * .4f))
            drawCircle(Color(0xFF17100A), w * .1f, Offset(w * .7f, h * (.66f - seed * .1f)))
            val bubble = (t * 1.3f + seed) % 1f
            drawCircle(Color(0xFF6E5136).copy(alpha = .6f * (1f - bubble)), w * (.04f + .06f * bubble), Offset(w * .62f, h * .3f), style = Stroke(w * .02f))
        }
    }
    if (view.isRelic) {
        // Something gleams under the mud: a stain and a pulsing gold star.
        drawCircle(Color(0xFF3F2C1C).copy(alpha = .55f), w * .3f, Offset(w * .5f, h * .62f))
        val pulse = .75f + .25f * sin(t * 2 * PI.toFloat())
        drawCircle(Brush.radialGradient(listOf(DuoGold.copy(alpha = .7f * pulse), Color.Transparent), center, w * .42f * pulse), w * .42f * pulse, center)
        val star = Path().apply {
            for (i in 0 until 8) {
                val a = -PI.toFloat() / 2 + i * PI.toFloat() / 4
                val rr = if (i % 2 == 0) w * .24f * pulse else w * .07f
                val p = Offset(center.x + cos(a) * rr, center.y + sin(a) * rr)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(star, Color(0xFFFFF1C2))
    }
    if (view.isStart) {
        // The heroes' sigil: the two linked rings of the Elo.
        drawCircle(DuoGold.copy(alpha = .25f), w * .38f, center)
        drawCircle(RhenEmber, w * .17f, Offset(center.x - w * .09f, center.y), style = Stroke(w * .06f))
        drawCircle(IlsaFrost, w * .17f, Offset(center.x + w * .09f, center.y), style = Stroke(w * .06f))
    }
    if (view.isExit) {
        // A lit marker: a standing stone with a flame and its glow.
        drawCircle(Brush.radialGradient(listOf(PathGlow.copy(alpha = .75f), Color.Transparent), Offset(center.x, h * .38f), w * .45f), w * .45f, Offset(center.x, h * .38f))
        drawRoundRect(Color(0xFF3A342C), Offset(w * .42f, h * .45f), Size(w * .16f, h * .42f), CornerRadius(w * .04f))
        drawPath(flamePath(Offset(center.x, h * .33f), w * .16f), Color(0xFFFFE9A8))
    }
}

private fun DrawScope.drawSteamBadge(c: Offset, r: Float, color: Color) {
    drawCircle(Color(0xCC1B2530), r * 1.25f, c)
    for (i in -1..1) {
        val x0 = c.x + i * r * .55f
        val wisp = Path().apply {
            moveTo(x0, c.y + r * .7f)
            cubicTo(x0 - r * .45f, c.y + r * .2f, x0 + r * .45f, c.y - r * .2f, x0, c.y - r * .8f)
        }
        drawPath(wisp, color, style = Stroke(r * .22f, cap = StrokeCap.Round))
    }
}

@Composable
private fun PowerButton(
    hero: HeroId,
    title: String,
    charges: Int,
    max: Int,
    selected: Boolean,
    color: Color,
    ember: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Row(modifier.heightIn(min = 56.dp)
        .background(if (selected) lerp(world.background, color, .22f) else world.background.copy(alpha = .85f), GameShapes.Button)
        .border(if (selected) 2.dp else 1.dp, if (selected) color else world.outline, GameShapes.Button)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = "$title, $charges de $max cargas" }
        .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(world.assets.heroPainter(hero, avatar = true), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(40.dp).clip(CircleShape).border(2.dp, color, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until max) Canvas(Modifier.size(12.dp)) {
                    val full = i < charges
                    val tint = if (full) color else world.muted.copy(alpha = .35f)
                    if (ember) drawPath(flamePath(center, size.minDimension * .48f), tint)
                    else {
                        val d = Path().apply {
                            moveTo(center.x, 0f); lineTo(size.width * .85f, center.y); lineTo(center.x, size.height); lineTo(size.width * .15f, center.y); close()
                        }
                        drawPath(d, tint)
                        if (full) drawLine(Color.White.copy(alpha = .7f), Offset(center.x, size.height * .12f), Offset(size.width * .3f, center.y), size.width * .1f)
                    }
                }
                Text("$charges/$max", color = world.text, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ProvaToolButton(label: String, enabled: Boolean, modifier: Modifier = Modifier, maxLines: Int = 1, onClick: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    Box(modifier.heightIn(min = 48.dp)
        .background(world.background.copy(alpha = if (enabled) .88f else .5f), GameShapes.Button)
        .border(1.dp, if (enabled) world.outline else world.outline.copy(alpha = .4f), GameShapes.Button)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (enabled) world.text else world.muted, fontSize = 13.sp, lineHeight = 15.sp, maxLines = maxLines,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FinishRow(snapshot: PuzzleSnapshot, onFinish: (Boolean) -> Unit, onPlaySoundCue: (PlaybackSoundCue) -> Unit, onAskGiveUp: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!snapshot.mustGiveUp) ProvaToolButton(snapshot.giveUpLabelPt, true, Modifier.weight(1f).testTag("prova-give-up")) { onAskGiveUp() }
        GameButton(
            onClick = {
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                onFinish(snapshot.mustGiveUp)
            },
            enabled = snapshot.canFinish || snapshot.mustGiveUp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            modifier = Modifier.weight(1.4f).testTag("prova-finish")
        ) {
            // Two lines: "Atravessar com a relíquia" does not fit one line of the 360 dp button.
            Text(if (snapshot.mustGiveUp) snapshot.giveUpLabelPt else snapshot.finishLabelPt, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 17.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun GiveUpDialog(snapshot: PuzzleSnapshot, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = world.surface.copy(alpha = 1f),
        title = {
            ExcludeDialogFromScrollCapture()
            Text(snapshot.giveUpLabelPt, color = world.accent, fontFamily = GameDisplayFont)
        },
        text = { Text(snapshot.giveUpConsequencePt, color = world.text, modifier = Modifier.testTag("prova-give-up-consequence")) },
        confirmButton = { TextButton(onClick = onConfirm, modifier = Modifier.testTag("prova-give-up-confirm")) { Text("Desistir da prova") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Continuar tentando") } }
    )
}

/** The partner's portrait and the hint sentence in a speech bubble (tap to close). */
@Composable
private fun HintBubble(hint: PuzzleHint, modifier: Modifier = Modifier, onDismiss: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val color = if (hint.speaker == HeroId.RHEN) RhenEmber else IlsaFrost
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp).clickable(onClick = onDismiss)
        .semantics(mergeDescendants = true) { contentDescription = "${hint.speaker.displayName} diz: ${hint.sentencePt}"; liveRegion = LiveRegionMode.Polite }
        .testTag("prova-hint-bubble"), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(world.assets.heroPainter(hint.speaker, avatar = true), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(40.dp).clip(CircleShape).border(2.dp, color, CircleShape))
        Column(Modifier.weight(1f).background(Color(0xF2F4EDDC), RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(hint.speaker.displayName, color = lerp(color, Color.Black, .45f), fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text(hint.sentencePt, color = Color(0xFF1B2530), fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.testTag("prova-hint-text"))
        }
    }
}

/** Slow drifting mist over the swamp art (static under reduced motion). */
@Composable
private fun MistLayer(reducedMotion: Boolean, modifier: Modifier) {
    val drift = if (reducedMotion) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "mist")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse), label = "mist-drift")
    Canvas(modifier) {
        val d = drift.value
        for (i in 0 until 4) {
            val x = size.width * (((i * .31f) + d * (.25f + i * .07f)) % 1.2f - .1f)
            val y = size.height * (.2f + i * .19f)
            val r = size.width * (.45f + i * .06f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFCBD8DC).copy(alpha = .12f), Color.Transparent), Offset(x, y), r), r, Offset(x, y))
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Selos da Sentinela
// ---------------------------------------------------------------------------------------------------------------------------------

@Composable
internal fun ColumnScope.SealsProvaContent(
    snapshot: PuzzleSnapshot,
    reducedMotion: Boolean,
    onMove: (PuzzleMove) -> Unit,
    onFinish: (Boolean) -> Unit,
    onHint: () -> PuzzleHint?,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    /** Voltéria's antenna look (B4.9) instead of the carved stone. */
    volteriaLook: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    val sfx = LocalEnemySfx.current
    var hint by remember(snapshot.turnsUsed) { mutableStateOf<PuzzleHint?>(null) }
    var confirmGiveUp by remember { mutableStateOf(false) }
    var lastTurns by remember { mutableIntStateOf(snapshot.turnsUsed) }
    LaunchedEffect(snapshot.turnsUsed) {
        if (snapshot.turnsUsed > lastTurns) sfx("sfx_stone_slam")
        lastTurns = snapshot.turnsUsed
    }
    val canTurn = !snapshot.sealsAligned && snapshot.turnsLeft > 0 && snapshot.outcome == null
    Box(Modifier.fillMaxWidth().weight(1f)) {
        SealRings(snapshot, reducedMotion, Modifier.fillMaxSize(), volteriaLook)
        hint?.let { HintBubble(it, Modifier.align(Alignment.TopCenter)) { hint = null } }
    }
    CreakCounter(snapshot, volteriaLook)
    for (ring in 0 until 3) {
        val offset = snapshot.ringOffsets.getOrElse(ring) { 0 }
        val hinted = hint?.move?.takeIf { it.kind == PuzzleMoveKind.ROTATE && it.ring == ring }
        RingControlRow(ring, snapshot.ringNamesPt.getOrElse(ring) { RingShortNames[ring] }, offset, canTurn, hinted?.direction, snapshot.terms.sealPt,
            provaPathGlow(volteriaLook)) { dir ->
            onMove(PuzzleMove.rotate(ring, dir))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        ProvaToolButton("Pedir dica", snapshot.outcome == null, Modifier.weight(.8f).testTag("prova-hint")) { onPlaySoundCue(PlaybackSoundCue.SELECT); hint = onHint() }
        if (!snapshot.mustGiveUp && !snapshot.sealsAligned) ProvaToolButton("Desistir", true, Modifier.weight(.7f).testTag("prova-give-up")) { confirmGiveUp = true }
        GameButton(
            onClick = { onPlaySoundCue(PlaybackSoundCue.CONFIRM); onFinish(snapshot.mustGiveUp) },
            enabled = snapshot.canFinish || snapshot.mustGiveUp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            modifier = Modifier.weight(1.3f).testTag("prova-finish")
        ) {
            Text(if (snapshot.mustGiveUp) snapshot.giveUpLabelPt else snapshot.finishLabelPt, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
    }
    if (confirmGiveUp) GiveUpDialog(snapshot, onDismiss = { confirmGiveUp = false }) { confirmGiveUp = false; onFinish(true) }
}

@Composable
private fun RingControlRow(ring: Int, namePt: String, offset: Int, enabled: Boolean, hintedDirection: Int?, seal: String = PuzzleTerms.PRESENTE.sealPt,
    topGlow: Color = PathGlow, onRotate: (Int) -> Unit) {
    val world = LocalWorldVisualTheme.current
    val color = RingColors[ring]
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(world.background.copy(alpha = .8f), GameShapes.Button)
        .border(1.dp, color.copy(alpha = .5f), GameShapes.Button).testTag("seal-ring-row:$ring"),
        verticalAlignment = Alignment.CenterVertically) {
        RotateButton("↺", "Girar o $namePt no sentido anti-horário", enabled, hintedDirection == -1, color, "seal-rotate:$ring:-1") { onRotate(-1) }
        Row(Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "${namePt.replaceFirstChar { it.uppercase() }}: ${sealPositionPt(offset, seal)}" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(22.dp)) { drawRingGlyph(ring, color, center, size.minDimension * .45f) }
            Spacer(Modifier.width(6.dp))
            Column {
                Text("Anel ${if (ring == 1) "do" else "de"} ${RingShortNames[ring]}", color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                Text(sealPositionPt(offset, seal).replaceFirstChar { it.uppercase() }, color = if (Math.floorMod(offset, 6) == 0) topGlow else world.muted,
                    fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        RotateButton("↻", "Girar o $namePt no sentido horário", enabled, hintedDirection == 1, color, "seal-rotate:$ring:1") { onRotate(1) }
    }
}

@Composable
private fun RotateButton(symbol: String, description: String, enabled: Boolean, hinted: Boolean, color: Color, tag: String, onClick: () -> Unit) {
    Box(Modifier.size(52.dp, 48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { contentDescription = description }.testTag(tag), contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).background(if (hinted) PathGlow.copy(alpha = .35f) else Color(0x22FFFFFF), CircleShape)
            .border(if (hinted) 2.dp else 1.dp, if (hinted) PathGlow else color.copy(alpha = if (enabled) .8f else .3f), CircleShape),
            contentAlignment = Alignment.Center) {
            Text(symbol, color = if (enabled) color else color.copy(alpha = .35f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** "Rangidos": cracks spreading across a stone as the turns run out. */
@Composable
private fun CreakCounter(snapshot: PuzzleSnapshot, volteriaLook: Boolean = false) {
    val world = LocalWorldVisualTheme.current
    val f = sealsCrackFraction(snapshot)
    val danger = snapshot.turnsLeft <= 1
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).testTag("seals-creaks")
        .semantics(mergeDescendants = true) { contentDescription = "${snapshot.terms.turnNoisesPt}: ${snapshot.turnsUsed} de ${snapshot.turnLimit}. Restam ${snapshot.turnsLeft} giros." },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(42.dp, 30.dp)) {
            drawRoundRect(Brush.linearGradient(if (volteriaLook) listOf(VolteriaPalette.Chrome, VolteriaPalette.Asphalt)
                else listOf(Color(0xFF8E8778), Color(0xFF55504A)), Offset.Zero, Offset(size.width, size.height)),
                Offset.Zero, size, CornerRadius(size.height * .2f))
            val crack = if (volteriaLook) lerp(VolteriaPalette.Indigo, VolteriaPalette.Magenta, f) else lerp(Color(0xFF241F1A), Color(0xFFB0342C), f)
            val n = (snapshot.turnsUsed).coerceAtMost(8)
            for (i in 0 until n) {
                val a = i * 2.4f
                val start = Offset(size.width * .5f, size.height * .5f)
                val len = size.width * (.2f + .3f * f)
                val mid = Offset(start.x + cos(a) * len * .5f + sin(a * 3) * 2f, start.y + sin(a) * len * .35f)
                drawLine(crack, start, mid, 2.2f)
                drawLine(crack, mid, Offset(start.x + cos(a + .4f) * len, start.y + sin(a + .4f) * len * .5f), 1.6f)
            }
        }
        Text("${snapshot.terms.turnNoisesPt} ${snapshot.turnsUsed} de ${snapshot.turnLimit} · restam ${snapshot.turnsLeft} giro${if (snapshot.turnsLeft == 1) "" else "s"}",
            color = if (danger && !snapshot.sealsAligned) Color(0xFFFF9C86) else world.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        if (snapshot.mustGiveUp) Text(snapshot.terms.sealsAwakenedPt, color = Color(0xFFFF9C86), fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("seals-awakened"))
    }
}

/** The three carved rings: Brasa outside, Elo in the middle, Gelo inside; the notch on top; each ring's seal glows when it is on top. */
@Composable
private fun SealRings(snapshot: PuzzleSnapshot, reducedMotion: Boolean, modifier: Modifier, volteriaLook: Boolean = false) {
    val offsets = snapshot.ringOffsets.ifEmpty { listOf(0, 0, 0) }
    val angles = remember { offsets.map { Animatable(it * 60f) } }
    val lastOffsets = remember { mutableStateListOf(*offsets.toTypedArray()) }
    LaunchedEffect(offsets) {
        offsets.forEachIndexed { i, o ->
            val delta = ringStepDelta(lastOffsets[i], o)
            lastOffsets[i] = o
            if (delta != 0) {
                val target = angles[i].targetValue + delta * 60f
                if (reducedMotion) angles[i].snapTo(target)
                else launch { angles[i].animateTo(target, tween(420, easing = FastOutSlowInEasing)) }
            }
        }
    }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(snapshot.sealsAligned) {
        if (snapshot.sealsAligned) { if (reducedMotion) burst.snapTo(1f) else { burst.snapTo(0f); burst.animateTo(1f, tween(1100)) } } else burst.snapTo(0f)
    }
    val description = "${snapshot.terms.ringsBoardNamePt}: " + (0 until 3).joinToString("; ") { "${RingShortNames[it]}, ${sealPositionPt(offsets[it], snapshot.terms.sealPt)}" }
    // Voltéria (B4.9): chrome antenna rings on asphalt, cyan where the stone had the Luz do Elo.
    val look = if (volteriaLook) RingLook.ANTENNA else RingLook.STONE
    val topGlow = provaPathGlow(volteriaLook)
    Canvas(modifier.testTag("seals-rings").semantics { contentDescription = description }) {
        val radius = size.minDimension / 2f * .94f
        val c = center
        // Stone base plate.
        drawCircle(Brush.radialGradient(listOf(look.plateLight, look.plateDark), c, radius * 1.05f), radius * 1.04f, c)
        val bands = listOf(.73f to 1f, .47f to .71f, .21f to .45f)
        bands.forEachIndexed { ring, (inner, outer) ->
            val mid = radius * (inner + outer) / 2f
            val width = radius * (outer - inner)
            val color = RingColors[ring]
            val alignedNow = Math.floorMod(offsets[ring], 6) == 0 && abs(angles[ring].value - angles[ring].targetValue) < .5f
            rotate(angles[ring].value, c) {
                drawCircle(Brush.sweepGradient(look.band, c), mid, c, style = Stroke(width))
                drawCircle(lerp(look.band[3], color, .25f).copy(alpha = .35f), mid, c, style = Stroke(width))
                drawCircle(look.groove, radius * outer, c, style = Stroke(radius * .012f))
                drawCircle(look.groove, radius * inner, c, style = Stroke(radius * .012f))
                for (k in 0 until 6) {
                    val a = (-90f + k * 60f) * PI.toFloat() / 180f
                    val sep = (-60f + k * 60f) * PI.toFloat() / 180f
                    drawLine(look.groove, Offset(c.x + cos(sep) * radius * inner, c.y + sin(sep) * radius * inner),
                        Offset(c.x + cos(sep) * radius * outer, c.y + sin(sep) * radius * outer), radius * .01f)
                    val p = Offset(c.x + cos(a) * mid, c.y + sin(a) * mid)
                    if (k == 0) {
                        if (alignedNow) drawCircle(Brush.radialGradient(listOf(topGlow.copy(alpha = .85f), Color.Transparent), p, width * .9f), width * .9f, p)
                        drawCircle(look.plateDark, width * .36f, p)
                        drawRingGlyph(ring, if (alignedNow) lerp(color, Color.White, .4f) else color, p, width * .3f)
                    } else {
                        // Carved runes on the other five stones (dim, all alike: only the seal matters).
                        drawCircle(look.rune, width * .1f, p)
                        drawLine(look.rune, Offset(p.x - width * .16f, p.y), Offset(p.x + width * .16f, p.y), width * .05f)
                    }
                }
            }
        }
        // Core: the Elo knot.
        drawCircle(look.groove, radius * .19f, c)
        drawCircle(RhenEmber.copy(alpha = .8f), radius * .07f, Offset(c.x - radius * .04f, c.y), style = Stroke(radius * .025f))
        drawCircle(IlsaFrost.copy(alpha = .8f), radius * .07f, Offset(c.x + radius * .04f, c.y), style = Stroke(radius * .025f))
        // The gate's notch on top.
        val notch = Path().apply {
            moveTo(c.x - radius * .07f, c.y - radius * 1.06f); lineTo(c.x + radius * .07f, c.y - radius * 1.06f); lineTo(c.x, c.y - radius * .95f); close()
        }
        drawPath(notch, topGlow)
        drawLine(topGlow.copy(alpha = .25f), Offset(c.x, c.y - radius * .95f), Offset(c.x, c.y - radius * .2f), radius * .02f)
        if (burst.value > 0f) {
            val b = burst.value
            val alpha = if (reducedMotion) .35f else (1f - b) * .8f
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), topGlow.copy(alpha = alpha * .6f), Color.Transparent), c,
                radius * (.3f + 1.1f * b)), radius * (.3f + 1.1f * b), c)
        }
    }
}

/** The materials of the rings: the carved stone of the Selos, or the chrome antennas of Voltéria (B4.9). */
private enum class RingLook(val plateLight: Color, val plateDark: Color, val band: List<Color>, val groove: Color, val rune: Color) {
    STONE(Color(0xFF4C4740), Color(0xFF1E1B18), listOf(Color(0xFF8C8475), Color(0xFF5F594F), Color(0xFF9A9283), Color(0xFF6B6559), Color(0xFF8C8475)),
        Color(0xFF221E1A), Color(0xFF2E2A25)),
    ANTENNA(VolteriaPalette.Asphalt, VolteriaPalette.Indigo,
        listOf(VolteriaPalette.Chrome, VolteriaPalette.Asphalt, VolteriaPalette.Chrome, lerp(VolteriaPalette.Asphalt, VolteriaPalette.Chrome, .5f), VolteriaPalette.Chrome),
        lerp(VolteriaPalette.Indigo, Color.Black, .3f), VolteriaPalette.Cyan.copy(alpha = .45f))
}

/** The glow of the lit path and of a mark on top: the Luz do Elo in Solvarra, cyan in Voltéria (the Luz do Elo stays the heroes'). */
internal fun provaPathGlow(volteriaLook: Boolean): Color = if (volteriaLook) VolteriaPalette.Cyan else PathGlow

/** One circuit cell of Voltéria (B4.9): the swamp's rules drawn as firm floor, loose and linked wires, contacts and flooded floor. */
private fun DrawScope.drawCircuitTile(view: SwampCellView, t: Float, seed: Float) {
    val w = size.width
    val h = size.height
    val inset = w * .04f
    val tl = Offset(inset, inset)
    val sz = Size(w - inset * 2, h - inset * 2)
    val corner = CornerRadius(w * .12f)
    val p = VolteriaPalette
    when (view.type) {
        SwampCell.STONE -> {
            drawRoundRect(Brush.linearGradient(listOf(lerp(p.Asphalt, p.Chrome, .25f), p.Asphalt), tl, Offset(w, h)), tl, sz, corner)
            drawLine(p.Chrome.copy(alpha = .35f), Offset(w * .5f, h * .1f), Offset(w * .5f, h * .9f), w * .02f)
            drawLine(p.Chrome.copy(alpha = .35f), Offset(w * .1f, h * .5f), Offset(w * .9f, h * .5f), w * .02f)
        }
        SwampCell.WATER -> {
            // A loose wire: two ends that do not meet, a spark jumping between them.
            drawRoundRect(p.Indigo, tl, sz, corner)
            drawLine(p.Cyan.copy(alpha = .55f), Offset(w * .1f, h * .5f), Offset(w * .4f, h * (.42f + seed * .1f)), w * .06f, StrokeCap.Round)
            drawLine(p.Cyan.copy(alpha = .55f), Offset(w * .6f, h * (.58f - seed * .1f)), Offset(w * .9f, h * .5f), w * .06f, StrokeCap.Round)
            val spark = .5f + .5f * sin((t + seed) * 2 * PI.toFloat())
            drawCircle(Color.White.copy(alpha = .3f + .5f * spark), w * .05f, Offset(w * .5f, h * .5f))
        }
        SwampCell.ICE -> {
            // A linked wire: one bright line across the cell.
            drawRoundRect(lerp(p.Indigo, p.Cyan, .18f), tl, sz, corner)
            drawLine(p.Cyan.copy(alpha = .3f), Offset(w * .06f, h * .5f), Offset(w * .94f, h * .5f), w * .2f, StrokeCap.Round)
            drawLine(p.Cyan, Offset(w * .06f, h * .5f), Offset(w * .94f, h * .5f), w * .07f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = .8f), Offset(w * .1f, h * .5f), Offset(w * .9f, h * .5f), w * .02f, StrokeCap.Round)
        }
        SwampCell.THORN -> {
            // A burnt contact, still sparking magenta.
            drawRoundRect(lerp(p.Asphalt, Color.Black, .35f), tl, sz, corner)
            drawRoundRect(p.Magenta.copy(alpha = .8f), Offset(w * .3f, h * .3f), Size(w * .4f, h * .4f), CornerRadius(w * .06f), style = Stroke(w * .05f))
            for (k in 0 until 4) {
                val a = k * PI.toFloat() / 2 + seed
                drawLine(p.Magenta.copy(alpha = .6f), Offset(w * .5f + cos(a) * w * .22f, h * .5f + sin(a) * h * .22f),
                    Offset(w * .5f + cos(a) * w * .36f, h * .5f + sin(a) * h * .36f), w * .03f, StrokeCap.Round)
            }
        }
        SwampCell.ASH -> {
            // A soldered contact: a cold chrome joint.
            drawRoundRect(p.Asphalt, tl, sz, corner)
            drawCircle(p.Chrome, w * .17f, center)
            drawCircle(p.Indigo, w * .07f, center)
            drawLine(p.Chrome.copy(alpha = .6f), Offset(w * .1f, h * .5f), Offset(w * .33f, h * .5f), w * .04f)
            drawLine(p.Chrome.copy(alpha = .6f), Offset(w * .67f, h * .5f), Offset(w * .9f, h * .5f), w * .04f)
        }
        SwampCell.MUD -> {
            // Flooded floor: it never passes.
            drawRoundRect(lerp(p.Indigo, Color.Black, .45f), tl, sz, corner)
            val ripple = (t + seed) % 1f
            drawOval(p.Cyan.copy(alpha = .3f * (1f - ripple)), Offset(w * (.3f - .1f * ripple), h * (.45f - .05f * ripple)),
                Size(w * (.4f + .2f * ripple), h * (.16f + .1f * ripple)), style = Stroke(w * .025f))
        }
    }
    if (view.isRelic) {
        val pulse = .75f + .25f * sin(t * 2 * PI.toFloat())
        drawCircle(Brush.radialGradient(listOf(p.Magenta.copy(alpha = .6f * pulse), Color.Transparent), center, w * .42f * pulse), w * .42f * pulse, center)
        drawCircle(Color.White.copy(alpha = .9f), w * .08f * pulse, center)
    }
    if (view.isStart) {
        // The heroes' sigil: the two linked rings of the Elo (theirs in any era).
        drawCircle(p.Cyan.copy(alpha = .2f), w * .38f, center)
        drawCircle(RhenEmber, w * .17f, Offset(center.x - w * .09f, center.y), style = Stroke(w * .06f))
        drawCircle(IlsaFrost, w * .17f, Offset(center.x + w * .09f, center.y), style = Stroke(w * .06f))
    }
    if (view.isExit) {
        // A lit terminal.
        drawCircle(Brush.radialGradient(listOf(p.Cyan.copy(alpha = .7f), Color.Transparent), center, w * .45f), w * .45f, center)
        drawRoundRect(p.Indigo, Offset(w * .32f, h * .3f), Size(w * .36f, h * .4f), CornerRadius(w * .05f))
        drawRoundRect(p.Cyan, Offset(w * .32f, h * .3f), Size(w * .36f, h * .4f), CornerRadius(w * .05f), style = Stroke(w * .05f))
    }
}

/** Brasa: a flame; Elo: two linked rings; Gelo: a snowflake (vector sigils, not text). */
private fun DrawScope.drawRingGlyph(ring: Int, color: Color, c: Offset, r: Float) {
    when (ring) {
        0 -> drawPath(flamePath(c, r), color)
        1 -> {
            drawCircle(color, r * .55f, Offset(c.x - r * .35f, c.y), style = Stroke(r * .22f))
            drawCircle(color, r * .55f, Offset(c.x + r * .35f, c.y), style = Stroke(r * .22f))
        }
        else -> for (i in 0 until 3) {
            val a = i * PI.toFloat() / 3f
            val dx = cos(a) * r; val dy = sin(a) * r
            drawLine(color, Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy), r * .2f, StrokeCap.Round)
            for (s in listOf(-1f, 1f)) {
                val tip = Offset(c.x + dx * .6f * s, c.y + dy * .6f * s)
                drawLine(color, tip, Offset(tip.x + cos(a + s * .9f + if (s < 0) PI.toFloat() else 0f) * r * .3f,
                    tip.y + sin(a + s * .9f + if (s < 0) PI.toFloat() else 0f) * r * .3f), r * .14f, StrokeCap.Round)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Owned blessings strip (journey header)
// ---------------------------------------------------------------------------------------------------------------------------------

/** The blessings (and the Luz-fátua relic) the pair carries, as small emblems. Nothing when there are none. */
@Composable
internal fun JourneyPerkStrip(perks: List<br.com.ressonancia.core.model.JourneyPerkId>, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    if (perks.isEmpty()) return
    val names = perks.joinToString(", ") { br.com.ressonancia.core.content.JourneyBalance.perk(it).namePt }
    Row(modifier.testTag("journey-perk-strip").semantics(mergeDescendants = true) { contentDescription = "Bênçãos: $names" },
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        perks.forEach { PerkEmblem(it, size, describe = false) }
    }
}
