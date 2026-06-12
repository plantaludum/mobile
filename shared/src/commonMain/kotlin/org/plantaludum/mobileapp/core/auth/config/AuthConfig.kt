package org.plantaludum.mobileapp.core.auth.config

/**
 * Static configuration of the Keycloak OpenID Connect client.
 *
 * For a realm hosted at `https://<host>/realms/<realm>` the endpoints are:
 *  - auth:         `.../protocol/openid-connect/auth`
 *  - token:        `.../protocol/openid-connect/token`
 *  - registration: `.../protocol/openid-connect/registrations`
 *
 * The [redirectUri] scheme must match the `appAuthRedirectScheme` manifest
 * placeholder on Android (see `androidApp/build.gradle.kts`).
 */
data class AuthConfig(
    val authEndpoint: String,
    val registrationEndpoint: String,
    val tokenEndpoint: String,
    val endSessionEndpoint: String,
    val clientId: String,
    val redirectUri: String,
    val scopes: String = "openid profile email offline_access",
)