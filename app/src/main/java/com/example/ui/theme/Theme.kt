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
    primary = Color(0xFF087F6D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F4E9),
    onPrimaryContainer = Color(0xFF093B44),
    secondary = Color(0xFF093B44),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F1EE),
    onSecondaryContainer = Color(0xFF093B44),
    tertiary = Color(0xFF176B61),
    onTertiary = Color.White,
    background = Color(0xFFF5F8FA),
    onBackground = Color(0xFF101820),
    surface = Color.White,
    onSurface = Color(0xFF101820),
    surfaceVariant = Color(0xFFE8F0EF),
    onSurfaceVariant = Color(0xFF475C60),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F8FA),
    surfaceContainer = Color(0xFFEFF5F4),
    outline = Color(0xFF738984),
    outlineVariant = Color(0xFFC8D8D5),
    error = Color(0xFFB42318),
    onError = Color.White,
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF7A271A)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF91E6CC),
    onPrimary = Color(0xFF093B44),
    primaryContainer = Color(0xFF174D47),
    onPrimaryContainer = Color(0xFFD4F4E9),
    secondary = Color(0xFFB0D8D3),
    onSecondary = Color(0xFF093B44),
    secondaryContainer = Color(0xFF203A3C),
    onSecondaryContainer = Color(0xFFD5EFEB),
    tertiary = Color(0xFF91E6CC),
    onTertiary = Color(0xFF093B44),
    background = Color(0xFF101820),
    onBackground = Color(0xFFF1F7F6),
    surface = Color(0xFF15272C),
    onSurface = Color(0xFFF1F7F6),
    surfaceVariant = Color(0xFF20383B),
    onSurfaceVariant = Color(0xFFB4CCCA),
    surfaceContainerLowest = Color(0xFF101820),
    surfaceContainerLow = Color(0xFF192D31),
    surfaceContainer = Color(0xFF20383B),
    outline = Color(0xFF779895),
    outlineVariant = Color(0xFF385456),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val ContextRouteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
