package org.plantaludum.mobileapp.core.auth.model

import kotlin.time.Instant

data class TokenSet(
    val accessToken: String,
    val refreshToken: String,
    val idToken: String,
    val expiresAt: Instant,
)
