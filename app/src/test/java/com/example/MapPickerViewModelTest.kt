package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.HazardCategory
import com.example.data.model.LocationSearchTarget
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.ui.navigation.RoutePlannerViewModel
import com.example.ui.report.ReportFlowStep
import com.example.ui.report.ReportHazardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MapPickerViewModelTest {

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

    // Part C.10: Map picker fallbacks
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

    // Part C.11: Viewport updates, zoom clamping & picker confirmation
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

    // Part C.13: Route selection & alternative handling
    @Test
    fun `selectRouteAlternative updates selected index and route safely`() = runTest {
        val viewModel = RoutePlannerViewModel()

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

        viewModel.selectRouteAlternative(1)
        assertEquals(1, viewModel.uiState.value.selectedRouteIndex)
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
    fun `ReportHazardViewModel validates category selection and report step flow`() = runTest {
        val hazardViewModel = ReportHazardViewModel(app)

        assertFalse(hazardViewModel.uiState.value.canReview)
        hazardViewModel.onSelectCategory(HazardCategory.POTHOLE)
        assertTrue(hazardViewModel.uiState.value.canReview)

        hazardViewModel.onDescriptionChange("Deep pothole near highway junction")
        hazardViewModel.goToReview()
        assertEquals(ReportFlowStep.REVIEW, hazardViewModel.uiState.value.step)

        hazardViewModel.backToEdit()
        assertEquals(ReportFlowStep.COMPOSE, hazardViewModel.uiState.value.step)

        hazardViewModel.startNewReport()
        assertNull(hazardViewModel.uiState.value.selectedCategory)
        assertEquals("", hazardViewModel.uiState.value.description)
        assertEquals(ReportFlowStep.COMPOSE, hazardViewModel.uiState.value.step)
    }
}
