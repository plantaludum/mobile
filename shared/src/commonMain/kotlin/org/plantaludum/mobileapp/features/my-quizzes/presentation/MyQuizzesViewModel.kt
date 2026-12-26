package org.plantaludum.mobileapp.features.`my-quizzes`.presentation

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.toLoadFailure
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MY_QUIZZES_PAGE_SIZE
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteRepository
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizDeletion

/** The quizzes of the signed-in user, read from the network page after page. Nothing is kept on the device. */
class MyQuizzesViewModel(
    private val quizzes: MyQuizzesRepository,
    private val quizDeletion: QuizDeleteRepository,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private var nextPage = 0
    private var hasNextPage = false

    // One request of the list at a time. Selecting a filter cancels the request of the former one,
    // so that its late answer never lists quizzes under the new filter.
    private var request: Job? = null

    private val _state = MutableStateFlow(MyQuizzesState())
    val state: StateFlow<MyQuizzesState> = _state.asStateFlow()

    private val _events = Channel<MyQuizzesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        loadFirstPage()
        connection.restored
            .onEach {
                when {
                    _state.value.failure != null -> loadFirstPage()
                    _state.value.hasNextPageFailed -> loadNextPage()
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: MyQuizzesAction) {
        when (action) {
            is MyQuizzesAction.OnFilterSelect -> if (action.filter != _state.value.filter) {
                _state.update { it.copy(filter = action.filter) }
                loadFirstPage()
            }
            MyQuizzesAction.OnRetryClick -> loadFirstPage()
            MyQuizzesAction.OnNearEnd -> if (!_state.value.hasNextPageFailed) loadNextPage()
            MyQuizzesAction.OnRetryNextPageClick -> loadNextPage()
            MyQuizzesAction.OnQuizzesChanged -> {
                // The number on "All" is out of date: it is read again with the list.
                _state.update { it.copy(total = null) }
                loadFirstPage()
            }
            is MyQuizzesAction.OnQuizDeletedFromDetail -> showDeleted(action.quizName)
            is MyQuizzesAction.OnDeleteClick -> _state.update { it.copy(deletion = QuizDeletion(action.quiz.id, action.quiz.name)) }
            MyQuizzesAction.OnDeleteDismissed -> _state.update { if (it.deletion?.isDeleting == true) it else it.copy(deletion = null) }
            MyQuizzesAction.OnDeleteConfirmed -> delete()
            // Navigation, handled by the screen root.
            is MyQuizzesAction.OnEditClick, MyQuizzesAction.OnBackClick, MyQuizzesAction.OnCreateClick, is MyQuizzesAction.OnQuizClick -> Unit
        }
    }

    private fun delete() {
        val deletion = _state.value.deletion ?: return
        if (deletion.isDeleting) return
        _state.update { it.copy(deletion = deletion.copy(isDeleting = true, error = null)) }
        viewModelScope.launch {
            when (val result = quizDeletion.delete(deletion.quizId)) {
                is Result.Success -> {
                    removeFromList(deletion.quizId)
                    showDeleted(deletion.quizName)
                }
                is Result.Error -> _state.update { it.copy(deletion = deletion.copy(isDeleting = false, error = result.error)) }
            }
        }
    }

    private fun removeFromList(quizId: String) {
        val hadNextPageInFlight = _state.value.isLoadingNextPage
        if (hadNextPageInFlight) request?.cancel()
        _state.update { state ->
            state.copy(
                quizzes = state.quizzes.filterNot { it.id == quizId },
                total = state.total?.let { (it - 1).coerceAtLeast(0) },
                isLoadingNextPage = false,
                deletion = null,
            )
        }
        // The deletion moves each following quiz of the server up by one, so the first quiz not
        // listed yet is now on the page that holds the end of the list.
        nextPage = _state.value.quizzes.size / MY_QUIZZES_PAGE_SIZE
        if (hadNextPageInFlight || _state.value.quizzes.isEmpty()) loadNextPage()
    }

    private fun showDeleted(quizName: String) {
        viewModelScope.launch { _events.send(MyQuizzesEvent.ShowQuizDeleted(quizName)) }
    }

    private fun loadFirstPage() {
        request?.cancel()
        val filter = _state.value.filter
        _state.update {
            it.copy(quizzes = emptyList(), isLoading = true, failure = null, isLoadingNextPage = false, hasNextPageFailed = false)
        }
        request = viewModelScope.launch {
            // A filtered page counts the quizzes of its visibility only, so the number on "All" needs its own request.
            if (filter != MyQuizzesFilter.ALL && _state.value.total == null) launch { loadTotal() }
            when (val answer = quizzes.page(filter, 0)) {
                is Result.Error -> _state.update { it.copy(isLoading = false, failure = answer.error.toLoadFailure()) }
                is Result.Success -> {
                    nextPage = 1
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update {
                        it.copy(
                            quizzes = answer.data.quizzes,
                            isLoading = false,
                            total = if (filter == MyQuizzesFilter.ALL) answer.data.total else it.total,
                        )
                    }
                }
            }
        }
    }

    /** A failure leaves "All" without a number; the next first page asks again. */
    private suspend fun loadTotal() {
        val answer = quizzes.page(MyQuizzesFilter.ALL, 0)
        if (answer is Result.Success) _state.update { it.copy(total = answer.data.total) }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (!hasNextPage || current.isLoading || current.failure != null || request?.isActive == true) return
        _state.update { it.copy(isLoadingNextPage = true, hasNextPageFailed = false) }
        request = viewModelScope.launch {
            when (val answer = quizzes.page(current.filter, nextPage)) {
                is Result.Error -> _state.update { it.copy(isLoadingNextPage = false, hasNextPageFailed = true) }
                is Result.Success -> {
                    nextPage++
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { state ->
                        // A quiz created since the first page shifts the pages by one: the quiz it pushes
                        // to this page is already listed, and a list never holds a quiz twice.
                        val listed = state.quizzes.mapTo(HashSet()) { it.id }
                        state.copy(quizzes = state.quizzes + answer.data.quizzes.filter { it.id !in listed }, isLoadingNextPage = false)
                    }
                }
            }
        }
    }
}
