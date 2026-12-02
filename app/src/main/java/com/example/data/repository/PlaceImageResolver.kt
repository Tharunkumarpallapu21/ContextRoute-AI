package com.example.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.local.LocationHelper
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.provider.NominatimOsmGeocodingProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed interface PlaceImageResult {
    data class LocalDrawable(@DrawableRes val drawableRes: Int) : PlaceImageResult
    data class RemoteBitmap(val bitmap: ImageBitmap, val rawBitmap: android.graphics.Bitmap, val attribution: String) : PlaceImageResult
    data class CategoryBadge(val categoryName: String) : PlaceImageResult
}

internal data class WikiThumbnailDto(
    val source: String? = null,
    val width: Int? = null,
    val height: Int? = null
)

internal data class WikiPageSummaryDto(
    val type: String? = null,
    val title: String? = null,
    val displaytitle: String? = null,
    val thumbnail: WikiThumbnailDto? = null,
    val description: String? = null
)

class PlaceImageResolver(
    private val client: OkHttpClient = defaultOkHttpClient()
) {
    private val memoryCache = ConcurrentHashMap<String, PlaceImageResult>()
    private val negativeCache = ConcurrentHashMap<String, Boolean>()

    suspend fun resolveImage(
        context: Context?,
        placeId: String,
        title: String,
        subtitle: String = "",
        @DrawableRes explicitDrawableRes: Int? = null
    ): PlaceImageResult = withContext(Dispatchers.IO) {
        // 1. Explicit bundled drawable
        if (explicitDrawableRes != null && explicitDrawableRes != 0) {
            val res = PlaceImageResult.LocalDrawable(explicitDrawableRes)
            memoryCache[placeId] = res
            return@withContext res
        }

        // 2. Memory cache check
        memoryCache[placeId]?.let { return@withContext it }
        if (negativeCache[placeId] == true) {
            return@withContext PlaceImageResult.CategoryBadge("Default")
        }

        // 3. Disk cache check
        val cacheDir = context?.cacheDir?.let { File(it, "place_images") }
        if (cacheDir != null && cacheDir.exists()) {
            val missFile = File(cacheDir, "${sanitizeFileName(placeId)}.miss")
            if (missFile.exists()) {
                negativeCache[placeId] = true
                return@withContext PlaceImageResult.CategoryBadge("Default")
            }

            val cachedFile = File(cacheDir, "${sanitizeFileName(placeId)}.png")
            if (cachedFile.exists() && cachedFile.length() > 0) {
                runCatching {
                    val bitmap = BitmapFactory.decodeFile(cachedFile.absolutePath)
                    if (bitmap != null) {
                        val res = PlaceImageResult.RemoteBitmap(
                            bitmap = bitmap.asImageBitmap(),
                            rawBitmap = bitmap,
                            attribution = "Images: Wikipedia / Wikimedia Commons"
                        )
                        memoryCache[placeId] = res
                        return@withContext res
                    }
                }
            }
        }

        // Check network availability
        val isOnline = context != null && LocationHelper.isNetworkAvailable(context)
        if (!isOnline) {
            return@withContext PlaceImageResult.CategoryBadge("Default")
        }

        // 4. Remote Wikipedia REST Summary Lookup
        val cleanTitle = normalizeTitle(title)
        if (cleanTitle.isBlank()) {
            negativeCache[placeId] = true
            if (cacheDir != null) saveNegativeCacheMarker(cacheDir, placeId)
            return@withContext PlaceImageResult.CategoryBadge("Default")
        }

        val remoteRes = fetchWikipediaThumbnail(cleanTitle, title)
        if (remoteRes != null) {
            memoryCache[placeId] = remoteRes
            if (cacheDir != null) {
                saveBitmapToDisk(remoteRes, cacheDir, placeId)
            }
            return@withContext remoteRes
        }

        negativeCache[placeId] = true
        if (cacheDir != null) saveNegativeCacheMarker(cacheDir, placeId)
        PlaceImageResult.CategoryBadge("Default")
    }

    private fun fetchWikipediaThumbnail(cleanTitle: String, originalTitle: String): PlaceImageResult.RemoteBitmap? {
        val encodedTitle = runCatching { URLEncoder.encode(cleanTitle, "UTF-8") }.getOrDefault(cleanTitle)
        val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ContextRouteAI/1.0 (Android; https://contextroute.ai)")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                val dto = responseAdapter.fromJson(body) ?: return@use null

                if (dto.type == "disambiguation") return@use null
                val thumbnailUrl = dto.thumbnail?.source ?: return@use null

                val titleMatch = dto.title.orEmpty().equals(cleanTitle, ignoreCase = true) ||
                    originalTitle.contains(dto.title.orEmpty(), ignoreCase = true) ||
                    dto.title.orEmpty().contains(originalTitle.split(" ").firstOrNull().orEmpty(), ignoreCase = true)

                if (!titleMatch) return@use null

                val imgRequest = Request.Builder()
                    .url(thumbnailUrl)
                    .header("User-Agent", "ContextRouteAI/1.0 (Android; https://contextroute.ai)")
                    .get()
                    .build()

                client.newCall(imgRequest).execute().use { imgResponse ->
                    if (!imgResponse.isSuccessful) return@use null
                    val bytes = imgResponse.body?.bytes() ?: return@use null
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                    PlaceImageResult.RemoteBitmap(
                        bitmap = bitmap.asImageBitmap(),
                        rawBitmap = bitmap,
                        attribution = "Images: Wikipedia / Wikimedia Commons"
                    )
                }
            }
        }.getOrNull()
    }

    private fun saveBitmapToDisk(remoteRes: PlaceImageResult.RemoteBitmap, cacheDir: File, placeId: String) {
        runCatching {
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val file = File(cacheDir, "${sanitizeFileName(placeId)}.png")
            java.io.FileOutputStream(file).use { out ->
                remoteRes.rawBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, out)
            }
        }
    }

    private fun saveNegativeCacheMarker(cacheDir: File, placeId: String) {
        runCatching {
            if (!cacheDir.exists()) cacheDir.mkdirs()
            File(cacheDir, "${sanitizeFileName(placeId)}.miss").createNewFile()
        }
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val responseAdapter = moshi.adapter(WikiPageSummaryDto::class.java)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()

        fun normalizeTitle(title: String): String {
            return title.replace(Regex("(?i)\\b(temple|fort|beach|falls|park|lake|gardens|promenade|city|amman|and|&)\\b"), "")
                .trim()
                .ifEmpty { title }
        }

        fun sanitizeFileName(name: String): String {
            return name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        }
    }
}
