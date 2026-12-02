package com.example.data.local

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class UserCoordinates(
    val latitude: Double,
    val longitude: Double
)

sealed interface LocationFetchResult {
    data class Success(
        val coordinates: UserCoordinates,
        val accuracyMeters: Float?,
        val provider: String?,
        val speedMetersPerSecond: Float? = null,
        val bearingDegrees: Float? = null
    ) : LocationFetchResult

    data object PermissionDenied : LocationFetchResult
    data object GpsDisabled : LocationFetchResult
    data object Timeout : LocationFetchResult
    data class Unavailable(val reason: String) : LocationFetchResult
}

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            runCatching {
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private const val PREFS_NAME = "contextroute_location_prefs"
    private const val KEY_LAT = "last_lat"
    private const val KEY_LON = "last_lon"

    fun saveLastLocationSync(context: Context, latitude: Double, longitude: Double) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_LAT, latitude.toFloat())
                .putFloat(KEY_LON, longitude.toFloat())
                .apply()
        }
    }

    fun getLastLocationSync(context: Context): UserCoordinates? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LON)) return null
        val lat = prefs.getFloat(KEY_LAT, 0f).toDouble()
        val lon = prefs.getFloat(KEY_LON, 0f).toDouble()
        return if (lat != 0.0 && lon != 0.0) UserCoordinates(lat, lon) else null
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownLocation(context: Context): UserCoordinates? {
        if (!hasLocationPermission(context)) {
            return getLastLocationSync(context)
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        var bestLocation: Location? = null
        if (manager != null) {
            val fusedProviderName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER else "fused"
            val providers = listOf(
                fusedProviderName,
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )

            for (provider in providers) {
                val loc = runCatching {
                    if (manager.isProviderEnabled(provider)) {
                        manager.getLastKnownLocation(provider)
                    } else {
                        null
                    }
                }.getOrNull()

                if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                    bestLocation = loc
                }
            }
        }

        if (bestLocation != null) {
            saveLastLocationSync(context, bestLocation.latitude, bestLocation.longitude)
            return UserCoordinates(latitude = bestLocation.latitude, longitude = bestLocation.longitude)
        }

        return getLastLocationSync(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(
        context: Context,
        timeoutMs: Long = 8_000L
    ): LocationFetchResult {
        if (!hasLocationPermission(context)) return LocationFetchResult.PermissionDenied
        if (!isLocationEnabled(context)) return LocationFetchResult.GpsDisabled

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationFetchResult.Unavailable("Location service is unavailable on this device.")

        // Check if we already have a recent last-known fix (< 2 minutes old)
        val recentFix = findBestRecentLocation(manager, maxAgeMs = 120_000L)
        if (recentFix != null) {
            return LocationFetchResult.Success(
                coordinates = UserCoordinates(recentFix.latitude, recentFix.longitude),
                accuracyMeters = if (recentFix.hasAccuracy()) recentFix.accuracy else null,
                provider = recentFix.provider,
                speedMetersPerSecond = recentFix.speedOrNull(),
                bearingDegrees = recentFix.bearingOrNull()
            )
        }

        val activeProviders = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter { provider ->
            runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
        }

        if (activeProviders.isEmpty()) {
            val fallbackLast = getLastKnownLocation(context)
            return if (fallbackLast != null) {
                LocationFetchResult.Success(fallbackLast, null, "cached")
            } else {
                LocationFetchResult.GpsDisabled
            }
        }

        val freshFix = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { manager.removeUpdates(this) }
                        if (cont.isActive) cont.resume(location)
                    }

                    @Deprecated("Deprecated in Android API 29")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }

                activeProviders.forEach { provider ->
                    runCatching {
                        manager.requestLocationUpdates(
                            provider,
                            0L,
                            0f,
                            listener,
                            Looper.getMainLooper()
                        )
                    }
                }

                cont.invokeOnCancellation {
                    runCatching { manager.removeUpdates(listener) }
                }
            }
        }

        if (freshFix != null) {
            return LocationFetchResult.Success(
                coordinates = UserCoordinates(freshFix.latitude, freshFix.longitude),
                accuracyMeters = if (freshFix.hasAccuracy()) freshFix.accuracy else null,
                provider = freshFix.provider,
                speedMetersPerSecond = freshFix.speedOrNull(),
                bearingDegrees = freshFix.bearingOrNull()
            )
        }

        val fallbackLast = getLastKnownLocation(context)
        return if (fallbackLast != null) {
            LocationFetchResult.Success(fallbackLast, null, "last_known")
        } else {
            LocationFetchResult.Timeout
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLiveLocation(
        context: Context,
        minTimeMs: Long = 2_500L,
        minDistanceM: Float = 5f
    ): Flow<LocationFetchResult> = callbackFlow {
        if (!hasLocationPermission(context)) {
            trySend(LocationFetchResult.PermissionDenied)
            close()
            return@callbackFlow
        }
        if (!isLocationEnabled(context)) {
            trySend(LocationFetchResult.GpsDisabled)
            close()
            return@callbackFlow
        }

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            trySend(LocationFetchResult.Unavailable("Location service unavailable."))
            close()
            return@callbackFlow
        }

        getLastKnownLocation(context)?.let { coords ->
            trySend(LocationFetchResult.Success(coords, null, "last_known"))
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(
                    LocationFetchResult.Success(
                        coordinates = UserCoordinates(location.latitude, location.longitude),
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                        provider = location.provider,
                        speedMetersPerSecond = location.speedOrNull(),
                        bearingDegrees = location.bearingOrNull()
                    )
                )
            }

            override fun onProviderDisabled(provider: String) {
                if (!isLocationEnabled(context)) {
                    trySend(LocationFetchResult.GpsDisabled)
                }
            }

            @Deprecated("Deprecated in Android API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }

        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

        if (providers.isEmpty()) {
            trySend(LocationFetchResult.Unavailable("No active GPS or network location provider."))
        } else {
            providers.forEach { provider ->
                runCatching {
                    manager.requestLocationUpdates(
                        provider,
                        minTimeMs,
                        minDistanceM,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            }
        }

        awaitClose {
            runCatching { manager.removeUpdates(listener) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun findBestRecentLocation(manager: LocationManager, maxAgeMs: Long): Location? {
        val now = System.currentTimeMillis()
        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching {
                if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
            }.getOrNull() ?: continue
            if (now - loc.time <= maxAgeMs) {
                if (best == null || loc.accuracy < best.accuracy) {
                    best = loc
                }
            }
        }
        return best
    }

    private fun Location.speedOrNull(): Float? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasSpeed()) speed else null
    }

    private fun Location.bearingOrNull(): Float? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasBearing()) bearing else null
    }

    fun distanceInKm(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(toLat - fromLat)
        val dLon = Math.toRadians(toLon - fromLon)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(fromLat)) * cos(Math.toRadians(toLat)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatDistanceKm(km: Double): String {
        return if (km < 10.0) {
            String.format(java.util.Locale.ENGLISH, "%.1f km", km)
        } else {
            "${km.roundToInt()} km"
        }
    }
}
