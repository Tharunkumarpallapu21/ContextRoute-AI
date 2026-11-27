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
    AUTO(
        id = "auto",
        label = "Auto Rickshaw",
        description = "Three-wheeler passenger auto"
    ),
    TAXI(
        id = "taxi",
        label = "Taxi / Cab",
        description = "Passenger car taxi"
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
    LOW_CLEARANCE_ROADS(
        id = "low_clearance",
        label = "Avoid Low-Clearance Roads",
        description = "Avoid bridges and underpasses with insufficient vehicle clearance where verified data exists"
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
        label = "Consider Community Reports",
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
            WizardTravelContext.NIGHT_TRAVEL -> TravelPurpose.NIGHT_TRAVEL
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
            WizardVehicleType.AUTO -> VehicleType.AUTO
            WizardVehicleType.TAXI -> VehicleType.TAXI
            WizardVehicleType.BUS -> VehicleType.BUS
        }

        val routePrefs = mutableSetOf<RoutePreferenceOption>()
        if (routePriorities.contains(WizardRoutePriority.AVOID_TOLLS)) {
            routePrefs.add(RoutePreferenceOption.AVOID_TOLLS)
        }
        if (roadPreferences.contains(WizardRoadPreference.SMOOTH_PAVED) ||
            roadPreferences.contains(WizardRoadPreference.AVOID_NARROW_BROKEN)
        ) {
            routePrefs.add(RoutePreferenceOption.BETTER_ROAD_QUALITY)
        }
        if (routePriorities.contains(WizardRoutePriority.SAFEST_ROUTE)) {
            routePrefs.add(RoutePreferenceOption.CONSIDER_COMMUNITY_REPORTS)
        }
        if (routePriorities.contains(WizardRoutePriority.AVOID_HEAVY_TRAFFIC)) {
            routePrefs.add(RoutePreferenceOption.AVOID_HEAVY_TRAFFIC)
        }
        if (roadPreferences.contains(WizardRoadPreference.LOW_CLEARANCE_ROADS)) {
            routePrefs.add(RoutePreferenceOption.AVOID_LOW_CLEARANCE_ROADS)
        }

        return TravelPreferencesState(
            selectedPurpose = purpose,
            travellingWith = companions,
            selectedVehicle = vehicle,
            routePreferences = routePrefs,
            unsupportedSelections = buildSet {
                if (vehicle != VehicleType.CAR && vehicle != VehicleType.WALKING) add("The current OSRM service uses a generic driving profile; ${vehicle.label} restrictions are not validated.")
                if (vehicle == VehicleType.WALKING) add("The current configured OSRM service does not provide a walking profile.")
                if (routePriorities.contains(WizardRoutePriority.AVOID_HEAVY_TRAFFIC)) add("Live traffic data unavailable; traffic avoidance cannot currently change route ranking.")
                if (routePriorities.contains(WizardRoutePriority.AVOID_TOLLS)) add("Current routing provider cannot guarantee toll-free roads.")
                if (routePriorities.contains(WizardRoutePriority.SAFEST_ROUTE)) add("No verified safety ranking is available; community reports are unverified context only.")
                if (routePriorities.contains(WizardRoutePriority.FUEL_EFFICIENT)) add("Fuel-efficiency and stop-and-go data are unavailable.")
                if (selectedContext == WizardTravelContext.NIGHT_TRAVEL) add("Night travel is recorded, but verified road-lighting and open-facility data are unavailable.")
                if (selectedContext == WizardTravelContext.EMERGENCY_URGENT) add("Urgent travel uses a static route estimate; emergency dispatch and verified emergency-facility prioritization are not integrated.")
                if (roadPreferences.contains(WizardRoadPreference.NATIONAL_HIGHWAYS)) add("National-highway prioritization is not supported by the current route provider.")
                if (roadPreferences.contains(WizardRoadPreference.SMOOTH_PAVED) || roadPreferences.contains(WizardRoadPreference.AVOID_NARROW_BROKEN)) add("Verified road-surface and road-width data are unavailable.")
                if (roadPreferences.contains(WizardRoadPreference.LOW_CLEARANCE_ROADS)) add("Verified bridge and road clearance data are unavailable.")
                if (roadPreferences.contains(WizardRoadPreference.AVOID_STEEP_GHATS)) add("Verified gradient and ghat restriction data are unavailable.")
                if (roadPreferences.contains(WizardRoadPreference.WELL_LIT_ROADS)) add("Verified road-lighting data are unavailable.")
            }
        )
    }
}
