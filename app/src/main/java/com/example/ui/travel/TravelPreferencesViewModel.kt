package com.example.ui.travel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.TravelPreferencesStore
import com.example.data.model.AssistanceRequirement
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.VehicleType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TravelPreferencesViewModel(application: Application) : AndroidViewModel(application) {

    private val store = TravelPreferencesStore(application.applicationContext)

    private val _uiState = MutableStateFlow(TravelPreferencesState())
    val uiState: StateFlow<TravelPreferencesState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.preferencesFlow.collect { loaded ->
                _uiState.value = loaded
            }
        }
    }

    fun onTogglePurpose(purpose: TravelPurpose) {
        updateAndPersist { current ->
            val next = if (current.selectedPurpose == purpose) null else purpose
            current.copy(selectedPurpose = next)
        }
    }

    fun onToggleTravellingWith(option: TravellingWithOption) {
        updateAndPersist { current ->
            val existing = current.travellingWith
            val updated = when {
                option == TravellingWithOption.SOLO -> {
                    if (existing.contains(TravellingWithOption.SOLO)) emptySet()
                    else setOf(TravellingWithOption.SOLO)
                }
                existing.contains(option) -> existing - option
                else -> (existing - TravellingWithOption.SOLO) + option
            }
            current.copy(travellingWith = updated)
        }
    }

    fun onToggleAssistance(option: AssistanceRequirement) {
        updateAndPersist { current ->
            val updated = if (current.assistanceRequirements.contains(option)) {
                current.assistanceRequirements - option
            } else {
                current.assistanceRequirements + option
            }
            current.copy(assistanceRequirements = updated)
        }
    }

    fun onToggleVehicle(vehicle: VehicleType) {
        updateAndPersist { current ->
            val nextVehicle = if (current.selectedVehicle == vehicle) null else vehicle
            // Remove motor-vehicle-only preferences if user switches to Walking
            val cleanedRoutePrefs = if (nextVehicle == VehicleType.WALKING) {
                current.routePreferences.filterNot { it.requiresMotorVehicle }.toSet()
            } else {
                current.routePreferences
            }
            current.copy(
                selectedVehicle = nextVehicle,
                routePreferences = cleanedRoutePrefs
            )
        }
    }

    fun onToggleRoutePreference(preference: RoutePreferenceOption) {
        updateAndPersist { current ->
            val updated = if (current.routePreferences.contains(preference)) {
                current.routePreferences - preference
            } else {
                current.routePreferences + preference
            }
            current.copy(routePreferences = updated)
        }
    }

    fun onClearTravelContext() {
        updateAndPersist { current ->
            current.copy(
                selectedPurpose = null,
                travellingWith = emptySet(),
                assistanceRequirements = emptySet()
            )
        }
    }

    fun onClearVehiclePreference() {
        updateAndPersist { current ->
            current.copy(selectedVehicle = null)
        }
    }

    fun onClearRoutePreferences() {
        updateAndPersist { current ->
            current.copy(routePreferences = emptySet())
        }
    }

    private fun updateAndPersist(transform: (TravelPreferencesState) -> TravelPreferencesState) {
        val next = transform(_uiState.value)
        _uiState.value = next
        viewModelScope.launch {
            store.saveState(next)
        }
    }
}
