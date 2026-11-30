package com.example.ui.report

import android.app.Application
import android.net.Uri
import com.example.ContextRouteApplication
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HazardReportStore
import com.example.data.local.LocationFetchResult
import com.example.data.local.LocationHelper
import com.example.data.local.PhotoSaveResult
import com.example.data.local.PhotoStorageHelper
import com.example.data.model.GeoPoint
import com.example.data.model.HazardCategory
import com.example.data.model.HazardReport
import com.example.data.model.ReverseGeocodeResult
import com.example.data.provider.GeocodingProvider
import com.example.data.provider.NominatimOsmGeocodingProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class ReportFlowStep {
    COMPOSE,
    REVIEW,
    CONFIRMATION
}

data class ReportHazardUiState(
    val selectedCategory: HazardCategory? = null,
    val description: String = "",
    val locationName: String = "",
    val selectedLatitude: Double? = null,
    val selectedLongitude: Double? = null,
    val gpsMessage: String? = null,
    val isFetchingGps: Boolean = false,
    val attachedPhotoPath: String? = null,
    val isAttachingPhoto: Boolean = false,
    val photoErrorMessage: String? = null,
    val step: ReportFlowStep = ReportFlowStep.COMPOSE,
    val isSaving: Boolean = false,
    val saveErrorMessage: String? = null,
    val lastSavedReport: HazardReport? = null,
    val reportHistory: List<HazardReport> = emptyList(),
    val viewingReport: HazardReport? = null,
    val retryingReportId: String? = null,
    val showHistoryTab: Boolean = false,
    val showMapPickerDialog: Boolean = false,
    val pickerCenter: GeoPoint = GeoPoint(22.5937, 78.9629),
    val pickerZoom: Float = 13.0f
) {
    val canReview: Boolean
        get() = selectedCategory != null
}

class ReportHazardViewModel(application: Application) : AndroidViewModel(application) {

    private val store = HazardReportStore(application.applicationContext)
    private val geocodingProvider: GeocodingProvider = NominatimOsmGeocodingProvider()

