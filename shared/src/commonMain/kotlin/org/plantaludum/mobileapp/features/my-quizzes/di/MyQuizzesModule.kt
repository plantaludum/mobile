package org.plantaludum.mobileapp.features.`my-quizzes`.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`my-quizzes`.data.DefaultMyQuizzesRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MyQuizzesViewModel

val myQuizzesModule = module {
    single<MyQuizzesRepository> {
        DefaultMyQuizzesRepository(remote = get(), accountGate = get(), dao = get(), profileSource = get(), calendar = get())
    }
    viewModelOf(::MyQuizzesViewModel)
}
