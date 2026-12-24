package com.example.ui.explore

import com.example.ui.theme.PremiumBlue
import com.example.ui.theme.ContextRouteBrand
import com.example.ui.profile.ProfilePhoto
import com.example.data.model.UserProfile
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.repository.PlaceImageResolver
import com.example.data.repository.PlaceImageResult
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Destination
import com.example.data.model.ExploreCategoryType
import com.example.data.model.IndiaRegion
import com.example.data.model.SearchSuggestionItem

@Composable
fun ExploreHeader(
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    featuredDestination: Destination? = null,
    userProfile: UserProfile = UserProfile()
) {
    val page = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxWidth().height(190.dp)
        .background(Brush.verticalGradient(0f to Color(0xFF092C64),
            0.5f to PremiumBlue, 1f to page))) {
        featuredDestination?.let { destination ->
            DestinationPhotoBox(imageRes = destination.images.firstOrNull(),
                contentDescription = destination.destinationName,
                modifier = Modifier.align(Alignment.TopEnd).fillMaxWidth(0.63f).height(156.dp))
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0xFF092C64), 0.38f to Color(0xFF092C64).copy(alpha = 0.95f),
            0.78f to Color(0xFF092C64).copy(alpha = 0.18f), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Transparent, 0.48f to Color.Transparent,
            0.8f to page.copy(alpha = 0.74f), 1f to page)))
        Column(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 18.dp, end = 64.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ContextRouteBrand(onBlue = true, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.explore_title), color = Color.White,
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = onProfileClick,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).testTag("profile_button")) {
            ProfilePhoto(photoUri = userProfile.photoUri, displayName = userProfile.displayName,
                modifier = Modifier.size(38.dp),
                contentDescription = stringResource(R.string.profile_content_desc))
        }
    }
}

@Composable
fun DestinationSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    suggestions: List<SearchSuggestionItem>,
    isSearchActive: Boolean,
    onDestinationSelected: (Destination) -> Unit,
    onCategorySelected: (ExploreCategoryType) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        val borderColor = if (isFocused || isSearchActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(28.dp)
                ),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag("explore_search_input")
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onClearQuery()
                            focusManager.clearFocus()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("explore_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (isSearchActive) {
            Spacer(modifier = Modifier.height(8.dp))
            SearchSuggestionsPanel(
                suggestions = suggestions,
                onDestinationSelected = { destination ->
                    focusManager.clearFocus()
                    onDestinationSelected(destination)
                },
                onCategorySelected = { category ->
                    focusManager.clearFocus()
                    onCategorySelected(category)
                },
                onClearQuery = {
                    onClearQuery()
                    focusManager.clearFocus()
                }
            )
        }
    }
}

@Composable
private fun SearchSuggestionsPanel(
    suggestions: List<SearchSuggestionItem>,
    onDestinationSelected: (Destination) -> Unit,
    onCategorySelected: (ExploreCategoryType) -> Unit,
    onClearQuery: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_suggestions_panel"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        if (suggestions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .testTag("search_empty_state"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.search_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.search_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onClearQuery,
                    modifier = Modifier.testTag("empty_clear_search_button")
                ) {
                    Text(
                        text = stringResource(R.string.clear_search),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                suggestions.forEachIndexed { index, item ->
                    when (item) {
                        is SearchSuggestionItem.CategoryMatch -> {
                            SearchSuggestionRow(
                                imageRes = item.category.imageRes,
                                title = item.category.title,
                                subtitle = "Category • ${item.category.subtitle}",
                                onClick = { onCategorySelected(item.category) },
                                modifier = Modifier.testTag("suggestion_category_${item.category.id}")
                            )
                        }
                        is SearchSuggestionItem.DestinationMatch -> {
                            SearchSuggestionRow(
                                imageRes = item.destination.images.firstOrNull(),
                                title = item.destination.destinationName,
                                subtitle = "${item.destination.cityAndState} • ${item.destination.category.title}",
                                onClick = { onDestinationSelected(item.destination) },
                                modifier = Modifier.testTag("suggestion_destination_${item.destination.destinationId}")
                            )
                        }
                    }
                    if (index < suggestions.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            thickness = 0.75.dp
                        )
                    }
                }
            }
        }
    }
}

private val explorePlaceImageResolver = PlaceImageResolver()
private val exploreRequestSemaphore = Semaphore(permits = 3)

@Composable
fun rememberPlaceImage(
    placeId: String,
    title: String,
    subtitle: String = "",
    @DrawableRes explicitDrawableRes: Int? = null
): State<PlaceImageResult> {
    val context = androidx.compose.ui.platform.LocalContext.current
    return produceState<PlaceImageResult>(
        initialValue = PlaceImageResult.CategoryBadge("Default"),
        placeId,
        explicitDrawableRes
    ) {
        exploreRequestSemaphore.withPermit {
            value = explorePlaceImageResolver.resolveImage(
                context = context,
                placeId = placeId,
                title = title,
                subtitle = subtitle,
                explicitDrawableRes = explicitDrawableRes
            )
        }
    }
}

@Composable
private fun SearchSuggestionRow(
    @DrawableRes imageRes: Int?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destinationId: String? = null
) {
    val imageResult by rememberPlaceImage(
        placeId = destinationId ?: title,
        title = title,
        subtitle = subtitle,
        explicitDrawableRes = imageRes
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DestinationPhotoBox(
            imageRes = imageRes,
            contentDescription = title,
            imageResult = imageResult,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun FeaturedDestinationsSection(
    destinations: List<Destination>,
    onDestinationClick: (Destination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.featured_destinations_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = destinations,
                key = { it.destinationId }
            ) { destination ->
                FeaturedDestinationCard(
                    destination = destination,
                    onClick = { onDestinationClick(destination) }
                )
            }
        }
    }
}

@Composable
fun FeaturedDestinationCard(
    destination: Destination,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(216.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("featured_card_${destination.destinationId}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DestinationPhotoBox(
                imageRes = destination.images.firstOrNull(),
                contentDescription = "${destination.destinationName}, ${destination.cityAndState}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = destination.destinationName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = destination.cityAndState,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryGrid(
    categories: List<ExploreCategoryType>,
    columns: Int = 2,
    onCategoryClick: (ExploreCategoryType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.discover_by_category_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(12.dp))

        val rows = categories.chunked(columns.coerceAtLeast(1))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { category ->
                        CategoryImageCard(
                            category = category,
                            onClick = { onCategoryClick(category) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryImageCard(
    category: ExploreCategoryType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("category_card_${category.id}")
    ) {
        DestinationPhotoBox(
            imageRes = category.imageRes,
            contentDescription = category.title,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color.Transparent, Color(0x22000000), Color(0xD910141B)),
                startY = 0f
            )
        ))
        Text(
            text = category.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp)
        )
    }
}

@Composable
fun MoreToDiscoverSection(
    regions: List<IndiaRegion>,
    onRegionSelected: (IndiaRegion) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.more_to_discover_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(regions, key = { it.name }) { region ->
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onRegionSelected(region) }
                        .testTag("region_chip_${region.name}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = region.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DestinationPhotoBox(
    @DrawableRes imageRes: Int?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    imageResult: PlaceImageResult? = null
) {
    when {
        imageResult is PlaceImageResult.LocalDrawable -> {
            Image(
                painter = painterResource(id = imageResult.drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        imageResult is PlaceImageResult.RemoteBitmap -> {
            Image(
                bitmap = imageResult.bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        imageRes != null && imageRes != 0 -> {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Landscape,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
