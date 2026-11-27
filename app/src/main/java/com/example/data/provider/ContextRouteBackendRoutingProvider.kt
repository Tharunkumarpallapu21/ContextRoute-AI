package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RouteStep
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@JsonClass(generateAdapter = true)
private data class BackendRoutePointDto(val latitude: Double, val longitude: Double)

@JsonClass(generateAdapter = true)
private data class BackendRoutePreferencesDto(
    val selected_vehicle: String?,
    val selected_purpose: String?,
    val route_preferences: List<String>,
    val travelling_with: List<String>,
    val assistance_requirements: List<String>
)

@JsonClass(generateAdapter = true)
private data class BackendRouteRequestDto(
    val origin: BackendRoutePointDto,
    val destination: BackendRoutePointDto,
    val alternatives: Boolean = true,
    val max_alternatives: Int = 2,
    val preferences: BackendRoutePreferencesDto
)

@JsonClass(generateAdapter = true)
private data class BackendRouteGeometryDto(val type: String, val coordinates: List<List<Double>>)

@JsonClass(generateAdapter = true)
private data class BackendRouteStepDto(
    val instruction: String,
    val name: String,
    val distance_meters: Double,
    val duration_seconds: Double,
    val maneuver: Map<String, Any?> = emptyMap(),
    val ref: String? = null
)

@JsonClass(generateAdapter = true)
private data class BackendRouteDto(
    val distance_meters: Double,
    val duration_seconds: Double,
    val geometry: BackendRouteGeometryDto,
    val steps: List<BackendRouteStepDto> = emptyList()
)

@JsonClass(generateAdapter = true)
private data class BackendRouteResponseDto(
    val routes: List<BackendRouteDto>,
    val provider: String,
    val profile_used: String? = null,
    val provider_applied_preferences: List<String> = emptyList(),
    val provider_notes: List<String> = emptyList(),
    val is_cached: Boolean = false,
    val estimate_type: String = "static_route_estimate",
    val traffic_aware: Boolean = false
)

@JsonClass(generateAdapter = true)
private data class BackendRouteEnvelopeDto(
    val data: BackendRouteResponseDto
)

/**
 * Uses the deployed ContextRoute API as the routing-provider boundary. The
 * backend chooses OSRM or Valhalla from its server-side configuration; the
 * Android app never guesses or embeds a Valhalla host.
 */
