package br.com.ressonancia.core.puzzle

import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.model.PuzzleMove
import br.com.ressonancia.core.model.PuzzleOutcome
import br.com.ressonancia.core.model.PuzzleState

/**
 * Rules of the Provas (provas-e-bencaos-0.5 section 2). The saved [PuzzleState] (layout + moves) is the single source of truth;
 * every board is replayed from it. Pure and deterministic: no randomness (the layout was picked from the journey seed when the
 * Prova started). Illegal moves, and any move after the outcome, leave the state unchanged.
 */
object PuzzleRules {
    fun start(kind: PuzzleKind, layoutId: String, actIndex: Int): PuzzleState {
        // Fail fast on an unknown layout.
        when (kind) {
            PuzzleKind.PANTANO -> PuzzleCatalogue.swampLayout(layoutId)
            PuzzleKind.SELOS -> PuzzleCatalogue.sealsLayout(layoutId)
        }
        return PuzzleState(kind = kind, layoutId = layoutId, actIndex = actIndex)
    }

    fun swampBoard(state: PuzzleState): SwampBoard {
        require(state.kind == PuzzleKind.PANTANO) { "Não é a prova do pântano." }
        var board = SwampBoard.from(PuzzleCatalogue.swampLayout(state.layoutId))
        for (m in state.moves) board = board.apply(m) ?: error("Movimento salvo inválido no pântano: $m")
        return board
    }

    fun sealsBoard(state: PuzzleState): SealsBoard {
        require(state.kind == PuzzleKind.SELOS) { "Não é a prova dos selos." }
        var board = SealsBoard.from(PuzzleCatalogue.sealsLayout(state.layoutId))
        for (m in state.moves) board = board.apply(m) ?: error("Giro salvo inválido nos selos: $m")
        return board
    }

    fun isLegal(state: PuzzleState, move: PuzzleMove): Boolean {
        if (state.outcome != null) return false
        return when (state.kind) {
            PuzzleKind.PANTANO -> swampBoard(state).isLegal(move)
            PuzzleKind.SELOS -> sealsBoard(state).isLegal(move)
        }
    }

    fun apply(state: PuzzleState, move: PuzzleMove): PuzzleState =
        if (isLegal(state, move)) state.copy(moves = state.moves + move) else state

    /** Pântano only ("desfazer um passo é livre"); the seals have no undo (each turn is a creak that may wake the Sentinela). */
    fun canUndo(state: PuzzleState): Boolean = state.outcome == null && state.kind == PuzzleKind.PANTANO && state.moves.isNotEmpty()

    fun undo(state: PuzzleState): PuzzleState = if (canUndo(state)) state.copy(moves = state.moves.dropLast(1)) else state

    fun canReset(state: PuzzleState): Boolean = canUndo(state)

    fun reset(state: PuzzleState): PuzzleState = if (canReset(state)) state.copy(moves = emptyList()) else state

    /** True when the Prova can be finished successfully right now (path to the exit / seals aligned). */
    fun isSolved(state: PuzzleState): Boolean = when (state.kind) {
        PuzzleKind.PANTANO -> swampBoard(state).pathExists
        PuzzleKind.SELOS -> sealsBoard(state).aligned
    }

    /**
     * The outcome finishing now would have, or null when the Prova cannot be finished yet without giving up (no path in the swamp;
     * seals unaligned with turns left). Giving up is always possible. Aligned seals always win, even on the last turn.
     */
    fun outcomeFor(state: PuzzleState, giveUp: Boolean): PuzzleOutcome? {
        state.outcome?.let { return it }
        return when (state.kind) {
            PuzzleKind.PANTANO -> {
                val b = swampBoard(state)
                when {
                    giveUp -> PuzzleOutcome.GAVE_UP
                    b.pathExists -> if (b.relicConnected) PuzzleOutcome.CROSSED_WITH_RELIC else PuzzleOutcome.CROSSED
                    else -> null
                }
            }
            PuzzleKind.SELOS -> {
                val b = sealsBoard(state)
                when {
                    b.aligned -> PuzzleOutcome.SEALS_ALIGNED
                    giveUp || b.turnsLeft == 0 -> PuzzleOutcome.SENTINEL_AWAKENED
                    else -> null
                }
            }
        }
    }
}

/** Exhaustive search over the small swamp state space (a few hundred boards). */
object SwampSolver {
    enum class Goal { EXIT, RELIC_AND_EXIT }

    private fun reached(b: SwampBoard, goal: Goal): Boolean = when (goal) {
        Goal.EXIT -> b.pathExists
        Goal.RELIC_AND_EXIT -> b.pathExists && b.relicConnected
    }

    /** Shortest move list from [board] to [goal] (BFS; ties by [SwampBoard.legalMoves] order), or null if unreachable with the charges left. */
    fun solve(board: SwampBoard, goal: Goal): List<PuzzleMove>? {
        if (reached(board, goal)) return emptyList()
        val seen = hashSetOf(key(board))
        val queue = ArrayDeque(listOf(board to emptyList<PuzzleMove>()))
        while (queue.isNotEmpty()) {
            val (b, path) = queue.removeFirst()
            for (m in b.legalMoves()) {
                val n = b.apply(m) ?: continue
                if (!seen.add(key(n))) continue
                val p = path + m
                if (reached(n, goal)) return p
                queue += n to p
            }
        }
        return null
    }

    fun minMoves(board: SwampBoard, goal: Goal): Int? = solve(board, goal)?.size

    /** Every distinct board reachable from [board] (inclusive): for exhaustive tests. */
    fun reachableBoards(board: SwampBoard): List<SwampBoard> {
        val seen = linkedMapOf(key(board) to board)
        val queue = ArrayDeque(listOf(board))
        while (queue.isNotEmpty()) {
            val b = queue.removeFirst()
            for (m in b.legalMoves()) {
                val n = b.apply(m) ?: continue
                if (seen.putIfAbsent(key(n), n) == null) queue += n
            }
        }
        return seen.values.toList()
    }

    private fun key(b: SwampBoard) = Triple(b.cells, b.iceLeft, b.emberLeft)
}

/** BFS distance table of the seals (216 configurations). Moves are reversible, so the distance to "all on top" is symmetric. */
object SealsSolver {
    private const val N = PuzzleCatalogue.RING_POSITIONS

    fun rotate(offsets: List<Int>, ring: Int, direction: Int): List<Int> =
        offsets.mapIndexed { j, o -> Math.floorMod(o + direction * PuzzleCatalogue.SEALS_GEARS[ring][j], N) }

    private fun index(o: List<Int>) = (o[0] * N + o[1]) * N + o[2]

    private val table: IntArray by lazy {
        val dist = IntArray(N * N * N) { -1 }
        val goal = listOf(0, 0, 0)
        dist[index(goal)] = 0
        val queue = ArrayDeque(listOf(goal))
        while (queue.isNotEmpty()) {
            val s = queue.removeFirst()
            for (r in 0 until PuzzleCatalogue.RING_COUNT) for (d in intArrayOf(1, -1)) {
                val n = rotate(s, r, d)
                if (dist[index(n)] < 0) {
                    dist[index(n)] = dist[index(s)] + 1
                    queue += n
                }
            }
        }
        dist
    }

    /** Fewest turns to put every seal on top. Always defined (the gear matrix is unimodular). */
    fun distance(offsets: List<Int>): Int = table[index(offsets.map { Math.floorMod(it, N) })].also { check(it >= 0) { "Selos sem solução: $offsets" } }

    /** Largest distance over all configurations (normalizes the hint's progress). */
    val maxDistance: Int by lazy { table.max() }
}
