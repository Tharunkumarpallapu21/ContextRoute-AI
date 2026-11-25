package com.example.ui.report

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CarCrash
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Flood
import androidx.compose.material.icons.outlined.Nature
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.RemoveRoad
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.Traffic
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.HazardCategory

enum class ReportSeverity {
    HIGH_RISK,
    CAUTION,
    CONFIRMED
}

enum class ReportCategory(
    val hazardCategory: HazardCategory,
    val label: String,
    val icon: ImageVector,
    val severity: ReportSeverity
) {
    POTHOLE(HazardCategory.POTHOLE, "Pothole", Icons.Outlined.Terrain, ReportSeverity.CAUTION),
    DAMAGED_ROAD(HazardCategory.DAMAGED_ROAD, "Damaged Road", Icons.Outlined.ReportProblem, ReportSeverity.CAUTION),
    ROAD_CONSTRUCTION(HazardCategory.ROAD_CONSTRUCTION, "Roadworks", Icons.Outlined.Construction, ReportSeverity.CAUTION),
    WATERLOGGING(HazardCategory.WATERLOGGING, "Flooded Road", Icons.Outlined.Flood, ReportSeverity.CAUTION),
    ACCIDENT_OBSTRUCTION(HazardCategory.ACCIDENT_OBSTRUCTION, "Crash / Obstruction", Icons.Outlined.CarCrash, ReportSeverity.HIGH_RISK),
    FALLEN_TREE(HazardCategory.FALLEN_TREE, "Fallen Tree", Icons.Outlined.Nature, ReportSeverity.CAUTION),
    ROAD_BLOCKAGE(HazardCategory.ROAD_BLOCKAGE, "Road Blockage", Icons.Outlined.Block, ReportSeverity.HIGH_RISK),
    CONGESTION(HazardCategory.CONGESTION, "Congestion", Icons.Outlined.Traffic, ReportSeverity.HIGH_RISK),
    UNSAFE_UNLIT_STRETCH(HazardCategory.UNSAFE_UNLIT_STRETCH, "Unsafe / Unlit Stretch", Icons.Outlined.NightlightRound, ReportSeverity.HIGH_RISK),
    LANE_CLOSURE(HazardCategory.LANE_CLOSURE, "Lane Closure", Icons.Outlined.RemoveRoad, ReportSeverity.CAUTION),
    OBJECT_ON_ROAD(HazardCategory.OBJECT_ON_ROAD, "Object on Road", Icons.Outlined.WarningAmber, ReportSeverity.CAUTION),
    LOW_VISIBILITY(HazardCategory.LOW_VISIBILITY, "Low Visibility", Icons.Outlined.VisibilityOff, ReportSeverity.CAUTION),
    OTHER_HAZARD(HazardCategory.OTHER_HAZARD, "Other Hazard", Icons.Outlined.WarningAmber, ReportSeverity.CAUTION);

    companion object {
        fun from(category: HazardCategory): ReportCategory =
            entries.first { it.hazardCategory == category }
    }
}
