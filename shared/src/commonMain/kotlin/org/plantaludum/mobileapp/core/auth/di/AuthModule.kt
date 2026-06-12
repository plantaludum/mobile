package org.plantaludum.mobileapp.core.auth.di

import org.plantaludum.mobileapp.core.auth.config.AuthConfig
import org.plantaludum.mobileapp.core.auth.service.AuthService
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.token.SecureTokenStore

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

// Dev: requires `adb reverse tcp:8095 tcp:8095` so the emulator's localhost
// reaches Keycloak running on the host machine.
private const val KEYCLOAK_HOST = "http://localhost:8095"
private const val KEYCLOAK_REALM = "plantaludum"
private const val KEYCLOAK_CLIENT_ID = "plantaludum-mobile"
private const val OIDC_BASE = "$KEYCLOAK_HOST/realms/$KEYCLOAK_REALM/protocol/openid-connect"

val authModule = module {
    single {
        AuthConfig(
            authEndpoint = "$OIDC_BASE/auth",
            registrationEndpoint = "$OIDC_BASE/registrations",
            tokenEndpoint = "$OIDC_BASE/token",
            endSessionEndpoint = "$OIDC_BASE/logout",
            clientId = KEYCLOAK_CLIENT_ID,
            // Scheme must match `appAuthRedirectScheme` in androidApp/build.gradle.kts
            // and be registered as a valid redirect URI on the Keycloak client.
            redirectUri = "org.plantaludum.mobileapp:/oauth2redirect",
        )
    }
    single { SecureTokenStore(storage = get()) }
    single { AuthService(config = get(), browser = get(), tokenStore = get(), httpClient = get()) }

    // Application-lifetime scope for the session source of truth.
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { SessionRepository(authService = get(), scope = get()) }
}