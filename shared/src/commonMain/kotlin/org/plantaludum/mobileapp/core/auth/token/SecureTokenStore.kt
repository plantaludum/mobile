package org.plantaludum.mobileapp.core.auth.token

import org.plantaludum.mobileapp.core.auth.model.TokenSet

import org.plantaludum.mobileapp.core.security.SecureStorage

/**
 * Persists the [TokenSet] across app restarts. Token-specific glue on top of the
 * generic [SecureStorage]: it owns the storage key and the JSON (de)serialization.
 */
class SecureTokenStore(private val storage: SecureStorage) {

    suspend fun save(tokens: TokenSet) =
        storage.putString(KEY, TokenCodec.encode(tokens))

    suspend fun load(): TokenSet? =
        storage.getString(KEY)?.let(TokenCodec::decode)

    suspend fun clear() = storage.remove(KEY)

    private companion object {
        const val KEY = "auth_tokens"
    }
}