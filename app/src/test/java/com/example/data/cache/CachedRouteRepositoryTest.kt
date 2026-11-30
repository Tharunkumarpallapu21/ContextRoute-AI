package com.example.data.cache

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.RoutingProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeRoutingProvider(
    var resultToReturn: RoutingResult = RoutingResult.Unavailable("Offline", "No network")
) : RoutingProvider {
    var callCount = 0

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>,
        forceRefresh: Boolean
    ): RoutingResult {
        callCount++
        return resultToReturn
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CachedRouteRepositoryTest {

    private lateinit var db: CachedRouteDatabase
    private lateinit var dao: CachedRouteDao
    private lateinit var moshi: Moshi
    private var currentTime = 1_000_000_000L

    private val origin = GeoPoint(13.0827, 80.2707)
    private val destination = GeoPoint(13.6288, 79.4192)
    private val prefs = TravelPreferencesState()
    private val profileId = "profile_test"

    private val sampleRoute = RouteAlternative(
        routeId = "r1",
        routeLabel = "Route 1",
        geometry = listOf(origin, destination),
        distanceKm = 85.0,
        durationMinutes = 75,
        characteristics = listOf("Fastest"),
        highwayNames = listOf("NH44"),
        tollNote = null,
        roadConditionNote = null,
        suitabilityReasons = emptyList(),
        preferenceCaveats = emptyList(),
        nearbyHazards = emptyList(),
        steps = emptyList(),
        provenance = DataSourceProvenance.ACTUAL_PROVIDER
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CachedRouteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.cachedRouteDao()
        moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun createRepository(
        provider: RoutingProvider,
        config: CacheConfig = CacheConfig()
    ): CachedRouteRepository {
        return CachedRouteRepository(
            dao = dao,
            routingProvider = provider,
            moshi = moshi,
            clock = { currentTime },
            config = config
        )
    }

    private fun serializeRoutes(routes: List<RouteAlternative>): String {
        val adapter = moshi.adapter<List<RouteAlternative>>(
            Types.newParameterizedType(List::class.java, RouteAlternative::class.java)
        )
        return adapter.toJson(routes)
    }

    // 1. Fresh cache hit, offline — provider never called (callCount == 0)
    @Test
    fun `test 1 - fresh cache hit offline returns FreshCache and never calls provider`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        val json = serializeRoutes(listOf(sampleRoute))

        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = json,
                schemaVersion = 2,
                cachedAtMillis = currentTime - 1000L,
                expiresAtMillis = currentTime + 100_000L // Fresh
            )
        )

        val fakeProvider = FakeRoutingProvider(RoutingResult.Unavailable("Error", "Network down"))
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.FreshCache)
        assertEquals(0, fakeProvider.callCount)
        assertEquals("r1", (result as RouteResult.FreshCache).routes.single().routeId)
    }

    // 2. Expired cache, online — provider returns Success, DB updated
    @Test
    fun `test 2 - expired cache online fetches network and updates cache`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        val oldJson = serializeRoutes(listOf(sampleRoute))

        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = oldJson,
                schemaVersion = 2,
                cachedAtMillis = currentTime - 200_000L,
                expiresAtMillis = currentTime - 100_000L // Expired
            )
        )

        val fakeProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving")
        )
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.LiveNetwork)
        assertEquals(1, fakeProvider.callCount)

        val updatedEntity = dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId)
        assertNotNull(updatedEntity)
        assertEquals(currentTime, updatedEntity?.cachedAtMillis)
    }

    // 3. Expired cache, offline — within maxStale returns StaleCache
    @Test
    fun `test 3 - expired cache offline within maxStale returns StaleCache`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        val json = serializeRoutes(listOf(sampleRoute))

        val cachedAt = currentTime - 2 * 24 * 60 * 60 * 1000L // 2 days ago
        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = json,
                schemaVersion = 2,
                cachedAtMillis = cachedAt,
                expiresAtMillis = currentTime - 1000L // Expired
            )
        )

        val fakeProvider = FakeRoutingProvider(RoutingResult.Unavailable("Error", "Offline"))
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.StaleCache)
        val stale = result as RouteResult.StaleCache
        assertEquals(cachedAt, stale.cachedAtMillis)
        assertEquals("r1", stale.routes.single().routeId)
    }

    // 4. Expired cache, offline, beyond maxStale — returns Error and deletes stale row
    @Test
    fun `test 4 - expired cache offline beyond maxStale returns Error and deletes row`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        val json = serializeRoutes(listOf(sampleRoute))

        val cachedAt = currentTime - 8 * 24 * 60 * 60 * 1000L // 8 days ago (> 7 days maxStale)
        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = json,
                schemaVersion = 2,
                cachedAtMillis = cachedAt,
                expiresAtMillis = cachedAt + 24 * 60 * 60 * 1000L
            )
        )

        val fakeProvider = FakeRoutingProvider(RoutingResult.Unavailable("Error", "Offline"))
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.Error)
        assertNull(dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId))
    }

    // 5. Cache miss, online — inserts new row
    @Test
    fun `test 5 - cache miss online returns LiveNetwork and inserts row`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        val fakeProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving")
        )
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.LiveNetwork)
        assertEquals(1, dao.count())
        assertNotNull(dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId))
    }

    // 6. Cache miss, offline — returns Error
    @Test
    fun `test 6 - cache miss offline returns Error`() = runTest {
        val fakeProvider = FakeRoutingProvider(RoutingResult.Unavailable("Error", "Offline"))
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.Error)
        assertEquals(0, dao.count())
    }

    @Test
    fun `provider switch updates cached repository and preserves unavailable provider detail`() = runTest {
        val originalProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving")
        )
        val unavailableValhalla = FakeRoutingProvider(
            RoutingResult.Unavailable(
                "Valhalla provider not configured",
                "No approved Valhalla endpoint is configured."
            )
        )
        val repo = createRepository(originalProvider)

        repo.updateRoutingProvider(unavailableValhalla)
        val result = repo.getRoute(
            origin,
            destination,
            prefs,
            profileId,
            costingMode = "valhalla"
        )

        assertEquals(0, originalProvider.callCount)
        assertEquals(1, unavailableValhalla.callCount)
        assertTrue(result is RouteResult.Error)
        assertEquals("Valhalla provider not configured", (result as RouteResult.Error).title)
        assertEquals("No approved Valhalla endpoint is configured.", (result as RouteResult.Error).reason)
    }

    // 7. Schema version mismatch — deletes old row and inserts new schemaVersion = 2 row
    @Test
    fun `test 7 - schema version mismatch treats as miss and replaces with new version`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))

        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = "old_schema_json",
                schemaVersion = 0, // Mismatched
                cachedAtMillis = currentTime - 1000L,
                expiresAtMillis = currentTime + 100_000L
            )
        )

        val fakeProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving")
        )
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.LiveNetwork)
        val newEntity = dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId)
        assertNotNull(newEntity)
        assertEquals(2, newEntity?.schemaVersion)
    }

    // 7b. Schema version mismatch must delete ONLY the mismatched row, not the whole cache
    @Test
    fun `test 7b - schema version mismatch deletes only the mismatched row`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))

        // Pre-populate 5 rows with different origins — none of them should be touched
        val otherOrigins = (100L..104L).toList()
        for (i in otherOrigins) {
            dao.upsert(
                CachedRouteEntity(
                    originLatKey = i,
                    originLonKey = 500L,
                    destLatKey = 999L,
                    destLonKey = 888L,
                    costingMode = "valhalla",
                    profileId = profileId,
                    routeJson = serializeRoutes(listOf(sampleRoute)),
                    schemaVersion = 2,
                    cachedAtMillis = currentTime,
                    expiresAtMillis = currentTime + 100_000L
                )
            )
        }
        assertEquals(5, dao.count())

        // Insert ONE mismatched row for the route we are about to plan
        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = "old_schema_json",
                schemaVersion = 0,
                cachedAtMillis = currentTime,
                expiresAtMillis = currentTime + 100_000L
            )
        )
        assertEquals(6, dao.count())

        val fakeProvider = FakeRoutingProvider(RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving"))
        val repo = createRepository(fakeProvider)
        repo.getRoute(origin, destination, prefs, profileId)

        // Correct: 5 untouched + 1 new = 6
        for (i in otherOrigins) {
            assertNotNull("Row with originLatKey=$i should NOT have been evicted", dao.find(i, 500L, 999L, 888L, "valhalla", profileId))
        }
        assertEquals(6, dao.count())
    }

    // 7c. Deserialization failure on fresh-cache read must delete ONLY the corrupt row
    @Test
    fun `test 7c - deserialization failure on fresh cache deletes only the corrupt row`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))

        // Pre-populate 5 valid distinct rows
        val otherOrigins = (200L..204L).toList()
        for (i in otherOrigins) {
            dao.upsert(
                CachedRouteEntity(
                    originLatKey = i,
                    originLonKey = 500L,
                    destLatKey = 999L,
                    destLonKey = 888L,
                    costingMode = "valhalla",
                    profileId = profileId,
                    routeJson = serializeRoutes(listOf(sampleRoute)),
                    schemaVersion = 2,
                    cachedAtMillis = currentTime,
                    expiresAtMillis = currentTime + 100_000L
                )
            )
        }
        assertEquals(5, dao.count())

        // Insert ONE corrupt row
        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = "{corrupt_invalid_json}",
                schemaVersion = 2,
                cachedAtMillis = currentTime,
                expiresAtMillis = currentTime + 100_000L
            )
        )
        assertEquals(6, dao.count())

        val fakeProvider = FakeRoutingProvider(RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving"))
        val repo = createRepository(fakeProvider)
        val result = repo.getRoute(origin, destination, prefs, profileId)

        // Assert returned variant explicitly
        assertTrue(result is RouteResult.LiveNetwork)
        assertEquals("r1", (result as RouteResult.LiveNetwork).routes.single().routeId)

        // Verify 5 other rows survived + 1 replaced row = 6 total
        for (i in otherOrigins) {
            assertNotNull("Row with originLatKey=$i should NOT have been evicted", dao.find(i, 500L, 999L, 888L, "valhalla", profileId))
        }
        assertEquals(6, dao.count())
    }

    // 7d. Stale-beyond-maxStale eviction deletes ONLY the stale row
    @Test
    fun `test 7d - stale beyond maxStale deletes only the stale row`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))

        // Pre-populate 5 fresh valid rows
        val otherOrigins = (300L..304L).toList()
        for (i in otherOrigins) {
            dao.upsert(
                CachedRouteEntity(
                    originLatKey = i,
                    originLonKey = 500L,
                    destLatKey = 999L,
                    destLonKey = 888L,
                    costingMode = "valhalla",
                    profileId = profileId,
                    routeJson = serializeRoutes(listOf(sampleRoute)),
                    schemaVersion = 2,
                    cachedAtMillis = currentTime,
                    expiresAtMillis = currentTime + 100_000L
                )
            )
        }
        assertEquals(5, dao.count())

        // Insert ONE stale row (> 7 days old)
        val staleTime = currentTime - 8 * 24 * 60 * 60 * 1000L
        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = serializeRoutes(listOf(sampleRoute)),
                schemaVersion = 2,
                cachedAtMillis = staleTime,
                expiresAtMillis = staleTime + 24 * 60 * 60 * 1000L
            )
        )
        assertEquals(6, dao.count())

        val fakeProvider = FakeRoutingProvider(RoutingResult.Unavailable("Error", "Offline"))
        val repo = createRepository(fakeProvider)
        val result = repo.getRoute(origin, destination, prefs, profileId)

        // Assert returned variant explicitly
        assertTrue(result is RouteResult.Error)
        assertEquals("Error", (result as RouteResult.Error).title)
        assertEquals("Offline", (result as RouteResult.Error).reason)

        // Verify 5 fresh rows survived and stale row was deleted (5 total remaining)
        for (i in otherOrigins) {
            assertNotNull("Row with originLatKey=$i should NOT have been evicted", dao.find(i, 500L, 999L, 888L, "valhalla", profileId))
        }
        assertEquals(5, dao.count())
    }

    // Bug 4 Test — 4-Coordinate Cache Key prevents latitude collisions across distinct longitudes
    @Test
    fun `bug 4 - routes with matching latitudes but different longitudes do not collide in cache`() = runTest {
        val originA = GeoPoint(13.0827, 80.2707)
        val destA = GeoPoint(13.6288, 79.4192)

        val originB = GeoPoint(13.0827, 75.0000) // Same lat as originA, different lon!
        val destB = GeoPoint(13.6288, 72.0000)   // Same lat as destA, different lon!

        val fakeProvider = FakeRoutingProvider(RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving"))
        val repo = createRepository(fakeProvider)

        // Cache Route A
        repo.getRoute(originA, destA, prefs, profileId)
        assertEquals(1, dao.count())

        // Cache Route B
        repo.getRoute(originB, destB, prefs, profileId)
        assertEquals(2, dao.count())

        // Verify both routes exist distinctly in the DAO
        val normA_O = CacheKeyNormalizer.normalize(originA)
        val normA_D = CacheKeyNormalizer.normalize(destA)
        val normB_O = CacheKeyNormalizer.normalize(originB)
        val normB_D = CacheKeyNormalizer.normalize(destB)

        assertNotNull(dao.find(normA_O.first, normA_O.second, normA_D.first, normA_D.second, "valhalla", profileId))
        assertNotNull(dao.find(normB_O.first, normB_O.second, normB_D.first, normB_D.second, "valhalla", profileId))
    }

    // 8. forceRefresh = true bypasses fresh cache and updates room row in place
    @Test
    fun `test 8 - forceRefresh true bypasses fresh cache and calls provider`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        val json = serializeRoutes(listOf(sampleRoute))

        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = json,
                schemaVersion = 2,
                cachedAtMillis = currentTime,
                expiresAtMillis = currentTime + 100_000L
            )
        )
        assertEquals(1, dao.count())

        val updatedRoute = sampleRoute.copy(routeLabel = "Updated Route via forceRefresh")
        val fakeProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(updatedRoute), "Valhalla", "driving")
        )
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId, forceRefresh = true)

        assertTrue(result is RouteResult.LiveNetwork)
        assertEquals(1, fakeProvider.callCount)
        assertEquals(1, dao.count()) // Overwritten in-place without duplicate rows

        val updatedEntity = dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId)
        assertNotNull(updatedEntity)
        assertEquals(currentTime, updatedEntity?.cachedAtMillis)
        assertTrue(updatedEntity?.routeJson?.contains("Updated Route via forceRefresh") == true)
    }

    @Test
    fun `force refresh failure returns an error and expires the previous local route`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))
        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = serializeRoutes(listOf(sampleRoute)),
                schemaVersion = 2,
                cachedAtMillis = currentTime - 1_000L,
                expiresAtMillis = currentTime + 100_000L
            )
        )

        val fakeProvider = FakeRoutingProvider(RoutingResult.Unavailable("Valhalla unavailable", "Provider is offline"))
        val result = createRepository(fakeProvider).getRoute(
            origin, destination, prefs, profileId, forceRefresh = true, costingMode = "valhalla"
        )

        assertTrue(result is RouteResult.Error)
        assertEquals(1, fakeProvider.callCount)
        val retained = dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId)
        assertNotNull(retained)
        assertEquals(currentTime, retained?.expiresAtMillis)
    }

    // 9. Cache cap — 200 row limit enforced
    @Test
    fun `test 9 - cache cap evicts oldest row when capacity exceeded`() = runTest {
        val config = CacheConfig(maxCachedRoutes = 200)
        val fakeProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving")
        )
        val repo = createRepository(fakeProvider, config)

        // Pre-fill 200 rows with distinct origin keys
        for (i in 1..200) {
            val timeOffset = i * 1000L
            dao.upsert(
                CachedRouteEntity(
                    originLatKey = i.toLong(),
                    originLonKey = 50L,
                    destLatKey = 100L,
                    destLonKey = 150L,
                    costingMode = "valhalla",
                    profileId = profileId,
                    routeJson = "json_$i",
                    schemaVersion = 2,
                    cachedAtMillis = timeOffset,
                    expiresAtMillis = timeOffset + 100_000L
                )
            )
        }
        assertEquals(200, dao.count())

        // Insert 201st route
        val newOrigin = GeoPoint(20.0, 80.0)
        val (normNewO, normNewD) = Pair(CacheKeyNormalizer.normalize(newOrigin), CacheKeyNormalizer.normalize(destination))

        repo.getRoute(newOrigin, destination, prefs, profileId)

        assertEquals(200, dao.count())
        // Oldest row (originLatKey = 1L) should be evicted
        assertNull(dao.find(1L, 50L, 100L, 150L, "valhalla", profileId))
        // New row (201st) is present
        assertNotNull(dao.find(normNewO.first, normNewO.second, normNewD.first, normNewD.second, "valhalla", profileId))
    }

    // 10. Deserialization failure treats as cache miss
    @Test
    fun `test 10 - deserialization failure on valid row treats as miss and replaces with fresh data`() = runTest {
        val (normO, normD) = Pair(CacheKeyNormalizer.normalize(origin), CacheKeyNormalizer.normalize(destination))

        dao.upsert(
            CachedRouteEntity(
                originLatKey = normO.first,
                originLonKey = normO.second,
                destLatKey = normD.first,
                destLonKey = normD.second,
                costingMode = "valhalla",
                profileId = profileId,
                routeJson = "{not_a_valid_json_string}",
                schemaVersion = 2,
                cachedAtMillis = currentTime,
                expiresAtMillis = currentTime + 100_000L
            )
        )

        val fakeProvider = FakeRoutingProvider(
            RoutingResult.Success(listOf(sampleRoute), "Valhalla", "driving")
        )
        val repo = createRepository(fakeProvider)

        val result = repo.getRoute(origin, destination, prefs, profileId)

        assertTrue(result is RouteResult.LiveNetwork)
        val updatedEntity = dao.find(normO.first, normO.second, normD.first, normD.second, "valhalla", profileId)
        assertNotNull(updatedEntity)
        assertTrue(updatedEntity?.routeJson?.contains("r1") == true)
    }
}
