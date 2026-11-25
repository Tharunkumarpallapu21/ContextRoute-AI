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

class GuestIdentityStore(private val context: Context) {
    private val deviceIdKey = stringPreferencesKey("device_id")
    private val accessTokenKey = stringPreferencesKey("access_token")
    private val recoveryTokenKey = stringPreferencesKey("recovery_token")

    suspend fun read(): GuestIdentity? {
        val preferences = context.backendIdentityDataStore.data.first()
        val deviceId = preferences[deviceIdKey]
        val accessToken = preferences[accessTokenKey]
        val recoveryToken = preferences[recoveryTokenKey]
        return if (!deviceId.isNullOrBlank() && !accessToken.isNullOrBlank() && !recoveryToken.isNullOrBlank()) {
            GuestIdentity(deviceId, accessToken, recoveryToken)
        } else {
            null
        }
    }

    suspend fun save(identity: GuestIdentity) {
        context.backendIdentityDataStore.edit { preferences ->
            preferences[deviceIdKey] = identity.deviceId
            preferences[accessTokenKey] = identity.accessToken
            preferences[recoveryTokenKey] = identity.recoveryToken
        }
    }
}
