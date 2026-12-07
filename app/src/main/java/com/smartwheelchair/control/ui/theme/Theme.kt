package com.smartwheelchair.control.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val palette = darkColorScheme(
    primary = AccentCyan,
    onPrimary = AppBackground,
    primaryContainer = Color(0xFF1D3C42),
    onPrimaryContainer = TextPrimary,
    secondary = AccentCyan,
    onSecondary = AppBackground,
    secondaryContainer = Color(0xFF24444A),
    onSecondaryContainer = TextPrimary,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = AppSurface,
    onSurface = TextPrimary,
    surfaceVariant = AppSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = AppDivider,
    outlineVariant = AppDivider,
    error = StatusRed
)

@Composable
fun HeadwayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = palette,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
