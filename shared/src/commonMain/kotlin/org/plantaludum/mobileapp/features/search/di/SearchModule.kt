package org.plantaludum.mobileapp.features.search.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.search.data.network.PlantaludumSearchQuizRemoteDataSource
import org.plantaludum.mobileapp.features.search.data.network.SearchQuizRemoteDataSource
import org.plantaludum.mobileapp.features.search.data.repository.DefaultSearchQuizRepository
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository
import org.plantaludum.mobileapp.features.search.presentation.search.SearchViewModel

/** The search module owns its data path; the shared taxon resolver and cache policy come from DI. */
val searchModule = module {
    singleOf(::PlantaludumSearchQuizRemoteDataSource).bind<SearchQuizRemoteDataSource>()
    singleOf(::DefaultSearchQuizRepository).bind<SearchQuizRepository>()
    viewModelOf(::SearchViewModel)
}
