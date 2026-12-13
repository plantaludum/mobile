package org.plantaludum.mobileapp.features.`species-select`.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_DEBOUNCE_MILLIS
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_MAX_QUERY_LENGTH
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_MIN_TERM_LENGTH
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository

/**
 * Species search and selection, on the pattern of the quiz search (EXP-02A): one request per
 * typing pause, nothing below the threshold, and a token that drops the answer of an outdated
 * request. The server excludes [excludedTaxonIds] (the draft) from every page, so nothing is
 * filtered here.
 */
class SpeciesSelectViewModel(
    private val repository: SpeciesSearchRepository,
    private val excludedTaxonIds: List<String>,
    remainingSlots: Int,
) : ViewModel() {

    private val _state = MutableStateFlow(SpeciesSelectState(remainingSlots = remainingSlots.coerceAtLeast(0)))
    val state: StateFlow<SpeciesSelectState> = _state.asStateFlow()

    private val _events = Channel<SpeciesSelectEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var debounceJob: Job? = null
    private var searchJob: Job? = null

    /** Identifies the only request whose answer may still be applied. */
    private var requestToken = 0

    fun onAction(action: SpeciesSelectAction) {
        when (action) {
            is SpeciesSelectAction.OnQueryChange -> onQueryChange(action.query)
            is SpeciesSelectAction.OnToggle -> toggle(action.candidate.taxonId)
            SpeciesSelectAction.OnLoadMore -> loadNextPage()
            SpeciesSelectAction.OnRetry -> retry()
            SpeciesSelectAction.OnConfirm -> confirm()
            SpeciesSelectAction.OnCancel -> viewModelScope.launch { _events.send(SpeciesSelectEvent.Cancelled) }
        }
    }

    private fun onQueryChange(rawQuery: String) {
        val query = rawQuery.take(SPECIES_MAX_QUERY_LENGTH)
        val term = query.trim()
        if (term == _state.value.term && !_state.value.hasPendingFailure()) {
            // Only spaces changed around the same term: the results on screen already answer it.
            debounceJob?.cancel()
            _state.update { it.copy(query = query) }
            return
        }

        debounceJob?.cancel()
        searchJob?.cancel()
        requestToken++

        if (term.length < SPECIES_MIN_TERM_LENGTH) {
            _state.update {
                it.copy(
                    query = query, term = null, results = emptyList(), isLoading = false, isLoadingMore = false,
                    page = 0, hasMore = false, error = null, loadMoreError = false, hasLoaded = false,
                )
            }
            return
        }

        // The current list stays visible during the pause, then the new answer replaces it.
        _state.update { it.copy(query = query) }
        debounceJob = viewModelScope.launch {
            delay(SPECIES_DEBOUNCE_MILLIS)
            searchFirstPage(term)
        }
    }

    private fun SpeciesSelectState.hasPendingFailure() = error != null

    private fun searchFirstPage(term: String) {
        val token = ++requestToken
        _state.update {
            it.copy(term = term, isLoading = true, isLoadingMore = false, error = null, loadMoreError = false)
        }
        searchJob = viewModelScope.launch {
            val result = repository.search(term, excludedTaxonIds, page = 0)
            if (token != requestToken) return@launch
            when (result) {
                is Result.Success -> _state.update {
                    it.copy(
                        results = result.data.items.distinctBy { candidate -> candidate.taxonId },
                        page = result.data.page,
                        hasMore = result.data.hasMore,
                        isLoading = false,
                        hasLoaded = true,
                    )
                }
                is Result.Error -> {
                    Logger.w { "Species search failed for \"$term\": ${result.error}" }
                    _state.update { it.copy(results = emptyList(), isLoading = false, error = result.error, hasLoaded = false) }
                }
            }
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        val term = current.term ?: return
        if (!current.hasMore || current.isLoading || current.isLoadingMore) return
        val token = requestToken
        _state.update { it.copy(isLoadingMore = true, loadMoreError = false) }
        searchJob = viewModelScope.launch {
            val result = repository.search(term, excludedTaxonIds, page = current.page + 1)
            if (token != requestToken) return@launch
            when (result) {
                is Result.Success -> _state.update { state ->
                    val known = state.results.mapTo(mutableSetOf()) { it.taxonId }
                    state.copy(
                        results = state.results + result.data.items.filter { it.taxonId !in known },
                        page = result.data.page,
                        hasMore = result.data.hasMore,
                        isLoadingMore = false,
                    )
                }
                // The results already on screen stay: only the footer offers a retry.
                is Result.Error -> _state.update { it.copy(isLoadingMore = false, loadMoreError = true) }
            }
        }
    }

    private fun retry() {
        val current = _state.value
        when {
            current.loadMoreError -> loadNextPage()
            current.error != null -> current.term?.let(::searchFirstPage)
        }
    }

    private fun toggle(taxonId: String) = _state.update { state ->
        val alreadySelected = state.selected.any { it.taxonId == taxonId }
        when {
            alreadySelected -> state.copy(selected = state.selected.filterNot { it.taxonId == taxonId })
            state.isAtCapacity -> state
            else -> state.results.firstOrNull { it.taxonId == taxonId }
                ?.let { state.copy(selected = state.selected + it) }
                ?: state
        }
    }

    private fun confirm() {
        val selected = _state.value.selected
        if (selected.isEmpty()) return
        viewModelScope.launch { _events.send(SpeciesSelectEvent.Confirmed(selected)) }
    }
}
