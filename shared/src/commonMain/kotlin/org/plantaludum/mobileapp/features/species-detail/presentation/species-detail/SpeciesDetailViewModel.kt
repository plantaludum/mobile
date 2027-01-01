package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailResult

/**
 * Detail screen of one species. The screen is shown as soon as the taxon is read; the names, the
 * description and the photos are read together after it and each fills its own part. While the
 * API still fetches the photos of a species that has none, the photos are read again silently,
 * at most [MAX_PHOTOS_RETRIES] times, [PHOTOS_RETRY_DELAY_MS] after the previous answer. These
 * reads stop when photos arrive, when one fails, or when the screen goes away, because they live
 * in [viewModelScope].
 */
class SpeciesDetailViewModel(
    private val taxonId: String,
    private val repository: SpeciesDetailRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<SpeciesDetailState>(SpeciesDetailState.Loading)
    val state: StateFlow<SpeciesDetailState> = _state.asStateFlow()

    /** The reads of the current load. A new load cancels them all, and the screen going away too. */
    private var reads: CoroutineScope? = null

    init {
        load()
    }

    fun onAction(action: SpeciesDetailAction) {
        when (action) {
            SpeciesDetailAction.OnRetry -> load()
            SpeciesDetailAction.OnRetryParts -> retryFailedParts()
            is SpeciesDetailAction.OnLineClick -> updateContent { copy(sourcesOf = action.line) }
            SpeciesDetailAction.OnSourcesDismissed -> updateContent { copy(sourcesOf = null) }
            // Navigation belongs to the screen root.
            SpeciesDetailAction.OnBack, SpeciesDetailAction.OnPhotoClick, is SpeciesDetailAction.OnLookAlikeClick -> Unit
        }
    }

    private fun load() {
        reads?.cancel()
        _state.value = SpeciesDetailState.Loading
        // A supervisor stays active after its reads end, so that a retry of the failed parts can join it.
        val scope = CoroutineScope(viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext[Job]))
        reads = scope
        scope.launch {
            when (val result = repository.taxon(taxonId)) {
                is Result.Error -> _state.value = when (result.error) {
                    SpeciesDetailError.NotFound -> SpeciesDetailState.NotFound
                    else -> SpeciesDetailState.Error(result.error)
                }
                is Result.Success -> {
                    _state.value = SpeciesDetailState.Content(taxon = result.data.value, isFromDevice = result.data.fromDevice)
                    scope.loadNames()
                    scope.loadDescription()
                    scope.loadPhotos()
                }
            }
        }
    }

    private fun retryFailedParts() {
        val content = _state.value as? SpeciesDetailState.Content ?: return
        val scope = reads ?: return
        if (content.names is SpeciesPart.Failed) {
            updateContent { copy(names = SpeciesPart.Loading) }
            scope.loadNames()
        }
        if (content.description is SpeciesPart.Failed) {
            updateContent { copy(description = SpeciesPart.Loading) }
            scope.loadDescription()
        }
        if (content.photos is SpeciesPhotos.Failed) {
            updateContent { copy(photos = SpeciesPhotos.Loading) }
            scope.loadPhotos()
        }
    }

    private fun CoroutineScope.loadNames() = launch {
        val part = repository.vernacularNames(taxonId).toPart()
        updateContent { copy(names = part.first, isFromDevice = isFromDevice || part.second) }
    }

    private fun CoroutineScope.loadDescription() = launch {
        val part = repository.description(taxonId).toPart()
        updateContent { copy(description = part.first, isFromDevice = isFromDevice || part.second) }
    }

    private fun CoroutineScope.loadPhotos() = launch {
        var retries = 0
        while (true) {
            val read = when (val result = repository.photos(taxonId)) {
                is Result.Success -> result.data
                is Result.Error -> {
                    // A silent read that fails ends as a species without photos: the first read did answer.
                    updateContent { copy(photos = if (retries == 0) SpeciesPhotos.Failed else SpeciesPhotos.None) }
                    return@launch
                }
            }
            val page = read.value
            if (page.items.isNotEmpty()) {
                updateContent { copy(photos = SpeciesPhotos.Loaded(page), isFromDevice = isFromDevice || read.fromDevice) }
                return@launch
            }
            if (!page.pending || read.fromDevice || retries == MAX_PHOTOS_RETRIES) {
                updateContent { copy(photos = SpeciesPhotos.None, isFromDevice = isFromDevice || read.fromDevice) }
                return@launch
            }
            delay(PHOTOS_RETRY_DELAY_MS)
            retries++
        }
    }

    private fun <T> SpeciesDetailResult<T>.toPart(): Pair<SpeciesPart<T>, Boolean> = when (this) {
        is Result.Success -> SpeciesPart.Loaded(data.value) to data.fromDevice
        is Result.Error -> SpeciesPart.Failed to false
    }

    private fun updateContent(change: SpeciesDetailState.Content.() -> SpeciesDetailState.Content) =
        _state.update { (it as? SpeciesDetailState.Content)?.change() ?: it }
}
