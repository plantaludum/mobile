package org.plantaludum.mobileapp.core.auth.token

import org.plantaludum.mobileapp.core.auth.model.TokenSet

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime

/** OAuth/OIDC token endpoint response (e.g. from a `refresh_token` grant). */
@Serializable
internal data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("id_token") val idToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long,
)

/**
 * Keycloak rotates the refresh token by default but may omit it; fall back to the
 * previous values when the response leaves a field out.
 */
@OptIn(ExperimentalTime::class)
internal fun TokenResponse.toTokenSet(
    previousRefreshToken: String,
    previousIdToken: String,
): TokenSet = TokenSet(
    accessToken = accessToken,
    refreshToken = refreshToken ?: previousRefreshToken,
    idToken = idToken ?: previousIdToken,
    expiresAt = Clock.System.now() + expiresIn.seconds,
)