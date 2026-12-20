package br.com.ressonancia.core.content

import br.com.ressonancia.core.model.EnemyKind

/**
 * Threat points and the threat budget of each act (cartas-mundos §5.1; Etapa 7, B7.5: B, numbers T). The only place with these numbers:
 * the validator of the Narrador's proposals ([br.com.ressonancia.core.adventure.SceneValidator]) reads them, and nothing else does. They
 * only bound a proposal; no fight of today changes with them.
 *
 * - [ENEMY_POINTS]: points per enemy, following cartas-mundos §5.1 and the match of Voltéria with the Presente (Drone = Eco-Lobo,
 *   Segurança = Sentinela, Executor = Sentinela Ancestral, Aurora = Kael).
 * - [MODIFIER_COST]: what each Sobrecarga variant adds to an encounter.
 * - [ACT_BUDGETS]: the target of each act, by journey definition and act (the largest authored encounter of the act, counting the fight of
 *   a failed Prova and the options of an echo), written out, never derived at run time.
 * - [TOLERANCE_PCT]: an encounter plus its modifier may reach `target + ⌈target × TOLERANCE_PCT / 100⌉` ([ceilingOf]); there is no floor.
 */
object ThreatCatalogue {
    val ENEMY_POINTS: Map<EnemyKind, Int> = mapOf(
        EnemyKind.ECO_LOBO to 2,
        EnemyKind.DRONE_VARREDURA to 2,
        EnemyKind.SENTINELA_LASCA to 3,
        EnemyKind.SEGURANCA_CROMADO to 3,
        EnemyKind.SENTINELA_ANCESTRAL to 8,
        EnemyKind.EXECUTOR_CROMO to 8,
        EnemyKind.KAEL to 20,
        EnemyKind.AURORA_PERPETUA to 20,
        EnemyKind.LOBO_ALFA to 3
    )

    val MODIFIER_COST: Map<String, Int> = mapOf(
        OverloadCatalogue.REDE_PADRAO to 0,
        OverloadCatalogue.REDE_INSTAVEL to 1,
        OverloadCatalogue.REDE_APAGAO to 0
    )

    /** Target of acts 1..n (index 0 = act 1), by [JourneyDefinition.id]. A definition missing here has no budget (B7.5 b). */
    val ACT_BUDGETS: Map<String, List<Int>> = mapOf(
        JourneyCatalogue.WORLD1_ID to listOf(5, 6, 0, 10, 20),
        JourneyCatalogue.VOLTERIA_ID to listOf(5, 6, 0, 10, 20)
    )

    /** Tolerance above the target, in % of the target, rounded up (cartas-mundos §5.1). */
    const val TOLERANCE_PCT = 10

    init {
        require(EnemyKind.entries.all { it in ENEMY_POINTS }) { "Inimigo sem ponto de ameaça." }
        require(OverloadCatalogue.variants.all { it.id in MODIFIER_COST }) { "Variante da Sobrecarga sem custo de ameaça." }
        require(ACT_BUDGETS.values.flatten().all { it >= 0 }) { "Orçamento de ameaça negativo." }
    }

    fun pointsOf(kind: EnemyKind): Int = ENEMY_POINTS.getValue(kind)

    /** Threat of an encounter: the sum of its enemies' points. */
    fun encounterCost(enemies: List<EnemyKind>): Int = enemies.sumOf { pointsOf(it) }

    /** Threat a Sobrecarga variant adds (null = no variant, 0); null for an id outside the catalogue. */
    fun modifierCostOrNull(modifierId: String?): Int? = if (modifierId == null) 0 else MODIFIER_COST[modifierId]

    /** Target of act [actIndex] (0-based) of definition [definitionId], or null when the catalogue has no entry for it. */
    fun budgetOf(definitionId: String, actIndex: Int): Int? = ACT_BUDGETS[definitionId]?.getOrNull(actIndex)

    /** The largest accepted threat for [target]: the target plus [TOLERANCE_PCT] of it, rounded up. */
    fun ceilingOf(target: Int): Int = target + (target * TOLERANCE_PCT + 99) / 100
}
