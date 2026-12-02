package br.com.ressonancia.prototype.ui.diorama

import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.EnemyRole

/** Modular painted WebP catalogue for the Ruins v1.0 (14 dedicated assets from scripts/process_diorama_ruins.py). */
internal object DioramaRuinsCatalogue : DioramaBiomeCatalogue {
    override val biome: DioramaBiomeId = DioramaBiomeId.RUINS
    override val salt: Long = 0x5255494e53L

    val skyVault = DioramaPartSpec(
        id = "ruins_sky_vault",
        resId = R.drawable.ruins_sky_vault,
        role = DioramaRole.SKY,
        heightInUnits = 0f,
        anchorFootY = 0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = true
    )

    val skyBreach = DioramaPartSpec(
        id = "ruins_sky_breach",
        resId = R.drawable.ruins_sky_breach,
        role = DioramaRole.SKY,
        heightInUnits = 0f,
        anchorFootY = 0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = true
    )

    override val floorBase = DioramaPartSpec(
        id = "ruins_floor_base",
        resId = R.drawable.ruins_floor_base,
        role = DioramaRole.FLOOR,
        heightInUnits = 0f,
        anchorFootY = 0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = true
    )

    val decalCrack = DioramaPartSpec(
        id = "ruins_decal_crack",
        resId = R.drawable.ruins_decal_crack,
        role = DioramaRole.DECAL,
        heightInUnits = 0f,
        anchorFootY = 0.50f,
        footprintRadiusX = 0.16f,
        footprintDepthY = 0.16f,
        allowFlipX = true
    )

    val decalMossSlabs = DioramaPartSpec(
        id = "ruins_decal_moss_slabs",
        resId = R.drawable.ruins_decal_moss_slabs,
        role = DioramaRole.DECAL,
        heightInUnits = 0f,
        anchorFootY = 0.50f,
        footprintRadiusX = 0.16f,
        footprintDepthY = 0.16f,
        allowFlipX = true
    )

    val decalRuneRing = DioramaPartSpec(
        id = "ruins_decal_rune_ring",
        resId = R.drawable.ruins_decal_rune_ring,
        role = DioramaRole.DECAL,
        heightInUnits = 0f,
        anchorFootY = 0.50f,
        footprintRadiusX = 0.24f,
        footprintDepthY = 0.20f,
        allowFlipX = false
    )

    val landmarkArch = DioramaPartSpec(
        id = "ruins_landmark_arch",
        resId = R.drawable.ruins_landmark_arch,
        role = DioramaRole.LANDMARK,
        heightInUnits = 2.25f,
        anchorFootY = 0.9819f,
        footprintRadiusX = 0.18f,
        footprintDepthY = 0.12f,
        allowFlipX = true
    )

    val landmarkSentinelStatue = DioramaPartSpec(
        id = "ruins_landmark_sentinel_statue",
        resId = R.drawable.ruins_landmark_sentinel_statue,
        role = DioramaRole.LANDMARK,
        heightInUnits = 2.40f,
        anchorFootY = 0.9833f,
        footprintRadiusX = 0.15f,
        footprintDepthY = 0.12f,
        allowFlipX = true
    )

    val propPillarShort = DioramaPartSpec(
        id = "ruins_prop_pillar_short",
        resId = R.drawable.ruins_prop_pillar_short,
        role = DioramaRole.MID_PROP,
        heightInUnits = 0.85f,
        anchorFootY = 0.9705f,
        footprintRadiusX = 0.08f,
        footprintDepthY = 0.10f,
        allowFlipX = true
    )

    val propPillarTall = DioramaPartSpec(
        id = "ruins_prop_pillar_tall",
        resId = R.drawable.ruins_prop_pillar_tall,
        role = DioramaRole.MID_PROP,
        heightInUnits = 1.45f,
        anchorFootY = 0.9809f,
        footprintRadiusX = 0.08f,
        footprintDepthY = 0.10f,
        allowFlipX = true
    )

