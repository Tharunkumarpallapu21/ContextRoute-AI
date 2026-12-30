package com.example.ui.theme

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val RouteHeader = Brush.verticalGradient(listOf(RouteBlueDark, Color(0xFF1565C0)))
val MapHeader = Brush.verticalGradient(
    0f to RouteBlueDark,
    0.36f to Color(0xEB1565C0),
    1f to Color.Transparent
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun routeHeaderColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent,
    navigationIconContentColor = PureWhite,
    titleContentColor = PureWhite,
    actionIconContentColor = PureWhite
)
