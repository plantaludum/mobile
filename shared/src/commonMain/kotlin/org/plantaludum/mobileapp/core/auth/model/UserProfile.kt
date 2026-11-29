package org.plantaludum.mobileapp.core.auth.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** User information extracted from the OIDC ID token claims (display only). */
data class UserProfile(
    val subject: String?,
    val name: String?,
    val preferredUsername: String?,
    val email: String?,
    val emailVerified: Boolean?,
    val givenName: String?,
    val familyName: String?,
) {
    companion object {
        /**
         * Parses the (unverified) claims of an ID token JWT. The token is trusted
         * because it was obtained directly from Keycloak over TLS by AppAuth; this
         * is for display only, not authorization.
         */
        fun fromIdToken(idToken: String): UserProfile? {
            val claims = decodeJwtPayload(idToken) ?: return null
            fun string(key: String) = (claims[key] as? JsonPrimitive)?.contentOrNull
            return UserProfile(
                subject = string("sub"),
                name = string("name"),
                preferredUsername = string("preferred_username"),
                email = string("email"),
                emailVerified = (claims["email_verified"] as? JsonPrimitive)?.booleanOrNull,
                givenName = string("given_name"),
                familyName = string("family_name"),
            )
        }
    }

    /** Avatar fallback: initials, or the first username letter, or empty if unknown. */
    fun initials(): String = listOfNotNull(givenName, familyName)
        .mapNotNull { it.firstOrNull() }
        .joinToString("")
        .ifEmpty { preferredUsername?.take(1).orEmpty() }
        .uppercase()
}

@OptIn(ExperimentalEncodingApi::class)
private fun decodeJwtPayload(jwt: String): JsonObject? = runCatching {
    val payload = jwt.split('.').getOrNull(1) ?: return null
    val bytes = Base64.UrlSafe
        .withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
        .decode(payload)
    Json.parseToJsonElement(bytes.decodeToString()).jsonObject
}.getOrNull()