package com.example.data.cache

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CachedRouteDaoTest {

    private lateinit var db: CachedRouteDatabase
    private lateinit var dao: CachedRouteDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CachedRouteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.cachedRouteDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `insert, find, and verify fields round-trip`() = runTest {
        val entity = CachedRouteEntity(
            originLatKey = 1308270L,
            originLonKey = 8027070L,
            destLatKey = 1362880L,
            destLonKey = 7941920L,
            costingMode = "auto",
            profileId = "profile_1",
            routeJson = "[{\"routeId\":\"r1\"}]",
            schemaVersion = 1,
            cachedAtMillis = 1000L,
            expiresAtMillis = 5000L
        )

        dao.upsert(entity)

        val found = dao.find(1308270L, 8027070L, 1362880L, 7941920L, "auto", "profile_1")
        assertNotNull(found)
        assertEquals(entity.originLatKey, found?.originLatKey)
        assertEquals(entity.originLonKey, found?.originLonKey)
        assertEquals(entity.destLatKey, found?.destLatKey)
        assertEquals(entity.destLonKey, found?.destLonKey)
        assertEquals(entity.costingMode, found?.costingMode)
        assertEquals(entity.profileId, found?.profileId)
        assertEquals(entity.routeJson, found?.routeJson)
        assertEquals(entity.schemaVersion, found?.schemaVersion)
        assertEquals(entity.cachedAtMillis, found?.cachedAtMillis)
        assertEquals(entity.expiresAtMillis, found?.expiresAtMillis)
    }

    @Test
    fun `upsert with same primary key replaces old row and count stays 1`() = runTest {
        val entity1 = CachedRouteEntity(
            originLatKey = 100L,
            originLonKey = 150L,
            destLatKey = 200L,
            destLonKey = 250L,
            costingMode = "auto",
            profileId = "p1",
            routeJson = "old_json",
            cachedAtMillis = 1000L,
            expiresAtMillis = 2000L
        )
        val entity2 = CachedRouteEntity(
            originLatKey = 100L,
            originLonKey = 150L,
            destLatKey = 200L,
            destLonKey = 250L,
            costingMode = "auto",
            profileId = "p1",
            routeJson = "new_json",
            cachedAtMillis = 3000L,
            expiresAtMillis = 4000L
        )

        dao.upsert(entity1)
        assertEquals(1, dao.count())

        dao.upsert(entity2)
        assertEquals(1, dao.count())

        val found = dao.find(100L, 150L, 200L, 250L, "auto", "p1")
        assertEquals("new_json", found?.routeJson)
        assertEquals(3000L, found?.cachedAtMillis)
    }

    @Test
    fun `evictOldest on 5 rows removes specified number of oldest rows`() = runTest {
        for (i in 1..5) {
            dao.upsert(
                CachedRouteEntity(
                    originLatKey = i.toLong(),
                    originLonKey = 50L,
                    destLatKey = 100L,
                    destLonKey = 150L,
                    costingMode = "auto",
                    profileId = "p1",
                    routeJson = "json_$i",
                    cachedAtMillis = i * 1000L,
                    expiresAtMillis = i * 2000L
                )
            )
        }

        assertEquals(5, dao.count())

        val evictedCount = dao.evictOldest(2)
        assertEquals(2, evictedCount)
        assertEquals(3, dao.count())

        // Confirm oldest rows (1 and 2) were evicted
        assertNull(dao.find(1L, 50L, 100L, 150L, "auto", "p1"))
        assertNull(dao.find(2L, 50L, 100L, 150L, "auto", "p1"))
        assertNotNull(dao.find(3L, 50L, 100L, 150L, "auto", "p1"))
    }

    @Test
    fun `evictOlderThan removes only expired rows`() = runTest {
        val now = 5000L
        dao.upsert(
            CachedRouteEntity(
                originLatKey = 1L,
                originLonKey = 1L,
                destLatKey = 1L,
                destLonKey = 1L,
                costingMode = "auto",
                profileId = "p1",
                routeJson = "json1",
                cachedAtMillis = 1000L,
                expiresAtMillis = 3000L // Expired
            )
        )
        dao.upsert(
            CachedRouteEntity(
                originLatKey = 2L,
                originLonKey = 2L,
                destLatKey = 2L,
                destLonKey = 2L,
                costingMode = "auto",
                profileId = "p1",
                routeJson = "json2",
                cachedAtMillis = 1000L,
                expiresAtMillis = 8000L // Fresh
            )
        )

        assertEquals(2, dao.count())

        val removed = dao.evictOlderThan(now)
        assertEquals(1, removed)
        assertEquals(1, dao.count())

        assertNull(dao.find(1L, 1L, 1L, 1L, "auto", "p1"))
        assertNotNull(dao.find(2L, 2L, 2L, 2L, "auto", "p1"))
    }
}
