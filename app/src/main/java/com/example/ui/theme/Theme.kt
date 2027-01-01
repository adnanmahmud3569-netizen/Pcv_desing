package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TraceCraftDarkColorScheme = darkColorScheme(
    primary = PcbTeal,
    onPrimary = CadVoid,
    primaryContainer = PcbTealDark,
    onPrimaryContainer = PcbTeal,
    secondary = PcbAmber,
    onSecondary = CadVoid,
    secondaryContainer = PcbAmberDark,
    onSecondaryContainer = PcbAmber,
    tertiary = LayerBotCopper,
    onTertiary = CadVoid,
    background = CadVoid,
    onBackground = CadTextPrimary,
    surface = CadSurface,
    onSurface = CadTextPrimary,
    surfaceVariant = CadSurfaceElevated,
    onSurfaceVariant = CadTextSecondary,
    surfaceContainerLowest = CadVoid,
    surfaceContainerLow = CadSurface,
    surfaceContainer = CadSurfaceElevated,
    surfaceContainerHigh = CadSurfaceHigh,
    surfaceContainerHighest = CadBorder,
    outline = CadBorder,
    outlineVariant = LayerGridMajor,
    error = DrcError,
    onError = CadVoid
)

private val TraceCraftShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TraceCraftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TraceCraftDarkColorScheme,
        typography = TraceCraftTypography,
        shapes = TraceCraftShapes,
        content = content
    )
}
