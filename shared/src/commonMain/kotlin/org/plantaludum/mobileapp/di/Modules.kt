package org.plantaludum.mobileapp.di

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.data.HttpClientFactory
import org.plantaludum.mobileapp.onboarding.presentation.welcome.WelcomeViewModel

expect val platformModule: Module;

val sharedModule = module {
    single { HttpClientFactory.create(get()) }

    viewModelOf(::WelcomeViewModel)
}
