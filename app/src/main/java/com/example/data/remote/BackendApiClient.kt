package com.example.data.remote

import android.content.Context
import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.HazardCategory
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random

@JsonClass(generateAdapter = true)
internal data class DeviceRegistrationRequest(
    val device_id: String,
    val recovery_token: String,
    val platform: String = "android",
    val app_version: String = "1.0"
)

@JsonClass(generateAdapter = true)
internal data class DeviceRegistrationEnvelope(
    val data: DeviceRegistrationData
)

@JsonClass(generateAdapter = true)
internal data class DeviceRegistrationData(
    val device_id: String,
    val access_token: String?,
    val created: Boolean
)

@JsonClass(generateAdapter = true)
internal data class HazardEnvelope(
    val hazard_type: String,
    val coordinates: HazardCoordinates,
    val description: String?,
    val severity: String? = null
)

@JsonClass(generateAdapter = true)
internal data class HazardCoordinates(
    val latitude: Double,
    val longitude: Double
)

class BackendApiException(message: String) : Exception(message)

class BackendApiClient(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val identityStore = GuestIdentityStore(context)

    val baseUrl: String
        get() = BuildConfig.CONTEXTROUTE_BACKEND_BASE_URL.trimEnd('/')

    suspend fun ensureIdentity(): GuestIdentity = withContext(Dispatchers.IO) {
        identityStore.read()?.let { return@withContext it }

        val deviceId = UUID.randomUUID().toString()
        val recoveryBytes = Random.nextBytes(32)
        val recoveryToken = Base64.encodeToString(
            recoveryBytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val requestDto = DeviceRegistrationRequest(deviceId, recoveryToken)
        val body = moshi.adapter(DeviceRegistrationRequest::class.java)
            .toJson(requestDto)
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$baseUrl/api/v1/devices")
            .post(body)
            .header("X-Device-ID", deviceId)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw BackendApiException("Device registration failed (${response.code}).")
            }
            val envelope = moshi.adapter(DeviceRegistrationEnvelope::class.java)
                .fromJson(response.body?.source() ?: throw BackendApiException("Empty registration response"))
                ?: throw BackendApiException("Invalid registration response")
            val accessToken = envelope.data.access_token
                ?: throw BackendApiException("Backend did not return an access token")
            val identity = GuestIdentity(envelope.data.device_id, accessToken, recoveryToken)
            identityStore.save(identity)
            identity
        }
    }

    suspend fun submitHazard(
        category: HazardCategory,
        description: String,
        latitude: Double?,
        longitude: Double?
    ): String = withContext(Dispatchers.IO) {
        if (latitude == null || longitude == null) {
            throw BackendApiException("A hazard location is required")
        }
        val identity = ensureIdentity()
        val payload = HazardEnvelope(
            hazard_type = category.id,
            coordinates = HazardCoordinates(latitude, longitude),
            description = description.ifBlank { null }
        )
        val body = moshi.adapter(HazardEnvelope::class.java)
            .toJson(payload)
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$baseUrl/api/v1/hazards")
            .post(body)
            .header("Authorization", "Bearer ${identity.accessToken}")
            .header("X-Device-ID", identity.deviceId)
            .header("Idempotency-Key", UUID.randomUUID().toString())
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw BackendApiException("Hazard submission failed (${response.code}).")
            }
            val bodyText = response.body?.string().orEmpty()
            val idMatch = Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").find(bodyText)
                ?: throw BackendApiException("Hazard submission returned no report ID")
            idMatch.groupValues[1]
        }
    }
}
