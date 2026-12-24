package com.example.ui.explore

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocationHelper
import com.example.data.local.SavedPlacesStore
import com.example.data.local.UserCoordinates
import com.example.data.model.Destination
import com.example.data.model.ExploreCategoryType
import com.example.data.repository.ExploreRepository
import com.example.data.repository.LocalExploreRepository
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CategorySortOption(val label: String) {
    MOST_RELEVANT("Most relevant"),
    NEARBY_FIRST("Nearby first"),
    POPULAR_FIRST("Popular first")
}

enum class DistanceFilterOption(val label: String, val maxKm: Double?) {
    ANY("Any distance", null),
    WITHIN_50_KM("Within 50 km", 50.0),
    WITHIN_200_KM("Within 200 km", 200.0),
    WITHIN_500_KM("Within 500 km", 500.0)
}

data class CategoryFilterState(
    val selectedState: String? = null,
    val distanceOption: DistanceFilterOption = DistanceFilterOption.ANY,
    val destinationType: ExploreCategoryType? = null,
    val familyFriendlyOnly: Boolean = false,
    val accessibilityInfoOnly: Boolean = false,
    val sortOption: CategorySortOption = CategorySortOption.MOST_RELEVANT
) {
    val activeFilterCount: Int
        get() = listOf(
            selectedState != null,
            distanceOption != DistanceFilterOption.ANY,
            destinationType != null,
            familyFriendlyOnly,
            accessibilityInfoOnly
        ).count { it }
}

data class CategoryDestinationItem(
    val destination: Destination,
    val distanceKm: Double? = null,
    val isSaved: Boolean = false
)

data class CategoryResultsUiState(
    val category: ExploreCategoryType = ExploreCategoryType.TOURIST_PLACES,
    val isLoading: Boolean = true,
    val isSearchExpanded: Boolean = false,
    val searchQuery: String = "",
    val hasLocationPermission: Boolean = false,
    val userCoordinates: UserCoordinates? = null,
    val availableStates: List<String> = emptyList(),
    val availableTypes: List<ExploreCategoryType> = emptyList(),
    val hasPopularityData: Boolean = false,
    val filterState: CategoryFilterState = CategoryFilterState(),
    val items: List<CategoryDestinationItem> = emptyList(),
    val savedIds: Set<String> = emptySet()
)

