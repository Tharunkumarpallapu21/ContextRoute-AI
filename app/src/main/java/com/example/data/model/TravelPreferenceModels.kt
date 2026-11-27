package com.example.data.model

enum class TravelPurpose(val id: String, val label: String) {
    DAILY_COMMUTE("daily_commute", "Daily Commute"),
    TOURISM("tourism", "Tourism"),
    PILGRIMAGE("pilgrimage", "Pilgrimage"),
    FAMILY_TRIP("family_trip", "Family Trip"),
    WORK("work", "Work"),
    URGENT_TRAVEL("urgent_travel", "Urgent Travel")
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
        clarification = "Prioritises step-free paths and accessible facilities where available."
    ),
    MOBILITY_SUPPORT(
        id = "mobility_support",
        label = "Mobility Support",
        clarification = "Prefers shorter walking transfers and gentle gradients."
    ),
    SENIOR_SUPPORT(
        id = "senior_support",
        label = "Senior Support",
        clarification = "Highlights calmer stops and seating-friendly halts."
    ),
    CHILD_ASSISTANCE(
        id = "child_assistance",
        label = "Child Assistance",
        clarification = "Considers family-friendly rest areas along the journey."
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
        clarification = "Prefers non-toll roads instead of ₹ toll plazas.",
        requiresMotorVehicle = true
    ),
    AVOID_HIGHWAYS(
        id = "avoid_highways",
        label = "Avoid Highways",
        clarification = "Prefers city or state roads over national expressways.",
        requiresMotorVehicle = true
    ),
    BETTER_ROAD_QUALITY(
        id = "better_road_quality",
        label = "Better Road Quality",
        clarification = "Prefers smoother paved roads and well-lit corridors.",
        requiresMotorVehicle = false
    ),
    ACCESSIBILITY_SUPPORT(
        id = "accessibility_support",
        label = "Accessibility Support",
        clarification = "Highlights accessible crossings and step-free approaches.",
        requiresMotorVehicle = false
    )
}

data class TravelPreferencesState(
    val selectedPurpose: TravelPurpose? = null,
    val travellingWith: Set<TravellingWithOption> = emptySet(),
    val assistanceRequirements: Set<AssistanceRequirement> = emptySet(),
    val selectedVehicle: VehicleType? = null,
    val routePreferences: Set<RoutePreferenceOption> = emptySet(),
    val selectedProfileId: String? = null
)
