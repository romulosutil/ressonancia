package br.com.ressonancia.prototype.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.em

/** Every Material role is supplied by the active world, including dialogs and controls. */
internal fun WorldVisualTheme.materialColors() = darkColorScheme(
    primary = accent, onPrimary = onAccent,
    primaryContainer = accentSurface, onPrimaryContainer = text,
    inversePrimary = accent,
    secondary = secondary, onSecondary = contentOn(secondary),
    secondaryContainer = warningSurface, onSecondaryContainer = text,
    tertiary = bridge, onTertiary = contentOn(bridge),
    tertiaryContainer = bridgeSurface, onTertiaryContainer = text,
    background = background, onBackground = text,
    surface = surfaceRaised, onSurface = text,
    surfaceVariant = surfaceRaised, onSurfaceVariant = muted,
    surfaceTint = accent, inverseSurface = text, inverseOnSurface = background,
    error = danger, onError = contentOn(danger),
    errorContainer = dangerSurface, onErrorContainer = text,
    outline = outline, outlineVariant = outline.copy(alpha = .5f), scrim = shadow,
    surfaceDim = background, surfaceBright = surfaceRaised,
    surfaceContainerLowest = background, surfaceContainerLow = surface,
    surfaceContainer = surfaceRaised, surfaceContainerHigh = surfaceRaised,
    surfaceContainerHighest = surfaceRaised
)

@Composable
fun RessonanciaTheme(world: WorldVisualTheme = SolvarraVisualTheme, content: @Composable () -> Unit) {
    val view = LocalView.current
    // Bars follow the content; XML only supplies the cold-start fallback.
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as? android.app.Activity)?.window
        @Suppress("DEPRECATION")
        window?.let {
            it.statusBarColor = world.background.toArgb()
            it.navigationBarColor = world.background.toArgb()
            androidx.core.view.WindowCompat.getInsetsController(it, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    CompositionLocalProvider(LocalWorldVisualTheme provides world) {
        MaterialTheme(
            colorScheme = world.materialColors(),
            shapes = Shapes(extraSmall = GameShapes.Card, small = GameShapes.Button,
                medium = GameShapes.Panel, large = GameShapes.Panel, extraLarge = GameShapes.Dialog),
            typography = GameTypography.copy(bodyLarge = GameTypography.bodyLarge.copy(lineHeight = 1.25.em)),
            content = content
        )
    }
}
