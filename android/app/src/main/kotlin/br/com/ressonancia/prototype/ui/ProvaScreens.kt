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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Easing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.toSize
import br.com.ressonancia.prototype.ui.vfx.Prova25DRenderKit
import br.com.ressonancia.prototype.ui.vfx.SwampTileFxKind
import br.com.ressonancia.prototype.ui.vfx.drawSealAstrolabe25D
import br.com.ressonancia.prototype.ui.vfx.drawSwampMeltLinks25D
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import br.com.ressonancia.prototype.ui.vfx.drawIntegrityPlate
import br.com.ressonancia.prototype.ui.vfx.drawProvaFrame
import br.com.ressonancia.prototype.ui.vfx.drawProvaGem
import br.com.ressonancia.prototype.ui.vfx.drawProvaPowerFlight
import br.com.ressonancia.prototype.ui.vfx.drawProvaTurnArrow
import br.com.ressonancia.prototype.ui.vfx.drawSealRune
import br.com.ressonancia.prototype.ui.vfx.drawUnitRadial
import br.com.ressonancia.prototype.ui.vfx.vfxEaseOutBack
import br.com.ressonancia.prototype.ui.vfx.drawSwampTile25D
import br.com.ressonancia.prototype.ui.vfx.drawSwampTileFx25D
import br.com.ressonancia.prototype.ui.vfx.drawSwampTrail25D
import br.com.ressonancia.prototype.ui.vfx.sealRingHitTest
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

