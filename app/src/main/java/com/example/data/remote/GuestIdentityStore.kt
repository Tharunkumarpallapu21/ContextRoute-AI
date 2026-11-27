package com.example.data.remote

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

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

private object GuestCredentialCipher {
    private const val KEY_ALIAS = "contextroute_guest_identity_v1"
    private const val PREFIX = "enc:"
    private const val IV_LENGTH_BYTES = 12

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return PREFIX + Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    fun decryptOrLegacy(value: String): String? {
        if (!value.startsWith(PREFIX)) return value
        return runCatching {
            val bytes = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
            require(bytes.size > IV_LENGTH_BYTES)
            val iv = bytes.copyOfRange(0, IV_LENGTH_BYTES)
            val ciphertext = bytes.copyOfRange(IV_LENGTH_BYTES, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    fun isEncrypted(value: String?): Boolean = value?.startsWith(PREFIX) == true
}

class GuestIdentityStore(private val context: Context) {
    private val deviceIdKey = stringPreferencesKey("device_id")
    private val accessTokenKey = stringPreferencesKey("access_token")
    private val recoveryTokenKey = stringPreferencesKey("recovery_token")

    suspend fun readCredentials(): GuestIdentityCredentials? {
        val preferences = context.backendIdentityDataStore.data.first()
        val deviceId = preferences[deviceIdKey]
        val rawAccessToken = preferences[accessTokenKey]
        val rawRecoveryToken = preferences[recoveryTokenKey]
        if (deviceId.isNullOrBlank() || rawRecoveryToken.isNullOrBlank()) return null

        val recoveryToken = GuestCredentialCipher.decryptOrLegacy(rawRecoveryToken)
        if (recoveryToken.isNullOrBlank()) {
            // Keystore key loss/corruption: discard unusable credentials, never fall back to ciphertext.
            clearIdentity()
            return null
        }
        val accessToken = rawAccessToken?.let(GuestCredentialCipher::decryptOrLegacy)
        if (rawAccessToken != null && accessToken == null) {
            clearAccessToken()
        }

        val migrateAccess = accessToken?.takeIf { !GuestCredentialCipher.isEncrypted(rawAccessToken) }
        val migrateRecovery = recoveryToken.takeIf { !GuestCredentialCipher.isEncrypted(rawRecoveryToken) }
        if (migrateAccess != null || migrateRecovery != null) {
            context.backendIdentityDataStore.edit { mutable ->
                migrateAccess?.let { mutable[accessTokenKey] = GuestCredentialCipher.encrypt(it) }
                migrateRecovery?.let { mutable[recoveryTokenKey] = GuestCredentialCipher.encrypt(it) }
            }
        }

        return GuestIdentityCredentials(
            deviceId = deviceId,
            accessToken = accessToken?.takeIf { it.isNotBlank() },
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
            preferences[accessTokenKey] = GuestCredentialCipher.encrypt(identity.accessToken)
            preferences[recoveryTokenKey] = GuestCredentialCipher.encrypt(identity.recoveryToken)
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
