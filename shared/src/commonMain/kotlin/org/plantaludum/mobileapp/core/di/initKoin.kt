package org.plantaludum.mobileapp.core.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.plantaludum.mobileapp.core.analytics.di.analyticsModule
import org.plantaludum.mobileapp.core.auth.di.authModule
import org.plantaludum.mobileapp.core.database.di.databaseModule
import org.plantaludum.mobileapp.features.credits.di.creditsModule
import org.plantaludum.mobileapp.features.explore.di.exploreModule
import org.plantaludum.mobileapp.features.favorites.di.favoritesModule
import org.plantaludum.mobileapp.features.feedback.di.feedbackModule
import org.plantaludum.mobileapp.features.`my-quizzes`.di.myQuizzesModule
import org.plantaludum.mobileapp.features.`quiz-create`.di.quizCreateModule
import org.plantaludum.mobileapp.features.`quiz-detail`.di.quizDetailModule
import org.plantaludum.mobileapp.features.`quiz-play`.di.quizPlayModule
import org.plantaludum.mobileapp.features.onboarding.di.onboardingModule
import org.plantaludum.mobileapp.features.profile.di.profileModule
import org.plantaludum.mobileapp.features.search.di.searchModule
import org.plantaludum.mobileapp.features.settings.di.settingsModule
import org.plantaludum.mobileapp.features.`species-detail`.di.speciesDetailModule
import org.plantaludum.mobileapp.features.`species-select`.di.speciesSelectModule

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(sharedModule, platformModule, databaseModule, analyticsModule, authModule, onboardingModule, exploreModule, searchModule, favoritesModule, quizDetailModule, quizPlayModule, quizCreateModule, speciesSelectModule, speciesDetailModule, profileModule, myQuizzesModule, settingsModule, feedbackModule, creditsModule)
    }
}
