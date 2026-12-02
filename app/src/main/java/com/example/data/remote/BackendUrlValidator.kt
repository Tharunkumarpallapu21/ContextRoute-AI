package com.example.data.remote

import com.example.BuildConfig

object BackendUrlValidator {
    /**
     * Validates and returns the backend base URL.
     * Enforces non-blank URL, valid protocol, and HTTPS in release builds.
     */
    fun validateBaseUrl(
        rawUrl: String = BuildConfig.CONTEXTROUTE_BACKEND_BASE_URL,
        isDebug: Boolean = BuildConfig.DEBUG
    ): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return Result.failure(
                IllegalStateException("Backend URL is not configured. Set CONTEXTROUTE_BACKEND_BASE_URL in your environment or BuildConfig.")
            )
        }
        val isHttp = trimmed.startsWith("http://", ignoreCase = true)
        val isHttps = trimmed.startsWith("https://", ignoreCase = true)
        if (!isHttp && !isHttps) {
            return Result.failure(
                IllegalArgumentException("Invalid backend URL protocol: '$trimmed'. URL must start with http:// or https://.")
            )
        }
        if (!isDebug && isHttp) {
            return Result.failure(
                IllegalStateException("Release builds require an HTTPS backend URL (attempted URL: '$trimmed'). Cleartext HTTP is prohibited in release mode.")
            )
        }
        return Result.success(trimmed)
    }

    /**
     * Validates and returns the Valhalla base URL.
     * Enforces non-blank URL, valid protocol, and HTTPS in release builds.
     */
    fun validateValhallaUrl(
        rawUrl: String = BuildConfig.VALHALLA_BASE_URL,
        isDebug: Boolean = BuildConfig.DEBUG
    ): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return Result.failure(
                IllegalStateException("Valhalla URL is not configured. Set VALHALLA_BASE_URL in your environment or BuildConfig.")
            )
        }
        val isHttp = trimmed.startsWith("http://", ignoreCase = true)
        val isHttps = trimmed.startsWith("https://", ignoreCase = true)
        if (!isHttp && !isHttps) {
            return Result.failure(
                IllegalArgumentException("Invalid Valhalla URL protocol: '$trimmed'. URL must start with http:// or https://.")
            )
        }
        if (!isDebug && isHttp) {
            return Result.failure(
                IllegalStateException("Release builds require an HTTPS Valhalla URL (attempted URL: '$trimmed'). Cleartext HTTP is prohibited in release mode.")
            )
        }
        return Result.success(trimmed)
    }
}
