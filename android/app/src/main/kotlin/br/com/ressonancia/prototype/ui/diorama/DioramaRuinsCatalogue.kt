package br.com.ressonancia.prototype.ui.diorama

import br.com.ressonancia.prototype.R

/** Modular painted WebP catalogue for the Ruins pilot (13 assets from scripts/process_diorama_ruins.py). */
internal object DioramaRuinsCatalogue {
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

    val floorBase = DioramaPartSpec(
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
        anchorFootY = 0.9806f,
        footprintRadiusX = 0.18f,
        footprintDepthY = 0.12f,
        allowFlipX = true
    )

    val landmarkSentinelStatue = DioramaPartSpec(
        id = "ruins_landmark_sentinel_statue",
        resId = R.drawable.ruins_landmark_sentinel_statue,
        role = DioramaRole.LANDMARK,
        heightInUnits = 2.40f,
        anchorFootY = 0.9821f,
        footprintRadiusX = 0.15f,
        footprintDepthY = 0.12f,
        allowFlipX = true
    )

    val propPillarShort = DioramaPartSpec(
        id = "ruins_prop_pillar_short",
        resId = R.drawable.ruins_prop_pillar_short,
        role = DioramaRole.MID_PROP,
        heightInUnits = 0.85f,
        anchorFootY = 0.9682f,
        footprintRadiusX = 0.08f,
        footprintDepthY = 0.10f,
        allowFlipX = true
    )

    val propPillarTall = DioramaPartSpec(
        id = "ruins_prop_pillar_tall",
        resId = R.drawable.ruins_prop_pillar_tall,
        role = DioramaRole.MID_PROP,
        heightInUnits = 1.45f,
        anchorFootY = 0.9794f,
        footprintRadiusX = 0.08f,
        footprintDepthY = 0.10f,
        allowFlipX = true
    )

    val propRubbleCluster = DioramaPartSpec(
        id = "ruins_prop_rubble_cluster",
        resId = R.drawable.ruins_prop_rubble_cluster,
        role = DioramaRole.MID_PROP,
        heightInUnits = 0.35f,
        anchorFootY = 0.9200f,
        footprintRadiusX = 0.09f,
        footprintDepthY = 0.09f,
        allowFlipX = true
    )

    val fgLeftSlab = DioramaPartSpec(
        id = "ruins_fg_left_slab",
        resId = R.drawable.ruins_fg_left_slab,
        role = DioramaRole.NEAR_FRAME,
        heightInUnits = 0f,
        anchorFootY = 1.0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = false
    )

    val fgRightStones = DioramaPartSpec(
        id = "ruins_fg_right_stones",
        resId = R.drawable.ruins_fg_right_stones,
        role = DioramaRole.NEAR_FRAME,
        heightInUnits = 0f,
        anchorFootY = 1.0f,
        footprintRadiusX = 0f,
        footprintDepthY = 0f,
        allowFlipX = false
    )

    val allParts: List<DioramaPartSpec> = listOf(
        skyVault, skyBreach, floorBase,
        decalCrack, decalMossSlabs, decalRuneRing,
        landmarkArch, landmarkSentinelStatue,
        propPillarShort, propPillarTall, propRubbleCluster,
        fgLeftSlab, fgRightStones
    )

    val byId: Map<String, DioramaPartSpec> = allParts.associateBy { it.id }

    val drawableResSet: Set<Int> = allParts.mapTo(mutableSetOf()) { it.resId }

    fun isRuinsBackdrop(resource: Int): Boolean =
        resource == R.drawable.bg_ato4_ruinas_sentinela || resource == R.drawable.bg_rastros_combat
}
