package com.example.data.repository

import com.example.data.model.ManualCityLocation
import com.example.data.model.NearbyFacilityCategory
import com.example.data.model.NearbyPlace

interface NearbyRepository {
    fun getManualCities(): List<ManualCityLocation>
    fun getAllNearbyPlaces(): List<NearbyPlace>
}

class LocalNearbyRepository : NearbyRepository {

    private val cities = listOf(
        ManualCityLocation("city_delhi", "New Delhi", "Delhi", 28.6139, 77.2090),
        ManualCityLocation("city_mumbai", "Mumbai", "Maharashtra", 19.0760, 72.8777),
        ManualCityLocation("city_bengaluru", "Bengaluru", "Karnataka", 12.9716, 77.5946),
        ManualCityLocation("city_hyderabad", "Hyderabad", "Telangana", 17.3850, 78.4867),
        ManualCityLocation("city_chennai", "Chennai", "Tamil Nadu", 13.0827, 80.2707),
        ManualCityLocation("city_jaipur", "Jaipur", "Rajasthan", 26.9124, 75.7873),
        ManualCityLocation("city_agra", "Agra", "Uttar Pradesh", 27.1767, 78.0081),
        ManualCityLocation("city_varanasi", "Varanasi", "Uttar Pradesh", 25.3176, 82.9739),
        ManualCityLocation("city_tirupati", "Tirupati", "Andhra Pradesh", 13.6288, 79.4192),
        ManualCityLocation("city_kochi", "Kochi", "Kerala", 9.9312, 76.2673),
        ManualCityLocation("city_kolkata", "Kolkata", "West Bengal", 22.5726, 88.3639)
    )

    // No verified nearby-place provider is configured in the Android app yet.
    // Keep this result empty rather than showing invented businesses or facilities.

    override fun getManualCities(): List<ManualCityLocation> = cities

    override fun getAllNearbyPlaces(): List<NearbyPlace> = emptyList()
}
