package com.example.ui.explore

import androidx.compose.ui.unit.Dp
import com.example.data.model.UserProfile
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Destination
import com.example.data.model.ExploreCategoryType
import com.example.data.model.IndiaRegion

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun ExploreHomeScreen(
    uiState: ExploreHomeUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onFeaturedDestinationClick: (Destination) -> Unit,
    onCategoryClick: (ExploreCategoryType) -> Unit,
    onRegionClick: (IndiaRegion) -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    userProfile: UserProfile = UserProfile(),
    bottomOverlayPadding: Dp = 0.dp
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridColumns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .testTag("explore_home_list"),
            contentPadding = PaddingValues(bottom = 24.dp + bottomOverlayPadding)
        ) {
            item(key = "header") {
                Box(Modifier.fillMaxWidth()) {
                    ExploreHeader(onProfileClick = onProfileClick, featuredDestination = uiState.featuredDestinations.firstOrNull(), userProfile = userProfile)
                    // Continue the hero into the search surface without a separate banner card.
                    Box(Modifier.fillMaxWidth().padding(top = 118.dp)) {
                        DestinationSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClearQuery = onClearSearch,
                    suggestions = uiState.suggestions,
                    isSearchActive = uiState.isSearchActive,
                    onDestinationSelected = onFeaturedDestinationClick,
                            onCategorySelected = onCategoryClick
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            item(key = "category_grid") {
                Text(stringResource(R.string.discover_by_category_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp))
            }
            // Each row is a separate lazy item; below-fold photos are not composed at launch.
            items(uiState.categories.chunked(gridColumns), key = { row -> "categories_" + row.first().id }) { row ->
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { category ->
                        CategoryImageCard(category, { onCategoryClick(category) }, Modifier.weight(1f))
                    }
                    repeat(gridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item(key = "category_spacing") { Spacer(Modifier.height(24.dp)) }

            item(key = "featured_destinations") {
                FeaturedDestinationsSection(
                    destinations = uiState.featuredDestinations,
                    onDestinationClick = onFeaturedDestinationClick
                )
                Spacer(modifier = Modifier.height(24.dp))
            }

            item(key = "more_to_discover") {
                MoreToDiscoverSection(
                    regions = uiState.regions,
                    onRegionSelected = { region ->
                        onRegionClick(region)
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    }
                )
            }

            item(key = "wikimedia_attribution") {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Images: Wikipedia / Wikimedia Commons & Local Media",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
    }
}
