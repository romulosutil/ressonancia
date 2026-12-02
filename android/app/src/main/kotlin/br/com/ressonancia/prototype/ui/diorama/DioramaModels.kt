package br.com.ressonancia.prototype.ui.diorama

import androidx.compose.ui.graphics.Color
import br.com.ressonancia.prototype.ui.AmbientParticleStyle
import br.com.ressonancia.prototype.ui.ArenaLighting

internal enum class DioramaBiomeId { RUINS }

/** Atmospheric mood tokens applied uniformly to sky, floor, landmarks, mid-props and NPCs. */
internal enum class DioramaMood(
    val biome: DioramaBiomeId,
    val lighting: ArenaLighting,
    val skyWash: Color,
    val horizonFog: Color,
    val floorTint: Color,
    val vignetteColor: Color,
    val ambientStyle: AmbientParticleStyle,
    val particleTint: Color
) {
    MIST_DAWN(
        biome = DioramaBiomeId.RUINS,
        lighting = ArenaLighting.RUINS,
        skyWash = Color(0x33ACCBDB),
        horizonFog = Color(0xFF9EB5C4),
        floorTint = Color(0x18B8CBE0),
        vignetteColor = Color(0xFF1A222D),
        ambientStyle = AmbientParticleStyle.DUST,
        particleTint = Color(0xFFD9E7F0)
    ),
    EMBER_ASH(
        biome = DioramaBiomeId.RUINS,
        lighting = ArenaLighting.RUINS_EMBER,
        skyWash = Color(0x2EE6B89C),
        horizonFog = Color(0xFFB5A49B),
        floorTint = Color(0x1CE0A882),
        vignetteColor = Color(0xFF211B1D),
        ambientStyle = AmbientParticleStyle.EMBERS,
        particleTint = Color(0xFFF2A466)
    ),
    DEEP_ECLIPSE(
        biome = DioramaBiomeId.RUINS,
        lighting = ArenaLighting.RUINS_ECLIPSE,
        skyWash = Color(0x441B2D44),
        horizonFog = Color(0xFF5D7A96),
        floorTint = Color(0x241B3147),
        vignetteColor = Color(0xFF101824),
        ambientStyle = AmbientParticleStyle.DUST,
        particleTint = Color(0xFFB3D5F0)
    );

    companion object {
        fun forBiome(biome: DioramaBiomeId): List<DioramaMood> = entries.filter { it.biome == biome }
    }
}

internal enum class DioramaTemplate {
    OPEN_COURTYARD,
    BROKEN_COLONNADE,
    ALTAR_SANCTUM
}

internal enum class DioramaRole {
    SKY,
    FLOOR,
    DECAL,
    LANDMARK,
    MID_PROP,
    NEAR_FRAME
}

internal data class DioramaPartSpec(
    val id: String,
    val resId: Int,
    val role: DioramaRole,
    val heightInUnits: Float,
    val anchorFootY: Float,
    val footprintRadiusX: Float,
    val footprintDepthY: Float,
    val allowFlipX: Boolean
)

internal data class PlacedDioramaLayer(
    val partId: String,
    val resId: Int,
    val role: DioramaRole,
    val x: Float,
    val depth: Float,
    val heightInUnits: Float,
    val anchorFootY: Float,
    val scale: Float = 1f,
    val flipX: Boolean = false,
    val alpha: Float = 1f
)

internal data class DioramaScenePlan(
    val biome: DioramaBiomeId,
    val template: DioramaTemplate,
    val mood: DioramaMood,
    val seed: Long,
    val skyRes: Int,
    val flipSky: Boolean,
    val floorRes: Int,
    val flipFloor: Boolean,
    val decals: List<PlacedDioramaLayer>,
    val horizonProps: List<PlacedDioramaLayer>,
    val midProps: List<PlacedDioramaLayer>,
    val nearFrames: List<PlacedDioramaLayer>
)
