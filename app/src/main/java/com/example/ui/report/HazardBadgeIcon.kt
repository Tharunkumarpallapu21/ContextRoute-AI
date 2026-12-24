package com.example.ui.report

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CautionAmber = Color(0xFFF59E0B)
private val ConfirmedGreen = Color(0xFF16A34A)

@Composable
fun HazardBadgeIcon(
    category: ReportCategory,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    displaySeverity: ReportSeverity = category.severity
) {
    val colors = MaterialTheme.colorScheme
    val background = when (displaySeverity) {
        ReportSeverity.HIGH_RISK -> colors.error
        ReportSeverity.CAUTION -> CautionAmber
        ReportSeverity.CONFIRMED -> ConfirmedGreen
    }
    val foreground = when (displaySeverity) {
        ReportSeverity.HIGH_RISK -> colors.onError
        ReportSeverity.CONFIRMED -> colors.onPrimary
        ReportSeverity.CAUTION -> colors.onSurface
    }
    val icon = if (displaySeverity == ReportSeverity.CONFIRMED) {
        Icons.Rounded.Check
    } else {
        category.icon
    }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(2.dp, background)
    ) {
        Box(Modifier.semantics { contentDescription = category.label }, contentAlignment = Alignment.Center) {
            IsometricHazardIcon(category.hazardCategory, Modifier.size(size * 0.88f))
            if (displaySeverity == ReportSeverity.CONFIRMED) {
                Surface(modifier = Modifier.align(Alignment.BottomEnd).size(size * 0.32f),
                    shape = CircleShape, color = ConfirmedGreen) {
                    Icon(Icons.Rounded.Check, contentDescription = "Confirmed", tint = Color.White)
                }
            }
        }
    }
}
