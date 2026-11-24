package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RouteBlue,
    onPrimary = PureWhite,
    primaryContainer = RouteBlueContainer,
    onPrimaryContainer = RouteBlueOnContainer,
    secondary = RouteBlueDark,
    onSecondary = PureWhite,
    secondaryContainer = SoftGreySurface,
    onSecondaryContainer = NavyText,
    tertiary = RouteBlue,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = NavyText,
    surface = PureWhite,
    onSurface = CharcoalText,
    surfaceVariant = SoftGreySurface,
    onSurfaceVariant = NeutralGrey,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftGreySurface,
    surfaceContainer = SubtleSurfaceVariant,
    outline = CardBorderGrey,
    outlineVariant = CardBorderGrey
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBluePrimary,
    onPrimary = DarkSurface,
    primaryContainer = DarkBlueContainer,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkBluePrimary,
    onSecondary = DarkSurface,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    background = DarkSurface,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkSurface,
    surfaceContainerLow = DarkSurfaceVariant,
    surfaceContainer = DarkSurfaceVariant,
    outline = ColorTokens.DarkOutline,
    outlineVariant = ColorTokens.DarkOutline
)

private object ColorTokens {
    val DarkOutline = androidx.compose.ui.graphics.Color(0xFF28354A)
}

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
