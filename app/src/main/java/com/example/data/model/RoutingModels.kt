package com.example.data.model

enum class DataSourceProvenance(val badgeLabel: String) {
    ACTUAL_PROVIDER("Provider data"),
    COMMUNITY_REPORTED("Community-reported"),
    LOCAL_DEMO("Local demo data"),
    UNAVAILABLE("Unavailable")
}

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
)

enum class LocationSourceKind {
    UNSET,
    CURRENT_GPS,
    SEARCH_RESULT,
    MAP_PICKER,
    LOCAL_DEMO
}

data class LocationSelection(
    val label: String = "",
    val subtitle: String? = null,
    val coordinates: GeoPoint? = null,
    val sourceKind: LocationSourceKind = LocationSourceKind.UNSET,
    val linkedDestinationId: String? = null,
    val isGeocodedName: Boolean = false
) {
    val isValid: Boolean
        get() = label.isNotBlank() && coordinates != null

    val hasLabelOnly: Boolean
        get() = label.isNotBlank() && coordinates == null
}

enum class LocationSearchTarget {
    STARTING_LOCATION,
    DESTINATION
}

data class GeocodedPlace(
    val id: String,
    val title: String,
    val subtitle: String,
    val coordinates: GeoPoint,
    val provenance: DataSourceProvenance,
    val linkedDestinationId: String? = null
)

sealed interface GeocodingResult {
    data class Success(
        val places: List<GeocodedPlace>,
        val note: String? = null
    ) : GeocodingResult

    data class Unavailable(val reason: String) : GeocodingResult
}

sealed interface ReverseGeocodeResult {
    data class Success(
        val displayName: String,
        val subtitle: String
    ) : ReverseGeocodeResult

    data class Unavailable(val reason: String) : ReverseGeocodeResult
}

data class RouteStep(
    val instruction: String,
    val roadName: String,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val maneuverLocation: GeoPoint?
)

data class RouteTrafficSegment(
    val points: List<GeoPoint>,
    val trafficLevel: String = "unavailable"
)

data class RouteAlternative(
    val routeId: String,
    val routeLabel: String,
    val geometry: List<GeoPoint>,
    val distanceKm: Double,
    val durationMinutes: Int,
    val characteristics: List<String>,
    val highwayNames: List<String>,
    val tollNote: String?,
    val roadConditionNote: String?,
    val suitabilityReasons: List<String>,
    val preferenceCaveats: List<String>,
    val nearbyHazards: List<HazardReport>,
    val steps: List<RouteStep>,
    val provenance: DataSourceProvenance,
    val trafficSegments: List<RouteTrafficSegment> = emptyList()
)

sealed interface RoutingResult {
    data class Success(
        val routes: List<RouteAlternative>,
        val providerName: String,
        val profileUsed: String
    ) : RoutingResult

    data class Unavailable(
        val title: String,
        val reason: String
    ) : RoutingResult
}

enum class SearchEntryKind {
    START_LOCATION,
    DESTINATION,
    ROUTE_PAIR
}

data class RecentSearchEntry(
    val entryId: String,
    val kind: SearchEntryKind,
    val primaryLabel: String,
    val secondaryLabel: String,
    val latitude: Double?,
    val longitude: Double?,
    val startLabel: String? = null,
    val startLat: Double? = null,
    val startLon: Double? = null,
    val destinationId: String? = null,
    val timestampMillis: Long
)
