package br.com.ressonancia.core.puzzle

import br.com.ressonancia.core.content.PuzzleCatalogue
import br.com.ressonancia.core.content.ProvaSkin
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.model.PuzzleMove
import br.com.ressonancia.core.model.PuzzleOutcome
import br.com.ressonancia.core.model.PuzzleState

/** One cell of the swamp as the UI draws it. */
data class SwampCellView(
    val row: Int,
    val col: Int,
    val type: SwampCell,
    val isStart: Boolean,
    val isExit: Boolean,
    val isRelic: Boolean,
    /** Connected to the start right now (the lit path). */
    val reachable: Boolean,
    val canFreeze: Boolean,
    val canBurn: Boolean,
    /** Ice cells a burn here would melt (empty unless [canBurn]). */
    val meltsIfBurned: List<GridPos> = emptyList()
)

/**
 * Read-only view of the Prova in progress (JourneyDirector.currentPuzzle). Never stored: rebuilt from the saved [PuzzleState]. Pântano
 * fields are empty/0 in the Selos and vice versa.
 */
data class PuzzleSnapshot(
    val kind: PuzzleKind,
    val layoutId: String,
    val actIndex: Int,
    val titlePt: String,
    val rulesPt: String,
    val moves: List<PuzzleMove>,
    val canUndo: Boolean,
    val canReset: Boolean,
    /** Finishing successfully is possible now ("Atravessar" in the swamp, "Abrir o portão" with the seals aligned). */
    val canFinish: Boolean,
    val finishLabelPt: String,
    /** What a successful finish now would give ([PuzzleOutcome.CROSSED] / CROSSED_WITH_RELIC / SEALS_ALIGNED), null if not possible. */
    val finishOutcome: PuzzleOutcome?,
    val giveUpLabelPt: String,
    val giveUpConsequencePt: String,
    /** True when the seals ran out of turns: the only way on is [giveUpLabelPt] (the Sentinela wakes up). */
    val mustGiveUp: Boolean,
    /** Set once the Prova is finished. */
    val outcome: PuzzleOutcome?,
    // ---- Pântano
    val rows: Int = 0,
    val cols: Int = 0,
    val cells: List<SwampCellView> = emptyList(),
    val iceCharges: Int = 0,
    val iceChargesMax: Int = 0,
    val emberCharges: Int = 0,
    val emberChargesMax: Int = 0,
    val pathExists: Boolean = false,
    /** The relic is connected to the start now (it is collected if the group crosses now). */
    val relicReachable: Boolean = false,
    /** Relic + exit can still both be reached with the charges left. */
    val relicStillPossible: Boolean = false,
    val exitStillPossible: Boolean = false,
    // ---- Selos
    /** Offset of each ring's seal (outer/Brasa, middle/Elo, inner/Gelo): 0 = on top, k = k steps clockwise (60° each). */
    val ringOffsets: List<Int> = emptyList(),
    val ringNamesPt: List<String> = emptyList(),
    val turnsUsed: Int = 0,
    val turnLimit: Int = 0,
    val turnsLeft: Int = 0,
    val optimalTurns: Int = 0,
    val sealsAligned: Boolean = false,
    // ---- partner hint
    val hint: PuzzleHint? = null,
    /** The words of the board in this Prova's skin (B4.6); the Presente's without one. */
    val terms: PuzzleTerms = PuzzleTerms.PRESENTE
) {
    companion object {
        /**
         * [withHint] false skips the solver (the duo may turn hints off); [hintSpeaker] as in [PuzzleHints.bestMove]. [skin] (B4.6): the
         * names and texts of the same rules in another era (Prova do Circuito, Prova das Antenas); null = the Presente's.
         */
        fun of(state: PuzzleState, hintSpeaker: HeroId?, withHint: Boolean = true, skin: ProvaSkin? = null): PuzzleSnapshot {
            val terms = skin?.terms ?: PuzzleTerms.PRESENTE
            val hint = if (withHint) PuzzleHints.bestMove(state, hintSpeaker, terms) else null
            val finish = PuzzleRules.outcomeFor(state, giveUp = false)?.takeIf { it.success && state.outcome == null }
            return when (state.kind) {
                PuzzleKind.PANTANO -> {
                    val b = PuzzleRules.swampBoard(state)
                    val reach = b.reachableFromStart()
                    val cells = (0 until b.rows).flatMap { r ->
                        (0 until b.cols).map { c ->
                            val p = GridPos(r, c)
                            val canBurn = state.outcome == null && b.isLegal(PuzzleMove.burn(r, c))
                            SwampCellView(
                                row = r, col = c, type = b.cell(p),
                                isStart = p == b.start, isExit = p == b.exit, isRelic = p == b.relic,
                                reachable = p in reach,
                                canFreeze = state.outcome == null && b.isLegal(PuzzleMove.freeze(r, c)),
                                canBurn = canBurn,
                                meltsIfBurned = if (canBurn) b.meltedBy(p) else emptyList()
                            )
                        }
                    }
                    PuzzleSnapshot(
                        kind = state.kind, layoutId = state.layoutId, actIndex = state.actIndex,
                        titlePt = skin?.titlePt ?: "Travessia do Pântano",
                        rulesPt = skin?.let { it.fill(it.rulesPt, ice = b.iceMax, ember = b.emberMax) }
                            ?: ("Ilsa congela a Água (Gelo, ${b.iceMax} cargas); Rhen queima o Espinheiro (Brasa, ${b.emberMax} cargas). " +
                                "Queimar um Espinheiro derrete o Gelo vizinho de volta a Água: queime primeiro, congele depois. " +
                                "A Lama funda nunca passa. Ligue a Partida à Saída; a Relíquia vem junto se estiver ligada à Partida."),
                        moves = state.moves,
                        canUndo = PuzzleRules.canUndo(state),
                        canReset = PuzzleRules.canReset(state),
                        canFinish = finish != null,
                        finishLabelPt = if (finish == PuzzleOutcome.CROSSED_WITH_RELIC) skin?.finishWithRelicLabelPt ?: "Atravessar com a relíquia"
                            else skin?.finishLabelPt ?: "Atravessar",
                        finishOutcome = finish,
                        giveUpLabelPt = skin?.giveUpLabelPt ?: "Atravessar no fôlego",
                        giveUpConsequencePt = skin?.let { it.fill(it.giveUpConsequencePt) }
                            ?: "Desistir da prova: cada herói perde ${PuzzleCatalogue.SWAMP_GIVE_UP_HP_LOSS_PCT}% da Vida máx. (nunca abaixo de 1).",
                        mustGiveUp = false,
                        outcome = state.outcome,
                        rows = b.rows, cols = b.cols, cells = cells,
                        iceCharges = b.iceLeft, iceChargesMax = b.iceMax, emberCharges = b.emberLeft, emberChargesMax = b.emberMax,
                        pathExists = b.pathExists,
                        relicReachable = b.relicConnected,
                        relicStillPossible = SwampSolver.minMoves(b, SwampSolver.Goal.RELIC_AND_EXIT) != null,
                        exitStillPossible = SwampSolver.minMoves(b, SwampSolver.Goal.EXIT) != null,
                        hint = hint,
                        terms = terms
                    )
                }
                PuzzleKind.SELOS -> {
                    val b = PuzzleRules.sealsBoard(state)
                    PuzzleSnapshot(
                        kind = state.kind, layoutId = state.layoutId, actIndex = state.actIndex,
                        titlePt = skin?.titlePt ?: "Selos da Sentinela",
                        rulesPt = skin?.let { it.fill(it.rulesPt, turns = b.turnLimit) }
                            ?: ("Três anéis de pedra (Brasa, Elo, Gelo). Girar um anel um passo gira o(s) vizinho(s) um passo no sentido contrário. " +
                                "Ponha os três selos no topo em até ${b.turnLimit} giros. Não há como desfazer: cada giro é um rangido que pode acordar a Sentinela."),
                        moves = state.moves,
                        canUndo = false,
                        canReset = false,
                        canFinish = finish != null,
                        finishLabelPt = skin?.finishLabelPt ?: "Abrir o portão",
                        finishOutcome = finish,
                        giveUpLabelPt = if (b.turnsLeft == 0 && !b.aligned) skin?.forcedGiveUpLabelPt ?: "Enfrentar a Sentinela"
                            else skin?.giveUpLabelPt ?: "Desistir dos selos",
                        giveUpConsequencePt = skin?.let { it.fill(it.giveUpConsequencePt, turns = b.turnLimit) }
                            ?: "A Sentinela Ancestral desperta: luta contra a elite (Sentinela Ancestral + Eco-Lobo), sem carta emprestada.",
                        mustGiveUp = state.outcome == null && !b.aligned && b.turnsLeft == 0,
                        outcome = state.outcome,
                        ringOffsets = b.offsets,
                        ringNamesPt = PuzzleHints.ringNamesPt,
                        turnsUsed = b.turnsUsed, turnLimit = b.turnLimit, turnsLeft = b.turnsLeft, optimalTurns = b.optimalTurns,
                        sealsAligned = b.aligned,
                        hint = hint,
                        terms = terms
                    )
                }
            }
        }
    }
}
