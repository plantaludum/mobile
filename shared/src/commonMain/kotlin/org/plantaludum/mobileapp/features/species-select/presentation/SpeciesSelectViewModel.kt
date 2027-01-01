package org.plantaludum.mobileapp.features.`species-select`.presentation

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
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
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.features.`species-select`.domain.PreviewStatus
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_DEBOUNCE_MILLIS
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_MAX_QUERY_LENGTH
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_MIN_TERM_LENGTH
import org.plantaludum.mobileapp.features.`species-select`.domain.SPECIES_PREVIEW_RETRY_DELAYS_MILLIS
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesPreview
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository

/**
 * Species search and selection, on the pattern of the quiz search: one request per
 * typing pause, nothing below the threshold, and a token that drops the answer of an outdated
 * request. The server excludes [excludedTaxonIds] (the draft) from every page, so nothing is
 * filtered here.
 */
class SpeciesSelectViewModel(
    private val repository: SpeciesSearchRepository,
    private val userPreferences: UserPreferences,
    private val excludedTaxonIds: List<String>,
    remainingSlots: Int,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private val _state = MutableStateFlow(SpeciesSelectState(remainingSlots = remainingSlots.coerceAtLeast(0)))
    val state: StateFlow<SpeciesSelectState> = _state.asStateFlow()

    private val _events = Channel<SpeciesSelectEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var debounceJob: Job? = null
    private var searchJob: Job? = null

    /** Identifies the only request whose answer may still be applied. */
    private var requestToken = 0

    /** One job per page that still has pending previews. */
    private val previewJobs = mutableListOf<Job>()

    init {
        viewModelScope.launch { userPreferences.showSpeciesPhotos.collect(::applyShowPhotos) }
        viewModelScope.launch { connection.restored.collect { retry() } }
    }

    fun onAction(action: SpeciesSelectAction) {
        when (action) {
            is SpeciesSelectAction.OnQueryChange -> onQueryChange(action.query)
            is SpeciesSelectAction.OnToggle -> toggle(action.candidate.taxonId)
            SpeciesSelectAction.OnTogglePhotos -> viewModelScope.launch {
                userPreferences.setShowSpeciesPhotos(!_state.value.showPhotos)
            }
            SpeciesSelectAction.OnLoadMore -> loadNextPage()
            SpeciesSelectAction.OnRetry -> retry()
            SpeciesSelectAction.OnConfirm -> confirm()
            SpeciesSelectAction.OnCancel -> viewModelScope.launch { _events.send(SpeciesSelectEvent.Cancelled) }
            is SpeciesSelectAction.OnSpeciesDetailClick -> Unit
        }
    }

    private fun onQueryChange(rawQuery: String) {
        val query = rawQuery.take(SPECIES_MAX_QUERY_LENGTH)
        val term = query.trim()
        if (term == _state.value.term && !_state.value.hasPendingFailure()
            && !_state.value.isLoading && !_state.value.isLoadingMore) {
            // The settled screen already answers this term (only spaces changed, or an edit was undone).
            // A loading screen takes the normal path, because a cancelled request never clears its flag.
            debounceJob?.cancel()
            _state.update { it.copy(query = query) }
            return
        }

        debounceJob?.cancel()
        searchJob?.cancel()
        requestToken++

        if (term.length < SPECIES_MIN_TERM_LENGTH) {
            cancelPreviews()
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
        searchJob?.cancel()
        cancelPreviews()
        val includePreview = _state.value.showPhotos
        _state.update {
            it.copy(term = term, isLoading = true, isLoadingMore = false, error = null, loadMoreError = false)
        }
        searchJob = viewModelScope.launch {
            val result = repository.search(term, excludedTaxonIds, page = 0, includePreview = includePreview)
            if (token != requestToken) return@launch
            when (result) {
                is Result.Success -> {
                    val items = result.data.items.distinctBy { it.taxonId }
                    _state.update {
                        it.copy(
                            results = items,
                            page = result.data.page,
                            hasMore = result.data.hasMore,
                            isLoading = false,
                            hasLoaded = true,
                            resultsGeneration = it.resultsGeneration + 1,
                        )
                    }
                    followPendingPreviews(items)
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
            val result = repository.search(term, excludedTaxonIds, page = current.page + 1, includePreview = current.showPhotos)
            if (token != requestToken) return@launch
            when (result) {
                is Result.Success -> {
                    val known = _state.value.results.mapTo(mutableSetOf()) { it.taxonId }
                    val added = result.data.items.filter { it.taxonId !in known }
                    _state.update {
                        it.copy(
                            results = it.results + added,
                            page = result.data.page,
                            hasMore = result.data.hasMore,
                            isLoadingMore = false,
                        )
                    }
                    followPendingPreviews(added)
                }
                // The results already on screen stay: only the footer offers a retry.
                is Result.Error -> _state.update { it.copy(isLoadingMore = false, loadMoreError = true) }
            }
        }
    }

    private fun applyShowPhotos(show: Boolean) {
        if (show == _state.value.showPhotos) return
        _state.update { it.copy(showPhotos = show) }
        if (!show) {
            cancelPreviews()
            return
        }
        // The pages on screen may have been asked without images, so the term is searched again.
        _state.value.term?.let(::searchFirstPage)
    }

    /** Asks again for the pending previews of one page. A card is only completed, never moved or removed. */
    private fun followPendingPreviews(page: List<SpeciesCandidate>) {
        if (!_state.value.showPhotos) return
        var pending = page.filter { it.previewStatus == PreviewStatus.PENDING }.map { it.taxonId }
        if (pending.isEmpty()) return
        previewJobs += viewModelScope.launch {
            for (wait in SPECIES_PREVIEW_RETRY_DELAYS_MILLIS) {
                delay(wait)
                // A failed attempt changes nothing on screen: the next one asks again.
                val previews = (repository.previews(pending) as? Result.Success)?.data ?: continue
                applyPreviews(previews)
                val settled = previews.filter { it.status != PreviewStatus.PENDING }.mapTo(mutableSetOf()) { it.taxonId }
                pending = pending.filterNot { it in settled }
                if (pending.isEmpty()) return@launch
            }
            applyPreviews(pending.map { SpeciesPreview(it, PreviewStatus.UNAVAILABLE, photo = null) })
        }
    }

    private fun applyPreviews(previews: List<SpeciesPreview>) = _state.update { state ->
        val byId = previews.associateBy { it.taxonId }
        state.copy(
            results = state.results.map { candidate ->
                byId[candidate.taxonId]?.let { candidate.copy(photo = it.photo, previewStatus = it.status) } ?: candidate
            },
        )
    }

    private fun cancelPreviews() {
        previewJobs.forEach { it.cancel() }
        previewJobs.clear()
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
