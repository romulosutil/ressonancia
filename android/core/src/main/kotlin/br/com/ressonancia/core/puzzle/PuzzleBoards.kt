package br.com.ressonancia.core.puzzle

import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.SealsLayout
import br.com.ressonancia.core.content.SwampLayout
import br.com.ressonancia.core.model.PuzzleMove
import br.com.ressonancia.core.model.PuzzleMoveKind

/** A cell of the swamp grid. Partida, Saída and Relíquia are passable stone cells marked by position on [SwampBoard]. */
enum class SwampCell(val namePt: String) {
    STONE("Pedra"),
    WATER("Água"),
    ICE("Gelo"),
    THORN("Espinheiro"),
    ASH("Cinza"),
    MUD("Lama funda");

    val passable: Boolean get() = this == STONE || this == ICE || this == ASH
}

data class GridPos(val row: Int, val col: Int) {
    fun neighbours(): List<GridPos> = listOf(GridPos(row - 1, col), GridPos(row + 1, col), GridPos(row, col - 1), GridPos(row, col + 1))
}

/**
 * Board of the swamp Prova. Immutable: [apply] returns a new board (or null when the move is illegal). Pure and deterministic;
 * [PuzzleRules] rebuilds it from the layout and the saved moves, so it is never stored.
 */
data class SwampBoard(
    val layoutId: String,
    val rows: Int,
    val cols: Int,
    /** Row-major, [rows] x [cols]. */
    val cells: List<SwampCell>,
    val start: GridPos,
    val exit: GridPos,
    val relic: GridPos,
    val iceLeft: Int,
    val emberLeft: Int,
    val iceMax: Int,
    val emberMax: Int
) {
    fun inside(p: GridPos): Boolean = p.row in 0 until rows && p.col in 0 until cols

    fun cell(p: GridPos): SwampCell = cells[p.row * cols + p.col]

    fun cell(row: Int, col: Int): SwampCell = cell(GridPos(row, col))

    fun isLegal(move: PuzzleMove): Boolean {
        val p = GridPos(move.row, move.col)
        if (!inside(p)) return false
        return when (move.kind) {
            PuzzleMoveKind.FREEZE -> iceLeft > 0 && cell(p) == SwampCell.WATER
            PuzzleMoveKind.BURN -> emberLeft > 0 && cell(p) == SwampCell.THORN
            PuzzleMoveKind.ROTATE -> false
        }
    }

    /** Freezing turns Water into Ice; burning turns a Thorn into Ash and melts every orthogonally adjacent Ice back to Water (vapor). */
    fun apply(move: PuzzleMove): SwampBoard? {
        if (!isLegal(move)) return null
        val p = GridPos(move.row, move.col)
        val next = cells.toMutableList()
        return when (move.kind) {
            PuzzleMoveKind.FREEZE -> {
                next[p.row * cols + p.col] = SwampCell.ICE
                copy(cells = next, iceLeft = iceLeft - 1)
            }
            PuzzleMoveKind.BURN -> {
                next[p.row * cols + p.col] = SwampCell.ASH
                for (n in p.neighbours()) if (inside(n) && next[n.row * cols + n.col] == SwampCell.ICE) next[n.row * cols + n.col] = SwampCell.WATER
                copy(cells = next, emberLeft = emberLeft - 1)
            }
            PuzzleMoveKind.ROTATE -> null
        }
    }

    /** Ice cells a burn at [p] would melt (for hints and the UI warning). */
    fun meltedBy(p: GridPos): List<GridPos> = p.neighbours().filter { inside(it) && cell(it) == SwampCell.ICE }

    /** Every legal move in a fixed order (row-major, freeze before burn): the deterministic tie-break of the solver and hints. */
    fun legalMoves(): List<PuzzleMove> {
        val out = mutableListOf<PuzzleMove>()
        for (r in 0 until rows) for (c in 0 until cols) {
            val m1 = PuzzleMove.freeze(r, c)
            if (isLegal(m1)) out += m1
            val m2 = PuzzleMove.burn(r, c)
            if (isLegal(m2)) out += m2
        }
        return out
    }

    /** Cells orthogonally connected to the start through passable cells. */
    fun reachableFromStart(): Set<GridPos> {
        val seen = linkedSetOf(start)
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val p = queue.removeFirst()
            for (n in p.neighbours()) if (inside(n) && n !in seen && cell(n).passable) {
                seen += n
                queue += n
            }
        }
        return seen
    }

    val pathExists: Boolean get() = exit in reachableFromStart()

    val relicConnected: Boolean get() = relic in reachableFromStart()

    companion object {
        fun from(layout: SwampLayout): SwampBoard {
            var start = GridPos(0, 0)
            var exit = GridPos(0, 0)
            var relic = GridPos(0, 0)
            val cells = mutableListOf<SwampCell>()
            layout.rows.forEachIndexed { r, line ->
                line.forEachIndexed { c, ch ->
                    cells += when (ch) {
                        '~' -> SwampCell.WATER
                        '#' -> SwampCell.THORN
                        'M' -> SwampCell.MUD
                        else -> SwampCell.STONE
                    }
                    when (ch) {
                        'S' -> start = GridPos(r, c)
                        'E' -> exit = GridPos(r, c)
                        'R' -> relic = GridPos(r, c)
                    }
                }
            }
            return SwampBoard(
                layoutId = layout.id,
                rows = PuzzleCatalogue.SWAMP_ROWS,
                cols = PuzzleCatalogue.SWAMP_COLS,
                cells = cells,
                start = start,
                exit = exit,
                relic = relic,
                iceLeft = layout.iceCharges,
                emberLeft = layout.emberCharges,
                iceMax = layout.iceCharges,
                emberMax = layout.emberCharges
            )
        }
    }
}

/**
 * Board of the seals Prova: the offset of each ring's seal (0 = on top, +1 = one step clockwise). Turning ring i by d moves every
 * ring j by d * [PuzzleCatalogue.SEALS_GEARS][i][j] (mod 6). No undo: [turnsUsed] only grows.
 */
data class SealsBoard(
    val layoutId: String,
    val offsets: List<Int>,
    val turnsUsed: Int,
    val turnLimit: Int,
    val optimalTurns: Int
) {
    val aligned: Boolean get() = offsets.all { it == 0 }
    val turnsLeft: Int get() = maxOf(0, turnLimit - turnsUsed)

    fun isLegal(move: PuzzleMove): Boolean =
        move.kind == PuzzleMoveKind.ROTATE && move.ring in 0 until PuzzleCatalogue.RING_COUNT && (move.direction == 1 || move.direction == -1) &&
            !aligned && turnsLeft > 0

    fun apply(move: PuzzleMove): SealsBoard? {
        if (!isLegal(move)) return null
        return copy(offsets = SealsSolver.rotate(offsets, move.ring, move.direction), turnsUsed = turnsUsed + 1)
    }

    fun legalMoves(): List<PuzzleMove> =
        (0 until PuzzleCatalogue.RING_COUNT).flatMap { r -> listOf(PuzzleMove.rotate(r, 1), PuzzleMove.rotate(r, -1)) }.filter { isLegal(it) }

    companion object {
        fun from(layout: SealsLayout): SealsBoard {
            val optimal = SealsSolver.distance(layout.offsets)
            return SealsBoard(layout.id, layout.offsets, 0, optimal + PuzzleCatalogue.SEALS_TURN_SLACK, optimal)
        }
    }
}
