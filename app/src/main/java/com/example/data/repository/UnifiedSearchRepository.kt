package com.example.data.repository

import com.example.data.local.LocationHelper
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.NearbyFacilityCategory
import com.example.data.provider.GeocodingProvider
import com.example.data.provider.LocalIndiaDirectorySearch
import com.example.data.provider.OverpassNearbyProvider
import com.example.data.provider.PhotonGeocodingProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class UnifiedSearchRepository(
    private val photonProvider: GeocodingProvider = PhotonGeocodingProvider(),
    private val overpassProvider: OverpassNearbyProvider = OverpassNearbyProvider(),
    private val localDirectory: LocalIndiaDirectorySearch = LocalIndiaDirectorySearch()
) {

    suspend fun searchUnified(
        query: String,
        locationBias: GeoPoint? = null,
        selectedCategory: NearbyFacilityCategory? = null,
        maxResults: Int = 12
    ): GeocodingResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()

        if (trimmed.length < 2 && selectedCategory == null) {
            val localDefault = localDirectory.searchLocalPlaces("")
            return@withContext GeocodingResult.Success(localDefault.take(maxResults))
        }

        coroutineScope {
            val photonDeferred = async {
                if (trimmed.length >= 2) {
                    photonProvider.searchIndiaWithBias(trimmed, locationBias)
                } else {
                    GeocodingResult.Success(emptyList())
                }
            }

            val overpassDeferred = async {
                if (selectedCategory != null && selectedCategory != NearbyFacilityCategory.ALL && locationBias != null) {
                    overpassProvider.fetchNearbyPois(locationBias, selectedCategory)
                } else if (isCategoryKeyword(trimmed) && locationBias != null) {
                    val cat = mapKeywordToCategory(trimmed)
                    if (cat != null) {
                        overpassProvider.fetchNearbyPois(locationBias, cat)
                    } else {
                        GeocodingResult.Success(emptyList())
                    }
                } else {
                    GeocodingResult.Success(emptyList())
                }
            }

            val photonRes = photonDeferred.await()
            val overpassRes = overpassDeferred.await()

            val photonPlaces = (photonRes as? GeocodingResult.Success)?.places.orEmpty()
            val overpassPlaces = (overpassRes as? GeocodingResult.Success)?.places.orEmpty()
            val localPlaces = localDirectory.searchLocalPlaces(trimmed)

            val combined = (photonPlaces + overpassPlaces + localPlaces)
            val ranked = rankAndDeduplicateResults(trimmed, combined, locationBias, selectedCategory)

            val note = buildList {
                if (photonPlaces.isNotEmpty()) add("Photon OpenStreetMap")
                if (overpassPlaces.isNotEmpty()) add("Overpass POI")
                if (localPlaces.isNotEmpty()) add("Local India Directory")
            }.joinToString(" • ").ifEmpty { "Unified Search" }

            GeocodingResult.Success(
                places = ranked.take(maxResults),
                note = note
            )
        }
    }

    private fun rankAndDeduplicateResults(
        query: String,
        places: List<GeocodedPlace>,
        locationBias: GeoPoint?,
        categoryFilter: NearbyFacilityCategory?
    ): List<GeocodedPlace> {
        val qLower = query.lowercase().trim()

        val deduplicated = mutableListOf<GeocodedPlace>()
        for (place in places) {
            val isDuplicate = deduplicated.any { existing ->
                existing.id == place.id ||
                (existing.title.equals(place.title, ignoreCase = true) &&
                 LocationHelper.distanceInKm(
                     existing.coordinates.latitude, existing.coordinates.longitude,
                     place.coordinates.latitude, place.coordinates.longitude
                 ) < 0.3)
            }
            if (!isDuplicate) {
                deduplicated.add(place)
            }
        }

        return deduplicated.sortedByDescending { place ->
            calculatePlaceScore(qLower, place, locationBias, categoryFilter)
        }
    }

    private fun calculatePlaceScore(
        qLower: String,
        place: GeocodedPlace,
        locationBias: GeoPoint?,
        categoryFilter: NearbyFacilityCategory?
    ): Double {
        var score = 0.0
        val titleLower = place.title.lowercase()
        val subtitleLower = place.subtitle.lowercase()

        if (qLower.isNotEmpty()) {
            when {
                titleLower == qLower -> score += 100.0
                titleLower.startsWith(qLower) -> score += 80.0
                titleLower.contains(" $qLower") || titleLower.contains("$qLower ") -> score += 65.0
                titleLower.contains(qLower) -> score += 50.0
                subtitleLower.contains(qLower) -> score += 30.0
            }
        } else {
            score += 40.0
        }

        if (locationBias != null && locationBias.latitude != 0.0 && locationBias.longitude != 0.0) {
            val distKm = LocationHelper.distanceInKm(
                locationBias.latitude, locationBias.longitude,
                place.coordinates.latitude, place.coordinates.longitude
            )
            val proximityScore = (50.0 - distKm).coerceIn(0.0, 40.0)
            score += proximityScore
        }

        if (place.provenance == DataSourceProvenance.ACTUAL_PROVIDER) {
            score += 20.0
        }

        if (place.subtitle.isNotBlank() && place.subtitle != "India") {
            score += 10.0
        }

        return score
    }

    private fun isCategoryKeyword(query: String): Boolean {
        return mapKeywordToCategory(query) != null
    }

    private fun mapKeywordToCategory(query: String): NearbyFacilityCategory? {
        val q = query.lowercase().trim()
        return when {
            q.contains("hospital") || q.contains("clinic") || q.contains("doctor") || q.contains("medical") -> NearbyFacilityCategory.HOSPITALS
            q.contains("restaurant") || q.contains("food") || q.contains("cafe") || q.contains("dhaba") || q.contains("hotel") -> NearbyFacilityCategory.RESTAURANTS_FOOD
            q.contains("fuel") || q.contains("petrol") || q.contains("diesel") || q.contains("cng") -> NearbyFacilityCategory.FUEL_STATIONS
            q.contains("parking") -> NearbyFacilityCategory.PARKING
            q.contains("atm") || q.contains("bank") -> NearbyFacilityCategory.ATMS
            q.contains("pharmacy") || q.contains("medical store") -> NearbyFacilityCategory.PHARMACIES
            q.contains("temple") || q.contains("mandir") || q.contains("worship") -> NearbyFacilityCategory.TEMPLES
            q.contains("attraction") || q.contains("fort") || q.contains("palace") || q.contains("lake") || q.contains("park") -> NearbyFacilityCategory.TOURIST_ATTRACTIONS
            q.contains("station") || q.contains("train") || q.contains("railway") -> NearbyFacilityCategory.RAILWAY_STATIONS
            q.contains("bus") -> NearbyFacilityCategory.BUS_STATIONS
            else -> null
        }
    }
}
