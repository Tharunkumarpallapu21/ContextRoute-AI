package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.guestAuthDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contextroute_guest_auth"
)

data class GuestCredentials(
    val installationId: String,
    val guestToken: String?,
    val recoverySecret: String?
)

@Deprecated("Superseded by GuestIdentityStore and BackendApiClient; do not use the legacy X-Guest-Token flow.")
class DeviceTokenStore(private val context: Context) {

    private val installationIdKey = stringPreferencesKey("guest_installation_id")
    private val guestTokenKey = stringPreferencesKey("guest_token")
    private val recoverySecretKey = stringPreferencesKey("guest_recovery_secret")

    suspend fun getOrCreateInstallationId(): String {
        val current = context.guestAuthDataStore.data.map { prefs ->
            prefs[installationIdKey]
        }.first()

        if (!current.isNullOrBlank()) {
            return current
        }

        val generated = UUID.randomUUID().toString()
        context.guestAuthDataStore.edit { prefs ->
            prefs[installationIdKey] = generated
        }
        return generated
    }

    suspend fun getCredentials(): GuestCredentials {
        val instId = getOrCreateInstallationId()
        return context.guestAuthDataStore.data.map { prefs ->
            GuestCredentials(
                installationId = instId,
                guestToken = prefs[guestTokenKey]?.takeIf { it.isNotBlank() },
                recoverySecret = prefs[recoverySecretKey]?.takeIf { it.isNotBlank() }
            )
        }.first()
    }

    suspend fun saveSession(guestToken: String, recoverySecret: String) {
        context.guestAuthDataStore.edit { prefs ->
            prefs[guestTokenKey] = guestToken.trim()
            prefs[recoverySecretKey] = recoverySecret.trim()
        }
    }

    suspend fun updateToken(newGuestToken: String) {
        context.guestAuthDataStore.edit { prefs ->
            prefs[guestTokenKey] = newGuestToken.trim()
        }
    }

    suspend fun clearTokenOnly() {
        context.guestAuthDataStore.edit { prefs ->
            prefs.remove(guestTokenKey)
        }
    }
}
