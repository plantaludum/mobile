package org.plantaludum.mobileapp.core.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.plantaludum.mobileapp.features.onboarding.di.onboardingModule

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(sharedModule, platformModule, onboardingModule)
    }
}
