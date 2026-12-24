package com.kids.havantnikra.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LightColors = lightColorScheme(
    primary = DetectiveBlue,
    onPrimary = Color.White,
    primaryContainer = DetectiveBlueContainer,
    onPrimaryContainer = DetectiveOnBlueContainer,
    secondary = AmberStar,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = AmberStarContainer,
    onSecondaryContainer = Color(0xFF332200),
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = SuccessGreenContainer,
    onTertiaryContainer = Color(0xFF0A3822),
    background = SoftAppBackground,
    onBackground = ReadingInkColor,
    surface = ReadingCardSurface,
    surfaceBright = Color(0xFFF6F0E1),
    surfaceDim = Color(0xFFDDD5C2),
    surfaceContainerLowest = Color(0xFFF6F0E1),
    surfaceContainerLow = Color(0xFFF2EBDA),
    surfaceContainer = Color(0xFFEFE8D6),
    surfaceContainerHigh = Color(0xFFEAE2CF),
    surfaceContainerHighest = Color(0xFFE5DCC8),
    outlineVariant = Color(0xFFC9BEA5),
    onSurface = ReadingInkColor,
    surfaceVariant = Color(0xFFE4DBC6),
    onSurfaceVariant = Color(0xFF2A3340)
)

@Composable
fun HavantNikraTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
