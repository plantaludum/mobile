package org.plantaludum.mobileapp.features.explore.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.local.RoomQuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.network.PlantaludumQuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.network.QuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.repository.DefaultFilteredQuizRepository
import org.plantaludum.mobileapp.features.explore.data.repository.DefaultQuizRepository
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.FilteredQuizRepository
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedViewModel

val exploreModule = module {
    singleOf(::PlantaludumQuizRemoteDataSource).bind<QuizRemoteDataSource>()
    singleOf(::PlantaludumQuizSearchRemoteDataSource).bind<QuizSearchRemoteDataSource>()
    singleOf(::RoomQuizLocalDataSource).bind<QuizLocalDataSource>()
    singleOf(::TaxonMetadataResolver)
    singleOf(::DefaultQuizRepository).bind<QuizRepository>()
    singleOf(::DefaultFilteredQuizRepository).bind<FilteredQuizRepository>()
    viewModelOf(::FeedViewModel)
}
