package br.com.ressonancia.core.puzzle

import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.model.PuzzleMove
import br.com.ressonancia.core.model.PuzzleMoveKind
import br.com.ressonancia.core.model.PuzzleState

enum class PuzzleHintAction {
    /** Play [PuzzleHint.move]. */
    MOVE,
    /** Finish successfully now ("Atravessar" / the seals are aligned). */
    FINISH,
    /** Undo the last step (the exit is no longer reachable from here). */
    UNDO,
    /** Nothing helps: give up (the old consequence). */
    GIVE_UP
}

/** What the partner hero suggests, in one sentence. [score] is the utility of the chosen move (0..1), for tests and debugging. */
data class PuzzleHint(
    val action: PuzzleHintAction,
    val move: PuzzleMove?,
    val speaker: HeroId,
    val sentencePt: String,
    val score: Double
)

/**
 * Partner hint (utility AI, provas-e-bencaos-0.5 section 2): every legal move is scored with normalized 0..1 considerations and the
 * argmax wins, ties broken by the fixed legal-move order. Pântano: keeps relic + exit solvable (weight [W_RELIC]), keeps the exit
 * solvable ([W_EXIT]), uses fewer charges to the best goal still open ([W_ECONOMY]). Selos: still solvable within the turns left
 * ([W_SEALS_SOLVABLE]) and progress toward the goal ([W_SEALS_PROGRESS]). Deterministic: same state, same hint.
 */
object PuzzleHints {
    const val W_RELIC = 0.5
    const val W_EXIT = 0.35
    const val W_ECONOMY = 0.15
    const val W_SEALS_SOLVABLE = 0.6
    const val W_SEALS_PROGRESS = 0.4

    fun cellPt(row: Int, col: Int) = "linha ${row + 1}, coluna ${col + 1}"

    val ringNamesPt = listOf("anel de Brasa (externo)", "anel do Elo (do meio)", "anel de Gelo (interno)")

    fun directionPt(direction: Int) = if (direction > 0) "no sentido horário" else "no sentido anti-horário"

    /** Considerations of one swamp move, each 0..1. */
    data class SwampConsiderations(val keepsRelic: Double, val keepsExit: Double, val economy: Double) {
        val score: Double get() = W_RELIC * keepsRelic + W_EXIT * keepsExit + W_ECONOMY * economy
    }

    fun swampConsiderations(after: SwampBoard): SwampConsiderations {
        val relic = SwampSolver.minMoves(after, SwampSolver.Goal.RELIC_AND_EXIT)
        val exit = SwampSolver.minMoves(after, SwampSolver.Goal.EXIT)
        val remaining = relic ?: exit
        val total = (after.iceMax + after.emberMax).coerceAtLeast(1)
        return SwampConsiderations(
            keepsRelic = if (relic != null) 1.0 else 0.0,
            keepsExit = if (exit != null) 1.0 else 0.0,
            economy = if (remaining == null) 0.0 else 1.0 - remaining.toDouble() / total
        )
    }

    /** The hero whose power a move uses (Ilsa freezes, Rhen burns; the Brasa ring is Rhen's, the Elo and Gelo rings Ilsa's). */
    fun actorOf(move: PuzzleMove): HeroId = when (move.kind) {
        PuzzleMoveKind.BURN -> HeroId.RHEN
        PuzzleMoveKind.FREEZE -> HeroId.ILSA
        PuzzleMoveKind.ROTATE -> if (move.ring == 0) HeroId.RHEN else HeroId.ILSA
    }

    /**
     * The best next step and the sentence [speaker] says about it. [speaker] null = the hero whose power the move uses speaks in the
     * first person (local duo); in solo the app passes the bot's hero (the human's partner). [terms] are the words of the Prova's skin
     * (B4.6: the Circuito speaks of contacts and wires, the Antenas of rings and antennas); the default is the Presente's, word for word.
     */
    fun bestMove(state: PuzzleState, speaker: HeroId?, terms: PuzzleTerms = PuzzleTerms.PRESENTE): PuzzleHint? {
        if (state.outcome != null) return null
        return when (state.kind) {
            PuzzleKind.PANTANO -> swampHint(state, speaker, terms)
            PuzzleKind.SELOS -> sealsHint(state, speaker, terms)
        }
    }

