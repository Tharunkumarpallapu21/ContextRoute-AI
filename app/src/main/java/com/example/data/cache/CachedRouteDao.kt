package com.example.data.cache

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CachedRouteDao {
    @Query("SELECT * FROM cached_routes WHERE originKey = :o AND destinationKey = :d AND costingMode = :c AND profileId = :p LIMIT 1")
    suspend fun find(o: Long, d: Long, c: String, p: String): CachedRouteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedRouteEntity)

    @Query("DELETE FROM cached_routes WHERE expiresAtMillis < :cutoffMillis")
    suspend fun evictOlderThan(cutoffMillis: Long): Int

    @Query("SELECT COUNT(*) FROM cached_routes")
    suspend fun count(): Int

    @Query("DELETE FROM cached_routes WHERE originKey = :o AND destinationKey = :d AND costingMode = :c AND profileId = :p")
    suspend fun deleteOne(o: Long, d: Long, c: String, p: String): Int

    @Query("DELETE FROM cached_routes WHERE rowid IN (SELECT rowid FROM cached_routes ORDER BY cachedAtMillis ASC LIMIT :n)")
    suspend fun evictOldest(n: Int): Int
}
