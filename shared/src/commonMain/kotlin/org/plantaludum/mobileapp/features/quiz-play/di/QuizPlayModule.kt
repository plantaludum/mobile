package org.plantaludum.mobileapp.features.`quiz-play`.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`quiz-play`.data.CoilPhotoLoader
import org.plantaludum.mobileapp.features.`quiz-play`.data.DefaultGameSync
import org.plantaludum.mobileapp.features.`quiz-play`.data.GameSyncTriggers
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.PlantaludumGameRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultGameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultGamePhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultQuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultSeenPhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePreparer
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PhotoLoader
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SeenPhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GamesViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.GameHistoryViewModel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.GameSettingsViewModel

val quizPlayModule = module {
    single<QuizGameRepository> { DefaultQuizGameRepository(dao = get(), profileSource = get(), timeProvider = get()) }
    single<PhotoLoader> { CoilPhotoLoader(context = get()) }
    single<SeenPhotoRepository> { DefaultSeenPhotoRepository(dao = get(), timeProvider = get()) }
    single<GamePhotoRepository> { DefaultGamePhotoRepository(apiClient = get()) }
    single { GamePreparer(quizzes = get(), photos = get(), seenPhotos = get()) }
    single<GameRemoteDataSource> { PlantaludumGameRemoteDataSource(apiClient = get()) }
    single<GameHistoryRepository> {
        DefaultGameHistoryRepository(remote = get(), accountGate = get(), dao = get(), profileSource = get(), calendar = get())
    }
    single<GameSync> { DefaultGameSync(dao = get(), remote = get(), accountGate = get(), appScope = get()) }
    // Resolved by the app shell rather than at Koin start, as the session sync of the favorites is.
    single { GameSyncTriggers(profileSource = get(), connectivity = get(), gameSync = get(), scope = get()) }
    viewModelOf(::GameSettingsViewModel)
    viewModelOf(::GamesViewModel)
    viewModelOf(::GameHistoryViewModel)
    viewModel { (quizId: String, settings: GameSettings, resumedGameId: String?, announcedPlants: Int) ->
        GameViewModel(
            quizId = quizId,
            initialSettings = settings,
            resumedGameId = resumedGameId,
            announcedPlants = announcedPlants,
            savedState = get(),
            preparer = get(),
            games = get(),
            photoLoader = get(),
            seenPhotos = get(),
            gameSync = get(),
            appScope = get(),
            analytics = get(),
        )
    }
}