class CategoryResultsViewModel(
    private val categoryId: String,
    private val repository: ExploreRepository,
    private val savedPlacesStore: SavedPlacesStore,
    private val appContext: Context
) : ViewModel() {

    private var persistedSavedIds = emptySet<String>()
    private val pendingSaves = mutableMapOf<String, Boolean>()
    private val category: ExploreCategoryType =
        repository.getCategoryById(categoryId) ?: ExploreCategoryType.TOURIST_PLACES

    private val rawCategoryDestinations: List<Destination> =
        if (category == ExploreCategoryType.NEARBY_PLACES) {
            repository.getAllDestinations()
        } else {
            repository.getDestinationsByCategory(category)
        }

    private val _uiState = MutableStateFlow(
        CategoryResultsUiState(
            category = category,
            isLoading = true,
            availableStates = rawCategoryDestinations.map { it.state }.distinct().sorted(),
            availableTypes = rawCategoryDestinations
                .flatMap { listOf(it.category) + it.additionalCategories }
                .distinct()
                .filter { it != category },
            hasPopularityData = rawCategoryDestinations.any { it.popularityMetadata != null }
        )
    )
    val uiState: StateFlow<CategoryResultsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            savedPlacesStore.savedDestinationIds.collect { savedIds ->
                persistedSavedIds = savedIds
                publishSavedIds()
            }
        }
        refreshLocationAndLoad()
    }

    fun refreshLocationAndLoad() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val hasPermission = LocationHelper.hasLocationPermission(appContext)
            val coords = if (hasPermission) {
                LocationHelper.getLastKnownLocation(appContext)
            } else {
                null
            }
            _uiState.update { current ->
                val defaultSort = if (coords != null && current.filterState.sortOption == CategorySortOption.MOST_RELEVANT) {
                    CategorySortOption.NEARBY_FIRST
                } else if (coords == null && current.filterState.sortOption == CategorySortOption.NEARBY_FIRST) {
                    CategorySortOption.MOST_RELEVANT
                } else {
                    current.filterState.sortOption
                }
                current.copy(
                    isLoading = false,
                    hasLocationPermission = hasPermission,
                    userCoordinates = coords,
                    filterState = current.filterState.copy(sortOption = defaultSort)
                )
            }
            recomputeResults()
        }
    }

    fun onToggleSearch() {
        _uiState.update { current ->
            val nextExpanded = !current.isSearchExpanded
            current.copy(
                isSearchExpanded = nextExpanded,
                searchQuery = if (!nextExpanded) "" else current.searchQuery
            )
        }
        recomputeResults()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        recomputeResults()
    }

    fun onToggleFamilyFriendlyQuick() {
        _uiState.update { current ->
            current.copy(
                filterState = current.filterState.copy(
                    familyFriendlyOnly = !current.filterState.familyFriendlyOnly
                )
            )
        }
        recomputeResults()
    }

    fun onApplyFilters(newFilterState: CategoryFilterState) {
        _uiState.update { it.copy(filterState = newFilterState) }
        recomputeResults()
    }

    fun onClearAllFilters() {
        _uiState.update { current ->
            val defaultSort = if (current.userCoordinates != null) {
                CategorySortOption.NEARBY_FIRST
            } else {
                CategorySortOption.MOST_RELEVANT
            }
            current.copy(
                searchQuery = "",
                filterState = CategoryFilterState(sortOption = defaultSort)
            )
        }
        recomputeResults()
    }

    private fun publishSavedIds() {
        var effective = persistedSavedIds
        pendingSaves.forEach { (id, saved) -> effective = if (saved) effective + id else effective - id }
        _uiState.update { it.copy(savedIds = effective) }
        recomputeResults()
    }

    fun onToggleSaved(destinationId: String) {
        if (pendingSaves.containsKey(destinationId)) return
        val desired = !_uiState.value.savedIds.contains(destinationId)
        pendingSaves[destinationId] = desired
        publishSavedIds()
        viewModelScope.launch {
            try {
                savedPlacesStore.setSaved(destinationId, desired)
                persistedSavedIds = if (desired) persistedSavedIds + destinationId else persistedSavedIds - destinationId
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Toast.makeText(appContext, "Could not save place. Try again.", Toast.LENGTH_SHORT).show()
            } finally {
                pendingSaves.remove(destinationId)
                publishSavedIds()
            }
        }
    }

    private fun recomputeResults() {
        val state = _uiState.value
        val coords = state.userCoordinates
        val query = state.searchQuery.trim().lowercase()
        val filter = state.filterState

        val filtered = rawCategoryDestinations
            .map { dest ->
                val dist = coords?.let {
                    LocationHelper.distanceInKm(
                        fromLat = it.latitude,
                        fromLon = it.longitude,
                        toLat = dest.latitude,
                        toLon = dest.longitude
                    )
                }
                CategoryDestinationItem(
                    destination = dest,
                    distanceKm = dist,
                    isSaved = state.savedIds.contains(dest.destinationId)
                )
            }
            .filter { item ->
                val d = item.destination
                val matchesQuery = query.isEmpty() ||
                    d.destinationName.lowercase().contains(query) ||
                    d.city.lowercase().contains(query) ||
                    d.state.lowercase().contains(query) ||
                    d.shortIntroduction.lowercase().contains(query)

                val matchesState = filter.selectedState == null ||
                    d.state.equals(filter.selectedState, ignoreCase = true)

                val matchesDistance = filter.distanceOption.maxKm == null ||
                    (item.distanceKm != null && item.distanceKm <= filter.distanceOption.maxKm)

                val matchesType = filter.destinationType == null ||
                    d.matchesCategory(filter.destinationType)

                val matchesFamily = !filter.familyFriendlyOnly || d.isFamilyFriendly

                val matchesAccessibility = !filter.accessibilityInfoOnly ||
                    !d.accessibilityInformation.isNullOrBlank()

                matchesQuery && matchesState && matchesDistance && matchesType && matchesFamily && matchesAccessibility
            }

        val sorted = when (filter.sortOption) {
            CategorySortOption.NEARBY_FIRST -> {
                if (coords != null) {
                    filtered.sortedBy { it.distanceKm ?: Double.MAX_VALUE }
                } else {
                    filtered
                }
            }
            CategorySortOption.POPULAR_FIRST -> {
                if (state.hasPopularityData) {
                    filtered.sortedByDescending { it.destination.popularityMetadata != null }
                } else {
                    filtered
                }
            }
            CategorySortOption.MOST_RELEVANT -> {
                filtered.sortedByDescending { it.destination.isFeatured }
            }
        }

        _uiState.update { it.copy(items = sorted) }
    }

    companion object {
        fun provideFactory(
            categoryId: String,
            context: Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appContext = context.applicationContext
                return CategoryResultsViewModel(
                    categoryId = categoryId,
                    repository = LocalExploreRepository(),
                    savedPlacesStore = SavedPlacesStore(appContext),
                    appContext = appContext
                ) as T
            }
        }
    }
}
