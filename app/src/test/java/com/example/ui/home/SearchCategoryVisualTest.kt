package com.example.ui.home

import com.example.ui.assets.PremiumAsset

import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SearchCategoryVisualTest {

    private val dummyPoint = GeoPoint(13.0827, 80.2707)

    @Test
    fun `categoryVisualFor maps temple keywords to Temple category`() {
        val place = GeocodedPlace("1", "Tirumala Venkateswara Temple", "Tirupati, Andhra Pradesh", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("Temple", visual.categoryName)
        assertEquals("Temple / Pilgrimage", visual.contentDescription)
    }

    @Test
    fun `categoryVisualFor maps parking keywords to Parking category`() {
        val place = GeocodedPlace("2", "Multi-level Car Parking", "Chennai Central", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("Parking", visual.categoryName)
        assertEquals("Parking", visual.contentDescription)
    }

    @Test
    fun `categoryVisualFor maps food keywords to Food category`() {
        val place = GeocodedPlace("3", "Saravana Bhavan Restaurant", "TNagar, Chennai", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("Food", visual.categoryName)
        assertEquals("Food / Dining", visual.contentDescription)
    }

    @Test
    fun `categoryVisualFor maps medical keywords to Medical category`() {
        val place = GeocodedPlace("4", "Apollo General Hospital", "Greams Road, Chennai", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("Medical", visual.categoryName)
        assertEquals("Hospital / Medical", visual.contentDescription)
    }

    @Test
    fun `categoryVisualFor maps hotel keywords to Hotel category`() {
        val place = GeocodedPlace("5", "Taj Coromandel Hotel", "Nungambakkam, Chennai", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("Hotel", visual.categoryName)
        assertEquals("Hotel / Lodging", visual.contentDescription)
    }

    @Test
    fun `categoryVisualFor maps city keywords to City category`() {
        val place = GeocodedPlace("6", "Bengaluru City", "Karnataka", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("City", visual.categoryName)
        assertEquals("City / Locality", visual.contentDescription)
    }

    @Test
    fun `categoryVisualFor maps unmapped query to generic Place category`() {
        val place = GeocodedPlace("7", "XYZ Random Spot", "Unknown", dummyPoint, DataSourceProvenance.ACTUAL_PROVIDER)
        val visual = categoryVisualFor(place)
        assertEquals("Place", visual.categoryName)
        assertEquals("Location", visual.contentDescription)
        assertEquals(PremiumAsset.LOCATION_SELECT, visual.premiumAsset)
    }

    @Test
    fun `categoryVisualFor maps linked destination ID to Destination category and image`() {
        val place = GeocodedPlace("8", "Taj Mahal", "Agra, Uttar Pradesh", dummyPoint, DataSourceProvenance.LOCAL_DEMO, linkedDestinationId = "dest_taj_mahal")
        val visual = categoryVisualFor(place)
        assertEquals("Heritage", visual.categoryName)
        assertNotNull(visual.imageRes)
    }
}