/** Versão visual enxuta (1 linha) para o tabuleiro 2.5D sem poluir a tela com texto longo. */
internal fun swampCompactStatusPt(snapshot: PuzzleSnapshot): String {
    val t = snapshot.terms
    return when {
        snapshot.pathExists && snapshot.relicReachable -> "Caminho + relíquia abertos!"
        snapshot.pathExists && snapshot.relicStillPossible -> "Caminho aberto · relíquia possível"
        snapshot.pathExists -> "Caminho aberto até a ${t.exitPt}"
        !snapshot.exitStillPossible -> "Sem passagem · desfaça ou recomece"
        else -> "Ligue ${t.startPt} → ${t.exitPt}"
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

/** Indicador compacto para a fila visual dos anéis (sem texto longo). */
internal fun compactSealOffsetPt(offset: Int): String {
    val k = Math.floorMod(offset, 6)
    val steps = minOf(k, 6 - k)
    return when (steps) {
        0 -> "Alinhado"
        1 -> "1 passo"
        else -> "$steps passos"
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
    val reduced = battleMotionReduced(narration.reducedMotion, systemAnimationsOff())
    val failed = snapshot.mustGiveUp
    var opening by remember(adventure.adventureId, journey.actIndex) { mutableStateOf(false) }
    val openingLight = remember { Animatable(0f) }
    val finish: (Boolean) -> Unit = { giveUp ->
        if (!giveUp && snapshot.canFinish) opening = true
        onFinish(giveUp)
    }
    LaunchedEffect(opening, reduced) {
        if (opening && !reduced) {
            openingLight.snapTo(.67f)
            openingLight.animateTo(0f, tween(210))
        }
    }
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

    BoxWithConstraints(Modifier.fillMaxSize().background(world.background).testTag("prova-screen").graphicsLayer { translationX = shakeDp.dp.toPx() }) {
        val spacious = maxHeight >= 720.dp && LocalDensity.current.fontScale <= 1.15f
        Image(backdropPainter(world.assets.journeySceneBackgroundRes(act.sceneId)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            world.background.copy(alpha = .70f), world.background.copy(alpha = .80f), world.background.copy(alpha = .95f)))))
        if (snapshot.kind == PuzzleKind.PANTANO && !volteriaLook) MistLayer(reduced, Modifier.fillMaxSize())
        if (failed) Box(Modifier.fillMaxSize().background(Color(0x33A0261C)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val narrator = rememberJourneyNarrator(sceneKey, journeyNarrationClipId(adventure), narration)
            val largeText = LocalDensity.current.fontScale >= 1.25f
            val title: @Composable () -> Unit = {
                Text(snapshot.titlePt, color = world.accent, fontSize = 18.sp, lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }.testTag("prova-title"))
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(journeyActHeaderPt(adventure), color = world.muted, fontSize = 11.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                    if (!largeText) title()
                }
                JourneyPerkStrip(journey.perks)
                if (narrator != null) JourneyNarratorControls(narrator, compactVoice = true)
                TextButton(onClick = onReturnHome, modifier = Modifier.heightIn(min = 48.dp)) { Text("Início") }
            }
            if (largeText) title()
            if (narrator != null) {
                JourneyNarratorCaption(
                    narrator = narrator,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    color = world.text.copy(alpha = 0.90f),
                    maxLines = 2,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
            when (snapshot.kind) {
                PuzzleKind.PANTANO -> SwampProvaContent(snapshot, adventure.mode == GameMode.LOCAL_DUO, reduced, onMove, onUndo, onReset, finish, onHint,
                    onPlaySoundCue, volteriaLook)
                PuzzleKind.SELOS -> SealsProvaContent(snapshot, reduced, onMove, finish, onHint, onPlaySoundCue, volteriaLook, spacious)
            }
        }
        if (opening && !reduced) {
            val density = LocalDensity.current.density
            val kit = remember(density) { Prova25DRenderKit(density) }
            Canvas(Modifier.matchParentSize()) {
                drawUnitRadial(if (volteriaLook) kit.frostRadial else kit.goldRadial,
                    Offset(size.width * .5f, size.height * .43f), size.width * .63f, size.height * .43f,
                    openingLight.value, BlendMode.Screen)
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
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density) }
    var areaBounds by remember { mutableStateOf(Rect.Zero) }
    var boardBounds by remember { mutableStateOf(Rect.Zero) }
    var emberBounds by remember { mutableStateOf(Rect.Zero) }
    var frostBounds by remember { mutableStateOf(Rect.Zero) }
    var previousMoves by remember(snapshot.layoutId) { mutableIntStateOf(snapshot.moves.size) }
    var shot by remember(snapshot.layoutId) { mutableStateOf<PuzzleMove?>(null) }
    val shotProgress = remember { Animatable(1f) }
    LaunchedEffect(snapshot.moves, reducedMotion) {
        val move = snapshot.moves.lastOrNull().takeIf { snapshot.moves.size > previousMoves }
        previousMoves = snapshot.moves.size
        shot = move.takeUnless { reducedMotion }
        shotProgress.snapTo(if (shot == null) 1f else 0f)
        if (shot != null) {
            shotProgress.animateTo(1f, tween(560, easing = LinearEasing))
            shot = null
        }
    }
    Box(Modifier.fillMaxWidth().weight(1f).onGloballyPositioned { areaBounds = it.battleLayoutRect() }) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // The tools sit in a column beside the board (the 5-column board leaves that width free): at 360x640 dp a tools row under the
                // board left the 6 rows only 43 dp each; beside it the cells reach the 48 dp touch target.
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SwampBoardView(snapshot, power, hint?.move, reducedMotion, Modifier.weight(1f).fillMaxHeight(), volteriaLook,
                            onBoardBounds = { boardBounds = it }) { cell ->
                            val chosen = swampMoveFor(cell, power) ?: swampPowerFor(cell)?.let { other -> power = other; swampMoveFor(cell, other) }
                            if (chosen != null) {
                                onPlaySoundCue(if (chosen.kind == PuzzleMoveKind.BURN) PlaybackSoundCue.ATTACK else PlaybackSoundCue.CONTROL)
                                onMove(chosen)
                            }
                        }
                        Column(Modifier.width(88.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProvaToolButton("Desfazer", snapshot.canUndo, Modifier.fillMaxWidth().testTag("prova-undo")) { onPlaySoundCue(PlaybackSoundCue.SELECT); onUndo() }
                            ProvaToolButton("Recomeçar", snapshot.canReset, Modifier.fillMaxWidth().testTag("prova-reset")) { onPlaySoundCue(PlaybackSoundCue.SELECT); onReset() }
                            ProvaToolButton(if (duo) "Dica" else "Pedir dica", true, Modifier.fillMaxWidth().testTag("prova-hint"), maxLines = 2) {
                                onPlaySoundCue(PlaybackSoundCue.SELECT); hint = onHint()
                            }
                        }
                    }
                    ProvaHint(hint, reducedMotion, Modifier.align(Alignment.TopCenter).padding(top = 2.dp)) { hint = null }
                }
                Text(swampCompactStatusPt(snapshot), color = if (snapshot.pathExists) pathGlow else world.text, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("swamp-status").semantics {
                        contentDescription = status
                        liveRegion = LiveRegionMode.Polite
                    })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PowerButton(HeroId.RHEN, snapshot.terms.emberPowerPt, snapshot.emberCharges, snapshot.emberChargesMax, power == SwampPower.EMBER, RhenEmber,
                        modifier = Modifier.weight(1f).testTag("swamp-power:ember").onGloballyPositioned { emberBounds = it.battleLayoutRect() }) { power = SwampPower.EMBER }
                    PowerButton(HeroId.ILSA, snapshot.terms.frostPowerPt, snapshot.iceCharges, snapshot.iceChargesMax, power == SwampPower.FROST, IlsaFrost,
                        modifier = Modifier.weight(1f).testTag("swamp-power:frost").onGloballyPositioned { frostBounds = it.battleLayoutRect() }) { power = SwampPower.FROST }
                }
                FinishRow(snapshot, onFinish, onPlaySoundCue) { confirmGiveUp = true }
                if (confirmGiveUp) GiveUpDialog(snapshot, reducedMotion, onDismiss = { confirmGiveUp = false }) { confirmGiveUp = false; onFinish(true) }
        }
        val move = shot
        if (move != null && !reducedMotion && !boardBounds.isEmpty) {
            val freeze = move.kind == PuzzleMoveKind.FREEZE
            val powerBounds = if (freeze) frostBounds else emberBounds
            if (!powerBounds.isEmpty) Canvas(Modifier.matchParentSize().testTag("prova-power-flight")) {
                val cell = boardBounds.width / snapshot.cols
                val target = boardBounds.topLeft - areaBounds.topLeft + Offset((move.col + .5f) * cell, (move.row + .46f) * cell)
                drawProvaPowerFlight(powerBounds.center - areaBounds.topLeft, target, cell, freeze, shotProgress.value, kit)
            }
        }
    }
}

