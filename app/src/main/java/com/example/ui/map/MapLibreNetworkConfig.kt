package com.example.ui.map

import android.content.Context
import org.maplibre.android.MapLibre
import org.maplibre.android.module.http.HttpRequestUtil
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File

object MapProviderConfig {
    const val VECTOR_STYLE_URL = "https://tiles.openfreemap.org/styles/positron"
    internal const val MAP_CACHE_BYTES = 100L * 1024L * 1024L
    internal const val APP_USER_AGENT =
        "ContextRouteAI-Android/1.0 (+https://github.com/Tharunkumarpallapu21/New-context-Ai-App)"
}

object MapLibreNetworkConfig {
    @Volatile
    private var initialized = false

    @Volatile
    private var mapLibreInitialized = false

    /**
     * Performs the process-wide MapLibre setup once. Call from the main thread
     * after the first Compose frame so the rest of Home can render independently.
     */
    @Synchronized
    fun initializeMapLibre(context: Context) {
        if (mapLibreInitialized) return
        val appContext = context.applicationContext
        initialize(appContext)
        MapLibre.getInstance(appContext)
        mapLibreInitialized = true
    }

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return

        val cache = Cache(
            File(context.applicationContext.cacheDir, "maplibre-http-cache"),
            MapProviderConfig.MAP_CACHE_BYTES
        )
        val client = OkHttpClient.Builder()
            .cache(cache)
            .addInterceptor { chain ->
                val request = chain.request()
                val identifiedRequest = if (request.url.host == "tiles.openfreemap.org") {
                    request.newBuilder()
                        .header("User-Agent", MapProviderConfig.APP_USER_AGENT)
                        .build()
                } else {
                    request
                }
                chain.proceed(identifiedRequest)
            }
            .build()

        HttpRequestUtil.setOkHttpClient(client)
        initialized = true
    }
}
