package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CareerOsDarkColorScheme = darkColorScheme(
    primary = OsCyan,
    onPrimary = OsCanvas,
    primaryContainer = OsCyanDim,
    onPrimaryContainer = OsCyan,
    secondary = OsIndigo,
    onSecondary = OsCanvas,
    secondaryContainer = OsIndigoDim,
    onSecondaryContainer = OsIndigo,
    tertiary = OsEmerald,
    onTertiary = OsCanvas,
    tertiaryContainer = OsEmeraldDim,
    onTertiaryContainer = OsEmerald,
    background = OsCanvas,
    onBackground = OsTextPrimary,
    surface = OsSurfaceSolid,
    onSurface = OsTextPrimary,
    surfaceVariant = OsSurfaceGlass,
    onSurfaceVariant = OsTextSecondary,
    surfaceContainerLowest = OsCanvas,
    surfaceContainerLow = OsSurfaceSolid,
    surfaceContainer = OsSurfaceSolid,
    surfaceContainerHigh = OsSurfaceElevated,
    outline = OsBorder,
    outlineVariant = OsBorderBright,
    error = OsRose,
    onError = OsCanvas,
    errorContainer = OsRoseDim,
    onErrorContainer = OsRose
)

private val CareerOsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CareerOsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CareerOsDarkColorScheme,
        typography = Typography,
        shapes = CareerOsShapes,
        content = content
    )
}
