package com.example.ui.explore

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocationHelper
import com.example.data.local.UserCoordinates
import com.example.data.model.ManualCityLocation
import com.example.data.model.NearbyFacilityCategory
import com.example.data.model.NearbyPlace
import com.example.data.repository.LocalNearbyRepository
import com.example.data.repository.NearbyRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface NearbyLocationSource {
    data object None : NearbyLocationSource
    data class DeviceGps(val coordinates: UserCoordinates) : NearbyLocationSource
    data class ManualCity(val city: ManualCityLocation) : NearbyLocationSource
}

data class NearbyPlaceItem(
    val place: NearbyPlace,
    val distanceKm: Double
)

data class NearbyPlacesUiState(
    val isLoading: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val hasDeviceGpsFix: Boolean = false,
    val locationSource: NearbyLocationSource = NearbyLocationSource.None,
    val availableCities: List<ManualCityLocation> = emptyList(),
    val selectedCategory: NearbyFacilityCategory = NearbyFacilityCategory.ALL,
    val places: List<NearbyPlaceItem> = emptyList()
)

class NearbyPlacesViewModel(
    private val repository: NearbyRepository,
    private val appContext: Context
) : ViewModel() {

    private val allPlaces = repository.getAllNearbyPlaces()
    private val manualCities = repository.getManualCities()

    private val _uiState = MutableStateFlow(
        NearbyPlacesUiState(
            isLoading = true,
            availableCities = manualCities
        )
    )
    val uiState: StateFlow<NearbyPlacesUiState> = _uiState.asStateFlow()

    init {
        refreshDeviceLocation()
    }

    fun refreshDeviceLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val hasPermission = LocationHelper.hasLocationPermission(appContext)
            val coords = if (hasPermission) {
                LocationHelper.getLastKnownLocation(appContext)
            } else {
                null
            }
            delay(160)
            _uiState.update { current ->
                val nextSource = when {
                    coords != null -> NearbyLocationSource.DeviceGps(coords)
                    current.locationSource is NearbyLocationSource.ManualCity -> current.locationSource
                    else -> NearbyLocationSource.None
                }
                current.copy(
                    isLoading = false,
                    hasLocationPermission = hasPermission,
                    hasDeviceGpsFix = coords != null,
                    locationSource = nextSource
                )
            }
            recomputePlaces()
        }
    }

    fun onSelectManualCity(city: ManualCityLocation) {
        _uiState.update { current ->
            current.copy(
                locationSource = NearbyLocationSource.ManualCity(city)
            )
        }
        recomputePlaces()
    }

    fun onUseDeviceLocation() {
        val coords = LocationHelper.getLastKnownLocation(appContext)
        _uiState.update { current ->
            current.copy(
                hasLocationPermission = LocationHelper.hasLocationPermission(appContext),
                hasDeviceGpsFix = coords != null,
                locationSource = if (coords != null) {
                    NearbyLocationSource.DeviceGps(coords)
                } else {
                    current.locationSource
                }
            )
        }
        recomputePlaces()
    }

    fun onSelectCategory(category: NearbyFacilityCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        recomputePlaces()
    }

    private fun recomputePlaces() {
        val state = _uiState.value
        val refCoords = when (val src = state.locationSource) {
            is NearbyLocationSource.DeviceGps -> src.coordinates
            is NearbyLocationSource.ManualCity -> UserCoordinates(src.city.latitude, src.city.longitude)
            NearbyLocationSource.None -> null
        }

        if (refCoords == null) {
            _uiState.update { it.copy(places = emptyList()) }
            return
        }

        val withDistance = allPlaces
            .filter { place ->
                state.selectedCategory == NearbyFacilityCategory.ALL ||
                    place.category == state.selectedCategory
            }
            .map { place ->
                val dist = LocationHelper.distanceInKm(
                    fromLat = refCoords.latitude,
                    fromLon = refCoords.longitude,
                    toLat = place.latitude,
                    toLon = place.longitude
                )
                NearbyPlaceItem(place = place, distanceKm = dist)
            }
            .sortedBy { it.distanceKm }

        // Prefer places within 50 km when available for the active hub; otherwise show closest entries cleanly
        val withinRadius = withDistance.filter { it.distanceKm <= 50.0 }
        val finalResults = if (withinRadius.isNotEmpty()) withinRadius else withDistance.take(8)

        _uiState.update { it.copy(places = finalResults) }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NearbyPlacesViewModel(
                        repository = LocalNearbyRepository(),
                        appContext = context.applicationContext
                    ) as T
                }
            }
    }
}
