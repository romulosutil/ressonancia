package br.com.ressonancia.prototype.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import br.com.ressonancia.prototype.R

internal val GameDisplayFont = FontFamily(Font(R.font.alegreya))
internal val GameReadingFont = FontFamily(Font(R.font.alegreya_sans_regular))
internal val GameTypography = Typography().let { t -> t.copy(
    displayLarge = t.displayLarge.copy(fontFamily = GameDisplayFont),
    displayMedium = t.displayMedium.copy(fontFamily = GameDisplayFont),
    displaySmall = t.displaySmall.copy(fontFamily = GameDisplayFont),
    headlineLarge = t.headlineLarge.copy(fontFamily = GameDisplayFont),
    headlineMedium = t.headlineMedium.copy(fontFamily = GameDisplayFont),
    headlineSmall = t.headlineSmall.copy(fontFamily = GameDisplayFont),
    titleLarge = t.titleLarge.copy(fontFamily = GameDisplayFont),
    titleMedium = t.titleMedium.copy(fontFamily = GameDisplayFont),
    titleSmall = t.titleSmall.copy(fontFamily = GameDisplayFont),
    bodyLarge = t.bodyLarge.copy(fontFamily = GameReadingFont),
    bodyMedium = t.bodyMedium.copy(fontFamily = GameReadingFont),
    bodySmall = t.bodySmall.copy(fontFamily = GameReadingFont),
    labelLarge = t.labelLarge.copy(fontFamily = GameReadingFont),
    labelMedium = t.labelMedium.copy(fontFamily = GameReadingFont),
    labelSmall = t.labelSmall.copy(fontFamily = GameReadingFont)
) }
