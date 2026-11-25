# ContextRoute AI — Android Backend Integration Guide

This guide explains how to connect the existing **ContextRoute AI** Android application to the deployed FastAPI backend service.

---

## 1. API Base URL Configuration

1. In the Android project's `app/build.gradle.kts`, configure the backend API Base URL:
   ```kotlin
   buildTypes {
       debug {
           // Local emulator testing (10.0.2.2 maps to host localhost)
           buildConfigField("String", "BACKEND_BASE_URL", "\"http://10.0.2.2:8000/api/v1/\"")
       }
       release {
           // Production Render Web Service URL
           buildConfigField("String", "BACKEND_BASE_URL", "\"https://contextroute-backend.onrender.com/api/v1/\"")
       }
   }
   ```

---

## 2. Guest Session Initialization (`DeviceTokenStore`)

Implement a `DeviceTokenStore` in Android to generate and persist the guest installation identifier and token:

```kotlin
class DeviceTokenStore(private val context: Context) {
    suspend fun getOrCreateGuestToken(): String {
        // Reads stored guest_token from DataStore; if missing, calls POST /api/v1/auth/guest-session
        // with UUID installation_id and stores returned guest_token and recovery_secret
    }
}
```

Attach `X-Guest-Token: <gt_...>` to OkHttp interceptor:
```kotlin
val authInterceptor = Interceptor { chain ->
    val token = runBlocking { deviceTokenStore.getOrCreateGuestToken() }
    val request = chain.request().newBuilder()
        .header("X-Guest-Token", token)
        .build()
    chain.proceed(request)
}
```

---

## 3. Remote Retrofit Service Interface

Map Retrofit interfaces to backend REST endpoints:

```kotlin
interface ContextRouteApiService {
    @POST("routing/calculate")
    suspend fun calculateRoute(@Body request: RouteCalculateRequest): Response<RouteCalculateResponse>

    @GET("geocoding/search")
    suspend fun searchPlaces(@Query("query") query: String): Response<GeocodingSearchResponse>

    @POST("hazards")
    suspend fun submitHazard(@Body report: HazardSubmitRequest): Response<HazardSubmitResponse>

    @POST("hazards/sync")
    suspend fun syncBatchHazards(@Body batch: HazardSyncBatchRequest): Response<HazardSyncBatchResponse>
}
```

---

## 4. Fallback Architecture & Offline Resilience

- **Cold Start Handling:** Handle initial HTTP timeout during Render free-tier cold starts (up to 30s) by retrying gracefully or displaying a non-blocking loading state.
- **Offline Mode:** If network is unavailable or backend is unreachable, the Android app seamlessly falls back to its existing local implementations (`LocalExploreRepository`, `LocalNearbyRepository`, `LocalEmergencyRepository`, and local OSRM/Nominatim calls).

---
*End of Android Integration Guide.*
