package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Comparison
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
        /** The mistake of the question on screen, shown in place of the question; null otherwise. */
        val comparison: Comparison? = null,
    ) : GameUiState

    data class Finished(
        val quizName: String,
        val result: GameResult,
        /** The mistake opened from the list, shown in place of the result; null otherwise. */
        val comparison: Comparison? = null,
        /** "Replay" found another game in progress and asks before abandoning it. */
        val isAbandonConfirmationOpen: Boolean = false,
    ) : GameUiState
}

sealed interface GameAction {
    data class OnAnswerTap(val taxonId: String) : GameAction
    data object OnSkip : GameAction
    data object OnContinue : GameAction

    /** "Compare", after a wrong answer. */
    data object OnCompare : GameAction

    /** A mistake of the result, which opens the comparison of its question. */
    data class OnMistakeClick(val questionIndex: Int) : GameAction

    /** "Back" on a comparison opened from the result. */
    data object OnCloseComparison : GameAction

    /** The cross: a game asks for a confirmation, the other phases leave at once. */
    data object OnLeaveClick : GameAction

    /** The system back: it closes a comparison, and otherwise does what the cross does. */
    data object OnBack : GameAction
    data object OnKeepPlaying : GameAction
    data object OnConfirmLeave : GameAction
    data object OnRetry : GameAction
    data object OnReplay : GameAction
    data object OnReplayAtExpert : GameAction

    /** The player accepts to abandon the game in progress, so that the replay starts. */
    data object OnConfirmAbandon : GameAction

    /** The player keeps the game in progress: no replay starts. */
    data object OnKeepGameInProgress : GameAction
    data object OnFinish : GameAction

    /** The screen is in the foreground again. */
    data object OnResume : GameAction

    /** The screen is no longer in the foreground. */
    data object OnPause : GameAction
}

sealed interface GameEvent {
    /** Back to the screen from which the game was started or resumed. */
    data object Leave : GameEvent
}
