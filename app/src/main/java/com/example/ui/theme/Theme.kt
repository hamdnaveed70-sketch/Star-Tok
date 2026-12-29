package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StarTokDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color.White,
    primaryContainer = DeepViolet,
    onPrimaryContainer = ElectricPurpleBright,
    secondary = NeonCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = Color(0xFF0A323B),
    onSecondaryContainer = NeonCyan,
    tertiary = NeonMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF42102C),
    onTertiaryContainer = Color(0xFFFFB2DC),
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = VoidSurface,
    onSurface = TextPrimary,
    surfaceVariant = PlumSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = VoidSurface,
    surfaceContainer = PlumSurface,
    surfaceContainerHigh = PlumSurfaceElevated,
    surfaceContainerHighest = PlumSurfaceHigh,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFF24183D),
    error = NeonRed,
    onError = Color.White,
)

private val StarTokShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun StarTokTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = StarTokDarkColorScheme,
        typography = Typography,
        shapes = StarTokShapes,
        content = content,
    )
}
