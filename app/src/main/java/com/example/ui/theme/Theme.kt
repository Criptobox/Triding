package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TradingDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = Color(0xFF1A1100),
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberGlow,
    secondary = EmeraldBull,
    onSecondary = Color(0xFF022112),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldBull,
    tertiary = SlateBlueInfo,
    onTertiary = Color(0xFF051329),
    tertiaryContainer = SlateBlueContainer,
    onTertiaryContainer = SlateBlueInfo,
    error = CoralBear,
    onError = Color(0xFF280508),
    errorContainer = CoralContainer,
    onErrorContainer = CoralBear,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2C313D),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1E222A)
)

private val TradingShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TradingIntelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TradingDarkColorScheme,
        typography = AppTypography,
        shapes = TradingShapes,
        content = content
    )
}
