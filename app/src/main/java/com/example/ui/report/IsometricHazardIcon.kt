package com.example.ui.report

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.HazardCategory

@DrawableRes
internal fun hazardIllustrationResource(category: HazardCategory): Int = when (category) {
        HazardCategory.POTHOLE -> R.drawable.hazard_iso_pothole
        HazardCategory.DAMAGED_ROAD -> R.drawable.hazard_iso_damaged_road
        HazardCategory.ROAD_CONSTRUCTION -> R.drawable.hazard_iso_road_construction
        HazardCategory.WATERLOGGING -> R.drawable.hazard_iso_waterlogging
        HazardCategory.ACCIDENT_OBSTRUCTION -> R.drawable.hazard_iso_accident_obstruction
        HazardCategory.FALLEN_TREE -> R.drawable.hazard_iso_fallen_tree
        HazardCategory.ROAD_BLOCKAGE -> R.drawable.hazard_iso_road_blockage
        HazardCategory.CONGESTION -> R.drawable.hazard_iso_congestion
        HazardCategory.UNSAFE_UNLIT_STRETCH -> R.drawable.hazard_iso_unsafe_unlit_stretch
        HazardCategory.LANE_CLOSURE -> R.drawable.hazard_iso_lane_closure
        HazardCategory.OBJECT_ON_ROAD -> R.drawable.hazard_iso_object_on_road
        HazardCategory.LOW_VISIBILITY -> R.drawable.hazard_iso_low_visibility
        HazardCategory.OTHER_HAZARD -> R.drawable.hazard_iso_other_hazard
}

/** Original layered road illustrations. Keep standard glyphs for map markers and actions. */
@Composable
fun IsometricHazardIcon(category: HazardCategory, modifier: Modifier = Modifier) {
    Image(painterResource(hazardIllustrationResource(category)), contentDescription = null,
        modifier = modifier, contentScale = ContentScale.Fit)
}
