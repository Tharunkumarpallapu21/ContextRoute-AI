package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

// Approved ContextRoute premium visual language. Keep map/traffic semantic colors separate.
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF005BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF3FF),
    onPrimaryContainer = Color(0xFF092C64),
    secondary = Color(0xFF092C64),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EEFC),
    onSecondaryContainer = Color(0xFF092C64),
    tertiary = Color(0xFF1254B5),
    onTertiary = Color.White,
    background = Color(0xFFF5F8FC),
    onBackground = Color(0xFF101C32),
    surface = Color.White,
    onSurface = Color(0xFF101C32),
    surfaceVariant = Color(0xFFE8F0FA),
    onSurfaceVariant = Color(0xFF465873),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F8FC),
    surfaceContainer = Color(0xFFEFF4FC),
    surfaceContainerHigh = Color(0xFFE9EFF7),
    surfaceContainerHighest = Color(0xFFE1E9F4),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDCE4EF),
    surfaceTint = Color(0xFF005BDB),
    outline = Color(0xFF7285A0),
    outlineVariant = Color(0xFFC9D8ED),
    error = Color(0xFFB42318),
    onError = Color.White,
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF7A271A)
)

val ContextRouteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun ContextRouteTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Retain the old argument for source compatibility with screenshot/test callers.
    val colorScheme = LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ContextRouteTypography,
        shapes = ContextRouteShapes,
        content = content
    )
}
