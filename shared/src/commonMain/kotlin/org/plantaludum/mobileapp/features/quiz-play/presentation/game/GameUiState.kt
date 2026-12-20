package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState

/** The phases of the single game destination, from the loading of the quiz to the result. */
sealed interface GameUiState {
    data object Loading : GameUiState

    data class Error(val error: DataError.Remote) : GameUiState

    /** The quiz is unknown or can no longer be read; a retry would not change that. */
    data object NotFound : GameUiState

    /** The quiz changed since the settings and no longer has enough plants with a photo. */
    data object TooFewPlants : GameUiState

    data class Playing(
        val quizName: String,
        val game: GameState,
        /** Whole seconds spent on the questions since the start of the game. */
        val elapsedSeconds: Long,
        /** Whole seconds left for the question, rounded up; null without a time limit. */
        val remainingSeconds: Int?,
        val isLeaveConfirmationOpen: Boolean = false,
    ) : GameUiState

    data class Finished(val quizName: String, val result: GameResult) : GameUiState
}

sealed interface GameAction {
    data class OnAnswerTap(val taxonId: String) : GameAction
    data object OnSkip : GameAction
    data object OnContinue : GameAction

    /** The cross and the system back: a game asks for a confirmation, the other phases leave at once. */
    data object OnLeaveClick : GameAction
    data object OnKeepPlaying : GameAction
    data object OnConfirmLeave : GameAction
    data object OnRetry : GameAction
    data object OnReplay : GameAction
    data object OnReplayAtExpert : GameAction
    data object OnFinish : GameAction

    /** The screen is in the foreground again. */
    data object OnResume : GameAction

    /** The screen is no longer in the foreground. */
    data object OnPause : GameAction
}

sealed interface GameEvent {
    /** Back to the screen from which the game was started. */
    data object Leave : GameEvent
}
