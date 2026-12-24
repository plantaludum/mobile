package org.plantaludum.mobileapp.features.`quiz-play`.presentation.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.mobileapp.core.auth.service.AccessTokenSource
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toPlayableQuiz
import kotlin.time.Duration.Companion.seconds

/** How long a tap on the resume card waits to learn whether the quiz is still accessible. */
internal val ACCESS_CHECK_TIMEOUT = 3.seconds

/**
 * Games screen: the game to resume, the favorites and the quizzes played recently, all read from
 * the device. The network is used only at a tap, to check that a quiz can still be read.
 */
class GamesViewModel(
    private val games: QuizGameRepository,
    favorites: FavoriteRepository,
    private val quizzes: QuizDetailRepository,
    private val profileSource: ProfileSource,
    private val tokens: AccessTokenSource,
) : ViewModel() {

    private val _state = MutableStateFlow(GamesState())
    val state: StateFlow<GamesState> = _state.asStateFlow()

    private val _events = Channel<GamesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // Both come from the same table: read together, the invitation never shows between the two.
        combine(games.gameInProgress, games.recentQuizzes) { inProgress, recent -> inProgress to recent }
            .onEach { (inProgress, recent) ->
                _state.update { it.copy(areGamesLoaded = true, gameInProgress = inProgress, recentQuizzes = recent) }
            }
            .launchIn(viewModelScope)
        favorites.observeFavoriteQuizzes()
            .onEach { quizzes -> _state.update { it.copy(favorites = quizzes.take(GAMES_FAVORITE_LIMIT).map(Quiz::toFavoriteCard)) } }
            .launchIn(viewModelScope)
        profileSource.profile
            .onEach { profile -> _state.update { it.copy(profile = profile) } }
            .launchIn(viewModelScope)
    }

    fun onAction(action: GamesAction) {
        when (action) {
            GamesAction.OnResumeClick -> resume()
            is GamesAction.OnReplayClick -> openSettings(action.quizId)
            GamesAction.OnSettingsDismiss -> _state.update { it.copy(settings = null) }
            is GamesAction.OnGameStart -> start(action)
            GamesAction.OnMessageShown -> _state.update { it.copy(message = null) }
            // Navigation belongs to the screen root.
            is GamesAction.OnFavoriteClick, is GamesAction.OnRecentQuizClick, GamesAction.OnFavoritesClick, GamesAction.OnProfileClick, GamesAction.OnMenuClick,
            GamesAction.OnCreateQuizClick, GamesAction.OnExploreClick -> Unit
        }
    }

    private val isBusy: Boolean get() = _state.value.let { it.isResuming || it.loadingQuizId != null }

    /**
     * Resumes the game from the device, unless the quiz is known to be gone. No answer within
     * [ACCESS_CHECK_TIMEOUT] counts as no network: the game resumes.
     */
    private fun resume() {
        val game = _state.value.gameInProgress ?: return
        if (isBusy) return
        _state.update { it.copy(isResuming = true, message = null) }
        viewModelScope.launch {
            val isGone = withTimeoutOrNull(ACCESS_CHECK_TIMEOUT) { isGone(game.quizId) } ?: false
            if (isGone) {
                games.abandon(game.gameId)
                _state.update { it.copy(isResuming = false, message = GamesMessage.QUIZ_GONE) }
            } else {
                _state.update { it.copy(isResuming = false) }
                _events.send(GamesEvent.ResumeGame(game.quizId, game.settings, game.gameId))
            }
        }
    }

    /**
     * True when the server says that the quiz cannot be read by this user. The API answers the
     * same 404 to a request without a token for a private quiz, so a signed-in user whose token
     * cannot be renewed learns nothing from it: the quiz is then not considered gone.
     */
    private suspend fun isGone(quizId: String): Boolean {
        val isIdentified = profileSource.profile.value == null || tokens.validAccessToken() != null
        return quizzes.load(quizId) == QuizDetailResult.NotFound && isIdentified
    }

    /** Loads the quiz, because the settings need the photos of each plant, then opens them. */
    private fun openSettings(quizId: String) {
        val recent = _state.value.recentQuizzes.firstOrNull { it.quizId == quizId } ?: return
        if (isBusy) return
        _state.update { it.copy(loadingQuizId = quizId, message = null) }
        viewModelScope.launch {
            val result = quizzes.load(quizId)
            _state.update { current ->
                when (result) {
                    is QuizDetailResult.Loaded -> current.copy(
                        loadingQuizId = null,
                        settings = SettingsRequest(
                            quizId = quizId,
                            photoCounts = result.detail.toPlayableQuiz().plants.map { it.photos.size },
                            proposed = recent.settings,
                        ),
                    )
                    QuizDetailResult.NotFound -> current.copy(loadingQuizId = null, message = GamesMessage.QUIZ_GONE)
                    // The snapshot of a favorite has one photo per plant at most: not enough to play.
                    is QuizDetailResult.OfflineSnapshot -> current.copy(loadingQuizId = null, message = GamesMessage.NEEDS_CONNECTION)
                    is QuizDetailResult.Error -> current.copy(
                        loadingQuizId = null,
                        message = if (result.error == DataError.Remote.NO_INTERNET) GamesMessage.NEEDS_CONNECTION else GamesMessage.TRY_AGAIN,
                    )
                }
            }
        }
    }

    private fun start(action: GamesAction.OnGameStart) {
        val request = _state.value.settings ?: return
        _state.update { it.copy(settings = null) }
        viewModelScope.launch { _events.send(GamesEvent.StartGame(request.quizId, action.settings)) }
    }
}

/** The card of a favorite, with the first photo that its plants have. */
private fun Quiz.toFavoriteCard(): FavoriteCard {
    val pictured = species.firstOrNull { !it.imageUrl.isNullOrBlank() }
    return FavoriteCard(
        quizId = id,
        name = name,
        plantCount = species.size,
        photo = pictured?.let { PlantPhoto(0, it.imageUrl.orEmpty(), it.attributionText.orEmpty(), it.licenseType.orEmpty()) },
    )
}
