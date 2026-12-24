package org.plantaludum.mobileapp.features.profile.presentation.publicquizzes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.toLoadFailure
import org.plantaludum.mobileapp.features.profile.domain.UserProfileRepository

/** The public quizzes of [userId], read from the network page after page. Nothing is kept on the device. */
class PublicQuizzesViewModel(
    private val userId: String,
    username: String,
    private val profiles: UserProfileRepository,
) : ViewModel() {

    private var nextPage = 0
    private var hasNextPage = false

    // One request of the list at a time, so that two answers never add the same page twice.
    private var request: Job? = null

    private val _state = MutableStateFlow(PublicQuizzesState(username = username))
    val state: StateFlow<PublicQuizzesState> = _state.asStateFlow()

    init {
        loadFirstPage()
    }

    fun onAction(action: PublicQuizzesAction) {
        when (action) {
            PublicQuizzesAction.OnRetryClick -> loadFirstPage()
            PublicQuizzesAction.OnNearEnd -> if (!_state.value.hasNextPageFailed) loadNextPage()
            PublicQuizzesAction.OnRetryNextPageClick -> loadNextPage()
            // Navigation, handled by the screen root.
            PublicQuizzesAction.OnBackClick, is PublicQuizzesAction.OnQuizClick -> Unit
        }
    }

    private fun loadFirstPage() {
        if (request?.isActive == true) return
        _state.update { it.copy(quizzes = emptyList(), isLoading = true, failure = null, isLoadingNextPage = false, hasNextPageFailed = false) }
        request = viewModelScope.launch {
            when (val answer = profiles.quizzesPage(userId, 0)) {
                is Result.Error -> _state.update { it.copy(isLoading = false, failure = answer.error.toLoadFailure()) }
                is Result.Success -> {
                    nextPage = 1
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { it.copy(quizzes = answer.data.quizzes, isLoading = false) }
                }
            }
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (!hasNextPage || current.isLoading || current.failure != null || request?.isActive == true) return
        _state.update { it.copy(isLoadingNextPage = true, hasNextPageFailed = false) }
        request = viewModelScope.launch {
            when (val answer = profiles.quizzesPage(userId, nextPage)) {
                is Result.Error -> _state.update { it.copy(isLoadingNextPage = false, hasNextPageFailed = true) }
                is Result.Success -> {
                    nextPage++
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { state ->
                        // A quiz published since the first page shifts the pages by one: the quiz it pushes
                        // to this page is already listed, and a list never holds a quiz twice.
                        val listed = state.quizzes.mapTo(HashSet()) { it.id }
                        state.copy(quizzes = state.quizzes + answer.data.quizzes.filter { it.id !in listed }, isLoadingNextPage = false)
                    }
                }
            }
        }
    }
}
