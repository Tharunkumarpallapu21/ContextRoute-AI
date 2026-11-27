package com.example.data.model

enum class TravelPurpose(val id: String, val label: String) {
    DAILY_COMMUTE("daily_commute", "Daily Commute"),
    TOURISM("tourism", "Tourism"),
    PILGRIMAGE("pilgrimage", "Pilgrimage"),
    FAMILY_TRIP("family_trip", "Family Trip"),
    WORK("work", "Work"),
    URGENT_TRAVEL("urgent_travel", "Urgent Travel"),
    NIGHT_TRAVEL("night_travel", "Night Travel")
}

enum class TravellingWithOption(val id: String, val label: String) {
    SOLO("solo", "Solo"),
    FAMILY("family", "Family"),
    FRIENDS("friends", "Friends"),
    SENIORS("seniors", "Seniors"),
    CHILDREN("children", "Children"),
    GROUP("group", "Group")
}

enum class AssistanceRequirement(
    val id: String,
    val label: String,
    val clarification: String
) {
    ACCESSIBILITY(
        id = "accessibility",
        label = "Accessibility",
        clarification = "Optional context; the current route provider does not supply verified step-free or accessible-facility data."
    ),
    MOBILITY_SUPPORT(
        id = "mobility_support",
        label = "Mobility Support",
        clarification = "Verified walking transfers, gradients and mobility-access data are unavailable from the current provider."
    ),
    SENIOR_SUPPORT(
        id = "senior_support",
        label = "Senior Support",
        clarification = "A verified senior-accessibility, seating and rest-stop dataset is not configured."
    ),
    CHILD_ASSISTANCE(
        id = "child_assistance",
        label = "Child Assistance",
        clarification = "A verified family-friendly rest-area dataset is not configured."
    ),
    PREGNANCY_SUPPORT(
        id = "pregnancy_support",
        label = "Pregnancy Support",
        clarification = "Optional travel-context flag. The current routing provider does not supply pregnancy-specific facilities or medical guidance."
    ),
    OTHER_SUPPORT(
        id = "other_support",
        label = "Other Support",
        clarification = "General journey assistance preference."
    )
}

enum class VehicleType(val id: String, val label: String) {
    TWO_WHEELER("two_wheeler", "Two-Wheeler"),
    CAR("car", "Car"),
    AUTO("auto", "Auto"),
    TAXI("taxi", "Taxi"),
    BUS("bus", "Bus"),
    SUV("suv", "SUV"),
    HEAVY_VEHICLE("heavy_vehicle", "Heavy Vehicle"),
    WALKING("walking", "Walking")
}

enum class RoutePreferenceOption(
    val id: String,
    val label: String,
    val clarification: String,
    val requiresMotorVehicle: Boolean
) {
    AVOID_TOLLS(
        id = "avoid_tolls",
        label = "Avoid Tolls",
        clarification = "Toll data is unavailable from the current provider; this preference may not change route order.",
        requiresMotorVehicle = true
    ),
    AVOID_HIGHWAYS(
        id = "avoid_highways",
        label = "Avoid Highways",
        clarification = "Uses identified road references only; missing references do not prove a route avoids highways.",
        requiresMotorVehicle = true
    ),
    AVOID_LOW_CLEARANCE_ROADS(
        id = "avoid_low_clearance_roads",
        label = "Avoid Low-Clearance Roads",
        clarification = "Verified bridge and road clearance data is unavailable from the current provider.",
        requiresMotorVehicle = true
    ),
    AVOID_HEAVY_TRAFFIC(
        id = "avoid_traffic",
        label = "Avoid Heavy Traffic",
        clarification = "Traffic-aware routing is unavailable unless a live traffic source is configured.",
        requiresMotorVehicle = true
    ),
    CONSIDER_COMMUNITY_REPORTS(
        id = "consider_community_reports",
        label = "Consider Community Reports",
        clarification = "Shows community-submitted reports as unverified context; does not certify route safety.",
        requiresMotorVehicle = false
    ),
    BETTER_ROAD_QUALITY(
        id = "better_road_quality",
        label = "Better Road Quality",
        clarification = "Verified surface and lighting evidence is not available from the current provider.",
        requiresMotorVehicle = false
    ),
    ACCESSIBILITY_SUPPORT(
        id = "accessibility_support",
        label = "Accessibility Support",
        clarification = "Verified accessibility audit data is not available from the current provider.",
        requiresMotorVehicle = false
    )
}

data class TravelPreferencesState(
    val selectedPurpose: TravelPurpose? = null,
    val travellingWith: Set<TravellingWithOption> = emptySet(),
    val assistanceRequirements: Set<AssistanceRequirement> = emptySet(),
    val selectedVehicle: VehicleType? = null,
    val routePreferences: Set<RoutePreferenceOption> = emptySet(),
    val selectedProfileId: String? = null,
    val unsupportedSelections: Set<String> = emptySet()
)
