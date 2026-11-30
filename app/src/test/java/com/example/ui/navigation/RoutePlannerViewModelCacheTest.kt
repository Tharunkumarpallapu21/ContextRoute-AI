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
    var callCount = 0

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>,
        forceRefresh: Boolean
    ): RoutingResult {
        callCount++
        return result
    }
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
                costingMode = "valhalla", profileId = "default_profile",
                routeJson = json, schemaVersion = 2,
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
                costingMode = "valhalla", profileId = "default_profile",
                routeJson = json, schemaVersion = 2,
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

    @Test
    fun `end-to-end real-time routing lifecycle on arbitrary coordinates transitions cleanly across states`() = runTest {
        val viewModel = RoutePlannerViewModel()

        val p1 = GeoPoint(18.5204, 73.8567) // Pune
        val p2 = GeoPoint(19.0760, 72.8777) // Mumbai

        val mockRoute1 = RouteAlternative(
            routeId = "route_pune_mumbai_v1", routeLabel = "Via Expressway V1", geometry = listOf(p1, p2),
            distanceKm = 148.0, durationMinutes = 150, characteristics = listOf("Fastest"),
            highwayNames = listOf("Mumbai-Pune Expressway"), tollNote = null, roadConditionNote = null,
            suitabilityReasons = emptyList(), preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(), steps = emptyList(), provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

        val localMoshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val mockDao = MockDao()
        val mockProvider = MockRoutingProvider(RoutingResult.Success(listOf(mockRoute1), "Valhalla", "driving"))

        var simulatedTime = 1_000_000_000L
        val repo = CachedRouteRepository(
            dao = mockDao,
            routingProvider = mockProvider,
            moshi = localMoshi,
            clock = { simulatedTime }
        )

        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        viewModel.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("pune", "Pune", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModel.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("mumbai", "Mumbai", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))

        // 1. Online query (LiveNetwork) -> writes route to Room v2 cache
        viewModel.findRoutes(TravelPreferencesState(selectedProfileId = "commute_profile"))

        assertEquals(RouteSource.LIVE_NETWORK, viewModel.uiState.value.cachedRouteSource)
        assertNull(viewModel.uiState.value.cacheStatusMessage)
        assertEquals(1, mockDao.count())

        // 2. Subsequent offline query within TTL -> returns FreshCache with zero provider calls
        mockProvider.result = RoutingResult.Unavailable("Offline", "Network disconnected")
        mockProvider.callCount = 0

        viewModel.findRoutes(TravelPreferencesState(selectedProfileId = "commute_profile"))

        assertEquals(RouteSource.FRESH_CACHE, viewModel.uiState.value.cachedRouteSource)
        assertNotNull(viewModel.uiState.value.cacheStatusMessage)
        assertTrue(viewModel.uiState.value.cacheStatusMessage!!.contains("fresh"))
        assertEquals(0, mockProvider.callCount)

        // 3. Subsequent offline query after TTL expiry within maxStale -> returns StaleCache
        simulatedTime += 26 * 60 * 60 * 1000L // 26 hours later (> 24h TTL)

        viewModel.findRoutes(TravelPreferencesState(selectedProfileId = "commute_profile"))

        assertEquals(RouteSource.STALE_CACHE, viewModel.uiState.value.cachedRouteSource)
        assertNotNull(viewModel.uiState.value.cacheStatusMessage)
        assertTrue(viewModel.uiState.value.cacheStatusMessage!!.contains("Offline"))

        // 4. forceRefresh = true when online -> updates cached entry in place and transitions state back to LiveNetwork
        val mockRoute2 = mockRoute1.copy(routeLabel = "Via Expressway V2 Updated")
        mockProvider.result = RoutingResult.Success(listOf(mockRoute2), "Valhalla", "driving")

        val prefsWithProfile = TravelPreferencesState(selectedProfileId = "commute_profile")
        val cacheVariant = com.example.data.cache.CacheKeyNormalizer.buildPreferenceFingerprint("valhalla", "commute_profile", prefsWithProfile)
        val getRouteRes = repo.getRoute(
            p1,
            p2,
            prefsWithProfile,
            "commute_profile",
            forceRefresh = true,
            costingMode = "valhalla"
        )

        assertTrue(getRouteRes is com.example.data.cache.RouteResult.LiveNetwork)
        assertEquals(1, mockDao.count()) // Overwritten in-place, count stays 1

        val updatedEntity = mockDao.find(
            com.example.data.cache.CacheKeyNormalizer.normalize(p1).first,
            com.example.data.cache.CacheKeyNormalizer.normalize(p1).second,
            com.example.data.cache.CacheKeyNormalizer.normalize(p2).first,
            com.example.data.cache.CacheKeyNormalizer.normalize(p2).second,
            cacheVariant,
            "commute_profile"
        )
        assertNotNull(updatedEntity)
        assertEquals(simulatedTime, updatedEntity?.cachedAtMillis)
        assertTrue(updatedEntity?.routeJson?.contains("Expressway V2 Updated") == true)
    }

    @Test
    fun `triggering forceRefresh on ViewModel resets stale badge and state to LiveNetwork`() = runTest {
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
                costingMode = com.example.data.cache.CacheKeyNormalizer.buildPreferenceFingerprint("valhalla", "senior_profile", TravelPreferencesState(selectedProfileId = "senior_profile")), profileId = "senior_profile",
                routeJson = json, schemaVersion = 2,
                cachedAtMillis = now - 2 * 24 * 60 * 60 * 1000L,
                expiresAtMillis = now - 1000L // Stale cache
            )
        )

        val mockProvider = MockRoutingProvider(RoutingResult.Unavailable("Error", "Offline"))
        val repo = CachedRouteRepository(mockDao, mockProvider, moshi)
        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        val prefs = TravelPreferencesState(selectedProfileId = "senior_profile")

        // First call resolves StaleCache (populating non-null cacheStatusMessage and cachedRouteAgeMillis)
        viewModel.findRoutes(prefs)

        assertEquals(RouteSource.STALE_CACHE, viewModel.uiState.value.cachedRouteSource)
        assertNotNull(viewModel.uiState.value.cacheStatusMessage)
        assertNotNull(viewModel.uiState.value.cachedRouteAgeMillis)

        // Now mock provider succeeds and trigger forceRefresh = true
        mockProvider.result = RoutingResult.Success(listOf(mockRoute), "Valhalla", "driving")
        viewModel.findRoutes(prefs, forceRefresh = true)

        // Assert state reset
        assertEquals(RouteSource.LIVE_NETWORK, viewModel.uiState.value.cachedRouteSource)
        assertNull(viewModel.uiState.value.cacheStatusMessage)
        assertNull(viewModel.uiState.value.cachedRouteAgeMillis)
    }
}
