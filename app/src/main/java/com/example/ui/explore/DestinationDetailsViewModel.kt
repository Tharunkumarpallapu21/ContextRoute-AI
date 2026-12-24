package com.example.ui.explore

import android.content.Context
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocationHelper
import com.example.data.local.SavedPlacesStore
import com.example.data.model.Destination
import com.example.data.repository.ExploreRepository
import com.example.data.repository.LocalExploreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DestinationDetailsUiState(
    val destination: Destination? = null,
    val isSaved: Boolean = false,
    val distanceKm: Double? = null,
    val isNotFound: Boolean = false
)

class DestinationDetailsViewModel(
    private val destinationId: String,
    private val repository: ExploreRepository,
    private val savedPlacesStore: SavedPlacesStore,
    private val appContext: Context
) : ViewModel() {

    private var persistedSaved = false
    private var pendingSaved: Boolean? = null
    private val destination: Destination? = repository.getDestinationById(destinationId)
    private val initialDistanceKm: Double? = destination?.let { dest ->
        val coords = LocationHelper.getLastKnownLocation(appContext)
        coords?.let {
            LocationHelper.distanceInKm(
                fromLat = it.latitude,
                fromLon = it.longitude,
                toLat = dest.latitude,
                toLon = dest.longitude
            )
        }
    }

    private val _uiState = MutableStateFlow(
        DestinationDetailsUiState(
            destination = destination,
            distanceKm = initialDistanceKm,
            isNotFound = destination == null
        )
    )
    val uiState: StateFlow<DestinationDetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            savedPlacesStore.savedDestinationIds.collect { savedIds ->
                persistedSaved = savedIds.contains(destinationId)
                _uiState.update { it.copy(isSaved = pendingSaved ?: persistedSaved) }
            }
        }
    }

    fun onToggleSaved() {
        if (pendingSaved != null || destination == null) return
        val desired = !_uiState.value.isSaved
        pendingSaved = desired
        _uiState.update { it.copy(isSaved = desired) }
        viewModelScope.launch {
            try {
                savedPlacesStore.setSaved(destinationId, desired)
                persistedSaved = desired
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Toast.makeText(appContext, "Could not save place. Try again.", Toast.LENGTH_SHORT).show()
            } finally {
                pendingSaved = null
                _uiState.update { it.copy(isSaved = persistedSaved) }
            }
        }
    }

    companion object {
        fun provideFactory(
            destinationId: String,
            context: Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appContext = context.applicationContext
                return DestinationDetailsViewModel(
                    destinationId = destinationId,
                    repository = LocalExploreRepository(),
                    savedPlacesStore = SavedPlacesStore(appContext),
                    appContext = appContext
                ) as T
            }
        }
    }
}
