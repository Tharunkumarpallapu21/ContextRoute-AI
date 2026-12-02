package com.example.ui.navigation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HazardReportStore
import com.example.data.local.IndiaFormatters
import com.example.data.local.LocationFetchResult
import com.example.data.local.LocationHelper
import com.example.data.local.RecentSearchesStore
import com.example.data.model.Destination
import com.example.data.model.EmergencyFacility
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.HazardReport
import com.example.data.model.LocationSearchTarget
import com.example.data.model.LocationSelection
import com.example.data.model.LocationSourceKind
import com.example.data.model.NearbyFacilityCategory
import com.example.data.model.NearbyPlace
import com.example.data.model.RecentSearchEntry
import com.example.data.model.ReverseGeocodeResult
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.RouteWizardState
import com.example.data.model.SearchEntryKind
import com.example.data.model.TravelPreferencesState
import com.example.data.model.WizardRoadPreference
import com.example.data.model.WizardRoutePriority
import com.example.data.model.WizardTravelContext
import com.example.data.model.WizardVehicleType
import com.example.data.provider.BackendGeocodingProvider
import com.example.data.provider.GeocodingProvider
import com.example.data.provider.LocalIndiaDirectorySearch
import com.example.data.provider.NominatimOsmGeocodingProvider
import com.example.data.provider.OverpassNearbyProvider
import com.example.data.provider.PhotonGeocodingProvider
import com.example.data.provider.RoutingProvider
import com.example.data.provider.ValhallaRoutingProvider
import com.example.data.remote.BackendClientProvider
import com.example.data.remote.OfflineSyncManager
import com.example.data.repository.LocalExploreRepository
import com.example.data.repository.TomTomTrafficRepository
import com.example.data.repository.UnifiedSearchRepository
import com.example.navigation.NavigationForegroundService
import com.example.ui.map.TrafficStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface GpsBannerStatus {
    data object Idle : GpsBannerStatus
    data object Fetching : GpsBannerStatus
    data object Ready : GpsBannerStatus
    data object PermissionDenied : GpsBannerStatus
    data object GpsDisabled : GpsBannerStatus
    data object Timeout : GpsBannerStatus
    data class Unavailable(val message: String) : GpsBannerStatus
}

data class RoutePlannerUiState(
    val startingLocation: String = "",
    val destinationLocation: String = "",
    val startSelection: LocationSelection = LocationSelection(),
    val destinationSelection: LocationSelection = LocationSelection(),
    val selectedDestinationId: String? = null,
    val selectedDestinationCityState: String? = null,
    val userGpsLocation: GeoPoint? = null,
    val gpsStatus: GpsBannerStatus = GpsBannerStatus.Idle,
    val isNetworkAvailable: Boolean = true,
    val mapTilesHealthy: Boolean = true,
    val mapCenter: GeoPoint = GeoPoint(22.5937, 78.9629),
    val mapZoom: Float = 5.2f,
    val activeSearchTarget: LocationSearchTarget? = null,
    val searchQuery: String = "",
    val isSearchingProvider: Boolean = false,
    val providerPlaces: List<GeocodedPlace> = emptyList(),
    val providerSearchMessage: String? = null,
    val localSuggestions: List<GeocodedPlace> = emptyList(),
    val pickerTarget: LocationSearchTarget? = null,
    val pickerCenter: GeoPoint = GeoPoint(22.5937, 78.9629),
    val pickerZoom: Float = 13.0f,
    val pickerResolvedName: String? = null,
    val pickerResolvedSubtitle: String? = null,
    val isReverseGeocodingPicker: Boolean = false,
    val pickerNearbyPois: List<GeocodedPlace> = emptyList(),
    val isFetchingPickerPois: Boolean = false,
    val isLoadingRoutes: Boolean = false,
    val routingResult: RoutingResult? = null,
    val selectedRouteIndex: Int = 0,
    val localHazards: List<HazardReport> = emptyList(),
    val isNavigating: Boolean = false,
    val liveUserLocation: GeoPoint? = null,
    val liveSpeedMetersPerSecond: Float? = null,
    val liveBearingDegrees: Float? = null,
    val liveGpsMessage: String? = null,
    val currentStepIndex: Int = 0,
    val remainingDistanceKm: Double? = null,
    val remainingMinutes: Int? = null,
    val useValhallaRouting: Boolean = false,
    val showLiveTraffic: Boolean = true,
    val trafficStatus: TrafficStatus = TrafficStatus.LOADING,
    val trafficLastUpdatedMillis: Long? = null,
    val trafficRefreshEpoch: Long = 0L,
    val cachedRouteSource: com.example.data.cache.RouteSource? = null,
    val cachedRouteAgeMillis: Long? = null,
    val cacheStatusMessage: String? = null,
    val wizardState: RouteWizardState = RouteWizardState()
) {
    val canFindRoutes: Boolean
        get() = startSelection.isValid && destinationSelection.isValid

    val wizardStep: Int
        get() = wizardState.step

    val wizardContext: WizardTravelContext
        get() = wizardState.selectedContext

    val wizardVehicle: WizardVehicleType
        get() = wizardState.selectedVehicle

    val wizardRoadPreferences: Set<WizardRoadPreference>
        get() = wizardState.roadPreferences

    val wizardRoutePriorities: Set<WizardRoutePriority>
        get() = wizardState.routePriorities

    val selectedRoute: RouteAlternative?
        get() = (routingResult as? RoutingResult.Success)?.routes?.getOrNull(selectedRouteIndex)
}

