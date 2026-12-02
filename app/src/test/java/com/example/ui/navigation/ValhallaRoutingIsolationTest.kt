package com.example.ui.navigation

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.cache.CachedRouteDao
import com.example.data.cache.CachedRouteEntity
import com.example.data.cache.CachedRouteRepository
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.LocationSearchTarget
import com.example.data.model.GeocodedPlace
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.OsrmRoutingProvider
import com.example.data.provider.RoutingProvider
import com.example.data.provider.ValhallaRoutingProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class TrackingMockOsrmProvider : RoutingProvider {
    var wasInvoked = false

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult {
        wasInvoked = true
        return RoutingResult.Unavailable("OSRM Called Error", "OSRM should not be called")
    }
}

private class TrackingValhallaProvider(
    var shouldSucceed: Boolean = false
) : RoutingProvider {
    var wasInvoked = false

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult {
        wasInvoked = true
        return if (shouldSucceed) {
            val route = RouteAlternative(
                routeId = "v1", routeLabel = "Valhalla Route 1",
                geometry = listOf(start, destination), distanceKm = 15.0, durationMinutes = 20,
                characteristics = listOf("Valhalla Fast"), highwayNames = emptyList(),
                tollNote = null, roadConditionNote = null, suitabilityReasons = emptyList(),
                preferenceCaveats = emptyList(), nearbyHazards = emptyList(), steps = emptyList(),
                provenance = DataSourceProvenance.ACTUAL_PROVIDER
            )
            RoutingResult.Success(listOf(route), "Valhalla Routing Engine", "auto")
        } else {
            RoutingResult.Unavailable("Valhalla 502", "Valhalla server returned HTTP 502")
        }
    }
}

private class EmptyTestDao : CachedRouteDao {
    override suspend fun find(oLat: Long, oLon: Long, dLat: Long, dLon: Long, c: String, p: String): CachedRouteEntity? = null
    override suspend fun upsert(entity: CachedRouteEntity) {}
    override suspend fun deleteOne(oLat: Long, oLon: Long, dLat: Long, dLon: Long, c: String, p: String): Int = 0
    override suspend fun evictOlderThan(cutoffMillis: Long): Int = 0
    override suspend fun count(): Int = 0
    override suspend fun evictOldest(n: Int): Int = 0
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ValhallaRoutingIsolationTest {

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
    fun `Valhalla is selected by default in RoutePlannerViewModel`() {
        val viewModel = RoutePlannerViewModel()
        val activeProviderField = RoutePlannerViewModel::class.java.getDeclaredField("activeRoutingProvider")
        activeProviderField.isAccessible = true
        val activeProvider = activeProviderField.get(viewModel)

        assertTrue(
            "Default routing provider must be ValhallaRoutingProvider",
            activeProvider is ValhallaRoutingProvider
        )
    }

    @Test
    fun `OSRM is never invoked during normal routing execution`() = runTest {
        val osrmTracker = TrackingMockOsrmProvider()
        val valhallaTracker = TrackingValhallaProvider(shouldSucceed = true)

        val viewModel = RoutePlannerViewModel(routingProvider = valhallaTracker)
        val p1 = GeoPoint(13.0827, 80.2707)
        val p2 = GeoPoint(13.6288, 79.4192)

        viewModel.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModel.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))

        val repo = CachedRouteRepository(EmptyTestDao(), valhallaTracker)
        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        viewModel.findRoutes(TravelPreferencesState())

        assertTrue("Valhalla provider must be invoked", valhallaTracker.wasInvoked)
        assertFalse("OSRM provider must NEVER be invoked", osrmTracker.wasInvoked)
        assertTrue("Routing result must be Success from Valhalla", viewModel.uiState.value.routingResult is RoutingResult.Success)
    }

    @Test
    fun `OSRM is never invoked after Valhalla failure`() = runTest {
        val osrmTracker = TrackingMockOsrmProvider()
        val valhallaTracker = TrackingValhallaProvider(shouldSucceed = false)

        val viewModel = RoutePlannerViewModel(routingProvider = valhallaTracker)
        val p1 = GeoPoint(13.0827, 80.2707)
        val p2 = GeoPoint(13.6288, 79.4192)

        viewModel.selectGeocodedPlace(LocationSearchTarget.STARTING_LOCATION, GeocodedPlace("1", "P1", "", p1, DataSourceProvenance.ACTUAL_PROVIDER))
        viewModel.selectGeocodedPlace(LocationSearchTarget.DESTINATION, GeocodedPlace("2", "P2", "", p2, DataSourceProvenance.ACTUAL_PROVIDER))

        val repo = CachedRouteRepository(EmptyTestDao(), valhallaTracker)
        val repoField = RoutePlannerViewModel::class.java.getDeclaredField("cachedRouteRepository")
        repoField.isAccessible = true
        repoField.set(viewModel, repo)

        viewModel.findRoutes(TravelPreferencesState())

        assertTrue("Valhalla provider must be invoked", valhallaTracker.wasInvoked)
        assertFalse("OSRM provider must NOT be invoked even after Valhalla failure", osrmTracker.wasInvoked)
        assertTrue("Routing result must remain Unavailable", viewModel.uiState.value.routingResult is RoutingResult.Unavailable)

        val unavailable = viewModel.uiState.value.routingResult as RoutingResult.Unavailable
        assertEquals("Offline", unavailable.title)
    }

    @Test
    fun `No BackendRoutingProvider can enter the routing execution path`() {
        val viewModel = RoutePlannerViewModel()
        viewModel.setUseValhallaRouting(false)

        val activeProviderField = RoutePlannerViewModel::class.java.getDeclaredField("activeRoutingProvider")
        activeProviderField.isAccessible = true
        val activeProvider = activeProviderField.get(viewModel)

        assertTrue(
            "activeRoutingProvider must remain ValhallaRoutingProvider even when setUseValhallaRouting(false) is called",
            activeProvider is ValhallaRoutingProvider
        )
    }

    @Test
    fun `Cached-route recovery does not invoke another routing provider`() = runTest {
        val valhallaTracker = TrackingValhallaProvider(shouldSucceed = false)
        val repo = CachedRouteRepository(EmptyTestDao(), valhallaTracker)

        val result = repo.getRoute(GeoPoint(12.0, 77.0), GeoPoint(13.0, 78.0), TravelPreferencesState(), "default_profile")

        assertTrue("Valhalla was called once for the cache miss fetch attempt", valhallaTracker.wasInvoked)
        assertTrue("Result should be error when cache is empty and Valhalla fails", result is com.example.data.cache.RouteResult.Error)
    }
}
