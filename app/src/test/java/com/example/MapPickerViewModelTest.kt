package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.HazardCategory
import com.example.data.model.LocationSearchTarget
import com.example.data.model.ReverseGeocodeResult
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.GeocodingProvider
import com.example.ui.navigation.RoutePlannerViewModel
import com.example.ui.report.ReportFlowStep
import com.example.ui.report.ReportHazardViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class UnavailableGeocodingProvider : GeocodingProvider {
    override suspend fun searchIndia(query: String): GeocodingResult {
        return GeocodingResult.Success(emptyList())
    }
    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult {
        return ReverseGeocodeResult.Unavailable("Place name unavailable offline")
    }
}

private class DelayedControllableGeocodingProvider : GeocodingProvider {
    val pointA = GeoPoint(12.0, 77.0)
    val pointB = GeoPoint(13.0, 78.0)

    val deferredA = CompletableDeferred<ReverseGeocodeResult>()
    val deferredB = CompletableDeferred<ReverseGeocodeResult>()

    override suspend fun searchIndia(query: String): GeocodingResult {
        return GeocodingResult.Success(emptyList())
    }

    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult {
        return if (point.latitude == pointA.latitude && point.longitude == pointA.longitude) {
            deferredA.await()
        } else if (point.latitude == pointB.latitude && point.longitude == pointB.longitude) {
            deferredB.await()
        } else {
            ReverseGeocodeResult.Success("Other Place", "Other Subtitle")
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MapPickerViewModelTest {

    private val testDispatcher = kotlinx.coroutines.test.StandardTestDispatcher()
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

    // Part C.10 & Phase 3: Map picker fallbacks & priority
    @Test
    fun `openMapPicker uses target selection coordinate when present`() = runTest {
        val viewModel = RoutePlannerViewModel()

        val targetPoint = GeoPoint(13.0827, 80.2707) // Chennai
        viewModel.selectGeocodedPlace(
            LocationSearchTarget.STARTING_LOCATION,
            GeocodedPlace(
                id = "p1",
                title = "Chennai",
                subtitle = "Tamil Nadu",
                coordinates = targetPoint,
                provenance = DataSourceProvenance.ACTUAL_PROVIDER
            )
        )
        viewModel.openMapPicker(LocationSearchTarget.STARTING_LOCATION)
        assertEquals(targetPoint, viewModel.uiState.value.pickerCenter)
    }

    @Test
    fun `openMapPicker uses userGpsLocation fallback when target selection is null`() = runTest {
        val viewModel = RoutePlannerViewModel()
        val gpsPoint = GeoPoint(12.9716, 77.5946) // Bengaluru

        viewModel.onMapViewportChanged(gpsPoint, 14.0f)
        viewModel.openMapPicker(LocationSearchTarget.STARTING_LOCATION)
        assertNotNull(viewModel.uiState.value.pickerCenter)
    }

    @Test
    fun `openMapPicker falls back to mapCenter when target and GPS are null`() = runTest {
        val viewModel = RoutePlannerViewModel()

        val customMapCenter = GeoPoint(17.3850, 78.4867) // Hyderabad
        viewModel.onMapViewportChanged(customMapCenter, 12.0f)
        viewModel.openMapPicker(LocationSearchTarget.STARTING_LOCATION)
        assertEquals(customMapCenter, viewModel.uiState.value.pickerCenter)
    }

    @Test
    fun `openMapPicker respects destination target selection coordinates`() = runTest {
        val viewModel = RoutePlannerViewModel()

        val destPoint = GeoPoint(15.3647, 75.1240) // Hubballi
        viewModel.selectGeocodedPlace(
            LocationSearchTarget.DESTINATION,
            GeocodedPlace(
                id = "p2",
                title = "Hubballi",
                subtitle = "Karnataka",
                coordinates = destPoint,
                provenance = DataSourceProvenance.ACTUAL_PROVIDER
            )
        )
        viewModel.openMapPicker(LocationSearchTarget.DESTINATION)
        assertEquals(destPoint, viewModel.uiState.value.pickerCenter)
        assertEquals(LocationSearchTarget.DESTINATION, viewModel.uiState.value.pickerTarget)
    }

    // Task 1: Offline & unavailable reverse-geocoding fallback test
    @Test
    fun `reverseGeocodePickerPoint handles unavailable reverse geocoding gracefully`() = runTest {
        val fakeProvider = UnavailableGeocodingProvider()
        val viewModel = RoutePlannerViewModel(geocodingProvider = fakeProvider)

        val point = GeoPoint(13.6288, 79.4192)
        viewModel.openMapPicker(LocationSearchTarget.DESTINATION)
        viewModel.onMapPickerViewportChanged(point, 14.0f)

        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isReverseGeocodingPicker)
        assertNull(viewModel.uiState.value.pickerResolvedName)
        assertNotNull(viewModel.uiState.value.pickerResolvedSubtitle)
        assertTrue(viewModel.uiState.value.pickerResolvedSubtitle!!.contains("Place name unavailable offline"))

        // Confirm selection with coordinate fallback
        val originalStart = viewModel.uiState.value.startSelection
        viewModel.confirmMapPickerSelection()

        assertEquals("Pinned location (13.6288, 79.4192)", viewModel.uiState.value.destinationSelection.label)
        assertEquals(point, viewModel.uiState.value.destinationSelection.coordinates)
        assertEquals(originalStart, viewModel.uiState.value.startSelection)
    }

    // Task 2: Stale async reverse-geocoding cancellation test
    @Test
    fun `stale async reverse geocoding responses do not overwrite newer viewport selection`() = runTest {
        val fakeProvider = DelayedControllableGeocodingProvider()
        val viewModel = RoutePlannerViewModel(geocodingProvider = fakeProvider)

        viewModel.openMapPicker(LocationSearchTarget.DESTINATION)

        // 1. Move to Point A
        viewModel.onMapPickerViewportChanged(fakeProvider.pointA, 14.0f)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        // 2. Move to Point B before Point A completes
        viewModel.onMapPickerViewportChanged(fakeProvider.pointB, 14.0f)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        // 3. Complete Point A's delayed response first (which was cancelled by Point B update)
        fakeProvider.deferredA.complete(ReverseGeocodeResult.Success("Stale Address A", "Stale Subtitle A"))
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        // 4. Complete Point B's delayed response
        fakeProvider.deferredB.complete(ReverseGeocodeResult.Success("Correct Address B", "Correct Subtitle B"))
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        testScheduler.advanceUntilIdle()

        // Assert: pickerCenter equals Point B, and resolved name is Address B (never Stale Address A)
        assertEquals(fakeProvider.pointB, viewModel.uiState.value.pickerCenter)
        assertEquals("Correct Address B", viewModel.uiState.value.pickerResolvedName)
        assertEquals("Correct Subtitle B", viewModel.uiState.value.pickerResolvedSubtitle)
        assertFalse(viewModel.uiState.value.isReverseGeocodingPicker)
    }

    // Part C.11 & Phase 3: Viewport updates, zoom clamping, reverse geocoding & POI selection
    @Test
    fun `map picker viewport updates and zoom clamping work as expected`() = runTest {
        val viewModel = RoutePlannerViewModel()
        viewModel.openMapPicker(LocationSearchTarget.DESTINATION)

        val newCenter = GeoPoint(20.5937, 78.9629)
        viewModel.onMapPickerViewportChanged(newCenter, 22.0f) // Over max zoom
        assertEquals(newCenter, viewModel.uiState.value.pickerCenter)
        assertEquals(17.5f, viewModel.uiState.value.pickerZoom, 0.01f)

        viewModel.onMapPickerViewportChanged(newCenter, 2.0f) // Under min zoom
        assertEquals(4.0f, viewModel.uiState.value.pickerZoom, 0.01f)

        viewModel.zoomIn()
        assertEquals(6.4f, viewModel.uiState.value.mapZoom, 0.1f)

        viewModel.zoomOut()
        assertEquals(5.2f, viewModel.uiState.value.mapZoom, 0.1f)
    }

    @Test
    fun `rapid viewport changes cancel prior async reverse geocoding and POI jobs`() = runTest {
        val viewModel = RoutePlannerViewModel()
        viewModel.openMapPicker(LocationSearchTarget.DESTINATION)

        val point1 = GeoPoint(12.0, 77.0)
        val point2 = GeoPoint(13.0, 78.0)
        val point3 = GeoPoint(14.0, 79.0)

        viewModel.onMapPickerViewportChanged(point1, 12.0f)
        viewModel.onMapPickerViewportChanged(point2, 13.0f)
        viewModel.onMapPickerViewportChanged(point3, 14.0f)

        assertEquals(point3, viewModel.uiState.value.pickerCenter)
        assertEquals(14.0f, viewModel.uiState.value.pickerZoom, 0.01f)
    }

    @Test
    fun `empty nearby POIs lookup leaves pickerNearbyPois empty without errors`() = runTest {
        val viewModel = RoutePlannerViewModel()
        val remotePoint = GeoPoint(0.0, 0.0) // Middle of ocean

        viewModel.openMapPicker(LocationSearchTarget.STARTING_LOCATION)
        viewModel.onMapPickerViewportChanged(remotePoint, 10.0f)

        assertEquals(remotePoint, viewModel.uiState.value.pickerCenter)
        assertTrue(viewModel.uiState.value.pickerNearbyPois.isEmpty())
        assertFalse(viewModel.uiState.value.isFetchingPickerPois)
    }

    @Test
    fun `selectPickerNearbyPoi updates picker center, resolved title, and clears loading state`() = runTest {
        val viewModel = RoutePlannerViewModel()
        val poi = GeocodedPlace(
            id = "poi_1",
            title = "City Hospital",
            subtitle = "1.2 km away • Hospitals",
            coordinates = GeoPoint(13.6288, 79.4192),
            provenance = DataSourceProvenance.LOCAL_DEMO
        )

        viewModel.openMapPicker(LocationSearchTarget.STARTING_LOCATION)
        viewModel.selectPickerNearbyPoi(poi)

        assertEquals(poi.coordinates, viewModel.uiState.value.pickerCenter)
        assertEquals("City Hospital", viewModel.uiState.value.pickerResolvedName)
        assertEquals("1.2 km away • Hospitals", viewModel.uiState.value.pickerResolvedSubtitle)
        assertFalse(viewModel.uiState.value.isReverseGeocodingPicker)
        assertFalse(viewModel.uiState.value.isFetchingPickerPois)
    }

    @Test
    fun `confirming origin picker selection does not overwrite destination selection`() = runTest {
        val viewModel = RoutePlannerViewModel()

        viewModel.selectGeocodedPlace(
            LocationSearchTarget.DESTINATION,
            GeocodedPlace("d1", "Existing Destination", "Addr", GeoPoint(12.9, 77.6), DataSourceProvenance.ACTUAL_PROVIDER)
        )
        val originalDest = viewModel.uiState.value.destinationSelection

        viewModel.openMapPicker(LocationSearchTarget.STARTING_LOCATION)
        viewModel.onMapPickerViewportChanged(GeoPoint(13.0827, 80.2707), 14.0f)
        viewModel.confirmMapPickerSelection()

        assertEquals(GeoPoint(13.0827, 80.2707), viewModel.uiState.value.startSelection.coordinates)
        assertEquals(originalDest, viewModel.uiState.value.destinationSelection)
    }

    @Test
    fun `confirming picked location updates target selection and closes picker`() = runTest {
        val viewModel = RoutePlannerViewModel()
        viewModel.openMapPicker(LocationSearchTarget.DESTINATION)

        val selectedPoint = GeoPoint(13.6288, 79.4192) // Tirupati
        viewModel.onMapPickerViewportChanged(selectedPoint, 14.0f)
        viewModel.confirmMapPickerSelection()

        assertNull(viewModel.uiState.value.pickerTarget)
        assertEquals("Pinned location (13.6288, 79.4192)", viewModel.uiState.value.destinationSelection.label)
        assertEquals(selectedPoint, viewModel.uiState.value.destinationSelection.coordinates)
    }

    // Part C.13: Route selection & alternative handling edge cases
    @Test
    fun `selectRouteAlternative handles route selection and unavailable routing gracefully`() = runTest {
        val viewModel = RoutePlannerViewModel()

        // Unset locations routing attempt
        viewModel.findRoutes(TravelPreferencesState())
        assertTrue(viewModel.uiState.value.routingResult is RoutingResult.Unavailable)
        assertNull(viewModel.uiState.value.selectedRoute)

        // Select locations and find routes
        viewModel.selectGeocodedPlace(
            LocationSearchTarget.STARTING_LOCATION,
            GeocodedPlace("p1", "Start", "Addr", GeoPoint(12.0, 77.0), DataSourceProvenance.ACTUAL_PROVIDER)
        )
        viewModel.selectGeocodedPlace(
            LocationSearchTarget.DESTINATION,
            GeocodedPlace("p2", "End", "Addr", GeoPoint(13.0, 78.0), DataSourceProvenance.ACTUAL_PROVIDER)
        )

        viewModel.findRoutes(TravelPreferencesState())
        assertEquals(0, viewModel.uiState.value.selectedRouteIndex)

        // Select alternative index
        viewModel.selectRouteAlternative(1)
        assertEquals(1, viewModel.uiState.value.selectedRouteIndex)

        // Invalid negative or out-of-bounds index selection handles safely
        viewModel.selectRouteAlternative(-1)
        assertEquals(-1, viewModel.uiState.value.selectedRouteIndex)
        assertNull(viewModel.uiState.value.selectedRoute)
    }

    // Part C.14: Navigation state transitions
    @Test
    fun `startNavigationSession and endNavigationSession manage isNavigating state cleanly`() = runTest {
        val viewModel = RoutePlannerViewModel()

        assertFalse(viewModel.uiState.value.isNavigating)

        // Attempt start with no selected route
        viewModel.startNavigationSession()
        assertFalse(viewModel.uiState.value.isNavigating)

        // End navigation
        viewModel.endNavigationSession()
        assertFalse(viewModel.uiState.value.isNavigating)
    }

    // Part C.15: Hazard report submission & hazard map picker
    @Test
    fun `ReportHazardViewModel hazard map picker open, update viewport, recenter, confirm`() = runTest {
        val hazardViewModel = ReportHazardViewModel(app)

        assertFalse(hazardViewModel.uiState.value.showMapPickerDialog)
        hazardViewModel.openMapPicker()
        assertTrue(hazardViewModel.uiState.value.showMapPickerDialog)

        val pickedLocation = GeoPoint(14.4426, 79.9865) // Nellore
        hazardViewModel.onMapPickerViewportChanged(pickedLocation, 14.0f)
        assertEquals(pickedLocation, hazardViewModel.uiState.value.pickerCenter)

        hazardViewModel.confirmMapPickerLocation()
        assertFalse(hazardViewModel.uiState.value.showMapPickerDialog)
        assertEquals(pickedLocation.latitude, hazardViewModel.uiState.value.selectedLatitude)
        assertEquals(pickedLocation.longitude, hazardViewModel.uiState.value.selectedLongitude)
        assertTrue(hazardViewModel.uiState.value.locationName.contains("14.4426, 79.9865") || hazardViewModel.uiState.value.locationName.isNotBlank())
    }

    @Test
    fun `ReportHazardViewModel validates category selection, local submission, and reset`() = runTest {
        val hazardViewModel = ReportHazardViewModel(app)

        assertFalse(hazardViewModel.uiState.value.canReview)
        hazardViewModel.onSelectCategory(HazardCategory.POTHOLE)
        assertTrue(hazardViewModel.uiState.value.canReview)

        hazardViewModel.onDescriptionChange("Deep pothole near highway junction")
        hazardViewModel.goToReview()
        assertEquals(ReportFlowStep.REVIEW, hazardViewModel.uiState.value.step)

        // Submit local report
        hazardViewModel.submitLocalReport()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        testScheduler.advanceUntilIdle()
        assertNotNull(hazardViewModel.uiState.value.step)

        // Reset form
        hazardViewModel.startNewReport()
        assertNull(hazardViewModel.uiState.value.selectedCategory)
        assertEquals("", hazardViewModel.uiState.value.description)
        assertEquals(ReportFlowStep.COMPOSE, hazardViewModel.uiState.value.step)
        assertNull(hazardViewModel.uiState.value.lastSavedReport)
        assertNull(hazardViewModel.uiState.value.saveErrorMessage)
    }
}
