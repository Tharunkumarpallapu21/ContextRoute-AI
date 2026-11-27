package com.example

import com.example.data.local.LocationHelper
import com.example.data.model.AssistanceRequirement
import com.example.data.model.ExploreCategoryType
import com.example.data.model.IndiaRegion
import com.example.data.model.NearbyFacilityCategory
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.SearchSuggestionItem
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.VehicleType
import com.example.data.repository.LocalExploreRepository
import com.example.data.repository.LocalNearbyRepository
import com.example.ui.explore.CategoryFilterState
import com.example.ui.explore.CategorySortOption
import com.example.ui.explore.ExploreHomeViewModel
import com.example.ui.navigation.RoutePlannerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreHomeTest {

    private val exploreRepository = LocalExploreRepository()
    private val nearbyRepository = LocalNearbyRepository()

    @Test
    fun `all 12 approved categories are present and Nearby remains empty without a provider`() {
        val categories = exploreRepository.getCategories()
        assertEquals(12, categories.size)
        assertEquals(
            listOf(
                ExploreCategoryType.TOURIST_PLACES,
                ExploreCategoryType.TEMPLES_PILGRIMAGE,
                ExploreCategoryType.HILL_STATIONS,
                ExploreCategoryType.BEACHES,
                ExploreCategoryType.WATERFALLS,
                ExploreCategoryType.HISTORICAL_PLACES,
                ExploreCategoryType.FORTS_HERITAGE,
                ExploreCategoryType.NATURE_WILDLIFE,
                ExploreCategoryType.LAKES_PARKS,
                ExploreCategoryType.WEEKEND_GETAWAYS,
                ExploreCategoryType.FAMILY_DESTINATIONS,
                ExploreCategoryType.NEARBY_PLACES
            ),
            categories
        )
        categories.forEach { category ->
            assertNotNull(exploreRepository.getCategoryById(category.id))
            val items = exploreRepository.getDestinationsByCategory(category)
            if (category == ExploreCategoryType.NEARBY_PLACES) {
                assertTrue("Nearby Places must remain empty until a real nearby provider is connected", items.isEmpty())
            } else {
                assertTrue("Category ${category.title} should have curated destinations", items.isNotEmpty())
            }
        }
    }

    @Test
    fun `destination galleries contain only destination-specific photos`() {
        val genuineDestinationPhotos = setOf(
            R.drawable.img_dest_taj_mahal,
            R.drawable.img_dest_munnar,
            R.drawable.img_dest_hampi,
            R.drawable.img_dest_jaipur,
            R.drawable.img_dest_varanasi
        )
        exploreRepository.getAllDestinations().forEach { destination ->
            assertTrue(
                "Gallery for ${destination.destinationName} must not use generic category art",
                destination.images.all { it in genuineDestinationPhotos }
            )
        }
    }

    @Test
    fun `temples and pilgrimage includes required Indian demo destinations`() {
        val temples = exploreRepository.getDestinationsByCategory(ExploreCategoryType.TEMPLES_PILGRIMAGE)
            .map { it.destinationName }
        assertTrue(temples.any { it.contains("Tirumala") })
        assertTrue(temples.any { it.contains("Meenakshi") })
        assertTrue(temples.any { it.contains("Kashi Vishwanath") })
        assertTrue(temples.any { it.contains("Jagannath") })
        assertTrue(temples.any { it.contains("Golden Temple") })
    }

    @Test
    fun `featured destinations include core Indian landmarks without fabricated stats`() {
        val featured = exploreRepository.getFeaturedDestinations()
        val featuredNames = featured.map { it.destinationName }
        assertTrue(featuredNames.any { it.contains("Taj Mahal") })
        assertTrue(featuredNames.any { it.contains("Munnar") })
        assertTrue(featuredNames.any { it.contains("Hampi") })
        assertTrue(featuredNames.any { it.contains("Tirumala") })
        assertTrue(featuredNames.any { it.contains("Hawa Mahal") })
        assertTrue(featuredNames.any { it.contains("Varanasi") || it.contains("Kashi") })
        featured.forEach { dest ->
            assertNull("Popularity metadata should not be fabricated", dest.popularityMetadata)
        }
    }

    @Test
    fun `search returns relevant suggestions for cities, temples, beaches, waterfalls, and empty state`() {
        val viewModel = ExploreHomeViewModel(exploreRepository)

        listOf("Munnar", "Taj Mahal", "Tirupati", "Goa", "Jog Falls", "Jaipur").forEach { query ->
            viewModel.onSearchQueryChange(query)
            assertTrue("Search should be active for $query", viewModel.uiState.value.isSearchActive)
            assertTrue("Suggestions should exist for $query", viewModel.uiState.value.suggestions.isNotEmpty())
        }

        viewModel.onSearchQueryChange("Munnar")
        assertTrue(
            viewModel.uiState.value.suggestions.any {
                it is SearchSuggestionItem.DestinationMatch && it.destination.destinationName == "Munnar"
            }
        )

        viewModel.onSearchQueryChange("NonExistentPlaceXYZ123")
        assertTrue(viewModel.uiState.value.isSearchActive)
        assertTrue(viewModel.uiState.value.suggestions.isEmpty())

        viewModel.onClearSearch()
        assertFalse(viewModel.uiState.value.isSearchActive)
        assertEquals("", viewModel.uiState.value.searchQuery)
    }

    @Test
    fun `region quick filter populates pan-India results`() {
        val viewModel = ExploreHomeViewModel(exploreRepository)
        IndiaRegion.entries.forEach { region ->
            viewModel.onRegionQuickFilter(region)
            assertTrue(viewModel.uiState.value.isSearchActive)
            assertTrue("Region ${region.label} should return results", viewModel.uiState.value.suggestions.isNotEmpty())
        }
    }

    @Test
    fun `haversine distance calculates km accurately between Indian cities`() {
        val distanceKm = LocationHelper.distanceInKm(27.1751, 78.0421, 26.9239, 75.8267)
        assertTrue(distanceKm in 210.0..250.0)
        assertTrue(LocationHelper.formatDistanceKm(distanceKm).endsWith("km"))
        assertEquals("5.5 km", LocationHelper.formatDistanceKm(5.5))
    }

    @Test
    fun `category filter state tracks active filter count and defaults honestly`() {
        val defaultFilter = CategoryFilterState()
        assertEquals(0, defaultFilter.activeFilterCount)
        assertEquals(CategorySortOption.MOST_RELEVANT, defaultFilter.sortOption)

        val activeFilter = defaultFilter.copy(
            selectedState = "Kerala",
            familyFriendlyOnly = true
        )
        assertEquals(2, activeFilter.activeFilterCount)
    }

    @Test
    fun `destination details lookup and plan route preserve starting location`() {
        val munnar = exploreRepository.getDestinationById("dest_munnar")
        assertNotNull(munnar)
        assertNull("Facilities should remain null when unverified", munnar!!.facilities)
        assertNull("Accessibility info should remain null when unverified", munnar.accessibilityInformation)

        val taj = exploreRepository.getDestinationById("dest_taj_mahal")
        assertNotNull(taj)

        val routeVm = RoutePlannerViewModel()
        routeVm.onStartingLocationChange("Kochi, Kerala")
        routeVm.planRouteToDestination(munnar)

        assertEquals("Kochi, Kerala", routeVm.uiState.value.startingLocation)
        assertEquals("Munnar, Kerala", routeVm.uiState.value.destinationLocation)

        routeVm.planRouteToDestination(taj!!)
        assertEquals("Kochi, Kerala", routeVm.uiState.value.startingLocation)
        assertEquals("Taj Mahal, Agra, Uttar Pradesh", routeVm.uiState.value.destinationLocation)

        routeVm.onSwapLocations()
        assertEquals("Taj Mahal, Agra, Uttar Pradesh", routeVm.uiState.value.startingLocation)
        assertEquals("Kochi, Kerala", routeVm.uiState.value.destinationLocation)
    }

    @Test
    fun `nearby repository does not return fabricated places without a verified provider`() {
        assertTrue(nearbyRepository.getAllNearbyPlaces().isEmpty())
        assertTrue(nearbyRepository.getManualCities().size >= 10)
    }

    @Test
    fun `travel context, travelling with, assistance, vehicle, and route preference options match spec`() {
        assertEquals(
            listOf("Daily Commute", "Tourism", "Pilgrimage", "Family Trip", "Work", "Urgent Travel", "Night Travel"),
            TravelPurpose.entries.map { it.label }
        )
        assertEquals(
            listOf("Solo", "Family", "Friends", "Seniors", "Children", "Group"),
            TravellingWithOption.entries.map { it.label }
        )
        assertEquals(
            listOf("Accessibility", "Mobility Support", "Senior Support", "Child Assistance", "Pregnancy Support", "Other Support"),
            AssistanceRequirement.entries.map { it.label }
        )
        assertEquals(
            listOf("Two-Wheeler", "Car", "Auto", "Taxi", "Bus", "SUV", "Heavy Vehicle", "Walking"),
            VehicleType.entries.map { it.label }
        )
        assertEquals(
            listOf("Avoid Tolls", "Avoid Highways", "Avoid Low-Clearance Roads", "Avoid Heavy Traffic", "Consider Community Reports", "Better Road Quality", "Accessibility Support"),
            RoutePreferenceOption.entries.map { it.label }
        )

        val walkingRelevant = RoutePreferenceOption.entries.filterNot { it.requiresMotorVehicle }
        assertEquals(
            listOf(RoutePreferenceOption.CONSIDER_COMMUNITY_REPORTS, RoutePreferenceOption.BETTER_ROAD_QUALITY, RoutePreferenceOption.ACCESSIBILITY_SUPPORT),
            walkingRelevant
        )
    }
}
