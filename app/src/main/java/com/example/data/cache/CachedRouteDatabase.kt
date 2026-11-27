package com.example.data.cache

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CachedRouteEntity::class], version = 2, exportSchema = true)
abstract class CachedRouteDatabase : RoomDatabase() {

    abstract fun cachedRouteDao(): CachedRouteDao

    companion object {
        @Volatile
        private var INSTANCE: CachedRouteDatabase? = null

        fun getInstance(context: Context): CachedRouteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CachedRouteDatabase::class.java,
                    "cached_route_db"
                )
                    // Fallback strategy: destructive migration is acceptable for a route cache
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
