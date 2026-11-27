package com.example.ui.navigation

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.cache.CachedRouteDao
import com.example.data.cache.CachedRouteEntity
import com.example.data.cache.CachedRouteRepository
import com.example.data.cache.RouteSource
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.HazardReport
import com.example.data.model.LocationSearchTarget
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.RoutingProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class MockRoutingProvider(
    var result: RoutingResult = RoutingResult.Unavailable("Error", "Offline")
) : RoutingProvider {
    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult = result
}

private class MockDao : CachedRouteDao {
    private val db = mutableMapOf<String, CachedRouteEntity>()

    override suspend fun find(oLat: Long, oLon: Long, dLat: Long, dLon: Long, c: String, p: String): CachedRouteEntity? {
        return db["${oLat}_${oLon}:${dLat}_${dLon}:$c:$p"]
    }

    override suspend fun upsert(entity: CachedRouteEntity) {
        db["${entity.originLatKey}_${entity.originLonKey}:${entity.destLatKey}_${entity.destLonKey}:${entity.costingMode}:${entity.profileId}"] = entity
    }

    override suspend fun deleteOne(oLat: Long, oLon: Long, dLat: Long, dLon: Long, c: String, p: String): Int {
        val key = "${oLat}_${oLon}:${dLat}_${dLon}:$c:$p"
        return if (db.remove(key) != null) 1 else 0
    }

    override suspend fun evictOlderThan(cutoffMillis: Long): Int {
        val sizeBefore = db.size
        db.entries.removeIf { it.value.expiresAtMillis < cutoffMillis }
        return sizeBefore - db.size
    }

    override suspend fun count(): Int = db.size

