package com.example.ui.explore

import androidx.lifecycle.ViewModel
import com.example.data.model.Destination
import com.example.data.model.ExploreCategoryType
import com.example.data.model.IndiaRegion
import com.example.data.model.SearchSuggestionItem
import com.example.data.repository.ExploreRepository
import com.example.data.repository.LocalExploreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ExploreHomeUiState(
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val suggestions: List<SearchSuggestionItem> = emptyList(),
    val featuredDestinations: List<Destination> = emptyList(),
    val categories: List<ExploreCategoryType> = emptyList(),
    val regions: List<IndiaRegion> = IndiaRegion.entries,
    val isLoading: Boolean = false
)

class ExploreHomeViewModel(
    private val repository: ExploreRepository = LocalExploreRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ExploreHomeUiState(
            featuredDestinations = repository.getFeaturedDestinations(),
            categories = repository.getCategories()
        )
    )
    val uiState: StateFlow<ExploreHomeUiState> = _uiState.asStateFlow()

    fun onSearchQueryChange(query: String) {
        val trimmed = query
        val suggestions = if (trimmed.isBlank()) {
            emptyList()
        } else {
            repository.search(trimmed)
        }
        _uiState.update { current ->
            current.copy(
                searchQuery = trimmed,
                isSearchActive = trimmed.isNotBlank(),
                suggestions = suggestions
            )
        }
    }

    fun onClearSearch() {
        _uiState.update { current ->
            current.copy(
                searchQuery = "",
                isSearchActive = false,
                suggestions = emptyList()
            )
        }
    }

    fun onRegionQuickFilter(region: IndiaRegion) {
        onSearchQueryChange(region.label)
    }
}
