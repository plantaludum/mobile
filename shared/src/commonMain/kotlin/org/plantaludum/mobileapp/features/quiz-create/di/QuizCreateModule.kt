package org.plantaludum.mobileapp.features.`quiz-create`.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`quiz-create`.data.DefaultQuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.data.DefaultQuizDeleteRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteRepository
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizViewModel

val quizCreateModule = module {
    singleOf(::DefaultQuizCreateRepository).bind<QuizCreateRepository>()
    singleOf(::DefaultQuizDeleteRepository).bind<QuizDeleteRepository>()
    // The edit form gives the id of its quiz; the creation form gives no parameter.
    viewModel { parameters ->
        CreateQuizViewModel(repository = get(), analytics = get(), editedQuizId = parameters.getOrNull<String>())
    }
}
