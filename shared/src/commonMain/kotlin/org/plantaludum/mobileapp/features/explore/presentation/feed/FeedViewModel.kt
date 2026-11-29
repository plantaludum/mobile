package org.plantaludum.mobileapp.features.explore.presentation.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository

private const val FEED_QUIZ_COUNT = 20

class FeedViewModel(
    private val quizRepository: QuizRepository,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedState())
    val state = _state
        .onStart {
            loadQuizzes()
            observeProfile()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            _state.value
        )

    fun onAction(action: FeedAction) {
        when (action) {
            is FeedAction.OnQuizFavoriteToggle ->
                _state.update { state ->
                    state.copy(
                        quizzes = state.quizzes.map { quiz ->
                            if (quiz.id == action.quizId) quiz.copy(isFavorite = !quiz.isFavorite)
                            else quiz
                        }
                    )
                }

            is FeedAction.OnQuizPlay -> Logger.i { "Play quiz ${action.quizId}" }
            is FeedAction.OnQuizShare -> Logger.i { "Share quiz ${action.quizId}" }
            is FeedAction.OnQuizMenu -> Logger.i { "Menu quiz ${action.quizId}" }
            FeedAction.OnSearchClick -> Logger.i { "Open search" }
            FeedAction.OnMenuClick -> Logger.i { "Open menu" }
            // Handled by FeedScreenRoot (navigation).
            FeedAction.OnProfileClick -> Unit
            FeedAction.OnCreateQuiz -> Logger.i { "Create quiz" }
        }
    }

    private fun observeProfile() = sessionRepository.profile
        .onEach { profile -> _state.update { it.copy(profile = profile) } }
        .launchIn(viewModelScope)

    private fun loadQuizzes() = viewModelScope.launch {
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        quizRepository
            .getQuizzes(FEED_QUIZ_COUNT)
            .onSuccess { quizzes ->
                _state.update { it.copy(isLoading = false, quizzes = quizzes) }
            }
            .onError { error ->
                Logger.e { "Failed to load quizzes: $error" }
                _state.update { it.copy(isLoading = false, errorMessage = error.name) }
            }
    }
}
