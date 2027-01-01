package org.plantaludum.mobileapp.features.`species-select`.presentation

import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError

/**
 * The species-adding screen. It only adds: the species already in the draft are excluded by the
 * server and never shown, so [selected] always starts empty.
 */
data class SpeciesSelectState(
    /** What the field shows, untrimmed. */
    val query: String = "",
    /** The term of the results on screen; null below the threshold (the invitation state). */
    val term: String? = null,
    val results: List<SpeciesCandidate> = emptyList(),
    /** In selection order, which becomes the order of the species in the quiz. */
    val selected: List<SpeciesCandidate> = emptyList(),
    /** Species the draft can still take; the selection never goes beyond it. */
    val remainingSlots: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val page: Int = 0,
    val hasMore: Boolean = false,
    val error: SpeciesSearchError? = null,
    val loadMoreError: Boolean = false,
    val hasLoaded: Boolean = false,
    /** The remembered "Photo" toggle. */
    val showPhotos: Boolean = true,
    /** Grows each time the first page of a term replaces the list, which sends the list back to its top. */
    val resultsGeneration: Int = 0,
) {
    val selectedIds: Set<String> get() = selected.mapTo(mutableSetOf()) { it.taxonId }

    val isAtCapacity: Boolean get() = selected.size >= remainingSlots

    val canConfirm: Boolean get() = selected.isNotEmpty()

    /** A selected card can always be unselected; another one only while there is room. */
    fun isSelectable(candidate: SpeciesCandidate): Boolean = candidate.taxonId in selectedIds || !isAtCapacity

    /** "No species found" is shown only for a successful search, never for a failure. */
    val isEmptyResult: Boolean get() = hasLoaded && error == null && results.isEmpty()
}

sealed interface SpeciesSelectAction {
    data class OnQueryChange(val query: String) : SpeciesSelectAction
    data class OnToggle(val candidate: SpeciesCandidate) : SpeciesSelectAction

    /** The detail control of a card: opens the page of the species, without changing the selection. */
    data class OnSpeciesDetailClick(val taxonId: String) : SpeciesSelectAction
    data object OnTogglePhotos : SpeciesSelectAction
    data object OnLoadMore : SpeciesSelectAction
    data object OnRetry : SpeciesSelectAction
    data object OnConfirm : SpeciesSelectAction
    data object OnCancel : SpeciesSelectAction
}

sealed interface SpeciesSelectEvent {
    data class Confirmed(val species: List<SpeciesCandidate>) : SpeciesSelectEvent
    data object Cancelled : SpeciesSelectEvent
}
