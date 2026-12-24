package com.example.ui.profile

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.widget.Toast
import android.net.Uri
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HazardReportStore
import com.example.data.local.LocationHelper
import com.example.data.local.PhotoStorageHelper
import com.example.data.local.RecentSearchesStore
import com.example.data.local.SavedPlacesStore
import com.example.data.local.UserProfileAndSettingsStore
import com.example.data.model.AppSettingsState
import com.example.data.model.AppearanceMode
import com.example.data.model.Destination
import com.example.data.model.RecentSearchEntry
import com.example.data.model.UserProfile
import com.example.data.repository.LocalExploreRepository
import com.example.ui.map.OsmTileCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val userProfile: UserProfile = UserProfile(),
    val settings: AppSettingsState = AppSettingsState(),
    val savedDestinations: List<Destination> = emptyList(),
    val recentSearches: List<RecentSearchEntry> = emptyList(),
    val hazardReportCount: Int = 0,
    val photoStorageBytes: Long = 0L,
    val osmTileCacheBytes: Long = 0L,
    val hasLocationPermission: Boolean = false,
    val isLocationEnabled: Boolean = false
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val exploreRepo = LocalExploreRepository()
    private val profileSettingsStore = UserProfileAndSettingsStore(application.applicationContext)
    private val savedPlacesStore = SavedPlacesStore(application.applicationContext)
    private val recentSearchesStore = RecentSearchesStore(application.applicationContext)
    private val hazardReportStore = HazardReportStore(application.applicationContext)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            profileSettingsStore.profileFlow.collect { profile ->
                _uiState.update { it.copy(userProfile = profile) }
            }
        }
        viewModelScope.launch {
            profileSettingsStore.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            savedPlacesStore.savedDestinationIds.collect { ids ->
                val all = exploreRepo.getAllDestinations()
                val saved = all.filter { ids.contains(it.destinationId) }
                _uiState.update { it.copy(savedDestinations = saved) }
            }
        }
        viewModelScope.launch {
            recentSearchesStore.entriesFlow.collect { entries ->
                _uiState.update { it.copy(recentSearches = entries) }
            }
        }
        viewModelScope.launch {
            hazardReportStore.reportsFlow.collect { reports ->
                _uiState.update {
                    it.copy(
                        hazardReportCount = reports.size,
                        photoStorageBytes = PhotoStorageHelper.calculatePhotoStorageBytes(getApplication())
                    )
                }
            }
        }
        refreshStorageAndPermissions()
    }

    private fun getMapLibreDatabaseSizeBytes(ctx: android.content.Context): Long {
        val db = ctx.getDatabasePath("mbgl-offline.db")
        val wal = ctx.getDatabasePath("mbgl-offline.db-wal")
        val shm = ctx.getDatabasePath("mbgl-offline.db-shm")
        var total = 0L
        if (db != null && db.exists()) total += db.length()
        if (wal != null && wal.exists()) total += wal.length()
        if (shm != null && shm.exists()) total += shm.length()
        return total
    }

    fun refreshStorageAndPermissions() {
        val ctx = getApplication<Application>().applicationContext
        val totalTileCache = OsmTileCache.getCacheSizeBytes(ctx) + getMapLibreDatabaseSizeBytes(ctx)
        _uiState.update {
            it.copy(
                photoStorageBytes = PhotoStorageHelper.calculatePhotoStorageBytes(ctx),
                osmTileCacheBytes = totalTileCache,
                hasLocationPermission = LocationHelper.hasLocationPermission(ctx),
                isLocationEnabled = LocationHelper.isLocationEnabled(ctx)
            )
        }
    }

    fun saveDisplayNameAndAvatar(displayName: String, avatarColorIndex: Int) {
        viewModelScope.launch {
            val current = _uiState.value.userProfile
            profileSettingsStore.saveProfile(
                current.copy(
                    displayName = displayName.trim(),
                    avatarColorIndex = avatarColorIndex
                )
            )
        }
    }

    // Store a bounded copy in app-private storage. No external photo permissions or upload.
    fun saveProfileWithPhoto(displayName: String, selectedPhoto: String?) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val previous = _uiState.value.userProfile
            var imported: String? = null
            try {
                val uri = when {
                    selectedPhoto.isNullOrBlank() -> ""
                    selectedPhoto == previous.photoUri -> previous.photoUri
                    else -> withContext(Dispatchers.IO) {
                        importProfilePhoto(context, Uri.parse(selectedPhoto))
                    }.also { imported = it }
                }
                profileSettingsStore.saveProfile(previous.copy(displayName = displayName.trim(), photoUri = uri))
                if (previous.photoUri != uri) withContext(Dispatchers.IO) {
                    deletePrivateProfilePhoto(context, previous.photoUri)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                imported?.let { photo -> withContext(Dispatchers.IO) { deletePrivateProfilePhoto(context, photo) } }
                Toast.makeText(context, "Could not save profile photo. Please try again.", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun toggleSavedDestination(destinationId: String) {
        viewModelScope.launch {
            savedPlacesStore.toggleSaved(destinationId)
        }
    }

    fun clearSavedDestinations() {
        viewModelScope.launch {
            savedPlacesStore.clearAll()
        }
    }

    fun removeRecentSearch(entryId: String) {
        viewModelScope.launch {
            recentSearchesStore.removeEntry(entryId)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            recentSearchesStore.clearAll()
        }
    }

    fun clearHazardReports() {
        viewModelScope.launch {
            hazardReportStore.clearAll()
            refreshStorageAndPermissions()
        }
    }

    fun clearOsmTileCache() {
        val ctx = getApplication<Application>().applicationContext
        OsmTileCache.clearCache(ctx)
        runCatching {
            org.maplibre.android.offline.OfflineManager.getInstance(ctx).clearAmbientCache(
                object : org.maplibre.android.offline.OfflineManager.FileSourceCallback {
                    override fun onSuccess() {
                        refreshStorageAndPermissions()
                    }

                    override fun onError(message: String) {
                        refreshStorageAndPermissions()
                    }
                }
            )
        }.onFailure {
            refreshStorageAndPermissions()
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch {
            profileSettingsStore.setAppearanceMode(mode)
        }
    }

    fun setShowOsmTiles(enabled: Boolean) {
        viewModelScope.launch {
            profileSettingsStore.setShowOsmTiles(enabled)
        }
    }

    fun setShowMapZoomControls(enabled: Boolean) {
        viewModelScope.launch {
            profileSettingsStore.setShowMapZoomControls(enabled)
        }
    }
}
