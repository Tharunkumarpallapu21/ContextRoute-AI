package com.example.data.cache

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.RoutingProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class PreCacheTestRoutingProvider(
    var shouldFailRouteId: String? = null
) : RoutingProvider {
    var callCount = 0

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>,
        forceRefresh: Boolean
    ): RoutingResult {
        callCount++
        val route = RouteAlternative(
            routeId = "route_${start.latitude}",
            routeLabel = "Route",
            geometry = listOf(start, destination),
            distanceKm = 100.0,
            durationMinutes = 90,
            characteristics = emptyList(),
            highwayNames = emptyList(),
            tollNote = null,
            roadConditionNote = null,
            suitabilityReasons = emptyList(),
            preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(),
            steps = emptyList(),
            provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

        val targetDemoRoute = DEMO_ROUTES.find {
            Math.abs(it.origin.latitude - start.latitude) < 0.01 &&
            Math.abs(it.destination.latitude - destination.latitude) < 0.01
        }

        if (targetDemoRoute != null && targetDemoRoute.id == shouldFailRouteId) {
            return RoutingResult.Unavailable("Error", "Failed to fetch $shouldFailRouteId")
        }

        return RoutingResult.Success(listOf(route), "Mock", "auto")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DemoRoutePreCacherTest {

    private lateinit var db: CachedRouteDatabase
    private lateinit var dao: CachedRouteDao
    private lateinit var moshi: Moshi
    private val prefs = TravelPreferencesState()
    private val profileId = "pre_cache_profile"

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CachedRouteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.cachedRouteDao()
        moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `preCacheAll caches all 3 demo routes successfully`() = runTest {
        val provider = PreCacheTestRoutingProvider()
        val repo = CachedRouteRepository(dao, provider, moshi)
        val preCacher = DemoRoutePreCacher(repo)

        val result = preCacher.preCacheAll(prefs, profileId)

        assertEquals(3, result.successes.size)
        assertEquals(0, result.failures.size)
        assertEquals(3, provider.callCount)
    }

    @Test
    fun `preCacheAll continues on single route failure and reports partial success`() = runTest {
        val provider = PreCacheTestRoutingProvider(shouldFailRouteId = "tirupati_bengaluru")
        val repo = CachedRouteRepository(dao, provider, moshi)
        val preCacher = DemoRoutePreCacher(repo)

        val result = preCacher.preCacheAll(prefs, profileId)

        assertEquals(2, result.successes.size)
        assertEquals(1, result.failures.size)
        assertEquals("tirupati_bengaluru", result.failures.first().first)
    }

    @Test
    fun `second preCacheAll call makes zero provider network calls due to fresh cache hits`() = runTest {
        val provider = PreCacheTestRoutingProvider()
        val repo = CachedRouteRepository(dao, provider, moshi)
        val preCacher = DemoRoutePreCacher(repo)

        val firstResult = preCacher.preCacheAll(prefs, profileId)
        assertEquals(3, firstResult.successes.size)
        assertEquals(3, provider.callCount)

        // Reset provider call counter
        provider.callCount = 0

        val secondResult = preCacher.preCacheAll(prefs, profileId)
        assertEquals(3, secondResult.successes.size)
        assertEquals(0, provider.callCount) // Zero network calls!
    }
}
