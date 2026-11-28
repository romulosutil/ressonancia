package br.com.ressonancia.core.puzzle

/**
 * The words of a Prova's board in one skin (B4.6: the same rules, another vocabulary). Read by the partner hint ([PuzzleHints]) and by
 * the screen (cell names, the powers, the status line); never by a rule. The defaults are the Presente's (Travessia do Pântano and Selos
 * da Sentinela), so a Prova without a skin says exactly what it said before. `{n}` in [neighboursUndonePt] is the number of cells.
 */
data class PuzzleTerms(
    // ---- Pântano rules (Travessia do Pântano / Prova do Circuito)
    /** "Pântano de 5 por 6 casas". */
    val boardNamePt: String = "Pântano",
    val startPt: String = "Partida",
    val exitPt: String = "Saída",
    /** What TalkBack reads on the relic's cell, before the cell's own name. */
    val relicCellPt: String = "Relíquia sob a lama",
    /** Name of each cell on screen; a cell missing here keeps [SwampCell.namePt]. */
    val cellNamesPt: Map<SwampCell, String> = emptyMap(),
    /** The two powers: Rhen's (burn) and Ilsa's (freeze). */
    val emberPowerPt: String = "Brasa de Rhen",
    val frostPowerPt: String = "Gelo de Ilsa",
    /** What a burn acts on, with its article ("o espinheiro"), and the verb in 3rd person, 1st person and imperative. */
    val burnTargetPt: String = "o espinheiro",
    val burnVerbPt: String = "queima",
    val burnFirstPersonPt: String = "queimo",
    val burnImperativePt: String = "queime",
    /** What a freeze acts on ("a água") and its verb forms. */
    val freezeTargetPt: String = "a água",
    val freezeVerbPt: String = "congela",
    val freezeFirstPersonPt: String = "congelo",
    val freezeImperativePt: String = "congele",
    /** Why a hint burns before freezing next to it (the rule of the burn undoing the neighbour). */
    val burnFirstReasonPt: String = "antes de congelar ao lado: o vapor derreteria o gelo",
    /** "o vapor derrete {n} Gelo vizinho": the neighbours a burn here would undo. */
    val neighboursUndonePt: String = "o vapor derrete {n} Gelo vizinho",
    /** The order the rules ask for, in one short sentence. */
    val orderTipPt: String = "Queime primeiro, congele depois.",
    // ---- Selos rules (Selos da Sentinela / Prova das Antenas)
    /** "Selos: Brasa, selo no topo; …". */
    val ringsBoardNamePt: String = "Selos",
    /** The mark of each ring that has to reach the top. */
    val sealPt: String = "selo",
    val sealsAlignedPt: String = "Os três selos estão no topo. O portão vai ceder.",
    val sealsOutOfTurnsPt: String = "Acabaram os giros. Prepare-se: a Sentinela acordou.",
    val sealsCarefulPt: String = "Devagar: cada rangido conta.",
    /** The counter of turns used: "Rangidos 2 de 6". */
    val turnNoisesPt: String = "Rangidos",
    /** The line on screen once the turns ran out. */
    val sealsAwakenedPt: String = "A Sentinela desperta!"
) {
    fun cellNamePt(cell: SwampCell): String = cellNamesPt[cell] ?: cell.namePt

    fun neighboursUndonePt(n: Int): String = neighboursUndonePt.replace("{n}", n.toString())

    companion object {
        /** The Presente's words (no skin). */
        val PRESENTE = PuzzleTerms()
    }
}
