package com.example.ui.emergency

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocationFetchResult
import com.example.data.local.LocationHelper
import com.example.data.local.UserCoordinates
import com.example.data.local.UserProfileAndSettingsStore
import com.example.data.model.EmergencyFacility
import com.example.data.model.EmergencyFacilityType
import com.example.data.model.ManualCityLocation
import com.example.data.model.UserProfile
import com.example.data.repository.EmergencyRepository
import com.example.data.repository.LocalEmergencyRepository
import com.example.data.repository.LocalNearbyRepository
import com.example.data.repository.NearbyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class EmergencyFacilityWithDistance(
    val facility: EmergencyFacility,
    val distanceKm: Double?
)

data class EmergencyUiState(
    val userProfile: UserProfile = UserProfile(),
    val currentGps: UserCoordinates? = null,
    val gpsMessage: String = "Checking device location...",
    val selectedManualCity: ManualCityLocation? = null,
    val manualCities: List<ManualCityLocation> = emptyList(),
    val selectedTypeFilter: EmergencyFacilityType? = null,
    val facilities: List<EmergencyFacilityWithDistance> = emptyList()
) {
    val activeCoordinates: UserCoordinates?
        get() = currentGps ?: selectedManualCity?.let { UserCoordinates(it.latitude, it.longitude) }
}

class EmergencyViewModel(application: Application) : AndroidViewModel(application) {

    private val emergencyRepo: EmergencyRepository = LocalEmergencyRepository()
    private val nearbyRepo: NearbyRepository = LocalNearbyRepository()
    private val profileStore = UserProfileAndSettingsStore(application.applicationContext)

    private val _uiState = MutableStateFlow(
        EmergencyUiState(
            manualCities = nearbyRepo.getManualCities()
        )
    )
    val uiState: StateFlow<EmergencyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            profileStore.profileFlow.collect { profile ->
                _uiState.update { it.copy(userProfile = profile) }
            }
        }
        refreshLocation()
    }

    fun refreshLocation() {
        val ctx = getApplication<Application>().applicationContext
        viewModelScope.launch {
            when (val res = LocationHelper.fetchCurrentLocation(ctx)) {
                is LocationFetchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            currentGps = res.coordinates,
                            gpsMessage = "Current GPS coordinates available"
                        )
                    }
                }
                LocationFetchResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            currentGps = null,
                            gpsMessage = "Location permission denied. Select a city manually or grant location access."
                        )
                    }
                }
                LocationFetchResult.GpsDisabled -> {
                    _uiState.update {
                        it.copy(
                            currentGps = null,
                            gpsMessage = "Device GPS is off. Turn on GPS or choose a city manually."
                        )
                    }
                }
                LocationFetchResult.Timeout -> {
                    _uiState.update {
                        it.copy(
                            currentGps = null,
                            gpsMessage = "GPS signal timed out. Retry or choose a city manually."
                        )
                    }
                }
                is LocationFetchResult.Unavailable -> {
                    _uiState.update {
                        it.copy(currentGps = null, gpsMessage = res.reason)
                    }
                }
            }
            recomputeFacilities()
        }
    }

    fun selectManualCity(city: ManualCityLocation) {
        _uiState.update { it.copy(selectedManualCity = city) }
        recomputeFacilities()
    }

    fun selectTypeFilter(type: EmergencyFacilityType?) {
        _uiState.update { it.copy(selectedTypeFilter = type) }
        recomputeFacilities()
    }

    fun saveEmergencyContact(name: String, phone: String) {
        viewModelScope.launch {
            val updated = _uiState.value.userProfile.copy(
                emergencyContactName = name.trim(),
                emergencyContactPhone = phone.trim()
            )
            profileStore.saveProfile(updated)
        }
    }

    private fun recomputeFacilities() {
        val state = _uiState.value
        val ref = state.activeCoordinates
        val filtered = emergencyRepo.getAllEmergencyFacilities()
            .filter { state.selectedTypeFilter == null || it.type == state.selectedTypeFilter }
            .let(::distinctEmergencyFacilities)
            .map { facility ->
                val dist = ref?.let {
                    LocationHelper.distanceInKm(it.latitude, it.longitude, facility.latitude, facility.longitude)
                }
                EmergencyFacilityWithDistance(facility = facility, distanceKm = dist)
            }
            .sortedWith(
                compareBy<EmergencyFacilityWithDistance> { it.distanceKm ?: Double.MAX_VALUE }
                    .thenBy { it.facility.name }
            )
        _uiState.update { it.copy(facilities = filtered) }
    }
}

/** De-duplicate repeated directory records without collapsing distinct hospital branches. */
internal fun distinctEmergencyFacilities(facilities: List<EmergencyFacility>): List<EmergencyFacility> {
    fun normalize(value: String) = value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
    return facilities.distinctBy { it.facilityId }.distinctBy {
        listOf(normalize(it.name), normalize(it.address), normalize(it.city), normalize(it.state))
    }
}
