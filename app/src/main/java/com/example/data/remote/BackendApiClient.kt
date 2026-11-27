package com.example.data.remote

import android.content.Context
import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.HazardCategory
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
internal data class DeviceRegistrationRequest(
    val device_id: String,
    val recovery_token: String,
    val platform: String = "android",
    val app_version: String = BuildConfig.VERSION_NAME
)

@JsonClass(generateAdapter = true)
internal data class DeviceTokenRecoveryRequest(
    val recovery_token: String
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
    val severity: String? = null,
    val direction_of_travel: String? = null
)

@JsonClass(generateAdapter = true)
internal data class HazardCoordinates(
    val latitude: Double,
    val longitude: Double
)

@JsonClass(generateAdapter = true)
internal data class HazardResponseEnvelope(
    val data: HazardResponseData
)

@JsonClass(generateAdapter = true)
internal data class HazardResponseData(
    val id: String,
    val status: String
)

class BackendApiException(message: String) : Exception(message)

class BackendApiClient(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val identityStore = GuestIdentityStore(context)
    private val identityMutex = Mutex()

    val baseUrl: String
        get() = BackendUrlValidator.validateBaseUrl().getOrThrow()

    suspend fun ensureIdentity(forceRecovery: Boolean = false): GuestIdentity =
        withContext(Dispatchers.IO) {
            identityMutex.withLock {
                val existing = identityStore.readCredentials()
                if (existing != null && !forceRecovery && !existing.accessToken.isNullOrBlank()) {
                    return@withLock GuestIdentity(
                        deviceId = existing.deviceId,
                        accessToken = existing.accessToken,
                        recoveryToken = existing.recoveryToken
                    )
                }

                if (existing != null) {
                    val recovered = recoverDeviceToken(existing.deviceId, existing.recoveryToken)
                    if (recovered != null) {
                        identityStore.save(recovered)
                        return@withLock recovered
                    }
                    // Invalid/revoked recovery credentials cannot restore the old device.
                    // Start a new guest identity; local app data remains on the device.
                    identityStore.clearIdentity()
                }

                val deviceId = UUID.randomUUID().toString()
                val recoveryToken = createRecoveryToken()
                val registered = registerDevice(deviceId, recoveryToken)
                    ?: recoverDeviceToken(deviceId, recoveryToken)
                    ?: throw BackendApiException("Device registration did not return an access token.")
                identityStore.save(registered)
                registered
            }
        }

    private fun createRecoveryToken(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }

    private fun registerDevice(deviceId: String, recoveryToken: String): GuestIdentity? {
        val payload = DeviceRegistrationRequest(
            device_id = deviceId,
            recovery_token = recoveryToken,
            platform = "android",
            app_version = BuildConfig.VERSION_NAME
        )
        val body = moshi.adapter(DeviceRegistrationRequest::class.java)
            .toJson(payload)
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$baseUrl/api/v1/devices")
            .post(body)
            .header("X-Device-ID", deviceId)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw BackendApiException("Device registration failed (HTTP ${response.code}).")
            }
            val envelope = moshi.adapter(DeviceRegistrationEnvelope::class.java)
                .fromJson(response.body?.source() ?: throw BackendApiException("Empty registration response"))
                ?: throw BackendApiException("Invalid registration response")
            val token = envelope.data.access_token?.takeIf { it.isNotBlank() }
                ?: return null
            return GuestIdentity(envelope.data.device_id, token, recoveryToken)
        }
    }

    private fun recoverDeviceToken(deviceId: String, recoveryToken: String): GuestIdentity? {
        val payload = DeviceTokenRecoveryRequest(recovery_token = recoveryToken)
        val body = moshi.adapter(DeviceTokenRecoveryRequest::class.java)
            .toJson(payload)
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$baseUrl/api/v1/devices/$deviceId/token/recover")
            .post(body)
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403 || response.code == 404) return null
            if (!response.isSuccessful) {
                throw BackendApiException("Device token recovery failed (HTTP ${response.code}).")
            }
            val envelope = moshi.adapter(DeviceRegistrationEnvelope::class.java)
                .fromJson(response.body?.source() ?: throw BackendApiException("Empty recovery response"))
                ?: throw BackendApiException("Invalid recovery response")
            val token = envelope.data.access_token?.takeIf { it.isNotBlank() } ?: return null
            return GuestIdentity(envelope.data.device_id, token, recoveryToken)
        }
    }

    suspend fun submitHazard(
        category: HazardCategory,
        description: String,
        latitude: Double?,
        longitude: Double?,
        idempotencyKey: String
    ): String = withContext(Dispatchers.IO) {
        if (latitude == null || longitude == null) {
            throw BackendApiException("A hazard location is required")
        }

        var identity = ensureIdentity()
        var response = executeHazardSubmission(
            identity, category, description, latitude, longitude, idempotencyKey
        )
        if (response.code == 401) {
            response.close()
            identity = ensureIdentity(forceRecovery = true)
            response = executeHazardSubmission(
                identity, category, description, latitude, longitude, idempotencyKey
            )
        }

        response.use {
            if (!it.isSuccessful) {
                throw BackendApiException("Hazard submission failed (HTTP ${it.code}).")
            }
            val envelope = moshi.adapter(HazardResponseEnvelope::class.java)
                .fromJson(it.body?.source() ?: throw BackendApiException("Empty hazard response"))
                ?: throw BackendApiException("Invalid hazard response")
            envelope.data.id
        }
    }

    private fun executeHazardSubmission(
        identity: GuestIdentity,
        category: HazardCategory,
        description: String,
        latitude: Double,
        longitude: Double,
        idempotencyKey: String
    ): okhttp3.Response {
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
            .header("Idempotency-Key", idempotencyKey)
            .header("User-Agent", USER_AGENT)
            .build()
        return client.newCall(request).execute()
    }

    suspend fun clearAccessToken() {
        identityStore.clearAccessToken()
    }

    companion object {
        private const val USER_AGENT =
            "ContextRouteAI-Android/1.0 (+https://github.com/Tharunkumarpallapu21/New-context-Ai-App)"
    }
}
