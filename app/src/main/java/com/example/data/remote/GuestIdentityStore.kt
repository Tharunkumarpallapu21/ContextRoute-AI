package com.example.data.remote

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.backendIdentityDataStore by preferencesDataStore("context_route_backend_identity")

data class GuestIdentity(
    val deviceId: String,
    val accessToken: String,
    val recoveryToken: String
)

data class GuestIdentityCredentials(
    val deviceId: String,
    val accessToken: String?,
    val recoveryToken: String
)

class GuestIdentityStore(private val context: Context) {
    private val deviceIdKey = stringPreferencesKey("device_id")
    private val accessTokenKey = stringPreferencesKey("access_token")
    private val recoveryTokenKey = stringPreferencesKey("recovery_token")

    suspend fun readCredentials(): GuestIdentityCredentials? {
        val preferences = context.backendIdentityDataStore.data.first()
        val deviceId = preferences[deviceIdKey]
        val recoveryToken = preferences[recoveryTokenKey]
        if (deviceId.isNullOrBlank() || recoveryToken.isNullOrBlank()) return null
        return GuestIdentityCredentials(
            deviceId = deviceId,
            accessToken = preferences[accessTokenKey]?.takeIf { it.isNotBlank() },
            recoveryToken = recoveryToken
        )
    }

    suspend fun read(): GuestIdentity? {
        val credentials = readCredentials() ?: return null
        val accessToken = credentials.accessToken ?: return null
        return GuestIdentity(credentials.deviceId, accessToken, credentials.recoveryToken)
    }

    suspend fun save(identity: GuestIdentity) {
        context.backendIdentityDataStore.edit { preferences ->
            preferences[deviceIdKey] = identity.deviceId
            preferences[accessTokenKey] = identity.accessToken
            preferences[recoveryTokenKey] = identity.recoveryToken
        }
    }

    suspend fun clearAccessToken() {
        context.backendIdentityDataStore.edit { preferences ->
            preferences.remove(accessTokenKey)
        }
    }

    suspend fun clearIdentity() {
        context.backendIdentityDataStore.edit { preferences ->
            preferences.remove(deviceIdKey)
            preferences.remove(accessTokenKey)
            preferences.remove(recoveryTokenKey)
        }
    }
}
