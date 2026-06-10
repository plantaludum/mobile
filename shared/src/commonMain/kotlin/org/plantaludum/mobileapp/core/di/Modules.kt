package org.plantaludum.mobileapp.core.di

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.mobileapp.core.data.HttpClientFactory
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel

expect val platformModule: Module;

val sharedModule = module {
    single { HttpClientFactory.create(get()) }
    single { GbifClient(
        baseUrl = "https://api.gbif-uat.org"
    ) }

    viewModelOf(::WelcomeViewModel)
}
