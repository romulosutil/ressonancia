package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.PuzzleKind
import br.com.ressonancia.core.rules.DeterministicRng

/**
 * Authored layout of the swamp Prova. [rows] is the grid top to bottom, one char per cell:
 * `.` Pedra, `~` Água, `#` Espinheiro, `M` Lama funda, `S` Partida, `E` Saída, `R` Relíquia (S/E/R are passable stone).
 */
data class SwampLayout(
    val id: String,
    val rows: List<String>,
    val iceCharges: Int,
    val emberCharges: Int
) {
    init {
        require(rows.size == PuzzleCatalogue.SWAMP_ROWS && rows.all { it.length == PuzzleCatalogue.SWAMP_COLS }) { "Pântano $id deve ser ${PuzzleCatalogue.SWAMP_COLS}x${PuzzleCatalogue.SWAMP_ROWS}." }
        val all = rows.joinToString("")
        require(all.all { it in ".~#MSER" }) { "Pântano $id tem célula desconhecida." }
        require(all.count { it == 'S' } == 1 && all.count { it == 'E' } == 1 && all.count { it == 'R' } == 1) { "Pântano $id precisa de 1 Partida, 1 Saída e 1 Relíquia." }
    }
}

/** Authored start of the seals Prova: offset of each ring's seal (outer, middle, inner), 0 = on top. */
data class SealsLayout(val id: String, val offsets: List<Int>) {
    init {
        require(offsets.size == PuzzleCatalogue.RING_COUNT && offsets.all { it in 0 until PuzzleCatalogue.RING_POSITIONS }) { "Selos $id inválido." }
    }
}

/**
 * Every number and layout of the Provas (provas-e-bencaos-0.5 section 2; marks B: default, not balance-validated). The layouts are
 * authored (3 per Prova) and picked by the journey seed; tests solve each one by exhaustive search.
 */
object PuzzleCatalogue {
    const val SWAMP_COLS = 5
    const val SWAMP_ROWS = 6
    /** Giving up the swamp costs the 0.3.0 Vida loss. */
    val SWAMP_GIVE_UP_HP_LOSS_PCT: Int get() = JourneyBalance.SWAMP_HP_LOSS_PCT

    const val RING_COUNT = 3
    const val RING_POSITIONS = 6
    /** Seals: turns allowed = optimal (BFS) + this slack. */
    const val SEALS_TURN_SLACK = 2
    /**
     * Gear vectors (mod [RING_POSITIONS]): turning ring i one step moves every ring j by GEARS[i][j]. Outer (1,-1,0), middle (-1,1,-1),
     * inner (0,-1,1). The matrix is unimodular (det -1), so every configuration has a solution.
     */
    val SEALS_GEARS: List<List<Int>> = listOf(listOf(1, -1, 0), listOf(-1, 1, -1), listOf(0, -1, 1))
    /** Seals solved: Kael's opening Carga delta. */
    const val SEALS_KAEL_CHARGE_DELTA = -1

    val swampLayouts: List<SwampLayout> = listOf(
        // Burn both thorns under the start before freezing next to them; the relic needs the left thorn too.
        SwampLayout(
            "pantano_a",
            listOf(
                "MMSMM",
                "MM~MM",
                "R##~M",
                "M~M.M",
                "MMM~M",
                "MMMEM"
            ),
            iceCharges = 3, emberCharges = 2
        ),
        // A long crossing: each thorn sits next to the ice the path needs, the relic hides behind a third thorn.
        SwampLayout(
            "pantano_b",
            listOf(
                "MSMMM",
                "M~~#M",
                "MMM~M",
                "R#~.M",
                "MMM#M",
                "MMMEM"
            ),
            iceCharges = 4, emberCharges = 3
        ),
        // Two routes: the left one is cheaper, the right one passes by the relic but melts its own ice if done in the naive order.
        SwampLayout(
            "pantano_c",
            listOf(
                "MMSMM",
                "M.~~M",
                "M~M#M",
                "M.M~R",
                "M~#.M",
                "MMEMM"
            ),
            iceCharges = 3, emberCharges = 2
        )
    )

    /** Optimal turns 4, 5 and 6 (checked by BFS in the tests). */
    val sealsLayouts: List<SealsLayout> = listOf(
        SealsLayout("selos_a", listOf(1, 4, 3)),
        SealsLayout("selos_b", listOf(1, 3, 4)),
        SealsLayout("selos_c", listOf(1, 4, 5))
    )

    /**
     * Prova do Circuito of Voltéria (act 2, B4.6): the swamp's rules on other boards, each the mirror (left <-> right) of a swamp layout,
     * so it keeps the same counts and the same solutions by symmetry (the tests solve each one by exhaustive search anyway). The app
     * draws the cells as contacts and wires (Passo 4); the rules and the cell codes are the swamp's.
     */
    val circuitLayouts: List<SwampLayout> = listOf(
        SwampLayout("circuito_a", swampLayouts[0].rows.map { it.reversed() }, swampLayouts[0].iceCharges, swampLayouts[0].emberCharges),
        SwampLayout("circuito_b", swampLayouts[1].rows.map { it.reversed() }, swampLayouts[1].iceCharges, swampLayouts[1].emberCharges),
        SwampLayout("circuito_c", swampLayouts[2].rows.map { it.reversed() }, swampLayouts[2].iceCharges, swampLayouts[2].emberCharges)
    )

    /** Prova das Antenas of Voltéria (act 4, B4.6): the seals' rules with other starting rings; optimal turns 4, 5 and 6 (BFS in the tests). */
    val antennaLayouts: List<SealsLayout> = listOf(
        SealsLayout("antenas_a", listOf(1, 2, 4)),
        SealsLayout("antenas_b", listOf(1, 5, 4)),
        SealsLayout("antenas_c", listOf(1, 2, 5))
    )

    fun swampLayout(id: String): SwampLayout =
        (swampLayouts + circuitLayouts).firstOrNull { it.id == id } ?: throw IllegalArgumentException("Pântano desconhecido: $id")

    fun sealsLayout(id: String): SealsLayout =
        (sealsLayouts + antennaLayouts).firstOrNull { it.id == id } ?: throw IllegalArgumentException("Selos desconhecidos: $id")

    /** The Presente's layouts of [kind] (the pool a [br.com.ressonancia.core.content.JourneyProva] without its own layouts draws from). */
    fun layoutIds(kind: PuzzleKind): List<String> = when (kind) {
        PuzzleKind.PANTANO -> swampLayouts.map { it.id }
        PuzzleKind.SELOS -> sealsLayouts.map { it.id }
    }

    init {
        val ids = (swampLayouts + circuitLayouts).map { it.id } + (sealsLayouts + antennaLayouts).map { it.id }
        require(ids.distinct().size == ids.size) { "Ids de layout de Prova repetidos." }
    }

    private const val LAYOUT_SALT = 0x3C6EF372FE94F82BL

    /**
     * The layout a journey plays: a deterministic pick from the journey seed, the act and the Prova (same journey = same layout), among
     * [ids] (the Presente's [layoutIds] by default: the draws of the Presente are unchanged).
     */
    fun pickLayoutId(kind: PuzzleKind, journeySeed: Long, actIndex: Int, ids: List<String> = layoutIds(kind)): String {
        require(ids.isNotEmpty()) { "Prova sem layout." }
        val rng = DeterministicRng.create(journeySeed xor LAYOUT_SALT xor ((actIndex + 1).toLong() * -0x61c8864680b583ebL) xor (kind.ordinal.toLong() shl 7))
        return ids[DeterministicRng.nextInt(rng, ids.size).first]
    }
}
