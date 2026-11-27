package com.example.data.cache

import com.example.data.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CacheKeyNormalizerTest {

    @Test
    fun `same coordinate normalized twice returns identical pair`() {
        val p = GeoPoint(13.0827, 80.2707)
        assertEquals(CacheKeyNormalizer.normalize(p), CacheKeyNormalizer.normalize(p))
    }

    @Test
    fun `same coordinate rounded twice produces same normalized pair`() {
        val point1 = GeoPoint(13.082701, 80.270701)
        val point2 = GeoPoint(13.082704, 80.270704)

        val norm1 = CacheKeyNormalizer.normalize(point1)
        val norm2 = CacheKeyNormalizer.normalize(point2)

        assertEquals(norm1, norm2)
        assertEquals(1308270L, norm1.first)
        assertEquals(8027070L, norm1.second)
    }

    @Test
    fun `different profileId produces different string key`() {
        val origin = GeoPoint(13.0827, 80.2707)
        val dest = GeoPoint(13.6288, 79.4192)

        val key1 = CacheKeyNormalizer.buildStringKey(origin, dest, "auto", "profile_a")
        val key2 = CacheKeyNormalizer.buildStringKey(origin, dest, "auto", "profile_b")

        assertNotEquals(key1, key2)
    }

    @Test
    fun `different costingMode produces different string key`() {
        val origin = GeoPoint(13.0827, 80.2707)
        val dest = GeoPoint(13.6288, 79.4192)

        val key1 = CacheKeyNormalizer.buildStringKey(origin, dest, "auto", "profile_a")
        val key2 = CacheKeyNormalizer.buildStringKey(origin, dest, "pedestrian", "profile_a")

        assertNotEquals(key1, key2)
    }

    @Test
    fun `coordinates differing by less than 1m round to same key`() {
        val point1 = GeoPoint(13.082700, 80.270700)
        val point2 = GeoPoint(13.082703, 80.270703) // ~0.3m jitter

        val norm1 = CacheKeyNormalizer.normalize(point1)
        val norm2 = CacheKeyNormalizer.normalize(point2)

        assertEquals(norm1, norm2)
    }

    @Test
    fun `coordinates differing by more than 2m produce different keys`() = run {
        val point1 = GeoPoint(13.08270, 80.27070)
        val point2 = GeoPoint(13.08285, 80.27070) // ~16.6m difference

        val norm1 = CacheKeyNormalizer.normalize(point1)
        val norm2 = CacheKeyNormalizer.normalize(point2)

        assertNotEquals(norm1, norm2)
    }
}