@Composable
private fun SwampBoardView(
    snapshot: PuzzleSnapshot,
    power: SwampPower,
    hinted: PuzzleMove?,
    reducedMotion: Boolean,
    modifier: Modifier,
    volteriaLook: Boolean = false,
    onBoardBounds: (Rect) -> Unit,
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
        val density = LocalDensity.current.density
        val kit = remember(density) { Prova25DRenderKit(density, useMaterial = true) }
        val cell: Dp = minOf(maxWidth / snapshot.cols.coerceAtLeast(1), maxHeight / snapshot.rows.coerceAtLeast(1))
        Box(Modifier.size(cell * snapshot.cols, cell * snapshot.rows)
            .background(if (volteriaLook) VolteriaPalette.Indigo else Color(0xFF2A2725))
            .onGloballyPositioned { onBoardBounds(it.battleLayoutRect()) }
            .testTag("swamp-board")
            .semantics { contentDescription = "${snapshot.terms.boardNamePt} de ${snapshot.cols} por ${snapshot.rows} casas" }) {
            Canvas(Modifier.matchParentSize()) { drawProvaFrame(volteriaLook, kit) }
            Column {
                for (r in 0 until snapshot.rows) Row {
                    for (c in 0 until snapshot.cols) {
                        val view = snapshot.cells[r * snapshot.cols + c]
                        val isHinted = hinted != null && hinted.kind != PuzzleMoveKind.ROTATE && hinted.row == r && hinted.col == c
                        val joins = swampTileJoins(snapshot, view)
                        key(r, c) {
                            SwampTile(view, power, isHinted, reducedMotion, cell, { clock.value }, kit, snapshot.terms,
                                volteriaLook, joins) { onTap(view) }
                        }
                    }
                }
            }
            Canvas(Modifier.matchParentSize()) {
                val px = size.width / snapshot.cols.coerceAtLeast(1)
                drawSwampMeltLinks25D(snapshot, power == SwampPower.EMBER, px, clock.value, volteriaLook, kit)
                if (relicTrail.size > 1) drawSwampTrail25D(relicTrail, px, relicGlow, trailProgress.value, clock.value, reducedMotion, kit)
                if (exitTrail.size > 1) drawSwampTrail25D(exitTrail, px, pathGlow, trailProgress.value, clock.value, reducedMotion, kit)
            }
        }
    }
}

