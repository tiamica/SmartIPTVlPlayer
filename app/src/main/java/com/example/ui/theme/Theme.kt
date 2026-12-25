package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevatedSurface = androidx.compose.ui.graphics.Color(0xFF25324A)
private val ColorSubtleOutline = androidx.compose.ui.graphics.Color(0xFF1E2A3E)

private val NovaTvDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = CobaltPulse,
    onSecondary = ObsidianVoid,
    secondaryContainer = CobaltContainer,
    onSecondaryContainer = OnCobaltContainer,
    tertiary = AmberGold,
    onTertiary = ObsidianVoid,
    error = BroadcastCrimson,
    onError = InkPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
    background = ObsidianVoid,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = ColorElevatedSurface,
    outline = ObsidianBorder,
    outlineVariant = ColorSubtleOutline,
)

val NovaTvShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NovaTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NovaTvDarkColorScheme,
        typography = Typography,
        shapes = NovaTvShapes,
        content = content
    )
}
