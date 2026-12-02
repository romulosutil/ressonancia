package br.com.ressonancia.prototype.ui.diorama

import br.com.ressonancia.prototype.ui.EnemyRole

/** Deterministic RNG interface shared across biome catalogues without touching gameplay RNG. */
internal class DioramaRng(private var state: Long) {
    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2d8029d5e66225L
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float = ((nextLong() ushr 40).toInt() and 0xFFFFFF) / 16777216f
    fun nextBoolean(): Boolean = (nextLong() and 1L) == 0L
    fun nextInt(bound: Int): Int = ((nextLong() ushr 1).rem(bound.toLong())).toInt()
    fun range(min: Float, max: Float): Float = min + (max - min) * nextFloat()
}

internal data class DioramaPropSlot(
    val spec: DioramaPartSpec,
    val x: Float,
    val depth: Float,
    val fixedFlipX: Boolean? = null
)

internal interface DioramaBiomeCatalogue {
    val biome: DioramaBiomeId
    val salt: Long
    val skies: List<DioramaPartSpec>
    val floorBase: DioramaPartSpec
    val decalPrimary: DioramaPartSpec
    val decalSecondary: DioramaPartSpec
    val decalFocal: DioramaPartSpec
    val landmarks: List<DioramaPartSpec>
    val midProps: List<DioramaPartSpec>
    val fallbackLowProp: DioramaPartSpec
    val fgLeft: DioramaPartSpec
    val fgRight: DioramaPartSpec

    val allParts: List<DioramaPartSpec>
    val byId: Map<String, DioramaPartSpec>
    val drawableResSet: Set<Int>

    fun matchesBackdrop(resId: Int): Boolean

    fun selectLandmark(
        backdropRes: Int?,
        template: DioramaTemplate,
        role: EnemyRole,
        rng: DioramaRng
    ): DioramaPartSpec

    fun selectMood(
        backdropRes: Int?,
        role: EnemyRole,
        rng: DioramaRng
    ): DioramaMood

    fun horizonAccent(
        template: DioramaTemplate,
        role: EnemyRole,
        landmarkLeft: Boolean,
        rng: DioramaRng
    ): PlacedDioramaLayer?

    fun midPropCandidates(template: DioramaTemplate): List<DioramaPropSlot>

    /** Optional guaranteed symmetrical anchor props (e.g. braziers in ALTAR_SANCTUM) placed before shuffled slots. */
    fun altarSymmetryProps(template: DioramaTemplate): List<DioramaPropSlot> = emptyList()
}

internal object DioramaRegistry {
    val activeCatalogues: List<DioramaBiomeCatalogue> = listOf(
        DioramaRuinsCatalogue
    )

    fun catalogueFor(biome: DioramaBiomeId): DioramaBiomeCatalogue =
        activeCatalogues.firstOrNull { it.biome == biome }
            ?: error("No DioramaBiomeCatalogue registered for $biome")

    fun catalogueForBackdrop(resId: Int): DioramaBiomeCatalogue? =
        activeCatalogues.firstOrNull { it.matchesBackdrop(resId) }

    fun partById(partId: String): DioramaPartSpec? =
        activeCatalogues.firstNotNullOfOrNull { it.byId[partId] }

    fun drawableResSetForBackdrop(resId: Int): Set<Int> =
        catalogueForBackdrop(resId)?.drawableResSet ?: emptySet()
}
