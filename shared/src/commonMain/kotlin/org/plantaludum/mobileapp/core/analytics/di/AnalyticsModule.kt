package org.plantaludum.mobileapp.core.analytics.di

import org.koin.dsl.module
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.ApiConsentRepository
import org.plantaludum.mobileapp.core.analytics.ConsentController
import org.plantaludum.mobileapp.core.analytics.ConsentRepository
import org.plantaludum.mobileapp.core.analytics.ConsentStore
import org.plantaludum.mobileapp.core.analytics.ConsentSync
import org.plantaludum.mobileapp.core.analytics.DataStoreConsentStore
import org.plantaludum.mobileapp.core.analytics.PostHogAnalytics
import org.plantaludum.mobileapp.core.analytics.SessionEvents
import org.plantaludum.mobileapp.core.analytics.analyticsFor
import org.plantaludum.mobileapp.core.auth.service.GuestChoiceStore
import org.plantaludum.mobileapp.core.auth.service.SessionRepository

/**
 * The consent, without the analytics service itself and without the stores of the platform, so
 * that the integration harness loads it over its own.
 */
val consentModule = module {
    single { SessionEvents(analytics = get()) }
    single<ConsentStore> { DataStoreConsentStore(dataStore = get()) }
    single<ConsentRepository> { ApiConsentRepository(apiClient = get()) }
    single { ConsentSync(store = get(), repository = get()) }
    // Created at the start: it is what enables the analytics of a user who already agreed.
    single(createdAtStart = true) {
        ConsentController(
            store = get(),
            analytics = get(),
            sync = get(),
            sessionEvents = get(),
            session = get<SessionRepository>().state,
            guestRemembered = get<GuestChoiceStore>().remembered,
            scope = get(),
        )
    }
}

// After consentModule: a top-level module that is included must be initialized first.
val analyticsModule = module {
    includes(consentModule)

    single<Analytics> {
        analyticsFor(BuildKonfig.ANALYTICS_KEY) { key ->
            PostHogAnalytics(
                key = key,
                host = BuildKonfig.ANALYTICS_HOST,
                debug = BuildKonfig.ANALYTICS_DEBUG,
                environment = BuildKonfig.ANALYTICS_ENVIRONMENT,
                context = get(),
            )
        }
    }
}
