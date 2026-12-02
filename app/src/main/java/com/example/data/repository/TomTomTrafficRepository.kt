package com.example.data.repository

import com.example.BuildConfig
import com.example.data.local.LocationHelper
import com.example.data.model.GeoPoint
import com.example.data.model.RouteAlternative
import com.example.data.model.RouteTrafficSegment
import com.example.data.provider.NominatimOsmGeocodingProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

internal data class TomTomFlowSegmentDataDto(
    val currentSpeed: Double? = null,
    val freeFlowSpeed: Double? = null,
    val roadClosure: Boolean? = null
)

internal data class TomTomFlowSegmentResponseDto(
    val flowSegmentData: TomTomFlowSegmentDataDto? = null
)

class TomTomTrafficRepository(
    private val client: OkHttpClient = defaultOkHttpClient()
) {

    suspend fun verifyTileDelivery(centerPoint: GeoPoint, zoom: Float): Boolean = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TOMTOM_API_KEY
        if (apiKey.isBlank()) return@withContext false

        val z = zoom.toInt().coerceIn(0, 19)
        val (x, y) = computeMercatorTileCoordinate(centerPoint, z)
        val url = "https://api.tomtom.com/traffic/map/4/tile/flow/relative0/$z/$x/$y.png?tileSize=256&key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
            .head()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun fetchSegmentTrafficLevel(point: GeoPoint): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.TOMTOM_API_KEY
        if (apiKey.isBlank()) return@withContext "unavailable"

        val latStr = String.format(Locale.ENGLISH, "%.6f", point.latitude)
        val lonStr = String.format(Locale.ENGLISH, "%.6f", point.longitude)
        val url = "https://api.tomtom.com/traffic/services/4/flowSegmentData/relative0/10/json?point=$latStr,$lonStr&unit=KMPH&key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext "unavailable"
                val body = response.body?.string().orEmpty()
                parseFlowSegmentTrafficLevel(body)
            }
        }.getOrDefault("unavailable")
    }

    suspend fun enrichRoutesWithTraffic(routes: List<RouteAlternative>): List<RouteAlternative> = withContext(Dispatchers.IO) {
        if (routes.isEmpty()) return@withContext routes
        val apiKey = BuildConfig.TOMTOM_API_KEY
        if (apiKey.isBlank()) return@withContext routes

        runCatching {
            routes.map { route ->
                val segments = partitionRouteGeometry(route.geometry)
                route.copy(trafficSegments = segments)
            }
        }.getOrDefault(routes)
    }

    private suspend fun partitionRouteGeometry(geometry: List<GeoPoint>): List<RouteTrafficSegment> {
        if (geometry.size < 2) return emptyList()

        return runCatching {
            val resultSegments = mutableListOf<RouteTrafficSegment>()
            var currentChunk = mutableListOf<GeoPoint>()
            var lastCheckPoint = geometry.first()
            currentChunk.add(lastCheckPoint)

            for (i in 1 until geometry.size) {
                val pt = geometry[i]
                currentChunk.add(pt)
                val dist = LocationHelper.distanceInKm(
                    lastCheckPoint.latitude, lastCheckPoint.longitude,
                    pt.latitude, pt.longitude
                )
                if (dist >= 1.5 || i == geometry.size - 1) {
                    val samplePoint = GeoPoint((lastCheckPoint.latitude + pt.latitude) / 2.0, (lastCheckPoint.longitude + pt.longitude) / 2.0)
                    val level = fetchSegmentTrafficLevel(samplePoint)
                    resultSegments.add(RouteTrafficSegment(points = currentChunk.toList(), trafficLevel = level))

                    currentChunk = mutableListOf(pt)
                    lastCheckPoint = pt
                }
            }

            if (resultSegments.isNotEmpty()) resultSegments else listOf(RouteTrafficSegment(geometry, "unavailable"))
        }.getOrDefault(listOf(RouteTrafficSegment(geometry, "unavailable")))
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val responseAdapter = moshi.adapter(TomTomFlowSegmentResponseDto::class.java)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        fun computeMercatorTileCoordinate(point: GeoPoint, zoom: Int): Pair<Int, Int> {
            val n = 1 shl zoom.coerceIn(0, 22)
            val x = floor((point.longitude + 180.0) / 360.0 * n).toInt().coerceIn(0, n - 1)
            val latRad = Math.toRadians(point.latitude.coerceIn(-85.05112878, 85.05112878))
            val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, n - 1)
            return Pair(x, y)
        }

        fun parseFlowSegmentTrafficLevel(rawJson: String): String {
            if (rawJson.isBlank()) return "unavailable"
            val dto = runCatching { responseAdapter.fromJson(rawJson) }.getOrNull()
                ?: return "unavailable"
            val segment = dto.flowSegmentData ?: return "unavailable"

            if (segment.roadClosure == true) return "dark_red"

            val current = segment.currentSpeed ?: return "unavailable"
            val freeFlow = segment.freeFlowSpeed ?: return "unavailable"
            if (freeFlow <= 0.0) return "unavailable"

            val ratio = current / freeFlow
            return when {
                ratio >= 0.80 -> "green"
                ratio >= 0.50 -> "orange"
                ratio >= 0.20 -> "red"
                else -> "dark_red"
            }
        }
    }
}
