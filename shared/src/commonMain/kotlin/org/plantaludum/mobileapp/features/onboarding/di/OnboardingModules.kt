package org.plantaludum.mobileapp.features.onboarding.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.onboarding.data.cache.DataStoreWelcomePhotoCache
import org.plantaludum.mobileapp.features.onboarding.data.cache.WelcomePhotoCache
import org.plantaludum.mobileapp.features.onboarding.data.network.RemoteWelcomePhotoDataSource
import org.plantaludum.mobileapp.features.onboarding.data.network.WelcomePhotoDataSource
import org.plantaludum.mobileapp.features.onboarding.data.repository.DefaultWelcomePhotoRepository
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhotoRepository
import org.plantaludum.mobileapp.features.onboarding.presentation.consent.ConsentViewModel
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel

var onboardingModule = module {
    singleOf(::RemoteWelcomePhotoDataSource).bind<WelcomePhotoDataSource>()
    singleOf(::DataStoreWelcomePhotoCache).bind<WelcomePhotoCache>()
    singleOf(::DefaultWelcomePhotoRepository).bind<WelcomePhotoRepository>()
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::ConsentViewModel)
}