    val propRubbleCluster = DioramaPartSpec(
        id = "ruins_prop_rubble_cluster",
        resId = R.drawable.ruins_prop_rubble_cluster,
        role = DioramaRole.MID_PROP,
        heightInUnits = 0.35f,
        anchorFootY = 0.9458f,
        footprintRadiusX = 0.09f,
        footprintDepthY = 0.09f,
        allowFlipX = true
    )

    val propBrazierCold = DioramaPartSpec(
        id = "ruins_prop_brazier_cold",
        resId = R.drawable.ruins_prop_brazier_cold,
        role = DioramaRole.MID_PROP,
        heightInUnits = 0.55f,
        anchorFootY = 0.9594f,
        footprintRadiusX = 0.08f,
        footprintDepthY = 0.09f,
        allowFlipX = false
    )

    override val fgLeft = DioramaPartSpec(
        id = "ruins_fg_left_slab",
        resId = R.drawable.ruins_fg_left_slab,
        role = DioramaRole.NEAR_FRAME,
        heightInUnits = 0f,
        anchorFootY = 1.0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = false
    )

    override val fgRight = DioramaPartSpec(
        id = "ruins_fg_right_stones",
        resId = R.drawable.ruins_fg_right_stones,
        role = DioramaRole.NEAR_FRAME,
        heightInUnits = 0f,
        anchorFootY = 1.0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = false
    )

    override val skies: List<DioramaPartSpec> = listOf(skyVault, skyBreach)
    override val decalPrimary: DioramaPartSpec = decalMossSlabs
    override val decalSecondary: DioramaPartSpec = decalCrack
    override val decalFocal: DioramaPartSpec = decalRuneRing
    override val landmarks: List<DioramaPartSpec> = listOf(landmarkArch, landmarkSentinelStatue)
    override val midProps: List<DioramaPartSpec> = listOf(propPillarShort, propPillarTall, propRubbleCluster, propBrazierCold)
    override val fallbackLowProp: DioramaPartSpec = propRubbleCluster

    override val allParts: List<DioramaPartSpec> = listOf(
        skyVault, skyBreach, floorBase,
        decalCrack, decalMossSlabs, decalRuneRing,
        landmarkArch, landmarkSentinelStatue,
        propPillarShort, propPillarTall, propRubbleCluster, propBrazierCold,
        fgLeft, fgRight
    )

    override val byId: Map<String, DioramaPartSpec> = allParts.associateBy { it.id }

    override val drawableResSet: Set<Int> = allParts.mapTo(mutableSetOf()) { it.resId }

    override fun matchesBackdrop(resId: Int): Boolean = isRuinsBackdrop(resId)

    override fun selectLandmark(
        backdropRes: Int?,
        template: DioramaTemplate,
        role: EnemyRole,
        rng: DioramaRng
    ): DioramaPartSpec = when (template) {
        DioramaTemplate.ALTAR_SANCTUM ->
            if (role == EnemyRole.ELITE || rng.nextBoolean()) landmarkSentinelStatue else landmarkArch
        DioramaTemplate.BROKEN_COLONNADE -> landmarkArch
        DioramaTemplate.OPEN_COURTYARD ->
            if (rng.nextInt(3) == 0) landmarkSentinelStatue else landmarkArch
    }

    override fun selectMood(
        backdropRes: Int?,
        role: EnemyRole,
        rng: DioramaRng
    ): DioramaMood = when (role) {
        EnemyRole.ELITE -> when (rng.nextInt(10)) {
            in 0..5 -> DioramaMood.DEEP_ECLIPSE
            in 6..8 -> DioramaMood.MIST_DAWN
            else -> DioramaMood.EMBER_ASH
        }
        else -> when (rng.nextInt(10)) {
            in 0..4 -> DioramaMood.MIST_DAWN
            in 5..7 -> DioramaMood.EMBER_ASH
            else -> DioramaMood.DEEP_ECLIPSE
        }
    }

