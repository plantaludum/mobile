package org.plantaludum.mobileapp.features.`quiz-play`.presentation.history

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
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.toLoadFailure
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.groupByPeriod

/** The finished games of the account, read from the network page after page. Nothing is kept on the device. */
class GameHistoryViewModel(
    private val history: GameHistoryRepository,
    private val calendar: Calendar,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private var games = emptyList<PastGame>()
    private var nextPage = 0
    private var hasNextPage = false
    private var request: Job? = null

    private val _state = MutableStateFlow(GameHistoryState())
    val state: StateFlow<GameHistoryState> = _state.asStateFlow()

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

    fun onAction(action: GameHistoryAction) {
        when (action) {
            GameHistoryAction.OnRetryClick -> loadFirstPage()
            GameHistoryAction.OnNearEnd -> if (!_state.value.hasNextPageFailed) loadNextPage()
            GameHistoryAction.OnRetryNextPageClick -> loadNextPage()
            GameHistoryAction.OnResume -> _state.update { it.copy(groups = grouped()) }
            // Navigation, handled by the screen root.
            GameHistoryAction.OnBackClick, GameHistoryAction.OnExploreClick, is GameHistoryAction.OnGameClick -> Unit
        }
    }

    private fun loadFirstPage() {
        request?.cancel()
        games = emptyList()
        _state.value = GameHistoryState()
        request = viewModelScope.launch {
            when (val answer = history.page(0)) {
                is Result.Error -> _state.update { it.copy(isLoading = false, failure = answer.error.toLoadFailure()) }
                is Result.Success -> {
                    games = answer.data.games
                    nextPage = 1
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { it.copy(groups = grouped(), isLoading = false) }
                }
            }
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (!hasNextPage || current.isLoading || current.failure != null || request?.isActive == true) return
        _state.update { it.copy(isLoadingNextPage = true, hasNextPageFailed = false) }
        request = viewModelScope.launch {
            when (val answer = history.page(nextPage)) {
                is Result.Error -> _state.update { it.copy(isLoadingNextPage = false, hasNextPageFailed = true) }
                is Result.Success -> {
                    // A game finished since the first page shifts the pages by one: the game it pushes
                    // to this page is already listed, and a list never holds a game twice.
                    val listed = games.mapTo(HashSet()) { it.gameId }
                    games = games + answer.data.games.filter { it.gameId !in listed }
                    nextPage++
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { it.copy(groups = grouped(), isLoadingNextPage = false) }
                }
            }
        }
    }

    private fun grouped() = groupByPeriod(games, calendar.now(), calendar.timeZone)
}
