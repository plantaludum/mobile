package org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`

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
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcesRepository

/** The sources of the photos, read from the network page after page. Nothing is kept on the device. */
class PhotoCreditsViewModel(
    private val repository: PhotoSourcesRepository,
) : ViewModel() {

    private var nextPage = 0
    private var hasNextPage = false

    // One request of the list at a time, so that two answers never add the same page twice.
    private var request: Job? = null

    private val _state = MutableStateFlow(PhotoCreditsState())
    val state: StateFlow<PhotoCreditsState> = _state.asStateFlow()

    init {
        loadFirstPage()
    }

    fun onAction(action: PhotoCreditsAction) {
        when (action) {
            PhotoCreditsAction.OnRetryClick -> if (_state.value.failure != null) loadFirstPage()
            PhotoCreditsAction.OnNearEnd -> if (!_state.value.hasNextPageFailed) loadNextPage()
            PhotoCreditsAction.OnRetryNextPageClick -> loadNextPage()
            // Navigation and links, handled by the screen root.
            PhotoCreditsAction.OnBackClick, PhotoCreditsAction.OnGbifClick, is PhotoCreditsAction.OnSourceClick -> Unit
        }
    }

    private fun loadFirstPage() {
        if (request?.isActive == true) return
        _state.value = PhotoCreditsState(isLoading = true)
        request = viewModelScope.launch {
            when (val answer = repository.page(0)) {
                is Result.Error -> _state.update { it.copy(isLoading = false, failure = answer.error.toLoadFailure()) }
                is Result.Success -> {
                    nextPage = 1
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { it.copy(sources = answer.data.sources, isLoading = false) }
                }
            }
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (!hasNextPage || current.isLoading || current.failure != null || request?.isActive == true) return
        _state.update { it.copy(isLoadingNextPage = true, hasNextPageFailed = false) }
        request = viewModelScope.launch {
            when (val answer = repository.page(nextPage)) {
                is Result.Error -> _state.update { it.copy(isLoadingNextPage = false, hasNextPageFailed = true) }
                is Result.Success -> {
                    nextPage++
                    hasNextPage = nextPage < answer.data.totalPages
                    _state.update { state ->
                        // A dataset that got its first photo since the first page shifts the pages by one:
                        // the source it pushes to this page is already listed, and the list holds it once.
                        val listed = state.sources.mapTo(HashSet()) { it.datasetKey }
                        state.copy(sources = state.sources + answer.data.sources.filter { it.datasetKey !in listed }, isLoadingNextPage = false)
                    }
                }
            }
        }
    }
}
