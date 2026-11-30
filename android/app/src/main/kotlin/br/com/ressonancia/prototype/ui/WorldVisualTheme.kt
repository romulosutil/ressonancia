package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardType

/** Visual vocabulary is stable across worlds. Only this skin supplies pigments. */
data class WorldVisualTheme(
    val name: String,
    val background: Color, val surface: Color, val text: Color, val muted: Color,
    val accent: Color, val attack: Color, val defense: Color, val control: Color,
    val inspiration: Color, val bridge: Color,
    val bronze: Color, val silver: Color, val gold: Color,
    val secondary: Color = attack,
    val recovery: Color = bridge,
    val danger: Color = attack,
    val assets: WorldVisualAssets = SolvarraVisualAssets
) {
    val surfaceRaised get() = lerp(surface.copy(alpha = 1f), text, .045f)
    val outline get() = lerp(background, muted, .42f)
    val track get() = lerp(background, muted, .18f)
    val accentSurface get() = lerp(background, accent, .13f)
    val bridgeSurface get() = lerp(background, bridge, .13f)
    val dangerSurface get() = lerp(background, danger, .16f)
    val warningSurface get() = lerp(background, secondary, .13f)
    val shadow get() = Color.Black
    val highlight get() = Color.White
    val onAccent get() = contentOn(accent)
    val onParchment get() = background.copy(alpha = 1f)
    val parchmentMuted get() = lerp(background.copy(alpha = 1f), secondary, .22f)
    fun rank(rank: CardRank) = when (rank) {
        CardRank.BRONZE -> bronze
        CardRank.SILVER -> silver
        CardRank.GOLD -> gold
    }
    fun role(type: CardType) = when (type) {
        CardType.ATTACK -> attack
        CardType.POSTURE, CardType.GUARD -> defense
        CardType.CONTROL -> control
        CardType.INSPIRATION -> inspiration
        CardType.BRIDGE -> bridge
        CardType.ULTIMATE -> accent
    }
}

val SolvarraVisualTheme = WorldVisualTheme("Solvarra",
    Color(0xFF101A24), Color(0xF0192835), Color(0xFFF4EDDC), Color(0xFFABBBC7),
    Color(0xFFF2D18B), Color(0xFFE37C6B), Color(0xFF83C5E9), Color(0xFFB6A4F2),
    Color(0xFFF0CE78), Color(0xFF9AD9CB),
    Color(0xFFA85B38), Color(0xFFC8E2F4), Color(0xFFFFD94A),
    secondary = Color(0xFFF2A561), recovery = Color(0xFF8ED5B0))

val LocalWorldVisualTheme = staticCompositionLocalOf { SolvarraVisualTheme }

