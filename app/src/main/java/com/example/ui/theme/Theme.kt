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
    outline = Color(0xFF7285A0),
    outlineVariant = Color(0xFFC9D8ED),
    error = Color(0xFFB42318),
    onError = Color.White,
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF7A271A)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9CCAFF),
    onPrimary = Color(0xFF092C64),
    primaryContainer = Color(0xFF174B91),
    onPrimaryContainer = Color(0xFFEAF3FF),
    secondary = Color(0xFFB2D1FF),
    onSecondary = Color(0xFF092C64),
    secondaryContainer = Color(0xFF203753),
    onSecondaryContainer = Color(0xFFDCEAFF),
    tertiary = Color(0xFF9CCAFF),
    onTertiary = Color(0xFF092C64),
    background = Color(0xFF101C32),
    onBackground = Color(0xFFF1F6FF),
    surface = Color(0xFF14243C),
    onSurface = Color(0xFFF1F6FF),
    surfaceVariant = Color(0xFF203550),
    onSurfaceVariant = Color(0xFFB4C9E6),
    surfaceContainerLowest = Color(0xFF101C32),
    surfaceContainerLow = Color(0xFF192C47),
    surfaceContainer = Color(0xFF203550),
    outline = Color(0xFF8398B5),
    outlineVariant = Color(0xFF3A506E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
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