    private val _uiState = MutableStateFlow(ReportHazardUiState())
    val uiState: StateFlow<ReportHazardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.reportsFlow.collect { history ->
                _uiState.update { current ->
                    current.copy(
                        reportHistory = history,
                        lastSavedReport = current.lastSavedReport?.let { saved ->
                            history.firstOrNull { it.reportId == saved.reportId } ?: saved
                        },
                        viewingReport = current.viewingReport?.let { selected ->
                            history.firstOrNull { it.reportId == selected.reportId }
                        }
                    )
                }
            }
        }
    }

    fun setShowHistoryTab(showHistory: Boolean) {
        _uiState.update { it.copy(showHistoryTab = showHistory) }
    }

    fun onSelectCategory(category: HazardCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onLocationNameChange(value: String) {
        _uiState.update { it.copy(locationName = value) }
    }

    fun fetchCurrentGpsLocation() {
        val ctx = getApplication<Application>().applicationContext
        _uiState.update { it.copy(isFetchingGps = true, gpsMessage = null) }
        viewModelScope.launch {
            when (val res = LocationHelper.fetchCurrentLocation(ctx)) {
                is LocationFetchResult.Success -> {
                    val lat = res.coordinates.latitude
                    val lon = res.coordinates.longitude
                    val coordLabel = String.format(Locale.ENGLISH, "%.4f, %.4f", lat, lon)
                    val resolvedName = if (LocationHelper.isNetworkAvailable(ctx)) {
                        when (val rev = geocodingProvider.reverseGeocode(GeoPoint(lat, lon))) {
                            is ReverseGeocodeResult.Success -> rev.displayName
                            is ReverseGeocodeResult.Unavailable -> "GPS ($coordLabel)"
                        }
                    } else {
                        "GPS ($coordLabel)"
                    }
                    _uiState.update {
                        it.copy(
                            isFetchingGps = false,
                            selectedLatitude = lat,
                            selectedLongitude = lon,
                            locationName = resolvedName,
                            gpsMessage = "Attached GPS coordinates ($coordLabel)"
                        )
                    }
                }
                LocationFetchResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            isFetchingGps = false,
                            gpsMessage = "Location permission denied. You can still type a location, pick on map, or submit without GPS."
                        )
                    }
                }
                LocationFetchResult.GpsDisabled -> {
                    _uiState.update {
                        it.copy(
                            isFetchingGps = false,
                            gpsMessage = "GPS is disabled. You can type a road name or pick on the map."
                        )
                    }
                }
                LocationFetchResult.Timeout -> {
                    _uiState.update {
                        it.copy(
                            isFetchingGps = false,
                            gpsMessage = "GPS timed out. Try again or enter the road name manually."
                        )
                    }
                }
                is LocationFetchResult.Unavailable -> {
                    _uiState.update {
                        it.copy(isFetchingGps = false, gpsMessage = res.reason)
                    }
                }
            }
        }
    }

    fun openMapPicker() {
        val state = _uiState.value
        val center = if (state.selectedLatitude != null && state.selectedLongitude != null) {
            GeoPoint(state.selectedLatitude, state.selectedLongitude)
        } else {
            GeoPoint(28.6139, 77.2090)
        }
        _uiState.update {
            it.copy(
                showMapPickerDialog = true,
                pickerCenter = center,
                pickerZoom = 13.0f
            )
        }
    }

    fun closeMapPicker() {
        _uiState.update { it.copy(showMapPickerDialog = false) }
    }

    fun onMapPickerViewportChanged(center: GeoPoint, zoom: Float) {
        _uiState.update { it.copy(pickerCenter = center, pickerZoom = zoom) }
    }

    fun confirmMapPickerLocation() {
        val center = _uiState.value.pickerCenter
        val ctx = getApplication<Application>().applicationContext
        val coordLabel = String.format(Locale.ENGLISH, "%.4f, %.4f", center.latitude, center.longitude)
        _uiState.update {
            it.copy(
                showMapPickerDialog = false,
                selectedLatitude = center.latitude,
                selectedLongitude = center.longitude,
                locationName = if (it.locationName.isBlank()) "Pinned ($coordLabel)" else it.locationName,
                gpsMessage = "Pinned map coordinates ($coordLabel)"
            )
        }
        if (LocationHelper.isNetworkAvailable(ctx)) {
            viewModelScope.launch {
                val rev = geocodingProvider.reverseGeocode(center)
                if (rev is ReverseGeocodeResult.Success) {
                    _uiState.update { it.copy(locationName = rev.displayName) }
                }
            }
        }
    }

    fun onPhotoPicked(uri: Uri?) {
        if (uri == null) return
        val ctx = getApplication<Application>().applicationContext
        val previousPath = _uiState.value.attachedPhotoPath
        _uiState.update { it.copy(isAttachingPhoto = true, photoErrorMessage = null) }

        viewModelScope.launch {
            when (val res = PhotoStorageHelper.copyAndOptimizePickedPhoto(ctx, uri)) {
                is PhotoSaveResult.Success -> {
                    if (previousPath != null && previousPath != res.localPath) {
                        PhotoStorageHelper.deletePhotoFile(previousPath)
                    }
                    _uiState.update {
                        it.copy(
                            isAttachingPhoto = false,
                            attachedPhotoPath = res.localPath,
                            photoErrorMessage = null
                        )
                    }
                }
                is PhotoSaveResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAttachingPhoto = false,
                            photoErrorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun removeAttachedPhoto() {
        val oldPath = _uiState.value.attachedPhotoPath
        _uiState.update { it.copy(attachedPhotoPath = null, photoErrorMessage = null) }
        PhotoStorageHelper.deletePhotoFile(oldPath)
    }

    fun goToReview() {
        if (_uiState.value.canReview) {
            _uiState.update { it.copy(step = ReportFlowStep.REVIEW, saveErrorMessage = null) }
        }
    }

    fun backToEdit() {
        _uiState.update { it.copy(step = ReportFlowStep.COMPOSE, saveErrorMessage = null) }
    }

    fun submitLocalReport() {
        val state = _uiState.value
        val category = state.selectedCategory ?: return
        _uiState.update { it.copy(isSaving = true, saveErrorMessage = null) }

        viewModelScope.launch {
            val result = store.saveReport(
                category = category,
                description = state.description,
                latitude = state.selectedLatitude,
                longitude = state.selectedLongitude,
                locationName = state.locationName.ifBlank {
                    if (state.selectedLatitude != null && state.selectedLongitude != null) {
                        String.format(Locale.ENGLISH, "%.4f, %.4f", state.selectedLatitude, state.selectedLongitude)
                    } else {
                        "Location not specified"
                    }
                },
                photoPath = state.attachedPhotoPath
            )
            result.onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        lastSavedReport = saved,
                        step = ReportFlowStep.CONFIRMATION
                    )
                }
                (getApplication<Application>() as? ContextRouteApplication)?.requestHazardSync()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveErrorMessage = err.message ?: "Failed to save report locally."
                    )
                }
            }
        }
    }

    suspend fun submitQuickReport(
        category: HazardCategory,
        location: GeoPoint?
    ): Result<HazardReport> {
        val result = store.saveReport(
            category = category,
            description = "",
            latitude = location?.latitude,
            longitude = location?.longitude,
            locationName = location?.let {
                String.format(Locale.ENGLISH, "%.5f, %.5f", it.latitude, it.longitude)
            } ?: "Location not specified",
            photoPath = null
        )
        if (result.isSuccess) {
            (getApplication<Application>() as? ContextRouteApplication)?.requestHazardSync()
        }
        return result
    }

    fun startNewReport() {
        _uiState.update {
            it.copy(
                selectedCategory = null,
                description = "",
                locationName = "",
                selectedLatitude = null,
                selectedLongitude = null,
                gpsMessage = null,
                attachedPhotoPath = null,
                photoErrorMessage = null,
                step = ReportFlowStep.COMPOSE,
                saveErrorMessage = null,
                lastSavedReport = null,
                showHistoryTab = false
            )
        }
    }

    fun openReportDetails(report: HazardReport) {
        _uiState.update { it.copy(viewingReport = report) }
    }

    fun closeReportDetails() {
        _uiState.update { it.copy(viewingReport = null) }
    }

    fun retryFailedReport(reportId: String) {
        if (_uiState.value.retryingReportId != null) return
        _uiState.update { it.copy(retryingReportId = reportId) }
        viewModelScope.launch {
            val result = store.retryFailedReport(reportId)
            if (result.isSuccess) {
                (getApplication<Application>() as? ContextRouteApplication)?.requestHazardSync()
            }
            _uiState.update { it.copy(retryingReportId = null) }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            store.deleteReport(reportId)
            _uiState.update {
                if (it.viewingReport?.reportId == reportId) it.copy(viewingReport = null) else it
            }
        }
    }
}
