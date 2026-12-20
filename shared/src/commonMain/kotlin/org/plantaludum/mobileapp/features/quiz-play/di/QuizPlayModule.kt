package org.plantaludum.mobileapp.features.`quiz-play`.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultQuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsViewModel

val quizPlayModule = module {
    single<QuizGameRepository> { DefaultQuizGameRepository(dao = get(), profileSource = get(), timeProvider = get()) }
    viewModelOf(::GameSettingsViewModel)
    viewModelOf(::GamesViewModel)
    viewModel { (quizId: String, settings: GameSettings, resumedGameId: String?) ->
        GameViewModel(
            quizId = quizId,
            initialSettings = settings,
            resumedGameId = resumedGameId,
            savedState = get(),
            repository = get(),
            games = get(),
            appScope = get(),
        )
    }
}
