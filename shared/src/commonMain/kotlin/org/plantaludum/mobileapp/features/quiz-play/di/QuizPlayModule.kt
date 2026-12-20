package org.plantaludum.mobileapp.features.`quiz-play`.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsViewModel

val quizPlayModule = module {
    viewModelOf(::GameSettingsViewModel)
    viewModel { (quizId: String, settings: GameSettings) -> GameViewModel(quizId, settings, repository = get()) }
}
