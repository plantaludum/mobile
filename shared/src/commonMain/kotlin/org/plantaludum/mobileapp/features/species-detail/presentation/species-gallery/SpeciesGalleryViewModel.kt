package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhotosPage

/** Photos left after the one shown in full screen when the next page is asked for. */
private const val FULL_SCREEN_NEXT_PAGE_THRESHOLD = 3

/**
 * Photo gallery of the species [taxonId]: its photos page after page, in a grid or in a list, and
 * the photo shown in full screen over them. The taxon is read only to name the gallery, so its
 * failure leaves the photos shown.
 */
class SpeciesGalleryViewModel(
    private val taxonId: String,
    private val repository: SpeciesDetailRepository,
) : ViewModel() {

    private var nextPage = 0
    private var hasNextPage = false

    // One request of the photos at a time, so that two answers never add the same page twice.
    private var request: Job? = null

    private val _state = MutableStateFlow(SpeciesGalleryState())
    val state: StateFlow<SpeciesGalleryState> = _state.asStateFlow()

    init {
        loadTaxon()
        loadFirstPage()
    }

    fun onAction(action: SpeciesGalleryAction) {
        when (action) {
            SpeciesGalleryAction.OnRetry -> {
                if (_state.value.taxon == null) loadTaxon()
                loadFirstPage()
            }
            SpeciesGalleryAction.OnNearEnd -> if (!_state.value.hasNextPageFailed) loadNextPage()
            SpeciesGalleryAction.OnRetryNextPage -> loadNextPage()
            SpeciesGalleryAction.OnLayoutToggle -> _state.update {
                it.copy(layout = if (it.layout == SpeciesGalleryLayout.GRID) SpeciesGalleryLayout.LIST else SpeciesGalleryLayout.GRID)
            }
            is SpeciesGalleryAction.OnPhotoClick -> showPhoto(action.index)
            is SpeciesGalleryAction.OnPhotoShown -> if (_state.value.shownPhoto != null) showPhoto(action.index)
            SpeciesGalleryAction.OnPhotoClosed -> _state.update { it.copy(shownPhoto = null, position = it.shownPhoto ?: it.position) }
            // Navigation belongs to the screen root.
            SpeciesGalleryAction.OnBack -> Unit
        }
    }

    private fun showPhoto(index: Int) {
        val photos = _state.value.photos
        if (index !in photos.indices) return
        _state.update { it.copy(shownPhoto = index) }
        if (index >= photos.size - 1 - FULL_SCREEN_NEXT_PAGE_THRESHOLD && !_state.value.hasNextPageFailed) loadNextPage()
    }

    private fun loadTaxon() {
        viewModelScope.launch {
            val answer = repository.taxon(taxonId)
            if (answer is Result.Success) _state.update { it.copy(taxon = answer.data.value) }
        }
    }

    private fun loadFirstPage() {
        if (request?.isActive == true) return
        _state.update {
            it.copy(photos = emptyList(), totalPhotos = 0, isLoading = true, failure = null, isLoadingNextPage = false, hasNextPageFailed = false, shownPhoto = null, position = 0)
        }
        request = viewModelScope.launch {
            when (val answer = repository.photosPage(taxonId, 0)) {
                is Result.Error -> _state.update { it.copy(isLoading = false, failure = answer.error) }
                is Result.Success -> {
                    val page = answer.data.value
                    nextPage = 1
                    hasNextPage = nextPage < page.totalPages
                    _state.update { it.copy(photos = page.items, totalPhotos = page.total(page.items.size), isLoading = false) }
                }
            }
        }
    }

    private fun loadNextPage() {
        val current = _state.value
        if (!hasNextPage || current.isLoading || current.failure != null || request?.isActive == true) return
        _state.update { it.copy(isLoadingNextPage = true, hasNextPageFailed = false) }
        request = viewModelScope.launch {
            when (val answer = repository.photosPage(taxonId, nextPage)) {
                is Result.Error -> _state.update { it.copy(isLoadingNextPage = false, hasNextPageFailed = true) }
                is Result.Success -> {
                    val page = answer.data.value
                    nextPage++
                    hasNextPage = nextPage < page.totalPages
                    _state.update { state ->
                        // Photos fetched since the first page shift the pages: a photo they push to this
                        // page is already shown, and the gallery never holds a photo twice.
                        val shown = state.photos.mapTo(HashSet()) { it.id }
                        val photos = state.photos + page.items.filter { it.id !in shown }
                        state.copy(photos = photos, totalPhotos = page.total(photos.size), isLoadingNextPage = false)
                    }
                }
            }
        }
    }

    /** The total the API counts, never under the [loaded] photos. */
    private fun SpeciesPhotosPage.total(loaded: Int): Int = totalElements.coerceIn(loaded.toLong(), Int.MAX_VALUE.toLong()).toInt()
}