    override fun horizonAccent(
        template: DioramaTemplate,
        role: EnemyRole,
        landmarkLeft: Boolean,
        rng: DioramaRng
    ): PlacedDioramaLayer? {
        if (template != DioramaTemplate.ALTAR_SANCTUM) return null
        val accentX = if (landmarkLeft) rng.range(0.74f, 0.84f) else rng.range(0.16f, 0.26f)
        return PlacedDioramaLayer(
            partId = propPillarTall.id,
            resId = propPillarTall.resId,
            role = propPillarTall.role,
            x = accentX,
            depth = -0.18f,
            heightInUnits = propPillarTall.heightInUnits * 0.88f,
            anchorFootY = propPillarTall.anchorFootY,
            scale = 0.88f,
            flipX = propPillarTall.allowFlipX && landmarkLeft,
            alpha = 0.88f
        )
    }

    override fun altarSymmetryProps(template: DioramaTemplate): List<DioramaPropSlot> =
        if (template == DioramaTemplate.ALTAR_SANCTUM) {
            listOf(
                DioramaPropSlot(propBrazierCold, 0.14f, 0.36f, fixedFlipX = false),
                DioramaPropSlot(propBrazierCold, 0.86f, 0.36f, fixedFlipX = false)
            )
        } else {
            emptyList()
        }

    override fun midPropCandidates(template: DioramaTemplate): List<DioramaPropSlot> = when (template) {
        DioramaTemplate.OPEN_COURTYARD -> listOf(
            DioramaPropSlot(propPillarTall, 0.07f, 0.18f),
            DioramaPropSlot(propPillarTall, 0.93f, 0.16f),
            DioramaPropSlot(propBrazierCold, 0.12f, 0.34f),
            DioramaPropSlot(propBrazierCold, 0.88f, 0.34f),
            DioramaPropSlot(propPillarShort, 0.11f, 0.42f),
            DioramaPropSlot(propPillarShort, 0.89f, 0.42f),
            DioramaPropSlot(propRubbleCluster, 0.08f, 0.22f),
            DioramaPropSlot(propRubbleCluster, 0.92f, 0.22f),
            DioramaPropSlot(propRubbleCluster, 0.10f, 0.76f),
            DioramaPropSlot(propRubbleCluster, 0.90f, 0.76f)
        )
        DioramaTemplate.BROKEN_COLONNADE -> listOf(
            DioramaPropSlot(propPillarTall, 0.08f, 0.24f),
            DioramaPropSlot(propPillarTall, 0.92f, 0.26f),
            DioramaPropSlot(propBrazierCold, 0.12f, 0.38f),
            DioramaPropSlot(propBrazierCold, 0.88f, 0.38f),
            DioramaPropSlot(propPillarShort, 0.12f, 0.52f),
            DioramaPropSlot(propPillarShort, 0.88f, 0.52f),
            DioramaPropSlot(propRubbleCluster, 0.08f, 0.20f),
            DioramaPropSlot(propRubbleCluster, 0.92f, 0.20f),
            DioramaPropSlot(propRubbleCluster, 0.11f, 0.80f),
            DioramaPropSlot(propRubbleCluster, 0.89f, 0.80f)
        )
        DioramaTemplate.ALTAR_SANCTUM -> listOf(
            DioramaPropSlot(propPillarShort, 0.11f, 0.28f),
            DioramaPropSlot(propPillarShort, 0.89f, 0.28f),
            DioramaPropSlot(propPillarTall, 0.07f, 0.48f),
            DioramaPropSlot(propPillarTall, 0.93f, 0.48f),
            DioramaPropSlot(propRubbleCluster, 0.09f, 0.22f),
            DioramaPropSlot(propRubbleCluster, 0.91f, 0.22f),
            DioramaPropSlot(propRubbleCluster, 0.14f, 0.76f),
            DioramaPropSlot(propRubbleCluster, 0.86f, 0.76f)
        )
    }

    fun isRuinsBackdrop(resource: Int): Boolean =
        resource == R.drawable.bg_ato4_ruinas_sentinela || resource == R.drawable.bg_rastros_combat
}
