package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto

/** Where a photo of the game is on its way to the device. */
enum class PhotoStatus { LOADING, READY, FAILED }

/** The phases of the single game destination, from the preparation of the game to the result. */
sealed interface GameUiState {
    /** The game kept on the device is being read. */
    data object Loading : GameUiState

    /**
     * A game is prepared, until the photos of its first question are loaded or have failed. A
     * resumed game waits here too, for the photos of the question it was left on.
     */
    data class Preparing(
        val settings: GameSettings,
        /** Null until the quiz is loaded. */
        val quizName: String? = null,
        /** Plants that the game plays, as far as it is known. */
        val plantCount: Int? = null,
    ) : GameUiState

    /** The game plays fewer plants than announced, and waits for the player to accept it. */
    data class PlantsRemoved(
        val quizName: String,
        val settings: GameSettings,
        /** Every plant of the quiz without a photo, named as the settings ask. */
        val plantsWithoutPhoto: List<PlantLabel>,
        val plantsPlayed: Int,
        val plantsAnnounced: Int,
    ) : GameUiState

    data class Error(val error: DataError.Remote) : GameUiState

    /** The quiz is unknown or can no longer be read; a retry would not change that. */
    data object NotFound : GameUiState

    /** The quiz changed since the settings and no longer has enough plants with a photo. */
    data class TooFewPlants(val quizName: String? = null) : GameUiState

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
        /** Status of each photo of the question on screen, by photo id. A photo without a status is ready. */
        val photos: Map<Long, PhotoStatus> = emptyMap(),
        /**
         * Whether the screen drew a photo of the question on screen. Until then the answers do not
         * react, the time does not run, and "Skip" passes the question without counting it.
         */
        val isPhotoVisible: Boolean,
    ) : GameUiState

    /**
     * The end of a game. When none of its questions counts, [result] has nothing to show and the
     * screen says that no photo could be loaded instead.
     */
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

    /** "Play", on the message that plants were removed. */
    data object OnPlay : GameAction

    /** The screen drew [photo], in the question on screen or in a comparison. */
    data class OnPhotoVisible(val photo: PlantPhoto) : GameAction

    /** The screen could not draw [photo], although it was loaded. */
    data class OnPhotoFailed(val photo: PlantPhoto) : GameAction

    /** "Retry" on a photo that could not be loaded. */
    data class OnPhotoRetry(val photo: PlantPhoto) : GameAction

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