class RoutePlannerViewModel(
    private val geocodingProvider: GeocodingProvider = NominatimOsmGeocodingProvider(),
    private val routingProvider: RoutingProvider = ValhallaRoutingProvider(),
    private val localSearchIndex: LocalIndiaDirectorySearch = LocalIndiaDirectorySearch()
) : ViewModel() {

    private val photonGeocodingProvider = PhotonGeocodingProvider()
    private val overpassNearbyProvider = OverpassNearbyProvider()
    private val tomtomTrafficRepository = TomTomTrafficRepository()
    private val unifiedSearchRepository = UnifiedSearchRepository(
        photonProvider = photonGeocodingProvider,
        overpassProvider = overpassNearbyProvider,
        localDirectory = localSearchIndex
    )

    private val _uiState = MutableStateFlow(
        RoutePlannerUiState(
            useValhallaRouting = true,
            localSuggestions = localSearchIndex.searchLocalPlaces("")
        )
    )
    val uiState: StateFlow<RoutePlannerUiState> = _uiState.asStateFlow()

    private var appContext: Context? = null
    private var recentSearchesStore: RecentSearchesStore? = null
    private var hazardReportStore: HazardReportStore? = null
    private var searchJob: Job? = null
    private var reverseGeocodeJob: Job? = null
    private var nearbyPoiJob: Job? = null
    private var liveTrackingJob: Job? = null
    private var routingJob: Job? = null
    private var trafficRefreshJob: Job? = null
    private var routeTrafficJob: Job? = null

    private var activeGeocodingProvider: GeocodingProvider = geocodingProvider
    private var activeRoutingProvider: RoutingProvider = routingProvider
    private var offlineSyncManager: OfflineSyncManager? = null
    private var cachedRouteRepository: com.example.data.cache.CachedRouteRepository? = null

    fun attachContext(context: Context) {
        if (appContext != null) {
            refreshConnectivityState()
            return
        }
        val appCtx = context.applicationContext
        appContext = appCtx
        recentSearchesStore = RecentSearchesStore(appCtx)
        val hStore = HazardReportStore(appCtx)
        hazardReportStore = hStore

        val clientProv = BackendClientProvider()
        clientProv.attachContext(appCtx)

        activeGeocodingProvider = BackendGeocodingProvider(clientProv, geocodingProvider)
        activeRoutingProvider = routingProvider

        val routeDb = com.example.data.cache.CachedRouteDatabase.getInstance(appCtx)
        cachedRouteRepository = com.example.data.cache.CachedRouteRepository(
            dao = routeDb.cachedRouteDao(),
            routingProvider = activeRoutingProvider
        )

        val syncMgr = OfflineSyncManager(clientProv, hStore)
        offlineSyncManager = syncMgr

        refreshConnectivityState()

        viewModelScope.launch {
            hazardReportStore?.reportsFlow?.collect { reports ->
                _uiState.update { it.copy(localHazards = reports) }
            }
        }

        viewModelScope.launch {
            syncMgr.syncPendingHazards()
        }

        // Instant live location snap on app launch
        val lastLoc = LocationHelper.getLastKnownLocation(appCtx)
        if (lastLoc != null) {
            val point = GeoPoint(lastLoc.latitude, lastLoc.longitude)
            _uiState.update { current ->
                current.copy(
                    userGpsLocation = point,
                    mapCenter = point,
                    mapZoom = 14.5f
                )
            }
        }

        // Auto-attempt GPS check if permission is already granted without fabricating location
        if (LocationHelper.hasLocationPermission(appCtx)) {
            refreshUserGpsLocation(centerMapIfIdle = true, setAsStartIfUnset = true)
        } else {
            _uiState.update { it.copy(gpsStatus = GpsBannerStatus.PermissionDenied) }
        }

        startTrafficRefreshLoop()
    }

    fun pauseTrafficRefreshLoop() {
        trafficRefreshJob?.cancel()
        trafficRefreshJob = null
    }

    fun startTrafficRefreshLoop() {
        trafficRefreshJob?.cancel()
        trafficRefreshJob = viewModelScope.launch {
            while (isActive) {
                val ctx = appContext
                if (ctx != null && _uiState.value.showLiveTraffic) {
                    val center = _uiState.value.mapCenter
                    val zoom = _uiState.value.mapZoom
                    val verified = tomtomTrafficRepository.verifyTileDelivery(center, zoom)
                    if (verified) {
                        val currentSuccess = _uiState.value.routingResult as? RoutingResult.Success
                        val reEnrichedRoutes = if (currentSuccess != null && currentSuccess.routes.isNotEmpty()) {
                            runCatching { tomtomTrafficRepository.enrichRoutesWithTraffic(currentSuccess.routes) }.getOrNull()
                        } else null

                        _uiState.update { current ->
                            current.copy(
                                trafficStatus = TrafficStatus.LIVE,
                                trafficLastUpdatedMillis = System.currentTimeMillis(),
                                trafficRefreshEpoch = current.trafficRefreshEpoch + 1L,
                                routingResult = if (reEnrichedRoutes != null && currentSuccess != null) {
                                    currentSuccess.copy(routes = reEnrichedRoutes)
                                } else current.routingResult
                            )
                        }
                    } else {
                        _uiState.update { current ->
                            current.copy(
                                trafficStatus = if (current.trafficLastUpdatedMillis != null) {
                                    TrafficStatus.STALE
                                } else {
                                    TrafficStatus.UNAVAILABLE
                                }
                            )
                        }
                    }
                }
                delay(60_000L)
            }
        }
    }

    fun refreshConnectivityState() {
        val ctx = appContext ?: return
        _uiState.update {
            it.copy(isNetworkAvailable = LocationHelper.isNetworkAvailable(ctx))
        }
    }

    fun setUseValhallaRouting(enabled: Boolean, valhallaUrlOverride: String? = null) {
        _uiState.update { it.copy(useValhallaRouting = enabled) }
        activeRoutingProvider = ValhallaRoutingProvider(valhallaUrlOverride = valhallaUrlOverride)
    }

    fun toggleLiveTraffic() {
        val ctx = appContext
        if (ctx != null && !LocationHelper.isNetworkAvailable(ctx) && !_uiState.value.showLiveTraffic) {
            _uiState.update {
                it.copy(
                    cacheStatusMessage = "Live traffic flow requires an active internet connection."
                )
            }
            return
        }
        _uiState.update { it.copy(showLiveTraffic = !it.showLiveTraffic) }
    }

    fun onTileLoadStatusChanged(healthy: Boolean) {
        _uiState.update { it.copy(mapTilesHealthy = healthy) }
    }

    fun onMapViewportChanged(center: GeoPoint, zoom: Float) {
        _uiState.update {
            it.copy(mapCenter = center, mapZoom = zoom.coerceIn(4.0f, 17.5f))
        }
    }

    fun zoomIn() {
        _uiState.update { it.copy(mapZoom = (it.mapZoom + 1.2f).coerceIn(4.0f, 17.5f)) }
    }

    fun zoomOut() {
        _uiState.update { it.copy(mapZoom = (it.mapZoom - 1.2f).coerceIn(4.0f, 17.5f)) }
    }

    fun recenterMap() {
        val state = _uiState.value
        val target = state.userGpsLocation
            ?: state.destinationSelection.coordinates
            ?: state.startSelection.coordinates
            ?: GeoPoint(22.5937, 78.9629)
        val zoom = if (state.userGpsLocation != null || state.destinationSelection.coordinates != null) {
            13.5f
        } else {
            5.2f
        }
        _uiState.update { it.copy(mapCenter = target, mapZoom = zoom) }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            refreshUserGpsLocation(centerMapIfIdle = true, setAsStartIfUnset = true)
        } else {
            _uiState.update { it.copy(gpsStatus = GpsBannerStatus.PermissionDenied) }
        }
    }

    fun refreshUserGpsLocation(
        centerMapIfIdle: Boolean = true,
        setAsStartIfUnset: Boolean = false
    ) {
        val ctx = appContext ?: return
        refreshConnectivityState()
        _uiState.update { it.copy(gpsStatus = GpsBannerStatus.Fetching) }

        viewModelScope.launch {
            when (val result = LocationHelper.fetchCurrentLocation(ctx)) {
                is LocationFetchResult.Success -> {
                    val point = GeoPoint(result.coordinates.latitude, result.coordinates.longitude)
                    LocationHelper.saveLastLocationSync(ctx, result.coordinates.latitude, result.coordinates.longitude)
                    val readableLabel = resolveReadableGpsName(point)
                    _uiState.update { current ->
                        val shouldFillStart = setAsStartIfUnset && !current.startSelection.isValid
                        val startSel = if (shouldFillStart) {
                            LocationSelection(
                                label = readableLabel,
                                subtitle = formatCoordinates(point),
                                coordinates = point,
                                sourceKind = LocationSourceKind.CURRENT_GPS,
                                isGeocodedName = readableLabel != "Current GPS location"
                            )
                        } else {
                            current.startSelection
                        }
                        current.copy(
                            userGpsLocation = point,
                            gpsStatus = GpsBannerStatus.Ready,
                            startingLocation = if (shouldFillStart) startSel.label else current.startingLocation,
                            startSelection = startSel,
                            mapCenter = if (centerMapIfIdle) point else current.mapCenter,
                            mapZoom = if (centerMapIfIdle) 14.5f else current.mapZoom
                        )
                    }
                }
                LocationFetchResult.PermissionDenied -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.PermissionDenied) }
                }
                LocationFetchResult.GpsDisabled -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.GpsDisabled) }
                }
                LocationFetchResult.Timeout -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.Timeout) }
                }
                is LocationFetchResult.Unavailable -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.Unavailable(result.reason)) }
                }
            }
        }
    }

    private suspend fun resolveReadableGpsName(point: GeoPoint): String {
        val ctx = appContext
        if (ctx == null || !LocationHelper.isNetworkAvailable(ctx)) {
            return "Current GPS location (${formatCoordinates(point)})"
        }
        return when (val rev = activeGeocodingProvider.reverseGeocode(point)) {
            is ReverseGeocodeResult.Success -> rev.displayName
            is ReverseGeocodeResult.Unavailable -> "Current GPS location (${formatCoordinates(point)})"
        }
    }

    fun useCurrentGpsForStartingLocation(onComplete: () -> Unit = {}) {
        val ctx = appContext ?: return
        refreshConnectivityState()
        _uiState.update { it.copy(gpsStatus = GpsBannerStatus.Fetching) }

        viewModelScope.launch {
            when (val result = LocationHelper.fetchCurrentLocation(ctx)) {
                is LocationFetchResult.Success -> {
                    val point = GeoPoint(result.coordinates.latitude, result.coordinates.longitude)
                    val label = resolveReadableGpsName(point)
                    val selection = LocationSelection(
                        label = label,
                        subtitle = formatCoordinates(point),
                        coordinates = point,
                        sourceKind = LocationSourceKind.CURRENT_GPS,
                        isGeocodedName = !label.startsWith("Current GPS")
                    )
                    _uiState.update {
                        it.copy(
                            userGpsLocation = point,
                            gpsStatus = GpsBannerStatus.Ready,
                            startingLocation = selection.label,
                            startSelection = selection,
                            activeSearchTarget = null,
                            pickerTarget = null,
                            searchQuery = ""
                        )
                    }
                    onComplete()
                }
                LocationFetchResult.PermissionDenied -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.PermissionDenied) }
                }
                LocationFetchResult.GpsDisabled -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.GpsDisabled) }
                }
                LocationFetchResult.Timeout -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.Timeout) }
                }
                is LocationFetchResult.Unavailable -> {
                    _uiState.update { it.copy(gpsStatus = GpsBannerStatus.Unavailable(result.reason)) }
                }
            }
        }
    }

    fun resetRouteOptions() {
        _uiState.update {
            it.copy(
                wizardState = RouteWizardState(),
                routingResult = null,
                selectedRouteIndex = 0,
                cachedRouteSource = null,
                cachedRouteAgeMillis = null,
                cacheStatusMessage = null
            )
        }
    }

    fun openLocationSearch(target: LocationSearchTarget) {
        val currentText = when (target) {
            LocationSearchTarget.STARTING_LOCATION -> ""
            LocationSearchTarget.DESTINATION -> ""
        }
        _uiState.update {
            it.copy(
                activeSearchTarget = target,
                pickerTarget = null,
                searchQuery = currentText,
                providerPlaces = emptyList(),
                providerSearchMessage = null,
                localSuggestions = localSearchIndex.searchLocalPlaces(""),
                wizardState = RouteWizardState(),
                routingResult = null,
                selectedRouteIndex = 0
            )
        }
    }

    fun closeLocationSearchSubmode() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                activeSearchTarget = null,
                pickerTarget = null,
                searchQuery = "",
                isSearchingProvider = false
            )
        }
    }

    fun onLocationSearchQueryChange(query: String) {
        val localMatches = localSearchIndex.searchLocalPlaces(query)
        _uiState.update {
            it.copy(
                searchQuery = query,
                localSuggestions = localMatches,
                providerSearchMessage = null
            )
        }

        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update {
                it.copy(
                    isSearchingProvider = false,
                    providerPlaces = emptyList(),
                    providerSearchMessage = null
                )
            }
            return
        }

        searchJob = viewModelScope.launch {
            delay(350L)
            val ctx = appContext
            if (ctx != null && !LocationHelper.isNetworkAvailable(ctx)) {
                _uiState.update {
                    it.copy(
                        isSearchingProvider = false,
                        providerPlaces = emptyList(),
                        providerSearchMessage = "Offline: showing local Indian places directory. Connect to internet for live Photon/OpenStreetMap search."
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isSearchingProvider = true, providerSearchMessage = null) }
            val biasPoint = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
            when (val res = unifiedSearchRepository.searchUnified(query = query, locationBias = biasPoint)) {
                is com.example.data.model.GeocodingResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSearchingProvider = false,
                            providerPlaces = res.places,
                            providerSearchMessage = if (res.places.isEmpty()) {
                                "No matches found for \"$query\"."
                            } else {
                                null
                            }
                        )
                    }
                }
                is com.example.data.model.GeocodingResult.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isSearchingProvider = false,
                            providerPlaces = emptyList(),
                            providerSearchMessage = res.reason
                        )
                    }
                }
            }
        }
    }

    fun searchCategoryNearby(category: NearbyFacilityCategory) {
        val biasPoint = _uiState.value.userGpsLocation ?: _uiState.value.mapCenter
        searchJob?.cancel()
        _uiState.update { it.copy(isSearchingProvider = true, providerSearchMessage = null) }
        searchJob = viewModelScope.launch {
            when (val res = unifiedSearchRepository.searchUnified(query = "", locationBias = biasPoint, selectedCategory = category)) {
                is com.example.data.model.GeocodingResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSearchingProvider = false,
                            providerPlaces = res.places,
                            providerSearchMessage = if (res.places.isEmpty()) {
                                "No nearby ${category.label} found."
                            } else {
                                null
                            }
                        )
                    }
                }
                is com.example.data.model.GeocodingResult.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isSearchingProvider = false,
                            providerPlaces = emptyList(),
                            providerSearchMessage = res.reason
                        )
                    }
                }
            }
        }
    }

    fun selectGeocodedPlace(target: LocationSearchTarget, place: GeocodedPlace) {
        val selection = LocationSelection(
            label = place.title,
            subtitle = place.subtitle,
            coordinates = place.coordinates,
            sourceKind = if (place.provenance == com.example.data.model.DataSourceProvenance.LOCAL_DEMO) {
                LocationSourceKind.LOCAL_DEMO
            } else {
                LocationSourceKind.SEARCH_RESULT
            },
            linkedDestinationId = place.linkedDestinationId,
            isGeocodedName = true
        )

        _uiState.update { current ->
            when (target) {
                LocationSearchTarget.STARTING_LOCATION -> current.copy(
                    startingLocation = selection.label,
                    startSelection = selection,
                    activeSearchTarget = null,
                    pickerTarget = null,
                    searchQuery = "",
                    mapCenter = place.coordinates,
                    mapZoom = 12.5f,
                    wizardState = RouteWizardState(),
                    routingResult = null,
                    selectedRouteIndex = 0
                )
                LocationSearchTarget.DESTINATION -> current.copy(
                    destinationLocation = selection.label,
                    destinationSelection = selection,
                    selectedDestinationId = place.linkedDestinationId,
                    selectedDestinationCityState = place.subtitle,
                    activeSearchTarget = null,
                    pickerTarget = null,
                    searchQuery = "",
                    mapCenter = place.coordinates,
                    mapZoom = 12.5f,
                    wizardState = RouteWizardState(),
                    routingResult = null,
                    selectedRouteIndex = 0
                )
            }
        }

        viewModelScope.launch {
            recentSearchesStore?.recordEntry(
                kind = if (target == LocationSearchTarget.STARTING_LOCATION) {
                    SearchEntryKind.START_LOCATION
                } else {
                    SearchEntryKind.DESTINATION
                },
                primaryLabel = place.title,
                secondaryLabel = place.subtitle,
                latitude = place.coordinates.latitude,
                longitude = place.coordinates.longitude,
                destinationId = place.linkedDestinationId
            )
        }
    }

    fun openMapPicker(target: LocationSearchTarget) {
        val state = _uiState.value
        val targetCoord = when (target) {
            LocationSearchTarget.STARTING_LOCATION -> state.startSelection.coordinates
            LocationSearchTarget.DESTINATION -> state.destinationSelection.coordinates
        }
        val initialPoint = state.userGpsLocation
            ?: targetCoord
            ?: state.mapCenter

        _uiState.update {
            it.copy(
                pickerTarget = target,
                pickerCenter = initialPoint,
                pickerZoom = 14.5f,
                pickerResolvedName = null,
                pickerResolvedSubtitle = null,
                pickerNearbyPois = emptyList(),
                isFetchingPickerPois = false
            )
        }
        reverseGeocodePickerPoint(initialPoint)
        fetchNearbyPoisForPicker(initialPoint)
    }

    fun onMapPickerViewportChanged(center: GeoPoint, zoom: Float) {
        _uiState.update {
            it.copy(
                pickerCenter = center,
                pickerZoom = zoom.coerceIn(4.0f, 17.5f)
            )
        }
        reverseGeocodePickerPoint(center)
        fetchNearbyPoisForPicker(center)
    }

    private fun fetchNearbyPoisForPicker(point: GeoPoint) {
        nearbyPoiJob?.cancel()
        nearbyPoiJob = viewModelScope.launch {
            delay(350L)
            _uiState.update { it.copy(isFetchingPickerPois = true) }
            val pois = localSearchIndex.getNearbyPois(point)
            if (!isActive) return@launch
            _uiState.update {
                it.copy(
                    isFetchingPickerPois = false,
                    pickerNearbyPois = pois
                )
            }
        }
    }

    fun selectPickerNearbyPoi(poi: GeocodedPlace) {
        reverseGeocodeJob?.cancel()
        nearbyPoiJob?.cancel()
        _uiState.update {
            it.copy(
                pickerCenter = poi.coordinates,
                pickerZoom = 15.5f,
                pickerResolvedName = poi.title,
                pickerResolvedSubtitle = poi.subtitle,
                isReverseGeocodingPicker = false,
                isFetchingPickerPois = false
            )
        }
    }

    private fun reverseGeocodePickerPoint(point: GeoPoint) {
        reverseGeocodeJob?.cancel()
        reverseGeocodeJob = viewModelScope.launch {
            delay(420L)
            val ctx = appContext
            if (ctx != null && !LocationHelper.isNetworkAvailable(ctx)) {
                _uiState.update {
                    it.copy(
                        isReverseGeocodingPicker = false,
                        pickerResolvedName = null,
                        pickerResolvedSubtitle = "Place name unavailable offline"
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isReverseGeocodingPicker = true) }
            when (val res = activeGeocodingProvider.reverseGeocode(point)) {
                is ReverseGeocodeResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isReverseGeocodingPicker = false,
                            pickerResolvedName = res.displayName,
                            pickerResolvedSubtitle = res.subtitle
                        )
                    }
                }
                is ReverseGeocodeResult.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isReverseGeocodingPicker = false,
                            pickerResolvedName = null,
                            pickerResolvedSubtitle = res.reason
                        )
                    }
                }
            }
        }
    }

    fun confirmMapPickerSelection() {
        val state = _uiState.value
        val target = state.pickerTarget ?: return
        val point = state.pickerCenter
        val displayLabel = state.pickerResolvedName?.takeIf { it.isNotBlank() }
            ?: "Pinned location (${formatCoordinates(point)})"
        val subtitle = state.pickerResolvedSubtitle?.takeIf { it.isNotBlank() }
            ?: formatCoordinates(point)

        val selection = LocationSelection(
            label = displayLabel,
            subtitle = subtitle,
            coordinates = point,
            sourceKind = LocationSourceKind.MAP_PICKER,
            isGeocodedName = state.pickerResolvedName != null
        )

        _uiState.update { current ->
            when (target) {
                LocationSearchTarget.STARTING_LOCATION -> current.copy(
                    startingLocation = selection.label,
                    startSelection = selection,
                    pickerTarget = null,
                    activeSearchTarget = null,
                    mapCenter = point,
                    mapZoom = state.pickerZoom
                )
                LocationSearchTarget.DESTINATION -> current.copy(
                    destinationLocation = selection.label,
                    destinationSelection = selection,
                    selectedDestinationId = null,
                    selectedDestinationCityState = selection.subtitle,
                    pickerTarget = null,
                    activeSearchTarget = null,
                    mapCenter = point,
                    mapZoom = state.pickerZoom
                )
            }
        }

        viewModelScope.launch {
            recentSearchesStore?.recordEntry(
                kind = if (target == LocationSearchTarget.STARTING_LOCATION) {
                    SearchEntryKind.START_LOCATION
                } else {
                    SearchEntryKind.DESTINATION
                },
                primaryLabel = selection.label,
                secondaryLabel = selection.subtitle ?: "Map pin",
                latitude = point.latitude,
                longitude = point.longitude
            )
        }
    }

    fun onStartingLocationChange(value: String) {
        _uiState.update {
            it.copy(
                startingLocation = value,
                startSelection = if (value.isBlank()) LocationSelection() else it.startSelection.copy(label = value)
            )
        }
    }

    fun onDestinationLocationChange(value: String) {
        _uiState.update {
            it.copy(
                destinationLocation = value,
                destinationSelection = if (value.isBlank()) LocationSelection() else it.destinationSelection.copy(label = value),
                selectedDestinationId = null,
                selectedDestinationCityState = null
            )
        }
    }

    fun onSwapLocations() {
        _uiState.update { current ->
            current.copy(
                startingLocation = current.destinationLocation,
                destinationLocation = current.startingLocation,
                startSelection = current.destinationSelection,
                destinationSelection = current.startSelection
            )
        }
    }

    /**
     * Populates only the destination fields from Explore while preserving
     * the user's existing starting location.
     */
    fun planRouteToDestination(destination: Destination) {
        val formattedDestination = if (destination.destinationName.equals(destination.city, ignoreCase = true)) {
            destination.cityAndState
        } else {
            "${destination.destinationName}, ${destination.cityAndState}"
        }
        val coords = GeoPoint(destination.latitude, destination.longitude)
        _uiState.update { current ->
            current.copy(
                destinationLocation = formattedDestination,
                destinationSelection = LocationSelection(
                    label = formattedDestination,
                    subtitle = destination.cityAndState,
                    coordinates = coords,
                    sourceKind = LocationSourceKind.LOCAL_DEMO,
                    linkedDestinationId = destination.destinationId,
                    isGeocodedName = true
                ),
                selectedDestinationId = destination.destinationId,
                selectedDestinationCityState = destination.cityAndState,
                mapCenter = coords,
                mapZoom = 12.5f,
                wizardState = RouteWizardState(),
                routingResult = null,
                selectedRouteIndex = 0
            )
        }
    }

    fun planRouteToNearbyPlace(place: NearbyPlace) {
        val formattedDestination = "${place.name}, ${place.city}, ${place.state}"
        val coords = GeoPoint(place.latitude, place.longitude)
        _uiState.update { current ->
            current.copy(
                destinationLocation = formattedDestination,
                destinationSelection = LocationSelection(
                    label = formattedDestination,
                    subtitle = "${place.city}, ${place.state}",
                    coordinates = coords,
                    sourceKind = LocationSourceKind.LOCAL_DEMO,
                    linkedDestinationId = place.linkedDestinationId,
                    isGeocodedName = true
                ),
                selectedDestinationId = place.linkedDestinationId,
                selectedDestinationCityState = "${place.city}, ${place.state}",
                mapCenter = coords,
                mapZoom = 13.0f,
                wizardState = RouteWizardState(),
                routingResult = null,
                selectedRouteIndex = 0
            )
        }
    }

    fun planRouteToEmergencyFacility(facility: EmergencyFacility) {
        val formattedDestination = "${facility.name}, ${facility.city}, ${facility.state}"
        val coords = GeoPoint(facility.latitude, facility.longitude)
        _uiState.update { current ->
            current.copy(
                destinationLocation = formattedDestination,
                destinationSelection = LocationSelection(
                    label = formattedDestination,
                    subtitle = "${facility.city}, ${facility.state}",
                    coordinates = coords,
                    sourceKind = LocationSourceKind.LOCAL_DEMO,
                    isGeocodedName = true
                ),
                selectedDestinationId = null,
                selectedDestinationCityState = "${facility.city}, ${facility.state}",
                mapCenter = coords,
                mapZoom = 13.5f,
                wizardState = current.wizardState.copy(step = 1)
            )
        }
    }

    fun setWizardStep(step: Int) {
        _uiState.update { current ->
            current.copy(wizardState = current.wizardState.copy(step = step.coerceIn(1, 5)))
        }
    }

    fun selectWizardContext(context: WizardTravelContext) {
        _uiState.update { current ->
            current.copy(wizardState = current.wizardState.copy(selectedContext = context))
        }
    }

    fun selectWizardVehicle(vehicle: WizardVehicleType) {
        _uiState.update { current ->
            current.copy(wizardState = current.wizardState.copy(selectedVehicle = vehicle))
        }
    }

    fun toggleWizardRoadPreference(preference: WizardRoadPreference) {
        _uiState.update { current ->
            val set = current.wizardState.roadPreferences
            val updated = if (set.contains(preference)) set - preference else set + preference
            current.copy(wizardState = current.wizardState.copy(roadPreferences = updated))
        }
    }

    fun toggleWizardRoutePriority(priority: WizardRoutePriority) {
        _uiState.update { current ->
            val set = current.wizardState.routePriorities
            val updated = if (set.contains(priority)) set - priority else set + priority
            current.copy(wizardState = current.wizardState.copy(routePriorities = updated))
        }
    }

    fun resetWizardToStep1() {
        _uiState.update { current ->
            current.copy(wizardState = current.wizardState.copy(step = 1))
        }
    }

    fun reuseRecentSearch(entry: RecentSearchEntry) {
        when (entry.kind) {
            SearchEntryKind.START_LOCATION -> {
                val pt = if (entry.latitude != null && entry.longitude != null) {
                    GeoPoint(entry.latitude, entry.longitude)
                } else null
                _uiState.update {
                    it.copy(
                        startingLocation = entry.primaryLabel,
                        startSelection = LocationSelection(
                            label = entry.primaryLabel,
                            subtitle = entry.secondaryLabel,
                            coordinates = pt,
                            sourceKind = LocationSourceKind.SEARCH_RESULT,
                            isGeocodedName = true
                        )
                    )
                }
            }
            SearchEntryKind.DESTINATION -> {
                val dest = entry.destinationId?.let { LocalExploreRepository().getDestinationById(it) }
                if (dest != null) {
                    planRouteToDestination(dest)
                } else {
                    val pt = if (entry.latitude != null && entry.longitude != null) {
                        GeoPoint(entry.latitude, entry.longitude)
                    } else null
                    _uiState.update {
                        it.copy(
                            destinationLocation = entry.primaryLabel,
                            destinationSelection = LocationSelection(
                                label = entry.primaryLabel,
                                subtitle = entry.secondaryLabel,
                                coordinates = pt,
                                sourceKind = LocationSourceKind.SEARCH_RESULT,
                                linkedDestinationId = entry.destinationId,
                                isGeocodedName = true
                            ),
                            selectedDestinationId = entry.destinationId,
                            selectedDestinationCityState = entry.secondaryLabel
                        )
                    }
                }
            }
            SearchEntryKind.ROUTE_PAIR -> {
                val startPt = if (entry.startLat != null && entry.startLon != null) {
                    GeoPoint(entry.startLat, entry.startLon)
                } else null
                val endPt = if (entry.latitude != null && entry.longitude != null) {
                    GeoPoint(entry.latitude, entry.longitude)
                } else null
                _uiState.update {
                    it.copy(
                        startingLocation = entry.startLabel ?: it.startingLocation,
                        startSelection = if (entry.startLabel != null) {
                            LocationSelection(
                                label = entry.startLabel,
                                coordinates = startPt,
                                sourceKind = LocationSourceKind.SEARCH_RESULT,
                                isGeocodedName = true
                            )
                        } else it.startSelection,
                        destinationLocation = entry.primaryLabel,
                        destinationSelection = LocationSelection(
                            label = entry.primaryLabel,
                            subtitle = entry.secondaryLabel,
                            coordinates = endPt,
                            sourceKind = LocationSourceKind.SEARCH_RESULT,
                            linkedDestinationId = entry.destinationId,
                            isGeocodedName = true
                        ),
                        selectedDestinationId = entry.destinationId,
                        selectedDestinationCityState = entry.secondaryLabel
                    )
                }
            }
        }
    }

    fun findRoutes(preferences: TravelPreferencesState, forceRefresh: Boolean = false) {
        val state = _uiState.value
        val startCoords = state.startSelection.coordinates
        val destCoords = state.destinationSelection.coordinates

        if (startCoords == null || destCoords == null) {
            _uiState.update {
                it.copy(
                    routingResult = RoutingResult.Unavailable(
                        title = "Valid locations required",
                        reason = "Select both a starting location and a destination from GPS, search results, or the map picker."
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoadingRoutes = true,
                routingResult = null,
                selectedRouteIndex = 0,
                cachedRouteSource = null,
                cachedRouteAgeMillis = null,
                cacheStatusMessage = null
            )
        }

        routingJob?.cancel()
        routingJob = viewModelScope.launch {
            recentSearchesStore?.recordEntry(
                kind = SearchEntryKind.ROUTE_PAIR,
                primaryLabel = state.destinationSelection.label,
                secondaryLabel = state.destinationSelection.subtitle ?: "Route destination",
                latitude = destCoords.latitude,
                longitude = destCoords.longitude,
                startLabel = state.startSelection.label,
                startLat = startCoords.latitude,
                startLon = startCoords.longitude,
                destinationId = state.destinationSelection.linkedDestinationId
            )

            val repo = cachedRouteRepository
            val focusCenter = GeoPoint(
                (startCoords.latitude + destCoords.latitude) / 2.0,
                (startCoords.longitude + destCoords.longitude) / 2.0
            )

            if (repo != null) {
                val profileId = preferences.selectedProfileId ?: "default_profile"
                when (val cacheRes = repo.getRoute(startCoords, destCoords, preferences, profileId, forceRefresh = forceRefresh)) {
                    is com.example.data.cache.RouteResult.LiveNetwork -> {
                        if (!isActive) return@launch
                        _uiState.update {
                            it.copy(
                                isLoadingRoutes = false,
                                routingResult = RoutingResult.Success(cacheRes.routes, "Valhalla Routing Engine", "auto"),
                                selectedRouteIndex = 0,
                                mapCenter = focusCenter,
                                cachedRouteSource = com.example.data.cache.RouteSource.LIVE_NETWORK,
                                cachedRouteAgeMillis = null,
                                cacheStatusMessage = null
                            )
                        }
                        enrichRouteTrafficAsync(cacheRes.routes)
                    }
                    is com.example.data.cache.RouteResult.FreshCache -> {
                        if (!isActive) return@launch
                        val ageMs = System.currentTimeMillis() - cacheRes.cachedAtMillis
                        val ageLabel = IndiaFormatters.formatRelativeAge(cacheRes.cachedAtMillis)
                        _uiState.update {
                            it.copy(
                                isLoadingRoutes = false,
                                routingResult = RoutingResult.Success(cacheRes.routes, "Local Cache", "cached"),
                                selectedRouteIndex = 0,
                                mapCenter = focusCenter,
                                cachedRouteSource = com.example.data.cache.RouteSource.FRESH_CACHE,
                                cachedRouteAgeMillis = ageMs,
                                cacheStatusMessage = "Showing fresh cached route ($ageLabel)"
                            )
                        }
                        enrichRouteTrafficAsync(cacheRes.routes)
                    }
                    is com.example.data.cache.RouteResult.StaleCache -> {
                        if (!isActive) return@launch
                        val ageLabel = IndiaFormatters.formatRelativeAge(cacheRes.cachedAtMillis)
                        _uiState.update {
                            it.copy(
                                isLoadingRoutes = false,
                                routingResult = RoutingResult.Success(cacheRes.routes, "Local Cache (Offline)", "cached"),
                                selectedRouteIndex = 0,
                                mapCenter = focusCenter,
                                cachedRouteSource = com.example.data.cache.RouteSource.STALE_CACHE,
                                cachedRouteAgeMillis = cacheRes.ageMillis,
                                cacheStatusMessage = "Offline — showing cached route from $ageLabel (may be outdated)"
                            )
                        }
                        enrichRouteTrafficAsync(cacheRes.routes)
                    }
                    is com.example.data.cache.RouteResult.Error -> {
                        if (!isActive) return@launch
                        _uiState.update {
                            it.copy(
                                isLoadingRoutes = false,
                                routingResult = RoutingResult.Unavailable(cacheRes.title, cacheRes.reason),
                                cachedRouteSource = null,
                                cachedRouteAgeMillis = null,
                                cacheStatusMessage = "${cacheRes.title}: ${cacheRes.reason}"
                            )
                        }
                    }
                }
            } else {
                val ctx = appContext
                if (ctx != null && !LocationHelper.isNetworkAvailable(ctx)) {
                    if (!isActive) return@launch
                    _uiState.update {
                        it.copy(
                            isLoadingRoutes = false,
                            routingResult = RoutingResult.Unavailable(
                                title = "Internet connection unavailable",
                                reason = "Valhalla route calculation requires an active internet connection. Connect to the internet and tap Retry."
                            )
                        )
                    }
                    return@launch
                }

                val result = activeRoutingProvider.findRoutes(
                    start = startCoords,
                    destination = destCoords,
                    preferences = preferences,
                    localHazards = _uiState.value.localHazards
                )

                if (!isActive) return@launch

                _uiState.update {
                    it.copy(
                        isLoadingRoutes = false,
                        routingResult = result,
                        selectedRouteIndex = 0,
                        mapCenter = focusCenter
                    )
                }
                if (result is RoutingResult.Success) {
                    enrichRouteTrafficAsync(result.routes)
                }
            }
        }
    }

    private fun enrichRouteTrafficAsync(routes: List<RouteAlternative>) {
        if (!_uiState.value.showLiveTraffic || routes.isEmpty()) return
        routeTrafficJob?.cancel()
        routeTrafficJob = viewModelScope.launch {
            val enriched = runCatching { tomtomTrafficRepository.enrichRoutesWithTraffic(routes) }.getOrNull() ?: return@launch
            val current = _uiState.value.routingResult as? RoutingResult.Success ?: return@launch
            if (current.routes.map { it.routeId } == enriched.map { it.routeId }) {
                _uiState.update { it.copy(routingResult = current.copy(routes = enriched)) }
            }
        }
    }

    fun selectRouteAlternative(index: Int) {
        _uiState.update { it.copy(selectedRouteIndex = index) }
    }

    fun startNavigationSession() {
        val route = _uiState.value.selectedRoute ?: return
        _uiState.update {
            it.copy(
                isNavigating = true,
                currentStepIndex = 0,
                remainingDistanceKm = route.distanceKm,
                remainingMinutes = route.durationMinutes,
                liveSpeedMetersPerSecond = null,
                liveBearingDegrees = null,
                liveGpsMessage = null
            )
        }
        pushNavigationNotification()

        liveTrackingJob?.cancel()
        val ctx = appContext ?: return
        liveTrackingJob = viewModelScope.launch {
            LocationHelper.observeLiveLocation(ctx).collect { fetch ->
                when (fetch) {
                    is LocationFetchResult.Success -> {
                        val livePt = GeoPoint(fetch.coordinates.latitude, fetch.coordinates.longitude)
                        val activeRoute = _uiState.value.selectedRoute
                        val dest = _uiState.value.destinationSelection.coordinates
                        val remDist = if (dest != null) {
                            LocationHelper.distanceInKm(livePt.latitude, livePt.longitude, dest.latitude, dest.longitude)
                        } else activeRoute?.distanceKm

                        val nextStepIdx = if (activeRoute != null && activeRoute.steps.isNotEmpty()) {
                            findClosestStepIndex(livePt, activeRoute.steps, _uiState.value.currentStepIndex)
                        } else 0

                        val remMin = if (activeRoute != null && remDist != null && activeRoute.distanceKm > 0.1) {
                            ((remDist / activeRoute.distanceKm) * activeRoute.durationMinutes)
                                .toInt()
                                .coerceAtLeast(1)
                        } else activeRoute?.durationMinutes

                        _uiState.update {
                            it.copy(
                                liveUserLocation = livePt,
                                userGpsLocation = livePt,
                                liveSpeedMetersPerSecond = fetch.speedMetersPerSecond,
                                liveBearingDegrees = fetch.bearingDegrees,
                                currentStepIndex = nextStepIdx,
                                remainingDistanceKm = remDist,
                                remainingMinutes = remMin,
                                liveGpsMessage = null
                            )
                        }
                        pushNavigationNotification()
                    }
                    LocationFetchResult.PermissionDenied -> {
                        _uiState.update {
                            it.copy(liveGpsMessage = "Location permission denied. Live GPS tracking cannot follow your movement.")
                        }
                    }
                    LocationFetchResult.GpsDisabled -> {
                        _uiState.update {
                            it.copy(liveGpsMessage = "Device GPS is turned off. Enable GPS to receive live step progress.")
                        }
                    }
                    LocationFetchResult.Timeout -> {
                        _uiState.update {
                            it.copy(liveGpsMessage = "Waiting for GPS signal...")
                        }
                    }
                    is LocationFetchResult.Unavailable -> {
                        _uiState.update {
                            it.copy(liveGpsMessage = fetch.reason)
                        }
                    }
                }
            }
        }
    }

    fun endNavigationSession() {
        liveTrackingJob?.cancel()
        liveTrackingJob = null
        val ctx = appContext
        if (ctx != null) {
            NavigationForegroundService.stopService(ctx)
        }
        _uiState.update {
            it.copy(
                isNavigating = false,
                liveGpsMessage = null
            )
        }
    }

    private fun pushNavigationNotification() {
        val ctx = appContext ?: return
        val state = _uiState.value
        if (!state.isNavigating) return
        val route = state.selectedRoute ?: return
        val currentStep = route.steps.getOrNull(state.currentStepIndex)
        val arrivalTime = state.remainingMinutes?.let { mins ->
            val etaMs = System.currentTimeMillis() + mins * 60_000L
            java.text.SimpleDateFormat("h:mm a", Locale.ENGLISH).format(java.util.Date(etaMs))
        }

        NavigationForegroundService.startOrUpdateService(
            context = ctx,
            remainingDistanceKm = state.remainingDistanceKm ?: route.distanceKm,
            instruction = currentStep?.instruction ?: "Continue on route",
            arrivalTimeLabel = arrivalTime,
            totalDistanceKm = route.distanceKm
        )
    }

    private fun findClosestStepIndex(
        point: GeoPoint,
        steps: List<com.example.data.model.RouteStep>,
        minIndex: Int
    ): Int {
        var bestIdx = minIndex
        var bestDist = Double.MAX_VALUE
        for (i in minIndex until steps.size) {
            val loc = steps[i].maneuverLocation ?: continue
            val d = LocationHelper.distanceInKm(point.latitude, point.longitude, loc.latitude, loc.longitude)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun formatCoordinates(point: GeoPoint): String {
        return String.format(Locale.ENGLISH, "%.4f, %.4f", point.latitude, point.longitude)
    }

    override fun onCleared() {
        super.onCleared()
        liveTrackingJob?.cancel()
    }
}
