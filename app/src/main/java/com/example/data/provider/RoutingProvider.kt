package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.remote.BackendUrlValidator
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RouteStep
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.VehicleType
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

interface RoutingProvider {
    suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>,
        forceRefresh: Boolean = false
    ): RoutingResult
}

internal data class BackendGeometryDto(
    val coordinates: List<List<Double>>? = null
)

internal data class BackendManeuverDto(
    val type: String? = null,
    val modifier: String? = null,
    val location: List<Double>? = null,
    val toll: Boolean? = null,
    val highway: Boolean? = null,
    val rough: Boolean? = null,
    val gate: Boolean? = null,
    val ferry: Boolean? = null
)

internal data class BackendStepDto(
    val instruction: String? = null,
    val name: String? = null,
    val ref: String? = null,
    val distance: Double? = null,
    val duration: Double? = null,
    val maneuver: BackendManeuverDto? = null
)

internal data class BackendLegDto(
    val steps: List<BackendStepDto>? = null
)

internal data class BackendRouteDto(
    val distance: Double? = null,
    val duration: Double? = null,
    val geometry: BackendGeometryDto? = null,
    val legs: List<BackendLegDto>? = null
)

internal data class BackendResponseDto(
    val code: String? = null,
    val message: String? = null,
    val routes: List<BackendRouteDto>? = null
)

internal data class BackendRoutingEnvelopeDto(
    val data: BackendRoutingDataDto? = null
)

internal data class BackendRoutingDataDto(
    val routes: List<BackendRouteDto>? = null,
    val provider: String? = null,
    @Json(name = "profile_used") val profileUsed: String? = null,
    @Json(name = "provider_applied_preferences") val providerAppliedPreferences: List<String>? = null,
    @Json(name = "provider_notes") val providerNotes: List<String>? = null
)

internal data class BackendCoordinateDto(val latitude: Double, val longitude: Double)

internal data class BackendRoutePreferencesDto(
    @Json(name = "selected_vehicle") val selectedVehicle: String?,
    @Json(name = "selected_purpose") val selectedPurpose: String?,
    @Json(name = "route_preferences") val routePreferences: List<String>,
    @Json(name = "travelling_with") val travellingWith: List<String>,
    @Json(name = "assistance_requirements") val assistanceRequirements: List<String>
)

internal data class BackendRouteRequestDto(
    val origin: BackendCoordinateDto,
    val destination: BackendCoordinateDto,
    val alternatives: Boolean = true,
    @Json(name = "max_alternatives") val maxAlternatives: Int = 2,
    val preferences: BackendRoutePreferencesDto,
    @Json(name = "force_refresh") val forceRefresh: Boolean = false
)

internal data class BackendRouteDto(
    val distance_meters: Double? = null,
    val duration_seconds: Double? = null,
    val geometry: BackendGeometryDto? = null,
    val steps: List<BackendStepDto>? = null
)

internal data class BackendGeometryDto(
    val coordinates: List<List<Double>>? = null
)

internal data class BackendStepDto(
    val instruction: String? = null,
    val name: String? = null,
    val ref: String? = null,
    val distance_meters: Double? = null,
    val duration_seconds: Double? = null,
    val maneuver: Map<String, Any>? = null
)

internal fun BackendRouteDto.toBackendRouteDto(): BackendRouteDto {
    val mappedSteps = steps.orEmpty().map { step ->
        val maneuver = step.maneuver
        val location = (maneuver?.get("location") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toDouble() }
        BackendStepDto(
            instruction = step.instruction,
            name = step.name,
            ref = step.ref,
            distance = step.distance_meters,
            duration = step.duration_seconds,
            maneuver = maneuver?.let {
                BackendManeuverDto(
                    type = it["type"] as? String,
                    modifier = it["modifier"] as? String,
                    location = location,
                    toll = it["toll"] as? Boolean,
                    highway = it["highway"] as? Boolean,
                    rough = it["rough"] as? Boolean,
                    gate = it["gate"] as? Boolean,
                    ferry = it["ferry"] as? Boolean
                )
            }
        )
    }
    return BackendRouteDto(
        distance = distance_meters,
        duration = duration_seconds,
        geometry = BackendGeometryDto(geometry?.coordinates),
        legs = listOf(BackendLegDto(mappedSteps))
    )
}

