package com.example.data.remote

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.data.local.DeviceTokenStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class BackendClientProvider(
    private val tokenStore: DeviceTokenStore? = null,
    private val customApiService: ContextRouteApiService? = null
) {
    private var tokenStoreInstance: DeviceTokenStore? = tokenStore
    private val mutex = Mutex()

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val apiService: ContextRouteApiService by lazy {
        customApiService ?: Retrofit.Builder()
            .baseUrl(BuildConfig.BACKEND_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ContextRouteApiService::class.java)
    }

    fun attachContext(context: Context) {
        if (tokenStoreInstance == null) {
            tokenStoreInstance = DeviceTokenStore(context.applicationContext)
        }
    }

    suspend fun ensureGuestToken(): String? = mutex.withLock {
        val store = tokenStoreInstance ?: return@withLock null
        val creds = store.getCredentials()

        if (!creds.guestToken.isNullOrBlank()) {
            return@withLock creds.guestToken
        }

        val instId = creds.installationId
        val recSecret = creds.recoverySecret

        // Attempt recovery if secret exists
        if (!recSecret.isNullOrBlank()) {
            runCatching {
                val req = GuestSessionRecoverRequestDto(
                    installation_id = instId,
                    recovery_secret = recSecret
                )
                val resp = apiService.recoverGuestSession(req)
                if (resp.isSuccessful && resp.body() != null) {
                    val body = resp.body()!!
                    store.saveSession(body.guest_token, body.recovery_secret)
                    return@withLock body.guest_token
                }
            }
        }

        // Fresh guest session creation
        return runCatching {
            val req = GuestSessionCreateRequestDto(
                installation_id = instId,
                device_info = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
                app_version = BuildConfig.VERSION_NAME
            )
            val resp = apiService.createGuestSession(req)
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                store.saveSession(body.guest_token, body.recovery_secret)
                body.guest_token
            } else null
        }.getOrNull()
    }

    suspend fun clearTokenOnly() {
        tokenStoreInstance?.clearTokenOnly()
    }
}
