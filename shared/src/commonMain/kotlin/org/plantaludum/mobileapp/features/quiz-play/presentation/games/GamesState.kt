package org.plantaludum.mobileapp.features.`quiz-play`.presentation.games

import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz

/** Favorites listed on the Games screen. */
const val GAMES_FAVORITE_LIMIT = 10

/**
 * Everything the Games screen renders. Its sections come from independent sources, so that the
 * favorites never wait for the games.
 */
data class GamesState(
    /** False until the games of the device are read, so that the invitation never shows first. */
    val areGamesLoaded: Boolean = false,
    /** Null for a guest, who has a generic avatar and no creation button. */
    val profile: UserProfile? = null,
    val gameInProgress: GameInProgress? = null,
    /** The access to the quiz of the game in progress is being checked, after a tap on its card. */
    val isResuming: Boolean = false,
    val favorites: List<FavoriteCard> = emptyList(),
    val recentQuizzes: List<RecentQuiz> = emptyList(),
    /** The recent quiz whose content is loading, after a tap on its replay button. */
    val loadingQuizId: String? = null,
    /** The quiz whose settings are open over the screen. */
    val settings: SettingsRequest? = null,
    val message: GamesMessage? = null,
) {
    /** Nothing was ever played: the screen invites to a first quiz. */
    val showsInvitation: Boolean get() = areGamesLoaded && gameInProgress == null && recentQuizzes.isEmpty()

    /** The credit of every photo that is too small to carry it, with the name of its quiz. */
    val photoCredits: List<QuizPhotoCredit>
        get() = favorites.mapNotNull { favorite -> favorite.photo?.let { QuizPhotoCredit(favorite.name, it) } } +
            recentQuizzes.mapNotNull { recent -> recent.photo?.let { QuizPhotoCredit(recent.quizName, it) } }
}

/** A favorite quiz as its card shows it. [photo] is null for a quiz whose first plants have no photo. */
data class FavoriteCard(val quizId: String, val name: String, val plantCount: Int, val photo: PlantPhoto?)

data class QuizPhotoCredit(val quizName: String, val photo: PlantPhoto)

/** A recent quiz whose content is loaded, for the settings sheet. */
data class SettingsRequest(
    val quizId: String,
    /** Number of photos of each species of the quiz. */
    val photoCounts: List<Int>,
    /** The settings of the last finished game of this quiz. */
    val proposed: GameSettings,
)

enum class GamesMessage {
    /** The quiz was deleted or made private. */
    QUIZ_GONE,

    /** The quiz cannot be loaded without network. */
    NEEDS_CONNECTION,

    /** The quiz could not be loaded for another reason. */
    TRY_AGAIN,
}

sealed interface GamesAction {
    data object OnResumeClick : GamesAction
    /** The line of a recent quiz, which opens the detail of the quiz. */
    data class OnRecentQuizClick(val quizId: String) : GamesAction

    /** The replay button of a recent quiz, which opens its settings. */
    data class OnReplayClick(val quizId: String) : GamesAction
    data object OnSettingsDismiss : GamesAction

    /** "Start the game" in the settings of a recent quiz. */
    data class OnGameStart(val settings: GameSettings) : GamesAction
    data object OnMessageShown : GamesAction
    data class OnFavoriteClick(val quizId: String) : GamesAction
    data object OnFavoritesClick : GamesAction
    data object OnProfileClick : GamesAction
    data object OnMenuClick : GamesAction
    data object OnCreateQuizClick : GamesAction
    data object OnExploreClick : GamesAction
}

sealed interface GamesEvent {
    /** Opens the game screen on the saved game [gameId]. */
    data class ResumeGame(val quizId: String, val settings: GameSettings, val gameId: String) : GamesEvent

    /** Opens the game screen on a new game. */
    data class StartGame(val quizId: String, val settings: GameSettings) : GamesEvent
}
