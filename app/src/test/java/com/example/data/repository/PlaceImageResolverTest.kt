package com.example.data.repository

import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceImageResolverTest {

    @Test
    fun `resolveImage returns explicit LocalDrawable when drawable is provided`() = runTest {
        val resolver = PlaceImageResolver()
        val result = resolver.resolveImage(
            context = null,
            placeId = "dest_munnar",
            title = "Munnar",
            explicitDrawableRes = 101
        )
        assertTrue(result is PlaceImageResult.LocalDrawable)
        assertEquals(101, (result as PlaceImageResult.LocalDrawable).drawableRes)
    }

    @Test
    fun `resolveImage falls back to CategoryBadge when offline and no explicit drawable`() = runTest {
        val resolver = PlaceImageResolver()
        val result = resolver.resolveImage(
            context = null,
            placeId = "dest_meenakshi",
            title = "Meenakshi Amman Temple"
        )
        assertTrue(result is PlaceImageResult.CategoryBadge)
    }

    @Test
    fun `normalizeTitle cleans common descriptive keywords`() {
        assertEquals("Meenakshi", PlaceImageResolver.normalizeTitle("Meenakshi Amman Temple"))
        assertEquals("Golconda", PlaceImageResolver.normalizeTitle("Golconda Fort"))
        assertEquals("Munnar", PlaceImageResolver.normalizeTitle("Munnar"))
    }

    @Test
    fun `sanitizeFileName replaces illegal characters`() {
        assertEquals("dest_taj_mahal", PlaceImageResolver.sanitizeFileName("dest_taj_mahal"))
        assertEquals("np_delhi_1_2", PlaceImageResolver.sanitizeFileName("np/delhi:1.2"))
    }

    @Test
    fun `resolveImage rejects disambiguation page summary`() = runTest {
        val mockClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val json = """
                    {
                      "type": "disambiguation",
                      "title": "Kochi",
                      "thumbnail": { "source": "https://example.com/thumb.jpg" }
                    }
                """.trimIndent()
                okhttp3.Response.Builder()
                    .request(request)
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val resolver = PlaceImageResolver(mockClient)
        val result = resolver.resolveImage(
            context = null,
            placeId = "city_kochi",
            title = "Kochi"
        )
        assertTrue(result is PlaceImageResult.CategoryBadge)
    }
}
