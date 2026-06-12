package org.plantaludum.mobileapp.core.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * iOS implementation storing each value as a Keychain generic-password item,
 * keyed by `key` under a shared service identifier.
 */
actual class SecureStorage {

    private val keychain = Keychain(service = SERVICE)

    actual suspend fun putString(key: String, value: String): Unit = withContext(Dispatchers.Default) {
        keychain.set(key, value.encodeToByteArray())
        Unit
    }

    actual suspend fun getString(key: String): String? = withContext(Dispatchers.Default) {
        keychain.get(key)?.decodeToString()
    }

    actual suspend fun remove(key: String): Unit = withContext(Dispatchers.Default) {
        keychain.delete(key)
    }

    private companion object {
        const val SERVICE = "org.plantaludum.mobileapp.securestorage"
    }
}