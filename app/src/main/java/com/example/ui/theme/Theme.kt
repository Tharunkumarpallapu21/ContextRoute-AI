package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9CC4FF),
    onPrimary = Color(0xFF082B59),
    primaryContainer = Color(0xFF183B69),
    onPrimaryContainer = Color(0xFFDCEAFF),
    secondary = Color(0xFFB3C9E6),
    onSecondary = Color(0xFF17304E),
    secondaryContainer = Color(0xFF253446),
    onSecondaryContainer = Color(0xFFE1EBF9),
    tertiary = Color(0xFF9CC4FF),
    onTertiary = Color(0xFF082B59),
    background = Color(0xFF10141B),
    onBackground = Color(0xFFF4F6FA),
    surface = Color(0xFF151B24),
    onSurface = Color(0xFFF4F6FA),
    surfaceVariant = Color(0xFF242D39),
    onSurfaceVariant = Color(0xFFB8C3D1),
    surfaceContainerLowest = Color(0xFF0C1016),
    surfaceContainerLow = Color(0xFF151B24),
    surfaceContainer = Color(0xFF1B222D),
    surfaceContainerHigh = Color(0xFF222B37),
    surfaceContainerHighest = Color(0xFF2C3745),
    surfaceBright = Color(0xFF303A48),
    surfaceDim = Color(0xFF10141B),
    surfaceTint = Color(0xFF9CC4FF),
    outline = Color(0xFF8492A4),
    outlineVariant = Color(0xFF354151),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF442326),
    onErrorContainer = Color(0xFFFFDAD6)
)

val ContextRouteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun ContextRouteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ContextRouteTypography,
        shapes = ContextRouteShapes,
        content = content
    )
}
