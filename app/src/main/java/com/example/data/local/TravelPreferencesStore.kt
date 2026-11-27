package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AssistanceRequirement
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.travelPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contextroute_travel_prefs"
)

class TravelPreferencesStore(private val context: Context) {

    private val purposeKey = stringPreferencesKey("travel_purpose")
    private val travellingWithKey = stringSetPreferencesKey("travelling_with")
    private val assistanceKey = stringSetPreferencesKey("assistance_requirements")
    private val vehicleKey = stringPreferencesKey("vehicle_type")
    private val routePrefsKey = stringSetPreferencesKey("route_preferences")
    private val selectedProfileIdKey = stringPreferencesKey("selected_profile_id_v1")

    val preferencesFlow: Flow<TravelPreferencesState> = context.travelPrefsDataStore.data.map { prefs ->
        val purpose = prefs[purposeKey]?.let { id ->
            TravelPurpose.entries.firstOrNull { it.id == id }
        }
        val companions = (prefs[travellingWithKey] ?: emptySet()).mapNotNull { id ->
            TravellingWithOption.entries.firstOrNull { it.id == id }
        }.toSet()
        val assistance = (prefs[assistanceKey] ?: emptySet()).mapNotNull { id ->
            AssistanceRequirement.entries.firstOrNull { it.id == id }
        }.toSet()
        val vehicle = prefs[vehicleKey]?.let { id ->
            VehicleType.entries.firstOrNull { it.id == id }
        }
        val routePrefs = (prefs[routePrefsKey] ?: emptySet()).mapNotNull { id ->
            RoutePreferenceOption.entries.firstOrNull { it.id == id }
        }.toSet()
        val profileId = prefs[selectedProfileIdKey]

        TravelPreferencesState(
            selectedPurpose = purpose,
            travellingWith = companions,
            assistanceRequirements = assistance,
            selectedVehicle = vehicle,
            routePreferences = routePrefs,
            selectedProfileId = profileId
        )
    }

    suspend fun saveState(state: TravelPreferencesState) {
        context.travelPrefsDataStore.edit { prefs ->
            if (state.selectedPurpose != null) {
                prefs[purposeKey] = state.selectedPurpose.id
            } else {
                prefs.remove(purposeKey)
            }

            prefs[travellingWithKey] = state.travellingWith.map { it.id }.toSet()
            prefs[assistanceKey] = state.assistanceRequirements.map { it.id }.toSet()

            if (state.selectedVehicle != null) {
                prefs[vehicleKey] = state.selectedVehicle.id
            } else {
                prefs.remove(vehicleKey)
            }

            prefs[routePrefsKey] = state.routePreferences.map { it.id }.toSet()

            if (state.selectedProfileId != null) {
                prefs[selectedProfileIdKey] = state.selectedProfileId
            } else {
                prefs.remove(selectedProfileIdKey)
            }
        }
    }
}
