package org.plantaludum.mobileapp.core.auth.token

import org.plantaludum.mobileapp.core.auth.model.TokenSet

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * Serializes a [TokenSet] to/from the compact JSON string that the platform
 * [SecureTokenStore] implementations encrypt and persist.
 */
internal object TokenCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(tokens: TokenSet): String =
        json.encodeToString(StoredTokens.serializer(), tokens.toStored())

    fun decode(raw: String): TokenSet? =
        runCatching { json.decodeFromString(StoredTokens.serializer(), raw).toTokenSet() }
            .getOrNull()
}

@Serializable
private data class StoredTokens(
    val accessToken: String,
    val refreshToken: String,
    val idToken: String,
    val expiresAtEpochMs: Long,
)

private fun TokenSet.toStored() =
    StoredTokens(accessToken, refreshToken, idToken, expiresAt.toEpochMilliseconds())

private fun StoredTokens.toTokenSet() =
    TokenSet(accessToken, refreshToken, idToken, Instant.fromEpochMilliseconds(expiresAtEpochMs))