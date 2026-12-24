package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.exploreDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contextroute_explore_prefs"
)

class SavedPlacesStore(private val context: Context) {

    private val savedIdsKey = stringSetPreferencesKey("saved_destination_ids")

    val savedDestinationIds: Flow<Set<String>> = context.exploreDataStore.data.map { prefs ->
        prefs[savedIdsKey] ?: emptySet()
    }

    suspend fun toggleSaved(destinationId: String): Boolean {
        var nowSaved = false
        context.exploreDataStore.edit { prefs ->
            val current = prefs[savedIdsKey] ?: emptySet()
            if (current.contains(destinationId)) {
                prefs[savedIdsKey] = current - destinationId
                nowSaved = false
            } else {
                prefs[savedIdsKey] = current + destinationId
                nowSaved = true
            }
        }
        return nowSaved
    }

    suspend fun setSaved(destinationId: String, saved: Boolean) {
        context.exploreDataStore.edit { prefs ->
            val current = prefs[savedIdsKey] ?: emptySet()
            prefs[savedIdsKey] = if (saved) current + destinationId else current - destinationId
        }
    }

    suspend fun clearAll() {
        context.exploreDataStore.edit { prefs ->
            prefs.remove(savedIdsKey)
        }
    }
}