internal fun swampTileJoins(snapshot: PuzzleSnapshot, cell: SwampCellView): Int {
    if (cell.type != SwampCell.WATER && cell.type != SwampCell.STONE) return 0
    fun connects(row: Int, col: Int): Boolean = row in 0 until snapshot.rows && col in 0 until snapshot.cols &&
        snapshot.cells[row * snapshot.cols + col].type == cell.type
    return (if (connects(cell.row, cell.col + 1)) 1 else 0) or
        (if (connects(cell.row + 1, cell.col)) 2 else 0) or
        (if (connects(cell.row, cell.col - 1)) 4 else 0) or
        (if (connects(cell.row - 1, cell.col)) 8 else 0)
}

@Composable
private fun SwampTile(
    view: SwampCellView,
    power: SwampPower,
    hinted: Boolean,
    reducedMotion: Boolean,
    tileSize: Dp,
    clock: () -> Float,
    kit: Prova25DRenderKit,
    terms: PuzzleTerms = PuzzleTerms.PRESENTE,
    volteriaLook: Boolean = false,
    joins: Int = 0,
    onTap: () -> Unit
) {
    var previous by remember { mutableStateOf(view.type) }
    var fx by remember { mutableStateOf<SwampTileFxKind?>(null) }
    val fxProgress = remember { Animatable(1f) }
    LaunchedEffect(view.type) {
        if (view.type != previous) {
            fx = when {
                previous == SwampCell.ICE && view.type == SwampCell.WATER -> SwampTileFxKind.MELT
                else -> null
            }
            previous = view.type
            if (reducedMotion || fx == null) fxProgress.snapTo(1f)
            else { fxProgress.snapTo(0f); fxProgress.animateTo(1f, tween(560, easing = FastOutSlowInEasing)) }
        }
    }
    val actionable = view.canBurn || view.canFreeze
    val seed = (view.row * 31 + view.col * 17) % 97 / 97f
    val pathGlow = provaPathGlow(volteriaLook)
    Box(Modifier.size(tileSize)
        .semantics { contentDescription = swampCellDescriptionPt(view, power, terms); if (actionable) stateDescription = "Pode agir aqui" }
        .then(if (actionable) Modifier.clickable(role = Role.Button, onClick = onTap) else Modifier)
        .testTag("swamp-cell:${view.row}:${view.col}")) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock()
            drawSwampTile25D(view, t, seed, pathGlow, volteriaLook, kit, joins)
            if (actionable) {
                val tint = if (view.canBurn) RhenEmber else IlsaFrost
                val w = size.width
                val h = size.height
                for (row in 0..1) for (col in 0..1) {
                    val point = Offset(w * (.075f + col * .85f), h * (.09f + row * .73f))
                    val dx = (1 - col * 2) * w * .16f
                    val dy = (1 - row * 2) * h * .15f
                    drawLine(tint, point, point + Offset(dx, 0f), w * .032f, alpha = .82f, blendMode = BlendMode.Screen)
                    drawLine(tint, point, point + Offset(0f, dy), w * .032f, alpha = .78f, blendMode = BlendMode.Screen)
                }
            }
            if (hinted) drawRoundRect(pathGlow.copy(alpha = .55f + .4f * abs(sin(t * 2 * PI.toFloat()))),
                Offset(size.width * .03f, size.height * .03f), Size(size.width * .94f, size.height * .82f),
                CornerRadius(size.width * .14f), style = kit.stroke((size.width * .07f).coerceAtLeast(2f)), blendMode = BlendMode.Plus)
            val p = fxProgress.value
            val currentFx = fx
            if (p < 1f && currentFx != null) drawSwampTileFx25D(currentFx, p, seed, kit)
        }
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
    modifier: Modifier,
    onClick: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density) }
    val plate = remember(world.background, selected, color) {
        Brush.linearGradient(listOf(lerp(world.background, color, if (selected) .36f else .13f), world.background))
    }
    val minHeight = if (LocalDensity.current.fontScale >= 1.25f) 68.dp else 56.dp
    Row(modifier.heightIn(min = minHeight)
        .background(plate, GameShapes.Button)
        .border(if (selected) 2.dp else 1.dp, if (selected) color else world.outline, GameShapes.Button)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = "$title, $charges de $max cargas" }
        .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(world.assets.heroPainter(hero, avatar = true), null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(40.dp).clip(CircleShape).border(2.dp, color, CircleShape))
        Column(Modifier.weight(1f)) {
            WordSafeText(title, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                lineHeight = 13.sp, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until max) Canvas(Modifier.size(12.dp)) {
                    val full = i < charges
                    val tint = if (full) color else world.muted.copy(alpha = .35f)
                    drawProvaGem(kit, center, size.minDimension * .38f, tint, if (full) .98f else .56f)
                }
                Text("$charges/$max", color = world.text, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ProvaToolButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    minHeight: Dp = 48.dp,
    onClick: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val fontSize = if (LocalDensity.current.fontScale >= 1.25f) 11.sp else 13.sp
    val metal = remember(world.outline, world.background, enabled) {
        Brush.verticalGradient(listOf(lerp(world.background, world.outline, if (enabled) .30f else .12f), world.background))
    }
    Box(modifier.heightIn(min = minHeight)
        .background(metal, GameShapes.Button)
        .border(1.dp, if (enabled) world.accent.copy(alpha = .45f) else world.outline.copy(alpha = .35f), GameShapes.Button)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        WordSafeText(label, color = if (enabled) world.text else world.muted, fontSize = fontSize, lineHeight = 15.sp,
            maxLines = maxLines, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FinishRow(snapshot: PuzzleSnapshot, onFinish: (Boolean) -> Unit, onPlaySoundCue: (PlaybackSoundCue) -> Unit, onAskGiveUp: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!snapshot.mustGiveUp) ProvaToolButton(snapshot.giveUpLabelPt, true, Modifier.weight(1f).testTag("prova-give-up"), maxLines = 2) { onAskGiveUp() }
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
private fun GiveUpDialog(snapshot: PuzzleSnapshot, reducedMotion: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = world.surface.copy(alpha = 1f),
        title = {
            GameDialogMotion(reducedMotion)
            ExcludeDialogFromScrollCapture()
            Text(snapshot.giveUpLabelPt, color = world.accent, fontFamily = GameDisplayFont)
        },
        text = { Text(snapshot.giveUpConsequencePt, color = world.text, modifier = Modifier.testTag("prova-give-up-consequence")) },
        confirmButton = { TextButton(onClick = onConfirm, modifier = Modifier.testTag("prova-give-up-confirm")) { Text("Desistir da prova") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Continuar tentando") } }
    )
}

@Composable
private fun ProvaHint(hint: PuzzleHint?, reduced: Boolean, modifier: Modifier, onDismiss: () -> Unit) {
    val lastHint = remember { mutableStateOf<PuzzleHint?>(null) }
    if (hint != null) SideEffect { lastHint.value = hint }
    if (reduced) {
        hint?.let { HintBubble(it, modifier, onDismiss) }
    } else AnimatedVisibility(hint != null, modifier, enter = fadeIn(tween(140)), exit = fadeOut(tween(110))) {
        (hint ?: lastHint.value)?.let { HintBubble(it, onDismiss = onDismiss) }
    }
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
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density) }
    Canvas(modifier) {
        val d = drift.value
        for (i in 0 until 4) {
            val x = size.width * (((i * .31f) + d * (.25f + i * .07f)) % 1.2f - .1f)
            val y = size.height * (.2f + i * .19f)
            val r = size.width * (.45f + i * .06f)
            drawUnitRadial(kit.ambientMist, Offset(x, y), r, r * .63f, .85f)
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
    volteriaLook: Boolean = false,
    spacious: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    val sfx = LocalEnemySfx.current
    val rowMinHeight = if (spacious) 52.dp else 48.dp
    var hint by remember(snapshot.turnsUsed) { mutableStateOf<PuzzleHint?>(null) }
    var confirmGiveUp by remember { mutableStateOf(false) }
    var lastTurns by remember { mutableIntStateOf(snapshot.turnsUsed) }
    LaunchedEffect(snapshot.turnsUsed) {
        if (snapshot.turnsUsed > lastTurns) sfx("sfx_stone_slam")
        lastTurns = snapshot.turnsUsed
    }
    val canTurn = !snapshot.sealsAligned && snapshot.turnsLeft > 0 && snapshot.outcome == null
    Box(Modifier.fillMaxWidth().weight(1f)) {
        SealRings(snapshot, reducedMotion, canTurn, Modifier.fillMaxSize(), volteriaLook) { ring, dir ->
            onMove(PuzzleMove.rotate(ring, dir))
        }
        ProvaHint(hint, reducedMotion, Modifier.align(Alignment.TopCenter)) { hint = null }
    }
    CreakCounter(snapshot, volteriaLook, reducedMotion)
    for (ring in 0 until 3) {
        val offset = snapshot.ringOffsets.getOrElse(ring) { 0 }
        val hinted = hint?.move?.takeIf { it.kind == PuzzleMoveKind.ROTATE && it.ring == ring }
        RingControlRow(ring, snapshot.ringNamesPt.getOrElse(ring) { RingShortNames[ring] }, offset, canTurn, hinted?.direction, snapshot.terms.sealPt,
            provaPathGlow(volteriaLook), spacious = spacious) { dir ->
            onMove(PuzzleMove.rotate(ring, dir))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        ProvaToolButton("Pedir dica", snapshot.outcome == null, Modifier.weight(.8f).testTag("prova-hint"), minHeight = rowMinHeight) { onPlaySoundCue(PlaybackSoundCue.SELECT); hint = onHint() }
        if (!snapshot.mustGiveUp && !snapshot.sealsAligned) ProvaToolButton("Desistir", true, Modifier.weight(.7f).testTag("prova-give-up"), minHeight = rowMinHeight) { confirmGiveUp = true }
        GameButton(
            onClick = { onPlaySoundCue(PlaybackSoundCue.CONFIRM); onFinish(snapshot.mustGiveUp) },
            enabled = snapshot.canFinish || snapshot.mustGiveUp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            modifier = Modifier.weight(1.3f).heightIn(min = rowMinHeight).testTag("prova-finish")
        ) {
            WordSafeText(if (snapshot.mustGiveUp) snapshot.giveUpLabelPt else snapshot.finishLabelPt,
                fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 15.sp, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
    if (confirmGiveUp) GiveUpDialog(snapshot, reducedMotion, onDismiss = { confirmGiveUp = false }) { confirmGiveUp = false; onFinish(true) }
}

@Composable
private fun RingControlRow(
    ring: Int,
    namePt: String,
    offset: Int,
    enabled: Boolean,
    hintedDirection: Int?,
    seal: String = PuzzleTerms.PRESENTE.sealPt,
    topGlow: Color = PathGlow,
    spacious: Boolean = false,
    onRotate: (Int) -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val color = RingColors[ring]
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density) }
    val rowMinHeight = if (spacious) 52.dp else 48.dp
    val rowBg = remember(world.background, color) {
        Brush.horizontalGradient(listOf(lerp(world.background, color, .14f), world.background.copy(alpha = .88f), lerp(world.background, color, .14f)))
    }
    Row(Modifier.fillMaxWidth().heightIn(min = rowMinHeight).background(rowBg, GameShapes.Button)
        .border(1.2.dp, color.copy(alpha = .65f), GameShapes.Button).testTag("seal-ring-row:$ring"),
        verticalAlignment = Alignment.CenterVertically) {
        RotateButton(-1, "Girar o $namePt no sentido anti-horário", enabled, hintedDirection == -1, color, "seal-rotate:$ring:-1", spacious) { onRotate(-1) }
        Row(Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "${namePt.replaceFirstChar { it.uppercase() }}: ${sealPositionPt(offset, seal)}" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(22.dp)) { drawSealRune(kit, ring * 2, center, size.minDimension * .45f, color) }
            Spacer(Modifier.width(6.dp))
            Column {
                Text("Anel ${if (ring == 1) "do" else "de"} ${RingShortNames[ring]}", color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                val steps = Math.floorMod(offset, 6)
                val tint = if (steps == 0) topGlow else world.muted
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Canvas(Modifier.size(13.dp)) { drawProvaTurnArrow(if (steps == 0) 0 else if (steps <= 3) 1 else -1, tint, kit) }
                    Text(compactSealOffsetPt(offset), color = tint, fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        RotateButton(1, "Girar o $namePt no sentido horário", enabled, hintedDirection == 1, color, "seal-rotate:$ring:1", spacious) { onRotate(1) }
    }
}

@Composable
private fun RotateButton(
    direction: Int,
    description: String,
    enabled: Boolean,
    hinted: Boolean,
    color: Color,
    tag: String,
    spacious: Boolean = false,
    onClick: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density) }
    val rowMinHeight = if (spacious) 52.dp else 48.dp
    Box(Modifier.size(if (spacious) 54.dp else 52.dp, rowMinHeight).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { contentDescription = description }.testTag(tag), contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).background(if (hinted) PathGlow.copy(alpha = .35f) else lerp(world.background, color, if (enabled) .18f else .06f), CircleShape)
            .border(if (hinted) 2.dp else 1.2.dp, if (hinted) PathGlow else color.copy(alpha = if (enabled) .85f else .30f), CircleShape),
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(29.dp)) { drawProvaTurnArrow(direction, if (enabled) color else color.copy(alpha = .35f), kit) }
        }
    }
}

/** "Rangidos": cracks spreading across a stone as the turns run out. */
@Composable
private fun CreakCounter(snapshot: PuzzleSnapshot, volteriaLook: Boolean, reduced: Boolean) {
    val world = LocalWorldVisualTheme.current
    val f = sealsCrackFraction(snapshot)
    val danger = snapshot.turnsLeft <= 1
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density) }
    val pulse = if (!danger || reduced || snapshot.sealsAligned) remember { mutableFloatStateOf(0f) }
        else rememberInfiniteTransition(label = "integridade").animateFloat(.22f, .75f,
            infiniteRepeatable(tween(670), RepeatMode.Reverse), label = "luz-da-fissura")
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp).testTag("seals-creaks")
        .semantics(mergeDescendants = true) { contentDescription = "${snapshot.terms.turnNoisesPt}: ${snapshot.turnsUsed} de ${snapshot.turnLimit}. Restam ${snapshot.turnsLeft} giros." },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(54.dp, 31.dp)) {
            val tint = (if (volteriaLook) VolteriaPalette.Magenta else RhenEmber).copy(alpha = (.28f + pulse.value).coerceAtMost(1f))
            drawIntegrityPlate(snapshot.turnsUsed, f, tint, volteriaLook, kit)
        }
        Text("${snapshot.terms.turnNoisesPt} ${snapshot.turnsUsed} de ${snapshot.turnLimit}",
            color = if (danger && !snapshot.sealsAligned) Color(0xFFFF9C86) else world.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        if (snapshot.mustGiveUp) Text(snapshot.terms.sealsAwakenedPt, color = Color(0xFFFF9C86), fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("seals-awakened"))
    }
}

/** The three carved rings in 2.5D astrolabe depth: Brasa outside, Elo in the middle, Gelo inside; direct tap rotates any ring. */
@Composable
private fun SealRings(
    snapshot: PuzzleSnapshot,
    reducedMotion: Boolean,
    canTurn: Boolean,
    modifier: Modifier,
    volteriaLook: Boolean = false,
    onRotateRing: (Int, Int) -> Unit = { _, _ -> }
) {
    val offsets = snapshot.ringOffsets.ifEmpty { listOf(0, 0, 0) }
    val angles = remember { offsets.map { Animatable(it * 60f) } }
    val lastOffsets = remember { mutableStateListOf(*offsets.toTypedArray()) }
    LaunchedEffect(offsets, reducedMotion) {
        offsets.forEachIndexed { i, o ->
            val delta = ringStepDelta(lastOffsets[i], o)
            lastOffsets[i] = o
            if (delta != 0) {
                val target = angles[i].targetValue + delta * 60f
                if (reducedMotion) angles[i].snapTo(target)
                else launch { angles[i].animateTo(target, tween(380, easing = Easing { vfxEaseOutBack(it, .82f) })) }
            }
        }
    }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(snapshot.sealsAligned) {
        if (snapshot.sealsAligned) { if (reducedMotion) burst.snapTo(1f) else { burst.snapTo(0f); burst.animateTo(1f, tween(1100)) } } else burst.snapTo(0f)
    }
    val description = "${snapshot.terms.ringsBoardNamePt}: " + (0 until 3).joinToString("; ") { "${RingShortNames[it]}, ${sealPositionPt(offsets[it], snapshot.terms.sealPt)}" }
    val topGlow = provaPathGlow(volteriaLook)
    val density = LocalDensity.current.density
    val kit = remember(density) { Prova25DRenderKit(density, useMaterial = true) }
    val angleValues = remember { FloatArray(3) }
    val dangerLight = if (!reducedMotion && snapshot.turnsLeft <= 1 && !snapshot.sealsAligned) {
        rememberInfiniteTransition(label = "monument-integrity").animateFloat(.16f, .82f,
            infiniteRepeatable(tween(680), RepeatMode.Reverse), label = "monument-cracks")
    } else null
    var touched by remember { mutableIntStateOf(-1) }
    val gears = remember { Animatable(0f) }
    val latestRotate by rememberUpdatedState(onRotateRing)
    LaunchedEffect(snapshot.turnsUsed, reducedMotion) {
        if (snapshot.turnsUsed > 0 && !reducedMotion) {
            gears.snapTo(1f)
            gears.animateTo(0f, tween(430))
        } else gears.snapTo(0f)
    }
    Canvas(modifier.testTag("seals-rings")
        .semantics { contentDescription = description }
        .pointerInput(canTurn) {
            if (!canTurn) return@pointerInput
            detectTapGestures { tap ->
                sealRingHitTest(tap, size.toSize())?.let { (ring, dir) ->
                    touched = ring
                    latestRotate(ring, dir)
                }
            }
        }) {
        for (i in 0 until 3) angleValues[i] = angles[i].value
        drawSealAstrolabe25D(
            ringAnglesDeg = angleValues,
            ringOffsets = offsets,
            ringColors = RingColors,
            crackFraction = sealsCrackFraction(snapshot),
            turnsUsed = snapshot.turnsUsed,
            danger = snapshot.turnsLeft <= 1,
            aligned = snapshot.sealsAligned,
            burst = burst.value,
            gearPulse = gears.value,
            dangerLight = dangerLight?.value ?: 0f,
            touchedRing = touched,
            volteriaLook = volteriaLook,
            topGlow = topGlow,
            reducedMotion = reducedMotion,
            kit = kit
        )
    }
}

/** The glow of the lit path and of a mark on top: the Luz do Elo in Solvarra, cyan in Voltéria (the Luz do Elo stays the heroes'). */
internal fun provaPathGlow(volteriaLook: Boolean): Color = if (volteriaLook) VolteriaPalette.Cyan else PathGlow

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