class BackendRoutingProvider(
    private val client: OkHttpClient = defaultOkHttpClient()
) : RoutingProvider {

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>,
        forceRefresh: Boolean
    ): RoutingResult = withContext(Dispatchers.IO) {
        val defaultProfile = "auto"
        val baseUrlResult = BackendUrlValidator.validateBaseUrl()
        if (baseUrlResult.isFailure) {
            val err = baseUrlResult.exceptionOrNull()
            return@withContext RoutingResult.Unavailable(
                title = "Backend configuration error",
                reason = err?.message ?: "Set CONTEXTROUTE_BACKEND_BASE_URL to the deployed ContextRoute API."
            )
        }
        val baseUrl = baseUrlResult.getOrThrow()
        val payload = moshi.adapter(BackendRouteRequestDto::class.java).toJson(
            BackendRouteRequestDto(
                origin = BackendCoordinateDto(start.latitude, start.longitude),
                destination = BackendCoordinateDto(destination.latitude, destination.longitude),
                preferences = BackendRoutePreferencesDto(
                    selectedVehicle = preferences.selectedVehicle?.id,
                    selectedPurpose = preferences.selectedPurpose?.id,
                    routePreferences = preferences.routePreferences.map { it.id }.sorted(),
                    travellingWith = preferences.travellingWith.map { it.id }.sorted(),
                    assistanceRequirements = preferences.assistanceRequirements.map { it.id }.sorted()
                ),
                forceRefresh = forceRefresh
            )
        )
        val request = Request.Builder()
            .url("$baseUrl/api/v1/routing/routes")
            .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        try {
            var responseBody: String? = null
            for (attempt in 0 until MAX_ATTEMPTS) {
                val response = try {
                    executeCancellable(client.newCall(request))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (networkError: IOException) {
                    if (attempt == MAX_ATTEMPTS - 1) throw networkError
                    delay(RETRY_BASE_DELAY_MS shl attempt)
                    continue
                }

                var retryableStatus = false
                response.use {
                    if (it.code == 429 || it.code in 500..599) {
                        if (attempt == MAX_ATTEMPTS - 1) {
                            throw IOException("Routing backend temporarily unavailable (HTTP ${it.code}).")
                        }
                        retryableStatus = true
                    } else if (!it.isSuccessful) {
                        val body = it.body?.string().orEmpty()
                        val serverDetail = parseBackendErrorMessage(body)
                        val titleText = when (it.code) {
                            400 -> "No routes available"
                            503 -> "Routing service unavailable"
                            else -> "Routing service error"
                        }
                        val reasonText = serverDetail.ifBlank {
                            "The configured routing provider returned HTTP ${it.code}. No routes were found."
                        }
                        return@withContext RoutingResult.Unavailable(title = titleText, reason = reasonText)
                    } else {
                        responseBody = it.body?.string().orEmpty()
                    }
                }
                if (responseBody != null) break
                if (retryableStatus) delay(RETRY_BASE_DELAY_MS shl attempt)
            }

            val body = responseBody ?: throw IOException("Routing backend returned no response body.")
            val envelopeAdapter = moshi.adapter(BackendRoutingEnvelopeDto::class.java)
            val envelope = runCatching { envelopeAdapter.fromJson(body) }.getOrNull()
                ?: return@withContext RoutingResult.Unavailable(
                    title = "Invalid routing response",
                    reason = "The ContextRoute backend returned an invalid route response envelope."
                )
            val backendData = envelope.data
            val backendRoutes = backendData?.routes.orEmpty()
            if (backendRoutes.isEmpty()) {
                return@withContext RoutingResult.Unavailable(
                    title = "No routes found",
                    reason = "The routing provider returned zero routes for this start and destination."
                )
            }
            val mappedRoutes = backendRoutes.map(BackendRouteDto::toBackendRouteDto)
            val convertedJson = moshi.adapter(BackendResponseDto::class.java)
                .toJson(BackendResponseDto(code = "Ok", routes = mappedRoutes))
            parseBackendRouteJson(
                rawJson = convertedJson,
                preferences = preferences,
                localHazards = localHazards,
                profileUsed = backendData?.profileUsed ?: defaultProfile,
                providerName = backendData?.provider ?: "Valhalla",
                providerAppliedPreferences = backendData?.providerAppliedPreferences.orEmpty()
                    .mapNotNull { id -> RoutePreferenceOption.values().firstOrNull { it.id == id } }
                    .toSet(),
                providerNotes = backendData?.providerNotes.orEmpty()
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (err: Exception) {
            when (err) {
                is java.net.UnknownHostException, is java.net.ConnectException -> {
                    RoutingResult.Unavailable(
                        title = "Backend unreachable",
                        reason = "Could not connect to the ContextRoute backend (${err.javaClass.simpleName}). Check backend URL, network connectivity, and server availability."
                    )
                }
                is java.net.SocketTimeoutException -> {
                    RoutingResult.Unavailable(
                        title = "Connection timeout",
                        reason = "The request timed out while communicating with the routing backend. Please try again."
                    )
                }
                is IOException -> {
                    RoutingResult.Unavailable(
                        title = "Network error",
                        reason = "A network error occurred while reaching the routing backend (${err.message ?: "IOException"})."
                    )
                }
                else -> {
                    RoutingResult.Unavailable(
                        title = "Routes unavailable right now",
                        reason = "Could not connect to the ContextRoute backend (${err.javaClass.simpleName}). Check the backend URL, cleartext policy, and server availability."
                    )
                }
            }
        }
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        private val responseAdapter = moshi.adapter(BackendResponseDto::class.java)

        fun parseBackendErrorMessage(json: String): String {
            if (json.isBlank()) return ""
            return runCatching {
                val detailMatch = Regex("\"detail\"\\s*:\\s*\"([^\"]+)\"").find(json)
                if (detailMatch != null) return@runCatching detailMatch.groupValues[1]
                val msgMatch = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(json)
                if (msgMatch != null) return@runCatching msgMatch.groupValues[1]
                ""
            }.getOrDefault("")
        }

        private const val MAX_ATTEMPTS = 3
        private const val RETRY_BASE_DELAY_MS = 250L

        private suspend fun executeCancellable(call: Call): Response =
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, error: IOException) {
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        if (continuation.isActive) continuation.resume(response) else response.close()
                    }
                })
            }

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()

        fun parseBackendRouteJson(
            rawJson: String,
            preferences: TravelPreferencesState,
            localHazards: List<HazardReport>,
            profileUsed: String,
            providerName: String = "OpenStreetMap / Valhalla",
            providerAppliedPreferences: Set<RoutePreferenceOption> = emptySet(),
            providerNotes: List<String> = emptyList()
        ): RoutingResult {
            if (rawJson.isBlank()) {
                return RoutingResult.Unavailable(
                    title = "Empty routing response",
                    reason = "The routing provider returned an empty payload."
                )
            }

            val root = runCatching { responseAdapter.fromJson(rawJson) }.getOrNull()
                ?: return RoutingResult.Unavailable(
                    title = "Invalid routing response",
                    reason = "Could not parse the routing provider response."
                )

            val code = root.code.orEmpty()
            if (!code.equals("Ok", ignoreCase = true)) {
                val msg = root.message.orEmpty().ifBlank {
                    "No drivable or walkable path returned by the provider between these points."
                }
                return RoutingResult.Unavailable(
                    title = "No routes available",
                    reason = msg
                )
            }

            val routesList = root.routes.orEmpty()
            if (routesList.isEmpty()) {
                return RoutingResult.Unavailable(
                    title = "No routes found",
                    reason = "The routing provider returned zero routes for this start and destination."
                )
            }

            val parsedRoutes = mutableListOf<RouteAlternative>()
            val maxAlternatives = minOf(routesList.size, 3)

            for (routeObj in routesList.take(maxAlternatives)) {
                val distanceMeters = routeObj.distance ?: continue
                val durationSeconds = routeObj.duration ?: continue
                val rawCoordinates = routeObj.geometry?.coordinates.orEmpty()
                if (!distanceMeters.isFinite() || distanceMeters < 0.0 ||
                    !durationSeconds.isFinite() || durationSeconds < 0.0 ||
                    rawCoordinates.size < 2 || rawCoordinates.any { pair ->
                        pair.size < 2 || !pair[0].isFinite() || !pair[1].isFinite() ||
                            pair[0] !in -180.0..180.0 || pair[1] !in -90.0..90.0
                    }
                ) continue
                val routeIndex = parsedRoutes.size
                val distanceKm = distanceMeters / 1000.0
                val durationMinutes = (durationSeconds / 60.0).roundToInt().coerceAtLeast(1)
                val geometry = rawCoordinates.map { pair -> GeoPoint(latitude = pair[1], longitude = pair[0]) }

                val steps = mutableListOf<RouteStep>()
                val roadNames = linkedSetOf<String>()
                val highwayRefs = linkedSetOf<String>()
                var providerTollManeuvers = 0
                var providerHighwayManeuvers = 0
                var providerRoughManeuvers = 0

                routeObj.legs.orEmpty().forEach { leg ->
                    leg.steps.orEmpty().forEach { stepObj ->
                        val name = stepObj.name.orEmpty().trim()
                        val ref = stepObj.ref.orEmpty().trim()
                        if (name.isNotBlank()) roadNames.add(name)
                        if (ref.isNotBlank() && isHighwayCode(ref)) highwayRefs.add(ref)

                        val maneuver = stepObj.maneuver
                        if (maneuver?.toll == true) providerTollManeuvers++
                        if (maneuver?.highway == true) providerHighwayManeuvers++
                        if (maneuver?.rough == true) providerRoughManeuvers++
                        val type = maneuver?.type.orEmpty()
                        val modifier = maneuver?.modifier.orEmpty()
                        val locArr = maneuver?.location
                        val maneuverLoc = if (locArr != null && locArr.size >= 2) {
                            GeoPoint(locArr[1], locArr[0])
                        } else null

                        val displayRoad = listOf(name, ref)
                            .filter { it.isNotBlank() }
                            .joinToString(" (")
                            .let { if (ref.isNotBlank() && name.isNotBlank()) "$it)" else it }
                            .ifBlank { "Unnamed stretch" }

                        val instruction = stepObj.instruction?.trim()?.takeIf { it.isNotEmpty() }
                            ?: formatStepInstruction(type, modifier, displayRoad)
                        steps.add(
                            RouteStep(
                                instruction = instruction,
                                roadName = displayRoad,
                                distanceMeters = stepObj.distance ?: 0.0,
                                durationSeconds = stepObj.duration ?: 0.0,
                                maneuverLocation = maneuverLoc
                            )
                        )
                    }
                }

                val nearbyHazards = localHazards.filter { report ->
                    val lat = report.latitude
                    val lon = report.longitude
                    lat != null && lon != null && IndiaFormatters.isPointNearPolyline(
                        latitude = lat,
                        longitude = lon,
                        polyline = geometry,
                        thresholdKm = 2.0
                    )
                }

                val characteristics = buildList {
                    add(if (routeIndex == 0) "Primary provider route" else "Alternative ${routeIndex + 1}")
                    if (highwayRefs.isNotEmpty()) {
                        add("Uses ${highwayRefs.take(2).joinToString(", ")}")
                    } else if (roadNames.isNotEmpty()) {
                        add("Via ${roadNames.take(2).joinToString(", ")}")
                    }
                    if (providerTollManeuvers > 0) add("Provider flags $providerTollManeuvers toll maneuver(s)")
                    if (providerHighwayManeuvers > 0) add("Provider flags $providerHighwayManeuvers highway maneuver(s)")
                    if (providerRoughManeuvers > 0) add("Provider flags $providerRoughManeuvers rough/unpaved maneuver(s)")
                    if (nearbyHazards.isNotEmpty()) {
                        add("${nearbyHazards.size} community hazard(s) nearby")
                    }
                }

                val suitabilityReasons = buildSuitabilityReasons(
                    index = routeIndex,
                    distanceKm = distanceKm,
                    durationMinutes = durationMinutes,
                    highwayRefs = highwayRefs.toList(),
                    roadNames = roadNames.toList(),
                    nearbyHazards = nearbyHazards,
                    preferences = preferences,
                    providerName = providerName,
                    providerTollManeuvers = providerTollManeuvers,
                    providerHighwayManeuvers = providerHighwayManeuvers,
                    providerRoughManeuvers = providerRoughManeuvers
                )

                val caveats = buildPreferenceCaveats(
                    highwayRefs = highwayRefs.toList(),
                    preferences = preferences,
                    providerName = providerName
                )

                val tollNote = if (providerName.contains("Valhalla", ignoreCase = true)) {
                    if (providerTollManeuvers > 0) "Valhalla's OSM graph flags $providerTollManeuvers toll maneuver(s); mapped toll tags may be incomplete."
                    else "Valhalla returned no toll flags; this is not proof of a toll-free route."
                } else if (highwayRefs.any { it.startsWith("NH", true) || it.startsWith("NE", true) }) {
                    "Includes identified national highway/expressway segments (${highwayRefs.take(2).joinToString(", ")}); toll amounts are not provided by the routing provider."
                } else {
                    "Toll amounts are not provided by the configured routing provider."
                }

                parsedRoutes.add(
                    RouteAlternative(
                        routeId = "${providerName.substringAfterLast('/').trim().lowercase(Locale.ENGLISH)}_route_${parsedRoutes.size + 1}",
                        routeLabel = "Route ${parsedRoutes.size + 1}",
                        geometry = geometry,
                        distanceKm = distanceKm,
                        durationMinutes = durationMinutes,
                        characteristics = characteristics,
                        highwayNames = highwayRefs.toList(),
                        tollNote = tollNote,
                        roadConditionNote = if (providerName.contains("Valhalla", ignoreCase = true)) {
                            if (providerRoughManeuvers > 0) "Valhalla's OSM graph flags $providerRoughManeuvers rough/unpaved maneuver(s); this is not a verified pavement-quality rating."
                            else "Valhalla returned no rough/unpaved flags; this is not proof of smooth pavement."
                        } else if (nearbyHazards.isEmpty()) {
                            "Live road-surface quality data is unavailable from the configured routing provider; 0 local community hazards reported near this route."
                        } else {
                            "${nearbyHazards.size} community-reported local hazard(s) within 2 km of this route."
                        },
                        suitabilityReasons = suitabilityReasons,
                        preferenceCaveats = caveats,
                        nearbyHazards = nearbyHazards,
                        steps = steps,
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                )
            }

            if (parsedRoutes.isEmpty()) {
                return RoutingResult.Unavailable(
                    title = "No valid routes parsed",
                    reason = "The routing provider returned incomplete route geometry."
                )
            }

            return RoutingResult.Success(
                routes = RouteRankingEngine.rank(
                    parsedRoutes, preferences,
                    providerAppliedPreferences = providerAppliedPreferences,
                    preserveProviderOrder = providerName.contains("Valhalla", ignoreCase = true),
                    providerAppliedPurpose = providerName.contains("Valhalla", ignoreCase = true) &&
                        profileUsed == "pedestrian" &&
                        providerNotes.any { it.contains("use_lit=1", ignoreCase = true) },
                    providerAppliedTravelerContext = providerName.contains("Valhalla", ignoreCase = true) &&
                        profileUsed == "pedestrian" &&
                        providerNotes.any { it.contains("senior/mobility context", ignoreCase = true) },
                    providerAppliedAssistanceContext = providerName.contains("Valhalla", ignoreCase = true) &&
                        profileUsed == "pedestrian" &&
                        providerNotes.any {
                            it.contains("senior/mobility context", ignoreCase = true) ||
                                it.contains("wheelchair costing was requested", ignoreCase = true)
                        }
                ).map { route ->
                    route.copy(preferenceCaveats = (route.preferenceCaveats + providerNotes).distinct())
                },
                providerName = providerName,
                profileUsed = profileUsed
            )
        }

        private fun isHighwayCode(ref: String): Boolean {
            val upper = ref.uppercase(Locale.ENGLISH)
            return upper.contains("NH") || upper.contains("SH") || upper.contains("NE") || upper.contains("AH")
        }

        private fun formatStepInstruction(type: String, modifier: String, road: String): String {
            val cleanModifier = modifier.replace("_", " ").trim()
            return when (type) {
                "depart" -> "Start along $road"
                "arrive" -> "Arrive at destination"
                "turn" -> if (cleanModifier.isNotBlank()) "Turn $cleanModifier onto $road" else "Turn onto $road"
                "merge" -> "Merge onto $road"
                "roundabout", "rotary" -> "Enter roundabout toward $road"
                "fork" -> if (cleanModifier.isNotBlank()) "Keep $cleanModifier at fork onto $road" else "Take fork onto $road"
                "continue", "new name" -> "Continue on $road"
                else -> "Proceed along $road"
            }
        }

        private fun buildSuitabilityReasons(
            index: Int,
            distanceKm: Double,
            durationMinutes: Int,
            highwayRefs: List<String>,
            roadNames: List<String>,
            nearbyHazards: List<HazardReport>,
            preferences: TravelPreferencesState,
            providerName: String = "OpenStreetMap / Valhalla",
            providerTollManeuvers: Int = 0,
            providerHighwayManeuvers: Int = 0,
            providerRoughManeuvers: Int = 0
        ): List<String> {
            val reasons = mutableListOf<String>()
            if (index == 0 && providerName.contains("Valhalla", ignoreCase = true)) {
                reasons.add("Provider-preferred Valhalla route under the configured costing profile; ETA is a static estimate.")
            } else if (index == 0) {
                reasons.add("Fastest estimated provider travel time (${IndiaFormatters.formatEtaMinutes(durationMinutes)})")
            } else {
                reasons.add("Alternative corridor covering ${IndiaFormatters.formatEtaMinutes(durationMinutes)} over ${String.format(Locale.ENGLISH, "%.1f", distanceKm)} km")
            }

            if (highwayRefs.isEmpty() && preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HIGHWAYS)) {
                reasons.add("No highway reference was returned in the provider steps; this does not prove the route avoids highways.")
            } else if (highwayRefs.isNotEmpty()) {
                reasons.add("Highway corridor via ${highwayRefs.take(2).joinToString(", ")}")
            } else if (roadNames.isNotEmpty()) {
                reasons.add("Uses ${roadNames.take(2).joinToString(" & ")}")
            }

            if (providerHighwayManeuvers > 0) reasons.add("Valhalla OSM route attributes flag $providerHighwayManeuvers highway maneuver(s).")
            if (providerTollManeuvers > 0) reasons.add("Valhalla OSM route attributes flag $providerTollManeuvers toll maneuver(s).")
            if (providerRoughManeuvers > 0) reasons.add("Valhalla OSM route attributes flag $providerRoughManeuvers rough/unpaved maneuver(s); not a verified road-surface audit.")

            if (nearbyHazards.isEmpty()) {
                reasons.add("No locally saved community road hazards detected along this path")
            } else {
                reasons.add("${nearbyHazards.size} locally reported hazard(s) nearby — review Route Details")
            }

            preferences.selectedVehicle?.let { vehicle ->
                reasons.add(
                    when {
                        providerName.contains("Valhalla", ignoreCase = true) ->
                            "Requested vehicle: ${vehicle.label}. Valhalla's configured costing profile is applied; see provider caveats for mapped-access and dimension limits."
                        vehicle == VehicleType.WALKING -> "Requested walking profile."
                        else -> "Requested vehicle: ${vehicle.label}. Active Valhalla uses a generic driving profile and does not enforce vehicle-specific restrictions."
                    }
                )
            }

            preferences.selectedPurpose?.let { purpose ->
                reasons.add(
                    "Journey purpose recorded: ${purpose.label}. The configured routing provider does not use purpose-specific facilities or context to rank routes."
                )
            }

            if (preferences.travellingWith.isNotEmpty()) {
                reasons.add(
                    "Traveler context recorded: ${preferences.travellingWith.joinToString { it.label }}. No validated traveler-specific route evidence is available, so it does not change ranking."
                )
            }

            if (preferences.assistanceRequirements.isNotEmpty()) {
                reasons.add(
                    "Assistance context recorded: ${preferences.assistanceRequirements.joinToString { it.label }}. No verified route-level accessibility or support-facility data is available, so it does not change ranking."
                )
            }

            return reasons
        }

        private fun buildPreferenceCaveats(
            highwayRefs: List<String>,
            preferences: TravelPreferencesState,
            providerName: String = "OpenStreetMap / Valhalla"
        ): List<String> {
            val caveats = mutableListOf<String>()
            val usesValhalla = providerName.contains("Valhalla", ignoreCase = true)
            if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_TOLLS)) {
                caveats.add(if (usesValhalla) "Valhalla toll avoidance is a soft costing preference, not a guaranteed toll-free route." else "Valhalla routing does not apply toll avoidance and does not guarantee toll-free road exclusion.")
            }
            if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HEAVY_TRAFFIC)) {
                caveats.add("Live traffic data is unavailable; this route is not traffic-aware.")
            }
            if (preferences.routePreferences.contains(RoutePreferenceOption.CONSIDER_COMMUNITY_REPORTS)) {
                caveats.add("Community reports are unverified context and are not a safety certification.")
            }
            caveats.addAll(preferences.unsupportedSelections)
            if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HIGHWAYS)) {
                if (usesValhalla) {
                    caveats.add("Valhalla highway avoidance is a soft costing preference, not a guaranteed highway-free route.")
                } else if (highwayRefs.isNotEmpty()) {
                    caveats.add("Contains identified highway segment(s): ${highwayRefs.take(2).joinToString(", ")}.")
                }
            }
            if (preferences.routePreferences.contains(RoutePreferenceOption.BETTER_ROAD_QUALITY)) {
                caveats.add("Live surface quality ratings are unavailable from the configured routing provider; check separately labelled community reports.")
            }
            if (preferences.routePreferences.contains(RoutePreferenceOption.ACCESSIBILITY_SUPPORT) ||
                preferences.assistanceRequirements.isNotEmpty()
            ) {
                caveats.add(if (usesValhalla && preferences.selectedVehicle == VehicleType.WALKING) "Valhalla wheelchair costing changes pedestrian routing defaults only; it is not a step-free, curb-ramp or facility accessibility audit." else "Verified step-free sidewalk and curb-ramp audits are not provided by the configured routing provider.")
            }
            if (preferences.selectedVehicle != null &&
                preferences.selectedVehicle != VehicleType.CAR &&
                preferences.selectedVehicle != VehicleType.WALKING
            ) {
                if (!usesValhalla) caveats.add("Public Valhalla uses a generic driving profile; ${preferences.selectedVehicle.label} restrictions are not validated.")
            }
            return caveats
        }
    }
}
