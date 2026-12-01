package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.model.AssistanceRequirement
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import com.example.data.model.ReverseGeocodeResult
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RouteStep
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.remote.BackendClientProvider
import com.example.data.remote.GeoPointDto
import com.example.data.remote.HazardReportItemDto
import com.example.data.remote.RouteCalculateRequestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackendRoutingProvider(
    private val clientProvider: BackendClientProvider,
    private val fallbackProvider: RoutingProvider = OsrmRoutingProvider()
) : RoutingProvider {

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult = withContext(Dispatchers.IO) {
        val token = runCatching { clientProvider.ensureGuestToken() }.getOrNull()

        val prefMap = mutableMapOf<String, Any?>()
        preferences.selectedPurpose?.let { prefMap["selected_purpose"] = it.id }
        prefMap["travelling_with"] = preferences.travellingWith.map { it.id }
        prefMap["assistance_requirements"] = preferences.assistanceRequirements.map { it.id }
        preferences.selectedVehicle?.let { prefMap["selected_vehicle"] = it.id }
        prefMap["route_preferences"] = preferences.routePreferences.map { it.id }

        val req = RouteCalculateRequestDto(
            start = GeoPointDto(latitude = start.latitude, longitude = start.longitude),
            destination = GeoPointDto(latitude = destination.latitude, longitude = destination.longitude),
            preferences = prefMap
        )

        val result = runCatching {
            val resp = clientProvider.apiService.calculateRoute(token = token, request = req)
            if (resp.isSuccessful && resp.body() != null && resp.body()!!.status == "SUCCESS") {
                val body = resp.body()!!
                val parsedRoutes = body.routes.map { routeDto ->
                    val geometry = routeDto.geometry.map { GeoPoint(latitude = it.latitude, longitude = it.longitude) }

                    val remoteHazards = routeDto.nearby_hazards.map { dtoToHazardReport(it) }
                    val nearbyLocalHazards = localHazards.filter { report ->
                        val lat = report.latitude
                        val lon = report.longitude
                        lat != null && lon != null && IndiaFormatters.isPointNearPolyline(
                            latitude = lat,
                            longitude = lon,
                            polyline = geometry,
                            thresholdKm = 2.0
                        )
                    }

                    val mergedHazards = (remoteHazards + nearbyLocalHazards)
                        .distinctBy { "${it.reportId}_${it.latitude}_${it.longitude}" }

                    val steps = routeDto.steps.map { stepDto ->
                        RouteStep(
                            instruction = stepDto.instruction,
                            roadName = stepDto.road_name,
                            distanceMeters = stepDto.distance_meters,
                            durationSeconds = stepDto.duration_seconds,
                            maneuverLocation = stepDto.maneuver_location?.let {
                                GeoPoint(latitude = it.latitude, longitude = it.longitude)
                            }
                        )
                    }

                    val hasAccessibilityReq = preferences.assistanceRequirements.any {
                        it == AssistanceRequirement.ACCESSIBILITY || it == AssistanceRequirement.MOBILITY_SUPPORT
                    } || preferences.routePreferences.contains(RoutePreferenceOption.ACCESSIBILITY_SUPPORT)

                    val mergedCaveats = buildBackendPreferenceCaveats(preferences, routeDto.preference_caveats)

                    val filteredSuitability = routeDto.suitability_reasons.filterNot { reason ->
                        hasAccessibilityReq && reason.contains("tailored for accessibility", ignoreCase = true)
                    }

                    RouteAlternative(
                        routeId = routeDto.route_id,
                        routeLabel = routeDto.route_label,
                        geometry = geometry,
                        distanceKm = routeDto.distance_km,
                        durationMinutes = routeDto.duration_minutes,
                        characteristics = routeDto.characteristics,
                        highwayNames = routeDto.highway_names,
                        tollNote = routeDto.toll_note,
                        roadConditionNote = routeDto.road_condition_note,
                        suitabilityReasons = filteredSuitability,
                        preferenceCaveats = mergedCaveats,
                        nearbyHazards = mergedHazards,
                        steps = steps,
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                }

                if (parsedRoutes.isNotEmpty()) {
                    RoutingResult.Success(
                        routes = parsedRoutes,
                        providerName = body.provider_name,
                        profileUsed = body.profile_used
                    )
                } else null
            } else null
        }.getOrNull()

        if (result != null) {
            return@withContext result
        }

        // Fallback to direct OSRM provider if remote backend call fails or times out
        fallbackProvider.findRoutes(start, destination, preferences, localHazards)
    }

    private fun buildBackendPreferenceCaveats(
        preferences: TravelPreferencesState,
        existingCaveats: List<String>
    ): List<String> {
        val caveats = existingCaveats.toMutableList()

        val hasAccessibilityReq = preferences.assistanceRequirements.any {
            it == AssistanceRequirement.ACCESSIBILITY || it == AssistanceRequirement.MOBILITY_SUPPORT
        } || preferences.routePreferences.contains(RoutePreferenceOption.ACCESSIBILITY_SUPPORT)

        if (hasAccessibilityReq) {
            val possessesAccessibilityCaveat = caveats.any {
                it.contains("accessibility", ignoreCase = true) ||
                it.contains("step-free", ignoreCase = true) ||
                it.contains("curb-ramp", ignoreCase = true)
            }
            if (!possessesAccessibilityCaveat) {
                caveats.add("Step-free sidewalk and curb-ramp accessibility audits are not guaranteed by the routing engine.")
            }
        }

        if (preferences.selectedPurpose != null) {
            val possessesPurposeCaveat = caveats.any {
                it.contains("journey purpose", ignoreCase = true) ||
                it.contains("purpose", ignoreCase = true)
            }
            if (!possessesPurposeCaveat) {
                caveats.add("Journey purpose '${preferences.selectedPurpose.label}' is disclosed for context; routing geometry uses standard road network profile.")
            }
        }

        if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_TOLLS)) {
            val possessesTollCaveat = caveats.any { it.contains("toll", ignoreCase = true) }
            if (!possessesTollCaveat) {
                caveats.add("Public routing provider does not guarantee complete toll-free road exclusion.")
            }
        }

        if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HIGHWAYS)) {
            val possessesHighwayCaveat = caveats.any { it.contains("highway", ignoreCase = true) }
            if (!possessesHighwayCaveat) {
                caveats.add("Highway avoidance is applied as a preference weight; some highway segments may remain.")
            }
        }

        return caveats.distinct()
    }

    private fun dtoToHazardReport(dto: HazardReportItemDto): HazardReport {
        val cat = HazardCategory.entries.firstOrNull { it.id == dto.hazard_type } ?: HazardCategory.OTHER_HAZARD
        return HazardReport(
            reportId = dto.report_id,
            hazardType = cat,
            description = dto.description,
            latitude = dto.latitude,
            longitude = dto.longitude,
            locationName = dto.location_name,
            photoPath = dto.photo_path,
            createdAtMillis = dto.created_at_millis,
            localStatus = HazardLocalStatus.SAVED_LOCALLY,
            syncStatusLabel = dto.sync_status_label ?: "Community-reported"
        )
    }
}

