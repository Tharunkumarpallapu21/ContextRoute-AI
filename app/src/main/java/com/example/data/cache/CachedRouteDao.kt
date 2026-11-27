package com.example.data.cache

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CachedRouteDao {
    @Query("SELECT * FROM cached_routes WHERE originLatKey = :oLat AND originLonKey = :oLon AND destLatKey = :dLat AND destLonKey = :dLon AND costingMode = :c AND profileId = :p LIMIT 1")
    suspend fun find(oLat: Long, oLon: Long, dLat: Long, dLon: Long, c: String, p: String): CachedRouteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedRouteEntity)

    @Query("DELETE FROM cached_routes WHERE originLatKey = :oLat AND originLonKey = :oLon AND destLatKey = :dLat AND destLonKey = :dLon AND costingMode = :c AND profileId = :p")
    suspend fun deleteOne(oLat: Long, oLon: Long, dLat: Long, dLon: Long, c: String, p: String): Int

    /**
     * WARNING: This method performs a BULK eviction across all entries older than [cutoffMillis].
     * For single-row targeted eviction (e.g. stale row or schema mismatch), use [deleteOne].
     */
    @Query("DELETE FROM cached_routes WHERE expiresAtMillis < :cutoffMillis")
    suspend fun evictOlderThan(cutoffMillis: Long): Int

    @Query("SELECT COUNT(*) FROM cached_routes")
    suspend fun count(): Int

    @Query("DELETE FROM cached_routes WHERE rowid IN (SELECT rowid FROM cached_routes ORDER BY cachedAtMillis ASC LIMIT :n)")
    suspend fun evictOldest(n: Int): Int
}
