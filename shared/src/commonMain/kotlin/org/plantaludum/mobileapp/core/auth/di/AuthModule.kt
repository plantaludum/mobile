package org.plantaludum.mobileapp.core.auth.di

import io.ktor.client.plugins.auth.clearAuthTokens
import org.plantaludum.mobileapp.core.auth.config.AuthConfig
import org.plantaludum.mobileapp.core.auth.service.AccountDeletionStore
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.DataStoreAccountDeletionStore
import org.plantaludum.mobileapp.core.auth.service.DefaultDeviceWipe
import org.plantaludum.mobileapp.core.auth.service.DeviceWipe
import org.plantaludum.mobileapp.core.auth.service.AppEntry
import org.plantaludum.mobileapp.core.auth.service.DataStoreGuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.GuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.AuthService
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.AccessTokenSource
import org.plantaludum.mobileapp.core.auth.service.SessionRenewal
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.token.SecureTokenStore

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.analytics.ConsentController
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.ui.CoilImageCache
import org.plantaludum.mobileapp.core.ui.ImageCache

// Endpoints derived from the active BuildKonfig flavor (dev/prod).
// Dev on Android requires `adb reverse tcp:8095 tcp:8095` so the emulator's
// localhost reaches Keycloak running on the host machine.
private val OIDC_BASE =
    "${BuildKonfig.KEYCLOAK_BASE_URL}/realms/${BuildKonfig.KEYCLOAK_REALM}/protocol/openid-connect"

val authModule = module {
    single {
        AuthConfig(
            authEndpoint = "$OIDC_BASE/auth",
            registrationEndpoint = "$OIDC_BASE/registrations",
            tokenEndpoint = "$OIDC_BASE/token",
            endSessionEndpoint = "$OIDC_BASE/logout",
            clientId = BuildKonfig.KEYCLOAK_CLIENT_ID,
            // Scheme must match `appAuthRedirectScheme` in androidApp/build.gradle.kts
            // and be registered as a valid redirect URI on the Keycloak client.
            redirectUri = "org.plantaludum.mobileapp:/oauth2redirect",
        )
    }
    single { SecureTokenStore(storage = get()) }
    single { AuthService(config = get(), browser = get(), tokenStore = get(), httpClient = get()) }

    // Application-lifetime scope for the session source of truth.
    single<CoroutineScope> { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single<GuestChoiceStore> { DataStoreGuestChoiceStore(dataStore = get()) }
    single<AccountDeletionStore> { DataStoreAccountDeletionStore(dataStore = get()) }
    single<ImageCache> { CoilImageCache(context = get()) }
    single<DeviceWipe> {
        val tokenStore = get<SecureTokenStore>()
        DefaultDeviceWipe(clearTokens = tokenStore::clear, database = get(), preferences = get(), images = get())
    }
    single {
        val koin = getKoin()
        SessionRepository(
            authService = get<AuthService>(),
            cacheMaintenanceDao = get(),
            guestChoice = get(),
            accountDeletion = get(),
            deviceWipe = get(),
            scope = get(),
            sessionEvents = get(),
            // Resolved at the sign-out: the controller is built over this repository.
            beforeSignOut = { koin.get<ConsentController>().beforeSignOut() },
        )
    }
    single { AppEntry(session = get(), guestChoice = get()) }
    single<ProfileSource> { get<SessionRepository>() }
    single<AccessTokenSource> { get<SessionRepository>() }
    single<SessionRenewal> { get<SessionRepository>() }
    single {
        val apiClient = get<ApiClient>()
        AccountGate(profileSource = get(), clearToken = { apiClient.httpClient.clearAuthTokens() })
    }
}