package org.plantaludum.mobileapp.features.`quiz-create`.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`quiz-create`.data.DefaultQuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizViewModel

val quizCreateModule = module {
    singleOf(::DefaultQuizCreateRepository).bind<QuizCreateRepository>()
    viewModelOf(::CreateQuizViewModel)
}
