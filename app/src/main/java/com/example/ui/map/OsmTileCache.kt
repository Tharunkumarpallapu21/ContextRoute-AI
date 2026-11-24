package com.example.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.data.provider.NominatimOsmGeocodingProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object OsmTileCache {

    private const val CACHE_FOLDER_NAME = "osm_tiles"

    private val memoryCache = object : LruCache<String, Bitmap>(64) {}
    private val concurrencyGate = Semaphore(4)

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun getTile(
        context: Context,
        zoom: Int,
        x: Int,
        y: Int,
        allowNetwork: Boolean
    ): Bitmap? {
        val key = "$zoom/$x/$y"
        memoryCache.get(key)?.let { return it }

        val diskBitmap = withContext(Dispatchers.IO) {
            val file = tileFile(context, zoom, x, y)
            if (file.exists() && file.length() > 0L) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
        if (diskBitmap != null) {
            memoryCache.put(key, diskBitmap)
            return diskBitmap
        }

        if (!allowNetwork) return null

        return concurrencyGate.withPermit {
            withContext(Dispatchers.IO) {
                val url = "https://tile.openstreetmap.org/$zoom/$x/$y.png"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
                    .get()
                    .build()

                runCatching {
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@withContext null
                        val bytes = response.body?.bytes() ?: return@withContext null
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: return@withContext null
                        val outFile = tileFile(context, zoom, x, y)
                        outFile.parentFile?.mkdirs()
                        runCatching { outFile.writeBytes(bytes) }
                        memoryCache.put(key, bmp)
                        bmp
                    }
                }.getOrNull()
            }
        }
    }

    fun getCacheSizeBytes(context: Context): Long {
        val root = File(context.cacheDir, CACHE_FOLDER_NAME)
        if (!root.exists()) return 0L
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearCache(context: Context) {
        memoryCache.evictAll()
        val root = File(context.cacheDir, CACHE_FOLDER_NAME)
        if (root.exists()) {
            runCatching { root.deleteRecursively() }
        }
    }

    private fun tileFile(context: Context, zoom: Int, x: Int, y: Int): File {
        return File(context.cacheDir, "$CACHE_FOLDER_NAME/$zoom/$x/$y.png")
    }
}
