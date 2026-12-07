package com.smartwheelchair.control.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val palette = darkColorScheme(
    primary = AccentCyan,
    onPrimary = AppBackground,
    secondary = AccentCyan,
    onSecondary = AppBackground,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = AppSurface,
    onSurface = TextPrimary,
    surfaceVariant = AppSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = AppDivider,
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
