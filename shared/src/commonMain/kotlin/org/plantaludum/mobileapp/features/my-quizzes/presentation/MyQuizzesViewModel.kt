package org.plantaludum.mobileapp.features.`my-quizzes`.presentation

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.toLoadFailure
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository

/** The quizzes of the signed-in user, read from the network page after page. Nothing is kept on the device. */
class MyQuizzesViewModel(
    private val quizzes: MyQuizzesRepository,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private var nextPage = 0
    private var hasNextPage = false

    // One request of the list at a time. Selecting a filter cancels the request of the former one,
    // so that its late answer never lists quizzes under the new filter.
    private var request: Job? = null

    private val _state = MutableStateFlow(MyQuizzesState())
    val state: StateFlow<MyQuizzesState> = _state.asStateFlow()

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
            MyQuizzesAction.OnQuizCreated -> {
                // The number on "All" is out of date: it is read again with the list.
                _state.update { it.copy(total = null) }
                loadFirstPage()
            }
            // Navigation, handled by the screen root.
            MyQuizzesAction.OnBackClick, MyQuizzesAction.OnCreateClick, is MyQuizzesAction.OnQuizClick -> Unit
        }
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
