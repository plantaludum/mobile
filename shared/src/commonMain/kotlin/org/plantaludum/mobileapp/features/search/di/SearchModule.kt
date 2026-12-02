package org.plantaludum.mobileapp.features.search.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.search.data.repository.DefaultSearchQuizRepository
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository
import org.plantaludum.mobileapp.features.search.presentation.search.SearchViewModel

/**
 * The search module owns its repository; the quiz-search data source is provided by the explore
 * module (Explorer filtered views and Search share the same contract), as are the shared taxon
 * resolver and cache policy. `ProfileSource` comes from the auth module for "My quizzes".
 */
val searchModule = module {
    singleOf(::DefaultSearchQuizRepository).bind<SearchQuizRepository>()
    viewModelOf(::SearchViewModel)
}