class BackendGeocodingProvider(
    private val clientProvider: BackendClientProvider,
    private val fallbackProvider: GeocodingProvider = NominatimOsmGeocodingProvider()
) : GeocodingProvider {

    override suspend fun searchIndia(query: String): GeocodingResult = withContext(Dispatchers.IO) {
        val result = runCatching {
            val resp = clientProvider.apiService.searchPlaces(query.trim())
            if (resp.isSuccessful && resp.body() != null) {
                val places = resp.body()!!.places.map { dto ->
                    GeocodedPlace(
                        id = dto.id,
                        title = dto.title,
                        subtitle = dto.subtitle,
                        coordinates = GeoPoint(latitude = dto.coordinates.latitude, longitude = dto.coordinates.longitude),
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER,
                        linkedDestinationId = dto.linked_destination_id
                    )
                }
                GeocodingResult.Success(places = places, note = resp.body()!!.note ?: "ContextRoute API")
            } else null
        }.getOrNull()

        result ?: fallbackProvider.searchIndia(query)
    }

    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult = withContext(Dispatchers.IO) {
        val result = runCatching {
            val resp = clientProvider.apiService.reverseGeocode(lat = point.latitude, lon = point.longitude)
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                ReverseGeocodeResult.Success(displayName = body.display_name, subtitle = body.subtitle)
            } else null
        }.getOrNull()

        result ?: fallbackProvider.reverseGeocode(point)
    }
}
