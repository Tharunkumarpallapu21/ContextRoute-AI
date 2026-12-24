package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettingsState
import com.example.data.model.AppearanceMode
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.profileSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contextroute_profile_settings"
)

class UserProfileAndSettingsStore(private val context: Context) {

    private val displayNameKey = stringPreferencesKey("profile_display_name")
    private val photoUriKey = stringPreferencesKey("profile_photo_uri")
    private val avatarColorKey = intPreferencesKey("profile_avatar_color_index")
    private val emergencyContactNameKey = stringPreferencesKey("emergency_contact_name")
    private val emergencyContactPhoneKey = stringPreferencesKey("emergency_contact_phone")

    private val appearanceModeKey = stringPreferencesKey("settings_appearance_mode")
    private val showOsmTilesKey = booleanPreferencesKey("settings_show_osm_tiles")
    private val showZoomControlsKey = booleanPreferencesKey("settings_show_zoom_controls")

    val profileFlow: Flow<UserProfile> = context.profileSettingsDataStore.data.map { prefs ->
        UserProfile(
            displayName = prefs[displayNameKey].orEmpty(),
            avatarColorIndex = prefs[avatarColorKey] ?: 0,
            emergencyContactName = prefs[emergencyContactNameKey].orEmpty(),
            emergencyContactPhone = prefs[emergencyContactPhoneKey].orEmpty(),
            photoUri = prefs[photoUriKey].orEmpty()
        )
    }

    val settingsFlow: Flow<AppSettingsState> = context.profileSettingsDataStore.data.map { prefs ->
        val modeId = prefs[appearanceModeKey]
        val mode = AppearanceMode.entries.firstOrNull { it.id == modeId } ?: AppearanceMode.SYSTEM
        AppSettingsState(
            appearanceMode = mode,
            showOsmTiles = prefs[showOsmTilesKey] ?: true,
            showMapZoomControls = prefs[showZoomControlsKey] ?: true
        )
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.profileSettingsDataStore.edit { prefs ->
            prefs[displayNameKey] = profile.displayName.trim()
            prefs[avatarColorKey] = profile.avatarColorIndex
            prefs[photoUriKey] = profile.photoUri
            prefs[emergencyContactNameKey] = profile.emergencyContactName.trim()
            prefs[emergencyContactPhoneKey] = profile.emergencyContactPhone.trim()
        }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.profileSettingsDataStore.edit { prefs ->
            prefs[appearanceModeKey] = mode.id
        }
    }

    suspend fun setShowOsmTiles(enabled: Boolean) {
        context.profileSettingsDataStore.edit { prefs ->
            prefs[showOsmTilesKey] = enabled
        }
    }

    suspend fun setShowMapZoomControls(enabled: Boolean) {
        context.profileSettingsDataStore.edit { prefs ->
            prefs[showZoomControlsKey] = enabled
        }
    }
}
