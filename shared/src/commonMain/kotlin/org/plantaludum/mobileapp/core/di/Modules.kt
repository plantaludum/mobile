package org.plantaludum.mobileapp.core.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import io.ktor.http.Url
import org.koin.dsl.module
import org.plantaludum.api.sdk.PlantaludumClient
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.data.AUTHENTICATED_CLIENT
import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.data.HttpClientFactory
import org.plantaludum.mobileapp.core.data.StoredAccountAvatarSource
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.SystemCalendar
import org.plantaludum.mobileapp.core.domain.SystemTimeProvider
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.getSystemLanguageTags
import org.plantaludum.mobileapp.core.network.ApiOutcomes
import org.plantaludum.mobileapp.core.network.ApiStatusProbe
import org.plantaludum.mobileapp.core.network.ConnectionMonitor
import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.StatusProbe
import org.plantaludum.mobileapp.core.preferences.AppAppearance
import org.plantaludum.mobileapp.core.preferences.DataStoreUserPreferences
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.core.preferences.createPreferencesDataStore
import org.plantaludum.mobileapp.core.preferences.dataStorePath
import org.plantaludum.mobileapp.core.preferences.readAppearanceBlocking
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy

expect val platformModule: Module;

val sharedModule = module {
    single { HttpClientFactory.create(get()) }

    // Bearer-authenticated client for future authenticated API calls; refreshes
    // the access token transparently via the session repository.
//    single(named(AUTHENTICATED_CLIENT)) {
//        val session = get<SessionRepository>()
//        HttpClientFactory.createAuthenticated(
//            engine = get(),
//            // Token is sent only to our backend (derived from the active flavor).
//            trustedHosts = setOf(Url(BuildKonfig.API_BASE_URL).host),
//        ) { session.validAccessToken() }
//    }
    single { GbifClient(
        baseUrl = "https://api.gbif-uat.org"
    ) }
    single {
        val session = get<SessionRepository>()
        val deviceLanguage = get<DeviceLanguage>()
        ApiClient(
            engine = get(),
            languageTags = deviceLanguage::tags,
            apiOutcomes = get(),
            accessTokenProvider = { session.validAccessToken() }
        )
    }
    single { ApiOutcomes() }
    single<StatusProbe> { ApiStatusProbe(get<ApiClient>().status) }
    single {
        ConnectionMonitor(
            connectivity = get(),
            apiOutcomes = get(),
            statusProbe = get(),
            sessionRenewal = get(),
            scope = get(),
        )
    }
    single<ConnectionRestored> { get<ConnectionMonitor>() }


    // Cache policy: 30-day taxon TTL, LRU bounded to 1000 entries.
    single { TaxonCachePolicy() }
    single<TimeProvider> { SystemTimeProvider }
    single<Calendar> { SystemCalendar }
    single { DeviceLanguage(::getSystemLanguageTags) }
    // DataStore allows one active instance per file, so every reader of the preferences file
    // shares this one.
    single<DataStore<Preferences>> { createPreferencesDataStore(dataStorePath()) }
    single<UserPreferences> { DataStoreUserPreferences(get()) }
    single {
        val preferences = get<UserPreferences>()
        AppAppearance(preferences, initial = preferences.readAppearanceBlocking(), scope = get())
    }
    single<AccountAvatarSource> { StoredAccountAvatarSource(profileSource = get(), dao = get()) }
}
