package org.plantaludum.mobileapp.features.`quiz-detail`.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.PlantaludumQuizDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-detail`.data.network.QuizDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-detail`.data.repository.DefaultQuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailViewModel

val quizDetailModule = module {
    singleOf(::PlantaludumQuizDetailRemoteDataSource).bind<QuizDetailRemoteDataSource>()
    singleOf(::DefaultQuizDetailRepository).bind<QuizDetailRepository>()
    viewModel { (quizId: String) ->
        QuizDetailViewModel(
            quizId = quizId,
            repository = get(),
            favoriteRepository = get(),
            profileSource = get(),
            quizDeletion = get(),
            connection = get(),
        )
    }
}
