package com.example.data.remote

import android.content.Context
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit client for public backend reads (such as geocoding) plus a single
 * canonical guest identity delegate. Device registration/recovery is implemented
 * by BackendApiClient against the current /devices contract.
 */
class BackendClientProvider(
    private val customApiService: ContextRouteApiService? = null
) {
    private var backendApiClient: BackendApiClient? = null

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
            .baseUrl("${BackendUrlValidator.validateBaseUrl().getOrThrow()}/api/v1/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ContextRouteApiService::class.java)
    }

    fun attachContext(context: Context) {
        if (backendApiClient == null) {
            backendApiClient = BackendApiClient(context.applicationContext)
        }
    }

    suspend fun ensureGuestToken(): String? =
        backendApiClient?.ensureIdentity()?.accessToken

    suspend fun clearTokenOnly() {
        backendApiClient?.clearAccessToken()
    }
}
