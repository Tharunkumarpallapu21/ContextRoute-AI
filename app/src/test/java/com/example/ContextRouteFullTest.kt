package com.example

import com.example.data.local.HazardReportJsonCodec
import com.example.data.local.IndiaFormatters
import com.example.data.local.RecentSearchJsonCodec
import com.example.data.model.DataSourceProvenance
import com.example.data.model.EmergencyFacilityType
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.HazardCategory
import com.example.ui.report.ReportCategory
import com.example.ui.report.ReportSeverity
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import com.example.data.model.LocationSearchTarget
import com.example.data.model.RecentSearchEntry
import com.example.data.model.ReverseGeocodeResult
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RoutingResult
import com.example.data.model.SearchEntryKind
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.VehicleType
import com.example.data.provider.GeocodingProvider
import com.example.data.provider.LocalIndiaDirectorySearch
import com.example.data.provider.NominatimOsmGeocodingProvider
import com.example.data.provider.OsrmRoutingProvider
import com.example.data.model.WizardRoadPreference
import com.example.data.model.WizardRoutePriority
import com.example.data.model.WizardTravelContext
import com.example.data.model.WizardVehicleType
import com.example.data.provider.RoutingProvider
import com.example.data.repository.LocalEmergencyRepository
import com.example.ui.navigation.RoutePlannerViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContextRouteFullTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun resetDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `nominatim search and reverse parsers handle valid and unavailable payloads`() {
        val searchJson = """
            [
              {
                "place_id": 1001,
                "lat": "28.6129",
                "lon": "77.2295",
                "name": "India Gate",
                "display_name": "India Gate, Kartavya Path, New Delhi, Delhi, India",
                "address": { "city": "New Delhi", "state": "Delhi" }
              }
            ]
        """.trimIndent()
        val parsed = NominatimOsmGeocodingProvider.parseNominatimSearchJson(searchJson)
        assertEquals(1, parsed.size)
        assertEquals("India Gate", parsed.first().title)
        assertEquals("New Delhi, Delhi", parsed.first().subtitle)
        assertEquals(DataSourceProvenance.ACTUAL_PROVIDER, parsed.first().provenance)

        val emptyParsed = NominatimOsmGeocodingProvider.parseNominatimSearchJson("[]")
        assertTrue(emptyParsed.isEmpty())

        val revJson = """
            {
              "name": "Connaught Place",
              "display_name": "Connaught Place, New Delhi, Delhi, India",
              "address": { "city": "New Delhi", "state": "Delhi" }
            }
        """.trimIndent()
        val revOk = NominatimOsmGeocodingProvider.parseNominatimReverseJson(revJson)
        assertTrue(revOk is ReverseGeocodeResult.Success)
        assertEquals("Connaught Place, New Delhi, Delhi", (revOk as ReverseGeocodeResult.Success).displayName)

        val revErr = NominatimOsmGeocodingProvider.parseNominatimReverseJson("""{"error":"Unable to geocode"}""")
        assertTrue(revErr is ReverseGeocodeResult.Unavailable)
    }

    @Test
    fun `osrm routing parser caps at 3 routes, extracts highways, matches nearby hazards, and never invents on error`() {
        val sampleOsrmJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 215000.0,
                  "duration": 12600.0,
                  "geometry": {
                    "coordinates": [[77.2090, 28.6139], [77.5000, 27.9000], [78.0081, 27.1767]]
                  },
                  "legs": [
                    {
                      "steps": [
                        {
                          "name": "Yamuna Expressway",
                          "ref": "NE 2",
                          "distance": 165000.0,
                          "duration": 9000.0,
                          "maneuver": { "type": "depart", "modifier": "straight", "location": [77.2090, 28.6139] }
                        },
                        {
                          "name": "Fatehabad Road",
                          "ref": "",
                          "distance": 50000.0,
                          "duration": 3600.0,
                          "maneuver": { "type": "turn", "modifier": "right", "location": [78.0081, 27.1767] }
                        }
                      ]
                    }
                  ]
                },
                {
                  "distance": 230000.0,
                  "duration": 14400.0,
                  "geometry": {
                    "coordinates": [[77.2090, 28.6139], [77.4500, 27.7000], [78.0081, 27.1767]]
                  },
                  "legs": [{ "steps": [] }]
                },
                {
                  "distance": 245000.0,
                  "duration": 15600.0,
                  "geometry": { "coordinates": [[77.2090, 28.6139], [78.0081, 27.1767]] },
                  "legs": [{ "steps": [] }]
                },
                {
                  "distance": 260000.0,
                  "duration": 17000.0,
                  "geometry": { "coordinates": [[77.2090, 28.6139], [78.0081, 27.1767]] },
                  "legs": [{ "steps": [] }]
                }
              ]
            }
        """.trimIndent()

        val nearbyHazard = HazardReport(
            reportId = "LOC-RPT-111111",
            hazardType = HazardCategory.POTHOLE,
            description = "Deep pothole near toll approach",
            latitude = 27.9005,
            longitude = 77.5005,
            locationName = "Yamuna Expressway KM 90",
            photoPath = null,
            createdAtMillis = 1_700_000_000_000L,
            localStatus = HazardLocalStatus.SAVED_LOCALLY,
            syncStatusLabel = "Saved locally"
        )

        val prefs = TravelPreferencesState(
            selectedPurpose = TravelPurpose.FAMILY_TRIP,
            travellingWith = setOf(TravellingWithOption.FAMILY, TravellingWithOption.SENIORS),
            selectedVehicle = VehicleType.CAR,
            routePreferences = setOf(RoutePreferenceOption.AVOID_TOLLS, RoutePreferenceOption.BETTER_ROAD_QUALITY)
        )

        val result = OsrmRoutingProvider.parseOsrmRouteJson(
            rawJson = sampleOsrmJson,
            preferences = prefs,
            localHazards = listOf(nearbyHazard),
            profileUsed = "driving"
        )

        assertTrue(result is RoutingResult.Success)
        val success = result as RoutingResult.Success
        assertEquals(3, success.routes.size)
        val firstRoute = success.routes.first()
        assertEquals(215.0, firstRoute.distanceKm, 0.01)
        assertEquals(210, firstRoute.durationMinutes)
        assertTrue(firstRoute.highwayNames.contains("NE 2"))
        assertEquals(1, firstRoute.nearbyHazards.size)
        assertTrue(firstRoute.preferenceCaveats.any { it.contains("toll-free", ignoreCase = true) })

        val unavailable = OsrmRoutingProvider.parseOsrmRouteJson(
            rawJson = """{"code":"NoRoute","message":"Impossible route"}""",
            preferences = prefs,
            localHazards = emptyList(),
            profileUsed = "driving"
        )
        assertTrue(unavailable is RoutingResult.Unavailable)
    }

    @Test
    fun `india formatters produce readable dates, eta, byte sizes, and polyline proximity`() {
        val formattedDate = IndiaFormatters.formatIndiaDateTime(1_732_444_800_000L, nowMillis = 1_735_000_000_000L)
        assertTrue(formattedDate.matches(Regex("[A-Z][a-z]{2}, \\d{1,2} [A-Z][a-z]{2} \\d{4}, \\d{1,2}:\\d{2} (AM|PM)")))

        assertEquals("45 min", IndiaFormatters.formatEtaMinutes(45))
        assertEquals("2 hr 15 min", IndiaFormatters.formatEtaMinutes(135))
        assertEquals("512 B", IndiaFormatters.formatBytes(512))
        assertEquals("2.0 KB", IndiaFormatters.formatBytes(2048))

        val polyline = listOf(GeoPoint(28.6139, 77.2090), GeoPoint(28.5000, 77.2090))
        assertTrue(IndiaFormatters.isPointNearPolyline(28.55, 77.21, polyline, thresholdKm = 2.0))
        assertFalse(IndiaFormatters.isPointNearPolyline(27.0, 78.0, polyline, thresholdKm = 2.0))
    }

    @Test
    fun `hazard categories include badge mappings and codecs round-trip cleanly`() {
        assertEquals(13, HazardCategory.entries.size)
        assertEquals(HazardCategory.entries.size, ReportCategory.entries.size)
        assertEquals(
            ReportSeverity.HIGH_RISK,
            ReportCategory.from(HazardCategory.ACCIDENT_OBSTRUCTION).severity
        )
        assertEquals(
            ReportSeverity.CAUTION,
            ReportCategory.from(HazardCategory.WATERLOGGING).severity
        )
        val report = HazardReport(
            reportId = "LOC-RPT-ABC123",
            hazardType = HazardCategory.WATERLOGGING,
            description = "Knee-deep water near underpass",
            latitude = 19.0760,
            longitude = 72.8777,
            locationName = "Andheri Subway, Mumbai",
            photoPath = "/tmp/sample.jpg",
            createdAtMillis = 1_732_444_800_000L,
            localStatus = HazardLocalStatus.SAVED_LOCALLY,
            syncStatusLabel = "Saved locally"
        )
        val encoded = HazardReportJsonCodec.encode(listOf(report))
        val decoded = HazardReportJsonCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals(report.reportId, decoded.first().reportId)
        assertEquals(HazardCategory.WATERLOGGING, decoded.first().hazardType)

        val searchEntry = RecentSearchEntry(
            entryId = "rs_1",
            kind = SearchEntryKind.ROUTE_PAIR,
            primaryLabel = "Taj Mahal, Agra",
            secondaryLabel = "Agra, Uttar Pradesh",
            latitude = 27.1751,
            longitude = 78.0421,
            startLabel = "New Delhi",
            startLat = 28.6139,
            startLon = 77.2090,
            destinationId = "dest_taj_mahal",
            timestampMillis = 1_732_444_800_000L
        )
        val decodedSearch = RecentSearchJsonCodec.decode(RecentSearchJsonCodec.encode(listOf(searchEntry)))
        assertEquals(1, decodedSearch.size)
        assertEquals("New Delhi", decodedSearch.first().startLabel)
    }

    @Test
    fun `emergency repository covers all facility types with honest phone metadata`() {
        val facilities = LocalEmergencyRepository().getAllEmergencyFacilities()
        val types = facilities.map { it.type }.toSet()
        assertTrue(types.contains(EmergencyFacilityType.HOSPITALS))
        assertTrue(types.contains(EmergencyFacilityType.EMERGENCY_MEDICAL))
        assertTrue(types.contains(EmergencyFacilityType.POLICE_STATIONS))
        assertTrue(types.contains(EmergencyFacilityType.OTHER))
        assertTrue(facilities.all { it.isDemoData })
        // Hospitals with unverified direct numbers must stay null rather than invented
        val hospitals = facilities.filter { it.type == EmergencyFacilityType.HOSPITALS }
        assertTrue(hospitals.all { it.phoneNumber == null })
        // Police stations reference official 112
        val police = facilities.filter { it.type == EmergencyFacilityType.POLICE_STATIONS }
        assertTrue(police.all { it.phoneNumber == "112" })
    }

    @Test
    fun `route planner requires valid start and destination coordinates before Find Routes is enabled`() = runTest {
        val fakeGeocoder = object : GeocodingProvider {
            override suspend fun searchIndia(query: String) = GeocodingResult.Success(emptyList())
            override suspend fun reverseGeocode(point: GeoPoint) = ReverseGeocodeResult.Unavailable("Offline")
        }
        val fakeRouter = object : RoutingProvider {
            override suspend fun findRoutes(
                start: GeoPoint,
                destination: GeoPoint,
                preferences: TravelPreferencesState,
                localHazards: List<HazardReport>
            ): RoutingResult = RoutingResult.Unavailable("Offline", "No network")
        }

        val vm = RoutePlannerViewModel(fakeGeocoder, fakeRouter, LocalIndiaDirectorySearch())
        assertFalse(vm.uiState.value.canFindRoutes)

        vm.selectGeocodedPlace(
            LocationSearchTarget.STARTING_LOCATION,
            GeocodedPlace("s1", "New Delhi", "Delhi", GeoPoint(28.6139, 77.2090), DataSourceProvenance.LOCAL_DEMO)
        )
        assertFalse("Destination still unset", vm.uiState.value.canFindRoutes)

        vm.selectGeocodedPlace(
            LocationSearchTarget.DESTINATION,
            GeocodedPlace("d1", "Jaipur", "Rajasthan", GeoPoint(26.9124, 75.7873), DataSourceProvenance.LOCAL_DEMO)
        )
        assertTrue("Both coordinates valid", vm.uiState.value.canFindRoutes)

        vm.onSwapLocations()
        assertEquals("Jaipur", vm.uiState.value.startingLocation)
        assertEquals("New Delhi", vm.uiState.value.destinationLocation)
        assertNotNull(vm.uiState.value.startSelection.coordinates)
        assertNotNull(vm.uiState.value.destinationSelection.coordinates)

        vm.findRoutes(TravelPreferencesState())
        // Wait for coroutine or verify state handles unavailable cleanly
        assertTrue(
            vm.uiState.value.routingResult == null ||
                vm.uiState.value.routingResult is RoutingResult.Unavailable ||
                vm.uiState.value.isLoadingRoutes
        )
    }

    @Test
    fun `local india directory search finds cities, landmarks, and facilities offline`() {
        val dir = LocalIndiaDirectorySearch()
        val delhi = dir.searchLocalPlaces("Delhi")
        assertTrue(delhi.isNotEmpty())
        val munnar = dir.searchLocalPlaces("Munnar")
        assertTrue(munnar.any { it.title.contains("Munnar") })
        val empty = dir.searchLocalPlaces("UnknownCityXYZ987")
        assertTrue(empty.isEmpty())
    }

    @Test
    fun `route planner 5-step wizard manages steps, selections, and correctly converts to travel preferences`() = runTest {
        val fakeGeocoder = object : GeocodingProvider {
            override suspend fun searchIndia(query: String) = GeocodingResult.Success(emptyList())
            override suspend fun reverseGeocode(point: GeoPoint) = ReverseGeocodeResult.Unavailable("Offline")
        }
        val fakeRouter = object : RoutingProvider {
            override suspend fun findRoutes(
                start: GeoPoint,
                destination: GeoPoint,
                preferences: TravelPreferencesState,
                localHazards: List<HazardReport>
            ): RoutingResult = RoutingResult.Unavailable("Offline", "No network")
        }

        val vm = RoutePlannerViewModel(fakeGeocoder, fakeRouter, LocalIndiaDirectorySearch())
        assertEquals(1, vm.uiState.value.wizardStep)

        // Step 1 -> Step 2
        vm.setWizardStep(2)
        assertEquals(2, vm.uiState.value.wizardStep)

        // Step 2: Context selection
        vm.selectWizardContext(WizardTravelContext.FAMILY_TRIP)
        assertEquals(WizardTravelContext.FAMILY_TRIP, vm.uiState.value.wizardContext)

        // Step 2 -> Step 3
        vm.setWizardStep(3)
        assertEquals(3, vm.uiState.value.wizardStep)

        // Step 3: Vehicle selection
        vm.selectWizardVehicle(WizardVehicleType.SUV)
        assertEquals(WizardVehicleType.SUV, vm.uiState.value.wizardVehicle)

        // Step 3 -> Step 4
        vm.setWizardStep(4)
        assertEquals(4, vm.uiState.value.wizardStep)

        // Step 4: Road preferences (multi-select toggle)
        vm.toggleWizardRoadPreference(WizardRoadPreference.NATIONAL_HIGHWAYS)
        assertTrue(vm.uiState.value.wizardRoadPreferences.contains(WizardRoadPreference.NATIONAL_HIGHWAYS))

        // Step 4 -> Step 5
        vm.setWizardStep(5)
        assertEquals(5, vm.uiState.value.wizardStep)

        // Step 5: Route priorities
        vm.toggleWizardRoutePriority(WizardRoutePriority.AVOID_TOLLS)
        assertTrue(vm.uiState.value.wizardRoutePriorities.contains(WizardRoutePriority.AVOID_TOLLS))

        // Backward navigation step 5 -> 4 -> 3 -> 2 -> 1 preserves selections
        vm.setWizardStep(4)
        assertEquals(4, vm.uiState.value.wizardStep)
        vm.setWizardStep(3)
        assertEquals(3, vm.uiState.value.wizardStep)
        vm.setWizardStep(2)
        assertEquals(2, vm.uiState.value.wizardStep)
        vm.setWizardStep(1)
        assertEquals(1, vm.uiState.value.wizardStep)

        assertEquals(WizardTravelContext.FAMILY_TRIP, vm.uiState.value.wizardContext)
        assertEquals(WizardVehicleType.SUV, vm.uiState.value.wizardVehicle)
        assertTrue(vm.uiState.value.wizardRoadPreferences.contains(WizardRoadPreference.NATIONAL_HIGHWAYS))
        assertTrue(vm.uiState.value.wizardRoutePriorities.contains(WizardRoutePriority.AVOID_TOLLS))

        // Test conversion to TravelPreferencesState
        val prefs = vm.uiState.value.wizardState.toTravelPreferencesState()
        assertEquals(TravelPurpose.FAMILY_TRIP, prefs.selectedPurpose)
        assertTrue(prefs.travellingWith.contains(TravellingWithOption.FAMILY))
        assertEquals(VehicleType.CAR, prefs.selectedVehicle)
        assertTrue(prefs.routePreferences.contains(RoutePreferenceOption.AVOID_TOLLS))

        // Reset to Step 1
        vm.setWizardStep(5)
        vm.resetWizardToStep1()
        assertEquals(1, vm.uiState.value.wizardStep)
    }
}