    override suspend fun evictOldest(n: Int): Int {
        val keysToRemove = db.entries.sortedBy { it.value.cachedAtMillis }.take(n).map { it.key }
        keysToRemove.forEach { db.remove(it) }
        return keysToRemove.size
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoutePlannerViewModelCacheTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var app: Application

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ViewModel RouteResult LiveNetwork updates UI state correctly`() = runTest {
        val viewModel = RoutePlannerViewModel()
        val p1 = GeoPoint(13.0827, 80.2707)
        val p2 = GeoPoint(13.6288, 79.4192)

        viewModel.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModel.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))

        val mockRoute = RouteAlternative(
            routeId = "r1", routeLabel = "R1", geometry = listOf(p1, p2),
            distanceKm = 10.0, durationMinutes = 10, characteristics = emptyList(),
            highwayNames = emptyList(), tollNote = null, roadConditionNote = null,
            suitabilityReasons = emptyList(), preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(), steps = emptyList(), provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

        val mockProvider = MockRoutingProvider(RoutingResult.Success(listOf(mockRoute), "Mock", "auto"))
        val repo = CachedRouteRepository(MockDao(), mockProvider)

        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        viewModel.findRoutes(TravelPreferencesState())

        assertEquals(RouteSource.LIVE_NETWORK, viewModel.uiState.value.cachedRouteSource)
        assertNull(viewModel.uiState.value.cacheStatusMessage)
        assertNull(viewModel.uiState.value.cachedRouteAgeMillis)
    }

    @Test
    fun `ViewModel RouteResult FreshCache updates UI state with fresh badge message`() = runTest {
        val viewModel = RoutePlannerViewModel()
        val p1 = GeoPoint(13.0827, 80.2707)
        val p2 = GeoPoint(13.6288, 79.4192)

        viewModel.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModel.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))

        val mockRoute = RouteAlternative(
            routeId = "r1", routeLabel = "R1", geometry = listOf(p1, p2),
            distanceKm = 10.0, durationMinutes = 10, characteristics = emptyList(),
            highwayNames = emptyList(), tollNote = null, roadConditionNote = null,
            suitabilityReasons = emptyList(), preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(), steps = emptyList(), provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter<List<RouteAlternative>>(Types.newParameterizedType(List::class.java, RouteAlternative::class.java))
        val json = adapter.toJson(listOf(mockRoute))

        val mockDao = MockDao()
        val normO = com.example.data.cache.CacheKeyNormalizer.normalize(p1)
        val normD = com.example.data.cache.CacheKeyNormalizer.normalize(p2)
        val now = System.currentTimeMillis()

        mockDao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first, originLonKey = normO.second,
                destLatKey = normD.first, destLonKey = normD.second,
                costingMode = "auto", profileId = "default_profile",
                routeJson = json, schemaVersion = 1,
                cachedAtMillis = now - 1000L, expiresAtMillis = now + 100000L
            )
        )

        val repo = CachedRouteRepository(mockDao, MockRoutingProvider(), moshi)
        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        viewModel.findRoutes(TravelPreferencesState())

        assertEquals(RouteSource.FRESH_CACHE, viewModel.uiState.value.cachedRouteSource)
        assertNotNull(viewModel.uiState.value.cacheStatusMessage)
        assertTrue(viewModel.uiState.value.cacheStatusMessage!!.contains("fresh"))
    }

    @Test
    fun `ViewModel RouteResult StaleCache updates UI state with offline warning badge message`() = runTest {
        val viewModel = RoutePlannerViewModel()
        val p1 = GeoPoint(13.0827, 80.2707)
        val p2 = GeoPoint(13.6288, 79.4192)

        viewModel.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModel.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))

        val mockRoute = RouteAlternative(
            routeId = "r1", routeLabel = "R1", geometry = listOf(p1, p2),
            distanceKm = 10.0, durationMinutes = 10, characteristics = emptyList(),
            highwayNames = emptyList(), tollNote = null, roadConditionNote = null,
            suitabilityReasons = emptyList(), preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(), steps = emptyList(), provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter<List<RouteAlternative>>(Types.newParameterizedType(List::class.java, RouteAlternative::class.java))
        val json = adapter.toJson(listOf(mockRoute))

        val mockDao = MockDao()
        val normO = com.example.data.cache.CacheKeyNormalizer.normalize(p1)
        val normD = com.example.data.cache.CacheKeyNormalizer.normalize(p2)
        val now = System.currentTimeMillis()

        mockDao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first, originLonKey = normO.second,
                destLatKey = normD.first, destLonKey = normD.second,
                costingMode = "auto", profileId = "default_profile",
                routeJson = json, schemaVersion = 1,
                cachedAtMillis = now - 2 * 24 * 60 * 60 * 1000L,
                expiresAtMillis = now - 1000L // Expired but stale fallback
            )
        )

        val repo = CachedRouteRepository(mockDao, MockRoutingProvider(RoutingResult.Unavailable("Error", "Offline")), moshi)
        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        viewModel.findRoutes(TravelPreferencesState())

        assertEquals(RouteSource.STALE_CACHE, viewModel.uiState.value.cachedRouteSource)
        assertNotNull(viewModel.uiState.value.cacheStatusMessage)
        assertTrue(viewModel.uiState.value.cacheStatusMessage!!.contains("Offline"))
    }

    @Test
    fun `different selectedProfileId produces different cache entries for same route`() = runTest {
        val viewModelA = RoutePlannerViewModel()
        val viewModelB = RoutePlannerViewModel()
        val p1 = GeoPoint(13.0827, 80.2707)
        val p2 = GeoPoint(13.6288, 79.4192)

        val mockRoute = RouteAlternative(
            routeId = "r1", routeLabel = "R1", geometry = listOf(p1, p2),
            distanceKm = 10.0, durationMinutes = 10, characteristics = emptyList(),
            highwayNames = emptyList(), tollNote = null, roadConditionNote = null,
            suitabilityReasons = emptyList(), preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(), steps = emptyList(), provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

        val localMoshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val sharedDao = MockDao()
        val mockProvider = MockRoutingProvider(RoutingResult.Success(listOf(mockRoute), "Mock", "auto"))
        val sharedRepo = CachedRouteRepository(sharedDao, mockProvider, localMoshi)

        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModelA, sharedRepo)
        repoField.set(viewModelB, sharedRepo)

        viewModelA.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModelA.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModelA.findRoutes(TravelPreferencesState(selectedProfileId = "senior_profile"))

        viewModelB.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModelB.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModelB.findRoutes(TravelPreferencesState(selectedProfileId = "pregnant_profile"))

        assertEquals(2, sharedDao.count())
    }
}
