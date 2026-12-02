package com.example.data.model

import androidx.annotation.DrawableRes

enum class ExploreCategoryType(
    val id: String,
    val title: String,
    val subtitle: String,
    val bannerDescription: String,
    @DrawableRes val imageRes: Int
) {
    TOURIST_PLACES(
        id = "tourist_places",
        title = "Tourist Places",
        subtitle = "Explore iconic landmarks across India.",
        bannerDescription = "Iconic monuments, scenic viewpoints, and celebrated cultural landmarks.",
        imageRes = com.example.R.drawable.img_dest_taj_mahal
    ),
    TEMPLES_PILGRIMAGE(
        id = "temples_pilgrimage",
        title = "Temples & Pilgrimage",
        subtitle = "Explore spiritual destinations across India.",
        bannerDescription = "Historic temples, sacred river ghats, and revered pilgrimage towns.",
        imageRes = com.example.R.drawable.img_cat_temples
    ),
    HILL_STATIONS(
        id = "hill_stations",
        title = "Hill Stations",
        subtitle = "Cool mountain retreats and misty valleys.",
        bannerDescription = "Scenic Himalayan, Western Ghats, and Eastern Ghats hill towns.",
        imageRes = com.example.R.drawable.img_cat_hill_stations
    ),
    BEACHES(
        id = "beaches",
        title = "Beaches",
        subtitle = "Coastal stretches and island shores.",
        bannerDescription = "Sandy shorelines, coastal bays, and calm island beaches across India.",
        imageRes = com.example.R.drawable.img_cat_beaches
    ),
    WATERFALLS(
        id = "waterfalls",
        title = "Waterfalls",
        subtitle = "Cascading falls and forested valleys.",
        bannerDescription = "Natural waterfalls nestled in lush hills and monsoon forests.",
        imageRes = com.example.R.drawable.img_cat_waterfalls
    ),
    HISTORICAL_PLACES(
        id = "historical_places",
        title = "Historical Places",
        subtitle = "Centuries-old monuments and ancient sites.",
        bannerDescription = "Archaeological complexes, ancient carvings, and architectural landmarks.",
        imageRes = com.example.R.drawable.img_cat_historical
    ),
    FORTS_HERITAGE(
        id = "forts_heritage",
        title = "Forts & Heritage",
        subtitle = "Royal citadels, palaces, and heritage sites.",
        bannerDescription = "Hilltop forts, royal palaces, and living heritage precincts.",
        imageRes = com.example.R.drawable.img_cat_forts
    ),
    NATURE_WILDLIFE(
        id = "nature_wildlife",
        title = "Nature & Wildlife",
        subtitle = "National parks, reserves, and forests.",
        bannerDescription = "Protected forests, wildlife sanctuaries, and scenic biodiversity reserves.",
        imageRes = com.example.R.drawable.img_cat_wildlife
    ),
    LAKES_PARKS(
        id = "lakes_parks",
        title = "Lakes & Parks",
        subtitle = "Peaceful waterfronts and green gardens.",
        bannerDescription = "Scenic lakes, botanical gardens, and serene public waterfront parks.",
        imageRes = com.example.R.drawable.img_cat_lakes_parks
    ),
    WEEKEND_GETAWAYS(
        id = "weekend_getaways",
        title = "Weekend Getaways",
        subtitle = "Short refreshing escapes from major cities.",
        bannerDescription = "Accessible scenic drives, hillside retreats, and short-break towns.",
        imageRes = com.example.R.drawable.img_cat_weekend_getaways
    ),
    FAMILY_DESTINATIONS(
        id = "family_destinations",
        title = "Family Destinations",
        subtitle = "Welcoming spots suited for all age groups.",
        bannerDescription = "Clean parks, heritage promenades, and easy-to-visit family places.",
        imageRes = com.example.R.drawable.img_cat_family
    ),
    NEARBY_PLACES(
        id = "nearby_places",
        title = "Nearby Places",
        subtitle = "Explore attractions and essential stops nearby.",
        bannerDescription = "Local landmarks, food stops, hospitals, fuel, and parking around your location.",
        imageRes = com.example.R.drawable.img_cat_nearby
    )
}

enum class IndiaRegion(val label: String) {
    NORTH("North India"),
    SOUTH("South India"),
    WEST("West India"),
    EAST("East & Northeast"),
    CENTRAL("Central India")
}

data class Destination(
    val destinationId: String,
    val destinationName: String,
    val category: ExploreCategoryType,
    val additionalCategories: List<ExploreCategoryType> = emptyList(),
    val city: String,
    val state: String,
    val region: IndiaRegion,
    val shortIntroduction: String,
    val description: String,
    @DrawableRes val images: List<Int>,
    val highlights: List<String>,
    val latitude: Double,
    val longitude: Double,
    val nearbyAttractions: List<String> = emptyList(),
    val facilities: List<String>? = null,
    val accessibilityInformation: String? = null,
    val travelNotes: String? = null,
    val popularityMetadata: String? = null,
    val isFeatured: Boolean = false,
    val isFamilyFriendly: Boolean = false,
    val isDemoData: Boolean = true
) {
    fun matchesCategory(target: ExploreCategoryType): Boolean {
        return category == target || additionalCategories.contains(target)
    }

    val cityAndState: String
        get() = if (city.equals(state, ignoreCase = true)) state else "$city, $state"
}

sealed interface SearchSuggestionItem {
    data class DestinationMatch(val destination: Destination) : SearchSuggestionItem
    data class CategoryMatch(val category: ExploreCategoryType) : SearchSuggestionItem
}

enum class NearbyFacilityCategory(val label: String) {
    ALL("All"),
    TOURIST_ATTRACTIONS("Tourist Attractions"),
    RESTAURANTS_FOOD("Restaurants & Food"),
    HOTELS("Hotels"),
    HOSPITALS("Hospitals"),
    FUEL_STATIONS("Fuel Stations"),
    PARKING("Parking"),
    ATMS("ATMs & Banks"),
    PHARMACIES("Pharmacies"),
    TEMPLES("Temples & Worship"),
    RAILWAY_STATIONS("Railway Stations"),
    BUS_STATIONS("Bus Stations"),
    OTHER_FACILITIES("Other Facilities")
}

data class ManualCityLocation(
    val id: String,
    val cityName: String,
    val state: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayName: String get() = "$cityName, $state"
}

data class NearbyPlace(
    val placeId: String,
    val name: String,
    val category: NearbyFacilityCategory,
    val address: String,
    val city: String,
    val state: String,
    val latitude: Double,
    val longitude: Double,
    val linkedDestinationId: String? = null,
    val facilityNote: String? = null,
    val isDemoData: Boolean = true
)

