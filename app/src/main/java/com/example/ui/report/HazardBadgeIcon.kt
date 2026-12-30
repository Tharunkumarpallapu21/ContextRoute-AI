package com.example.ui.report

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
import com.example.ui.assets.PremiumAsset
import com.example.ui.assets.PremiumImage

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

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = background
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (displaySeverity == ReportSeverity.CONFIRMED) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = category.label,
                    tint = foreground,
                    modifier = Modifier.size(size * 0.55f)
                )
            } else {
                val premiumAsset = when (category) {
                    ReportCategory.POTHOLE -> PremiumAsset.HAZARD_POTHOLE
                    ReportCategory.DAMAGED_ROAD -> PremiumAsset.HAZARD_DAMAGED_ROAD
                    ReportCategory.ROAD_CONSTRUCTION -> PremiumAsset.HAZARD_ROADWORKS
                    ReportCategory.WATERLOGGING -> PremiumAsset.HAZARD_WATERLOGGING
                    ReportCategory.ACCIDENT_OBSTRUCTION -> PremiumAsset.HAZARD_ACCIDENT
                    ReportCategory.FALLEN_TREE -> PremiumAsset.HAZARD_FALLEN_TREE
                    ReportCategory.ROAD_BLOCKAGE -> PremiumAsset.HAZARD_ROAD_BLOCKAGE
                    ReportCategory.CONGESTION -> PremiumAsset.HAZARD_CONGESTION
                    ReportCategory.UNSAFE_UNLIT_STRETCH -> PremiumAsset.HAZARD_UNLIT_STRETCH
                    ReportCategory.LANE_CLOSURE -> PremiumAsset.HAZARD_LANE_CLOSURE
                    ReportCategory.OBJECT_ON_ROAD -> PremiumAsset.HAZARD_OBJECT_ON_ROAD
                    ReportCategory.LOW_VISIBILITY -> PremiumAsset.HAZARD_LOW_VISIBILITY
                    ReportCategory.OTHER_HAZARD -> PremiumAsset.HAZARD_OTHER
                }
                PremiumImage(
                    asset = premiumAsset,
                    contentDescription = category.label,
                    modifier = Modifier.size(size * 0.65f)
                )
            }
        }
    }
}