class ContextRouteBackendRoutingProvider(
    private val baseUrl: String = com.example.data.remote.BackendUrlValidator.validateBaseUrl().getOrThrow(),
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()
) : RoutingProvider {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult = withContext(Dispatchers.IO) {
        if (!validPoint(start) || !validPoint(destination)) {
            return@withContext RoutingResult.Unavailable(
                title = "Invalid route locations",
                reason = "Origin and destination must contain valid latitude and longitude coordinates."
            )
        }
        if (kotlin.math.abs(start.latitude - destination.latitude) < 1e-5 &&
            kotlin.math.abs(start.longitude - destination.longitude) < 1e-5
        ) {
            return@withContext RoutingResult.Unavailable(
                title = "Choose two different locations",
                reason = "Origin and destination are the same location."
            )
        }

        val requestDto = BackendRouteRequestDto(
            origin = BackendRoutePointDto(start.latitude, start.longitude),
            destination = BackendRoutePointDto(destination.latitude, destination.longitude),
            preferences = BackendRoutePreferencesDto(
                selected_vehicle = preferences.selectedVehicle?.id,
                selected_purpose = preferences.selectedPurpose?.id,
                route_preferences = preferences.routePreferences.map { it.id }.sorted(),
                travelling_with = preferences.travellingWith.map { it.id }.sorted(),
                assistance_requirements = preferences.assistanceRequirements.map { it.id }.sorted()
            )
        )
        val body = moshi.adapter(BackendRouteRequestDto::class.java)
            .toJson(requestDto)
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/v1/routing/routes")
            .post(body)
            .header("Accept", "application/json")
            .header("User-Agent", "ContextRouteAI-Android")
            .build()

        try {
            var responseBody: String? = null
            for (attempt in 0 until MAX_ATTEMPTS) {
                val response = try {
                    executeCancellable(client.newCall(request))
                } catch (networkError: IOException) {
                    if (attempt == MAX_ATTEMPTS - 1) throw networkError
                    delay(250L shl attempt)
                    continue
                }
                response.use {
                    if (it.isSuccessful) {
                        responseBody = it.body?.string()
                            ?: throw IOException("Routing API returned an empty response.")
                    } else if (it.code == 429 || it.code in 500..599) {
                        if (attempt == MAX_ATTEMPTS - 1) {
                            throw IOException("Routing API temporarily unavailable (HTTP ${it.code}).")
                        }
                    } else {
                        val detail = it.body?.string().orEmpty().take(500)
                        throw IOException("Routing API rejected the request (HTTP ${it.code}): ${detail.ifBlank { "invalid route request" }}")
                    }
                }
                if (responseBody != null) break
                delay(250L shl attempt)
            }
            val parsed = moshi.adapter(BackendRouteEnvelopeDto::class.java)
                .fromJson(responseBody ?: throw IOException("Routing API returned no route payload."))
                ?: throw IOException("Routing API returned an invalid route envelope.")
            parseResponse(parsed.data, preferences, localHazards)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            RoutingResult.Unavailable(
                title = "Route provider unavailable",
                reason = error.message ?: "The ContextRoute routing service could not calculate this route."
            )
        }
    }

    private fun parseResponse(
        response: BackendRouteResponseDto,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult {
        val applied = response.provider_applied_preferences.mapNotNull { id ->
            RoutePreferenceOption.entries.firstOrNull { it.id == id }
        }.toSet()
        val pedestrianContextApplied = response.profile_used == "pedestrian" &&
            response.provider_notes.any {
                it.contains("pedestrian costing applied", ignoreCase = true) ||
                    it.contains("wheelchair costing was requested", ignoreCase = true) ||
                    it.contains("use_lit=1", ignoreCase = true)
            }
        val appliedPurpose = response.profile_used == "pedestrian" &&
            response.provider_notes.any { it.contains("use_lit=1", ignoreCase = true) }
        val appliedTraveler = response.profile_used == "pedestrian" &&
            response.provider_notes.any {
                it.contains("senior/mobility context", ignoreCase = true) ||
                    it.contains("wheelchair costing was requested", ignoreCase = true)
            }
        val appliedAssistance = response.profile_used == "pedestrian" &&
            response.provider_notes.any { it.contains("senior/mobility context", ignoreCase = true) }

        val routes = response.routes.take(3).mapIndexedNotNull { index, route ->
            val coordinates = route.geometry.coordinates.mapNotNull { pair ->
                if (pair.size < 2) null else {
                    val longitude = pair[0]
                    val latitude = pair[1]
                    if (!latitude.isFinite() || !longitude.isFinite() ||
                        latitude !in -90.0..90.0 || longitude !in -180.0..180.0
                    ) null else GeoPoint(latitude, longitude)
                }
            }
            if (coordinates.size < 2 || !route.distance_meters.isFinite() ||
                route.distance_meters <= 0.0 || !route.duration_seconds.isFinite() ||
                route.duration_seconds <= 0.0
            ) return@mapIndexedNotNull null

            val steps = route.steps.map { step ->
                val location = step.maneuver["location"] as? List<*>
                val maneuverPoint = if (location != null && location.size >= 2) {
                    val lon = (location[0] as? Number)?.toDouble()
                    val lat = (location[1] as? Number)?.toDouble()
                    if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                        GeoPoint(lat, lon)
                    } else null
                } else null
                RouteStep(
                    instruction = step.instruction,
                    roadName = step.name.ifBlank { "Unnamed road" },
                    distanceMeters = step.distance_meters.coerceAtLeast(0.0),
                    durationSeconds = step.duration_seconds.coerceAtLeast(0.0),
                    maneuverLocation = maneuverPoint
                )
            }
            val highwayRefs = route.steps.mapNotNull { it.ref?.takeIf(String::isNotBlank) }
                .filter { it.contains("NH", true) || it.contains("SH", true) || it.contains("NE", true) }
                .distinct()
            val nearRouteHazards = localHazards.filter { report ->
                val lat = report.latitude
                val lon = report.longitude
                lat != null && lon != null && IndiaFormatters.isPointNearPolyline(
                    latitude = lat, longitude = lon, polyline = coordinates, thresholdKm = 2.0
                )
            }
            RouteAlternative(
                routeId = "${response.provider.lowercase()}_route_${index + 1}",
                routeLabel = "Route ${index + 1}",
                geometry = coordinates,
                distanceKm = route.distance_meters / 1000.0,
                durationMinutes = (route.duration_seconds / 60.0).toInt().coerceAtLeast(1),
                characteristics = buildList {
                    add("${response.provider} provider route")
                    if (applied.isNotEmpty()) add("Provider costing applied: ${applied.joinToString { it.label }}")
                    if (nearRouteHazards.isNotEmpty()) add("${nearRouteHazards.size} local/community report(s) near route; not route-wide verification")
                },
                highwayNames = highwayRefs,
                tollNote = if (RoutePreferenceOption.AVOID_TOLLS in applied) {
                    "Provider costing prefers roads without mapped tolls; mapped data may be incomplete and exclusion is not guaranteed."
                } else "Toll status and amounts are not verified by this route response.",
                roadConditionNote = "Verified road-surface condition is not supplied by the configured routing provider.",
                suitabilityReasons = buildList {
                    add("Provider estimate: ${(route.duration_seconds / 60.0).toInt().coerceAtLeast(1)} min over ${"%.1f".format(java.util.Locale.ENGLISH, route.distance_meters / 1000.0)} km")
                    addAll(response.provider_notes)
                },
                preferenceCaveats = response.provider_notes,
                nearbyHazards = nearRouteHazards,
                steps = steps,
                provenance = DataSourceProvenance.ACTUAL_PROVIDER
            )
        }
        if (routes.isEmpty()) {
            return RoutingResult.Unavailable(
                title = "No usable routes returned",
                reason = "The configured provider returned no route with valid geometry and route metrics."
            )
        }
        val ranked = RouteRankingEngine.rank(
            candidates = routes,
            preferences = preferences,
            providerAppliedPreferences = applied,
            preserveProviderOrder = applied.isNotEmpty() || pedestrianContextApplied,
            providerAppliedPurpose = appliedPurpose,
            providerAppliedTravelerContext = appliedTraveler,
            providerAppliedAssistanceContext = appliedAssistance
        )
        return RoutingResult.Success(
            routes = ranked,
            providerName = response.provider,
            profileUsed = response.profile_used ?: "provider-default"
        )
    }

    private fun validPoint(point: GeoPoint): Boolean =
        point.latitude.isFinite() && point.longitude.isFinite() &&
            point.latitude in -90.0..90.0 && point.longitude in -180.0..180.0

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

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
