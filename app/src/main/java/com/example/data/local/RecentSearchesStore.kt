package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.RecentSearchEntry
import com.example.data.model.SearchEntryKind
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.recentSearchesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contextroute_recent_searches"
)

internal object RecentSearchJsonCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val listType = Types.newParameterizedType(List::class.java, RecentSearchEntry::class.java)
    private val adapter = moshi.adapter<List<RecentSearchEntry>>(listType)

    fun encode(entries: List<RecentSearchEntry>): String = adapter.toJson(entries)

    fun decode(raw: String?): List<RecentSearchEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { adapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }
}

class RecentSearchesStore(private val context: Context) {

    private val entriesKey = stringPreferencesKey("recent_searches_json")

    val entriesFlow: Flow<List<RecentSearchEntry>> = context.recentSearchesDataStore.data.map { prefs ->
        RecentSearchJsonCodec.decode(prefs[entriesKey])
            .sortedByDescending { it.timestampMillis }
    }

    suspend fun recordEntry(
        kind: SearchEntryKind,
        primaryLabel: String,
        secondaryLabel: String,
        latitude: Double?,
        longitude: Double?,
        startLabel: String? = null,
        startLat: Double? = null,
        startLon: Double? = null,
        destinationId: String? = null
    ) {
        val cleanPrimary = primaryLabel.trim()
        if (cleanPrimary.isEmpty()) return

        val newEntry = RecentSearchEntry(
            entryId = "rs_${UUID.randomUUID()}",
            kind = kind,
            primaryLabel = cleanPrimary,
            secondaryLabel = secondaryLabel.trim(),
            latitude = latitude,
            longitude = longitude,
            startLabel = startLabel?.trim()?.takeIf { it.isNotEmpty() },
            startLat = startLat,
            startLon = startLon,
            destinationId = destinationId,
            timestampMillis = System.currentTimeMillis()
        )

        context.recentSearchesDataStore.edit { prefs ->
            val current = RecentSearchJsonCodec.decode(prefs[entriesKey])
            val deduplicated = current.filterNot {
                it.kind == kind &&
                    it.primaryLabel.equals(cleanPrimary, ignoreCase = true) &&
                    (it.startLabel ?: "").equals(newEntry.startLabel ?: "", ignoreCase = true)
            }
            val updated = (listOf(newEntry) + deduplicated).take(40)
            prefs[entriesKey] = RecentSearchJsonCodec.encode(updated)
        }
    }

    suspend fun removeEntry(entryId: String) {
        context.recentSearchesDataStore.edit { prefs ->
            val current = RecentSearchJsonCodec.decode(prefs[entriesKey])
            val updated = current.filterNot { it.entryId == entryId }
            prefs[entriesKey] = RecentSearchJsonCodec.encode(updated)
        }
    }

    suspend fun clearAll() {
        context.recentSearchesDataStore.edit { prefs ->
            prefs.remove(entriesKey)
        }
    }
}
