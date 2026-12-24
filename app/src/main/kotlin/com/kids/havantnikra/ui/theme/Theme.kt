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
    surface = Color.White,
    onSurface = ReadingInkColor,
    surfaceVariant = Color(0xFFECE8DF),
    onSurfaceVariant = Color(0xFF47505D)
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
