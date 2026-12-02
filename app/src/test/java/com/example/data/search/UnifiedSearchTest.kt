package com.example.data.search

import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodingResult
import com.example.data.model.NearbyFacilityCategory
import com.example.data.provider.OverpassNearbyProvider
import com.example.data.provider.PhotonGeocodingProvider
import com.example.data.repository.UnifiedSearchRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedSearchTest {

    @Test
    fun `parsePhotonGeoJson correctly parses GeoJSON coordinates and properties`() {
        val json = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "geometry": {
                    "type": "Point",
                    "coordinates": [79.4192, 13.6288]
                  },
                  "properties": {
                    "osm_id": 12345,
                    "osm_type": "N",
                    "name": "Tirupati",
                    "city": "Tirupati",
                    "state": "Andhra Pradesh",
                    "country": "India"
                  }
                }
              ]
            }
        """.trimIndent()

        val results = PhotonGeocodingProvider.parsePhotonGeoJson(json)
        assertEquals(1, results.size)

        val place = results.first()
        assertEquals("photon_n_12345", place.id)
        assertEquals("Tirupati", place.title)
        assertEquals("Andhra Pradesh, India", place.subtitle)
        assertEquals(13.6288, place.coordinates.latitude, 0.0001)
        assertEquals(79.4192, place.coordinates.longitude, 0.0001)
        assertEquals(DataSourceProvenance.ACTUAL_PROVIDER, place.provenance)
    }

    @Test
    fun `parseOverpassJson parses nodes and calculates distance from reference point`() {
        val json = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 98765,
                  "lat": 13.6300,
                  "lon": 79.4200,
                  "tags": {
                    "name": "Sri Padmavathi Hospital",
                    "amenity": "hospital",
                    "addr:city": "Tirupati",
                    "addr:state": "Andhra Pradesh"
                  }
                }
              ]
            }
        """.trimIndent()

        val refCenter = GeoPoint(13.6288, 79.4192)
        val results = OverpassNearbyProvider.parseOverpassJson(json, refCenter, NearbyFacilityCategory.HOSPITALS)
        assertEquals(1, results.size)

        val place = results.first()
        assertEquals("overpass_node_98765", place.id)
        assertEquals("Sri Padmavathi Hospital", place.title)
        assertTrue(place.subtitle.contains("km away"))
        assertTrue(place.subtitle.contains("Tirupati"))
        assertEquals(13.6300, place.coordinates.latitude, 0.0001)
        assertEquals(79.4200, place.coordinates.longitude, 0.0001)
    }

    @Test
    fun `buildOsmFilter maps all nearby facility categories correctly`() {
        assertEquals("\"amenity\"=\"hospital\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.HOSPITALS))
        assertEquals("\"amenity\"~\"restaurant|cafe|fast_food\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.RESTAURANTS_FOOD))
        assertEquals("\"tourism\"~\"hotel|guest_house|lodging\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.HOTELS))
        assertEquals("\"amenity\"=\"fuel\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.FUEL_STATIONS))
        assertEquals("\"amenity\"=\"parking\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.PARKING))
        assertEquals("\"amenity\"~\"atm|bank\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.ATMS))
        assertEquals("\"amenity\"=\"pharmacy\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.PHARMACIES))
        assertEquals("\"amenity\"=\"place_of_worship\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.TEMPLES))
        assertEquals("\"tourism\"=\"attraction\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.TOURIST_ATTRACTIONS))
        assertEquals("\"railway\"=\"station\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.RAILWAY_STATIONS))
        assertEquals("\"amenity\"~\"bus_station|bus_stop\"", OverpassNearbyProvider.buildOsmFilter(NearbyFacilityCategory.BUS_STATIONS))
    }

    @Test
    fun `searchUnified ranks exact name matches top and deduplicates results`() = runTest {
        val repo = UnifiedSearchRepository()
        val result = repo.searchUnified("Tirupati", locationBias = GeoPoint(13.6288, 79.4192))

        assertTrue(result is GeocodingResult.Success)
        val places = (result as GeocodingResult.Success).places
        assertTrue(places.isNotEmpty())

        val firstMatch = places.first()
        assertTrue(firstMatch.title.contains("Tirupati", ignoreCase = true))

        val uniqueIds = places.map { it.id }.toSet()
        assertEquals(places.size, uniqueIds.size)
    }
}