    private fun swampHint(state: PuzzleState, wanted: HeroId?, terms: PuzzleTerms): PuzzleHint {
        val board = PuzzleRules.swampBoard(state)
        val speaker = wanted ?: HeroId.ILSA
        val relicOpen = SwampSolver.minMoves(board, SwampSolver.Goal.RELIC_AND_EXIT) != null
        if (board.pathExists && (board.relicConnected || !relicOpen)) {
            val text = if (board.relicConnected) "O caminho está aberto e a relíquia vem junto. Vamos atravessar!"
            else "O caminho está aberto. A relíquia ficou fora de alcance, mas dá para atravessar."
            return PuzzleHint(PuzzleHintAction.FINISH, null, speaker, text, 1.0)
        }
        var best: Pair<PuzzleMove, SwampConsiderations>? = null
        for (m in board.legalMoves()) {
            val c = swampConsiderations(board.apply(m)!!)
            if (best == null || c.score > best.second.score + 1e-9) best = m to c
        }
        if (best == null || best.second.keepsExit == 0.0) {
            return if (PuzzleRules.canUndo(state))
                PuzzleHint(PuzzleHintAction.UNDO, null, speaker, "Assim não passamos. Melhor desfazer o último passo (ou recomeçar).", 0.0)
            else PuzzleHint(PuzzleHintAction.GIVE_UP, null, speaker, "Não vejo saída por aqui. Se for preciso, atravessamos no fôlego.", 0.0)
        }
        val (move, c) = best
        val voice = wanted ?: actorOf(move)
        return PuzzleHint(PuzzleHintAction.MOVE, move, voice, swampSentence(board, move, voice, c.keepsRelic > 0.0, terms), c.score)
    }

    private fun swampSentence(board: SwampBoard, move: PuzzleMove, speaker: HeroId, forRelic: Boolean, terms: PuzzleTerms): String {
        val where = cellPt(move.row, move.col)
        val goal = if (forRelic) " Assim chegamos à relíquia e à saída." else ""
        return when (move.kind) {
            PuzzleMoveKind.BURN -> {
                val waterNext = GridPos(move.row, move.col).neighbours().any { board.inside(it) && board.cell(it) == SwampCell.WATER }
                val why = if (waterNext) " ${terms.burnFirstReasonPt}." else "."
                if (speaker == HeroId.RHEN) "Deixa comigo: ${terms.burnFirstPersonPt} ${terms.burnTargetPt} da $where$why$goal"
                else "Rhen, ${terms.burnImperativePt} ${terms.burnTargetPt} da $where$why$goal"
            }
            PuzzleMoveKind.FREEZE ->
                if (speaker == HeroId.ILSA) "Eu ${terms.freezeFirstPersonPt} ${terms.freezeTargetPt} da $where.$goal"
                else "Ilsa, ${terms.freezeImperativePt} ${terms.freezeTargetPt} da $where.$goal"
            PuzzleMoveKind.ROTATE -> ""
        }
    }

    private fun sealsHint(state: PuzzleState, wanted: HeroId?, terms: PuzzleTerms): PuzzleHint {
        val board = PuzzleRules.sealsBoard(state)
        val speaker = wanted ?: HeroId.ILSA
        if (board.aligned) return PuzzleHint(PuzzleHintAction.FINISH, null, speaker, terms.sealsAlignedPt, 1.0)
        if (board.turnsLeft == 0) return PuzzleHint(PuzzleHintAction.GIVE_UP, null, speaker, terms.sealsOutOfTurnsPt, 0.0)
        var best: Pair<PuzzleMove, Double>? = null
        for (m in board.legalMoves()) {
            val dist = SealsSolver.distance(board.apply(m)!!.offsets)
            val solvable = if (dist <= board.turnsLeft - 1) 1.0 else 0.0
            val progress = 1.0 - dist.toDouble() / SealsSolver.maxDistance
            val score = W_SEALS_SOLVABLE * solvable + W_SEALS_PROGRESS * progress
            if (best == null || score > best.second + 1e-9) best = m to score
        }
        val (move, score) = best!!
        val ring = ringNamesPt[move.ring]
        val voice = wanted ?: actorOf(move)
        val text = when (voice) {
            HeroId.RHEN -> "Gire o $ring um passo ${directionPt(move.direction)}. ${terms.sealsCarefulPt}"
            HeroId.ILSA -> "Sinto o encaixe: o $ring, um passo ${directionPt(move.direction)}."
        }
        return PuzzleHint(PuzzleHintAction.MOVE, move, voice, text, score)
    }
}
