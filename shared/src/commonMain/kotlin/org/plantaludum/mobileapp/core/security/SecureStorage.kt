package org.plantaludum.mobileapp.core.security

/**
 * Generic encrypted key/value store backed by the platform secure storage:
 *  - Android: values are encrypted with an AES/GCM key held in the Android Keystore.
 *  - iOS: values are stored as Keychain generic-password items.
 *
 * Reusable for any small secret (tokens, API keys, ...)
 */
expect class SecureStorage {
    suspend fun putString(key: String, value: String)
    suspend fun getString(key: String): String?
    suspend fun remove(key: String)
}
