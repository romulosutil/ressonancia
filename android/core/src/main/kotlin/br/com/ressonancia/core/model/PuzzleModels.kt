package br.com.ressonancia.core.model

import kotlinx.serialization.Serializable

/** The two Provas of the first world (provas-e-bencaos-0.5 section 2). */
@Serializable
enum class PuzzleKind(val code: String) {
    /** "Travessia do Pântano" (act 2): freeze water (Ilsa), burn thorns (Rhen); burning melts the orthogonally adjacent ice. */
    PANTANO("pantano"),
    /** "Selos da Sentinela" (act 4): three geared stone rings, every seal on top within a limited number of turns. */
    SELOS("selos")
}

@Serializable
enum class PuzzleMoveKind {
    /** Pântano: Ilsa freezes a Water cell into Ice (1 Gelo charge). */
    FREEZE,
    /** Pântano: Rhen burns a Thorn cell into Ash (1 Brasa charge); the orthogonally adjacent Ice melts back to Water. */
    BURN,
    /** Selos: turn ring [PuzzleMove.ring] one step in [PuzzleMove.direction] (+1 or -1); the geared neighbours turn the other way. */
    ROTATE
}

/**
 * One move of a Prova. Pântano moves use [row]/[col] (0-based, row 0 is the top); Selos moves use [ring] (0 = outer/Brasa,
 * 1 = middle/Elo, 2 = inner/Gelo) and [direction] (+1 or -1). Plain data so a save in the middle of a Prova resumes exactly.
 */
@Serializable
data class PuzzleMove(
    val kind: PuzzleMoveKind,
    val row: Int = 0,
    val col: Int = 0,
    val ring: Int = 0,
    val direction: Int = 0
) {
    companion object {
        fun freeze(row: Int, col: Int) = PuzzleMove(PuzzleMoveKind.FREEZE, row = row, col = col)
        fun burn(row: Int, col: Int) = PuzzleMove(PuzzleMoveKind.BURN, row = row, col = col)
        fun rotate(ring: Int, direction: Int) = PuzzleMove(PuzzleMoveKind.ROTATE, ring = ring, direction = direction)
    }
}

@Serializable
enum class PuzzleOutcome {
    /** Pântano: crossed without the relic. */
    CROSSED,
    /** Pântano: crossed with the relic connected to the start (Luz-fátua). */
    CROSSED_WITH_RELIC,
    /** Pântano: gave up (the 0.3.0 Vida loss). */
    GAVE_UP,
    /** Selos: the three seals on top. */
    SEALS_ALIGNED,
    /** Selos: out of turns (or gave up): the Sentinela Ancestral wakes up. */
    SENTINEL_AWAKENED;

    val success: Boolean get() = this == CROSSED || this == CROSSED_WITH_RELIC || this == SEALS_ALIGNED
}

/**
 * Saved state of the Prova in progress: the authored layout and the moves applied so far. The board is never stored; it is
 * replayed from [layoutId] + [moves] by [br.com.ressonancia.core.puzzle.PuzzleRules], the single source of truth, so undo is exact
 * and resuming a save mid-Prova gives the same board. [outcome] is set once, when the Prova is finished.
 */
@Serializable
data class PuzzleState(
    val kind: PuzzleKind,
    val layoutId: String,
    val actIndex: Int,
    val moves: List<PuzzleMove> = emptyList(),
    val outcome: PuzzleOutcome? = null
)

/** A finished Prova (append-only in [JourneyState.provaResults]). */
@Serializable
data class ProvaResultRecord(
    val actIndex: Int,
    val kind: PuzzleKind,
    val layoutId: String,
    val outcome: PuzzleOutcome,
    val movesUsed: Int
)
