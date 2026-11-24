package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MetroBlitzDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnCyanDark,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = ArcadeGold,
    onSecondary = OnGoldDark,
    secondaryContainer = ArcadeGoldSoft,
    onSecondaryContainer = ArcadeGold,
    tertiary = AmethystAccent,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmethystContainer,
    onTertiaryContainer = AmethystAccent,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = DeepNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedNavyCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = ElevatedNavyCard,
    surfaceContainerHigh = HigherNavyContainer,
    surfaceContainerHighest = SubtleBorder,
    outline = SubtleBorder,
    outlineVariant = HigherNavyContainer,
    error = CoralDanger,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralDanger,
)

private val MetroBlitzShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MetroBlitzAdminTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MetroBlitzDarkColorScheme,
        typography = Typography,
        shapes = MetroBlitzShapes,
        content = content
    )
}
