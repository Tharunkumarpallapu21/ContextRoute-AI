package com.example.data.model

enum class WizardTravelContext(
    val id: String,
    val label: String,
    val description: String
) {
    DAILY_COMMUTE(
        id = "daily_commute",
        label = "Daily Commute",
        description = "Regular home, office, or city routine commute"
    ),
    FAMILY_TRIP(
        id = "family_trip",
        label = "Family Trip",
        description = "Travelling with family & children; prefers comfortable stops"
    ),
    SOLO_TRAVEL(
        id = "solo_travel",
        label = "Solo Travel",
        description = "Independent travel with quick turnaround and flexible pace"
    ),
    EMERGENCY_URGENT(
        id = "emergency_urgent",
        label = "Emergency / Urgent",
        description = "Time-sensitive journey prioritising the most direct passage"
    ),
    NIGHT_TRAVEL(
        id = "night_travel",
        label = "Night Travel",
        description = "After-dark journey prioritising well-lit corridors & open amenities"
    ),
    SIGHTSEEING(
        id = "sightseeing",
        label = "Sightseeing",
        description = "Leisure travel, scenic detours, and celebrated landmarks"
    )
}

enum class WizardVehicleType(
    val id: String,
    val label: String,
    val description: String
) {
    TWO_WHEELER(
        id = "two_wheeler",
        label = "Two-Wheeler / Bike",
        description = "Motorcycles, scooters, and mopeds"
    ),
    CAR(
        id = "car",
        label = "Car / Hatchback",
        description = "Sedans, hatchbacks, and compact passenger cars"
    ),
    SUV(
        id = "suv",
        label = "SUV",
        description = "Compact & full-size SUVs with higher ground clearance"
    ),
    AUTO_CAB(
        id = "auto_cab",
        label = "Auto / Cab",
        description = "Three-wheeler autos and booked city taxis"
    ),
    BUS(
        id = "bus",
        label = "Public Bus",
        description = "State transport, private coach, and city transit buses"
    ),
    HEAVY_VEHICLE(
        id = "heavy_vehicle",
        label = "Heavy Vehicle",
        description = "Commercial trucks, tempo travellers, and heavy haulers"
    )
}

enum class WizardRoadPreference(
    val id: String,
    val label: String,
    val description: String
) {
    NATIONAL_HIGHWAYS(
        id = "highways",
        label = "National Highways",
        description = "Prioritise multi-lane expressways & NH corridors"
    ),
    SMOOTH_PAVED(
        id = "smooth_paved",
        label = "Smooth Paved Roads Only",
        description = "Avoid rough patches, potholes & unpaved detours"
    ),
    AVOID_NARROW_BROKEN(
        id = "avoid_narrow",
        label = "Avoid Narrow / Broken Roads",
        description = "Bypass narrow congested lanes and damaged shoulders"
    ),
    AVOID_STEEP_GHATS(
        id = "avoid_ghats",
        label = "Avoid Steep Ghats",
        description = "Avoid hairpin turns and steep mountain gradients"
    ),
    WELL_LIT_ROADS(
        id = "well_lit",
        label = "Well-Lit Roads Only",
        description = "Favour street-lit corridors and active commercial belts"
    )
}

enum class WizardRoutePriority(
    val id: String,
    val label: String,
    val description: String
) {
    SAFEST_ROUTE(
        id = "safest",
        label = "Safest Route",
        description = "Considers community reports, surface quality & road width"
    ),
    FASTEST_ROUTE(
        id = "fastest",
        label = "Fastest Route",
        description = "Shortest estimated provider travel time"
    ),
    AVOID_HEAVY_TRAFFIC(
        id = "avoid_traffic",
        label = "Avoid Heavy Traffic",
        description = "Prefers bypass corridors over choked urban centers"
    ),
    AVOID_TOLLS(
        id = "avoid_tolls",
        label = "Avoid Tolls",
        description = "Prefers non-toll state and district roads"
    ),
    FUEL_EFFICIENT(
        id = "fuel_efficient",
        label = "Fuel Efficient",
        description = "Steady cruising speeds with fewer stop-and-go points"
    )
}

data class RouteWizardState(
    val step: Int = 1,
    val selectedContext: WizardTravelContext = WizardTravelContext.DAILY_COMMUTE,
    val selectedVehicle: WizardVehicleType = WizardVehicleType.CAR,
    val roadPreferences: Set<WizardRoadPreference> = setOf(WizardRoadPreference.SMOOTH_PAVED),
    val routePriorities: Set<WizardRoutePriority> = setOf(WizardRoutePriority.FASTEST_ROUTE)
) {
    fun toTravelPreferencesState(): TravelPreferencesState {
        val purpose = when (selectedContext) {
            WizardTravelContext.DAILY_COMMUTE -> TravelPurpose.DAILY_COMMUTE
            WizardTravelContext.FAMILY_TRIP -> TravelPurpose.FAMILY_TRIP
            WizardTravelContext.SOLO_TRAVEL -> TravelPurpose.TOURISM
            WizardTravelContext.EMERGENCY_URGENT -> TravelPurpose.URGENT_TRAVEL
            WizardTravelContext.NIGHT_TRAVEL -> TravelPurpose.DAILY_COMMUTE
            WizardTravelContext.SIGHTSEEING -> TravelPurpose.TOURISM
        }

        val companions = when (selectedContext) {
            WizardTravelContext.FAMILY_TRIP -> setOf(TravellingWithOption.FAMILY)
            WizardTravelContext.SOLO_TRAVEL -> setOf(TravellingWithOption.SOLO)
            else -> emptySet()
        }

        val vehicle = when (selectedVehicle) {
            WizardVehicleType.TWO_WHEELER -> VehicleType.TWO_WHEELER
            WizardVehicleType.CAR -> VehicleType.CAR
            WizardVehicleType.SUV -> VehicleType.SUV
            WizardVehicleType.HEAVY_VEHICLE -> VehicleType.HEAVY_VEHICLE
            WizardVehicleType.AUTO_CAB -> VehicleType.AUTO_CAB
            WizardVehicleType.BUS -> VehicleType.BUS
        }

        val routePrefs = mutableSetOf<RoutePreferenceOption>()
        if (routePriorities.contains(WizardRoutePriority.AVOID_TOLLS)) {
            routePrefs.add(RoutePreferenceOption.AVOID_TOLLS)
        }
        if (roadPreferences.contains(WizardRoadPreference.SMOOTH_PAVED) ||
            roadPreferences.contains(WizardRoadPreference.AVOID_NARROW_BROKEN) ||
            routePriorities.contains(WizardRoutePriority.SAFEST_ROUTE)
        ) {
            routePrefs.add(RoutePreferenceOption.BETTER_ROAD_QUALITY)
        }
        if (routePriorities.contains(WizardRoutePriority.AVOID_HEAVY_TRAFFIC)) {
            routePrefs.add(RoutePreferenceOption.AVOID_HEAVY_TRAFFIC)
        }

        return TravelPreferencesState(
            selectedPurpose = purpose,
            travellingWith = companions,
            selectedVehicle = vehicle,
            routePreferences = routePrefs
        )
    }
}
