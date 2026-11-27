package com.example.data.model

import java.util.UUID

enum class HazardCategory(
    val id: String,
    val label: String,
    val shortDescription: String
) {
    POTHOLE("pothole", "Pothole", "Deep pothole or uneven surface crater"),
    DAMAGED_ROAD("damaged_road", "Damaged Road", "Broken asphalt, cracks, or eroded shoulder"),
    ROAD_CONSTRUCTION("road_construction", "Road Construction", "Barricades, metro/flyover work, or lane narrowing"),
    WATERLOGGING("waterlogging", "Waterlogging", "Flooded stretch or standing rainwater"),
    ACCIDENT_OBSTRUCTION("accident_obstruction", "Accident-related Obstruction", "Collision debris or stalled vehicles"),
    FALLEN_TREE("fallen_tree", "Fallen Tree", "Tree or branch blocking the carriageway"),
    ROAD_BLOCKAGE("road_blockage", "Road Blockage", "Closed road, diversion, or blocked lane"),
    CONGESTION("congestion", "Congestion", "Heavy or slow-moving traffic"),
    UNSAFE_UNLIT_STRETCH("unsafe_unlit_stretch", "Unsafe / Unlit Stretch", "Poorly lit or unsafe road segment"),
    LANE_CLOSURE("lane_closure", "Lane Closure", "One or more lanes closed"),
    OBJECT_ON_ROAD("object_on_road", "Object on Road", "Debris or an object obstructing the road"),
    LOW_VISIBILITY("low_visibility", "Low Visibility", "Fog or other conditions reducing visibility"),
    OTHER_HAZARD("other_hazard", "Other Hazard", "Any other safety or road condition concern")
}

enum class HazardLocalStatus(val label: String) {
    SUBMITTED("Submitted"),
    SAVED_LOCALLY("Saved Locally"),
    PENDING_SYNC("Pending Sync"),
    FAILED("Failed")
}

data class HazardReport(
    val reportId: String,
    val hazardType: HazardCategory,
    val description: String,
    val latitude: Double?,
    val longitude: Double?,
    val locationName: String,
    val photoPath: String?,
    val createdAtMillis: Long,
    val localStatus: HazardLocalStatus,
    val syncStatusLabel: String,
    val backendReportId: String? = null,
    val idempotencyKey: String = UUID.nameUUIDFromBytes(reportId.toByteArray()).toString(),
    val verificationStatus: String? = null,
    val source: String? = null,
    val distanceMeters: Double? = null,
    val expiresAtMillis: Long? = null,
    val feedFreshness: String? = null
)
