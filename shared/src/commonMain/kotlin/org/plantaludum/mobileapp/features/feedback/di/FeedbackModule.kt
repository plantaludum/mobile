package org.plantaludum.mobileapp.features.feedback.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.features.feedback.data.DefaultFeedbackRepository
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackRepository
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackViewModel

val feedbackModule = module {
    single<FeedbackRepository> {
        DefaultFeedbackRepository(
            apiClient = get(),
            accountGate = get(),
            appVersion = get(),
            deviceInfo = get(),
            deviceLanguage = get(),
            environment = BuildKonfig.ENVIRONMENT,
        )
    }
    viewModelOf(::FeedbackViewModel)
}
