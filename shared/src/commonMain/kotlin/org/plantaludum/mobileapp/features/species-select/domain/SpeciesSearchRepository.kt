package org.plantaludum.mobileapp.features.`species-select`.domain

import org.plantaludum.mobileapp.core.domain.Error
import org.plantaludum.mobileapp.core.domain.Result

/**
 * Results per search page. "For now, 5 results per page" is a product decision (spec 008, Q5),
 * distinct from the 20 of the quiz feed and search.
 */
const val SPECIES_PAGE_SIZE = 5

/**
 * The search pattern of the quiz search (EXP-02A, `SearchState`): the same threshold, pause and
 * length bound. The values are repeated rather than shared because the two screens may diverge.
 */
const val SPECIES_MIN_TERM_LENGTH = 2
const val SPECIES_DEBOUNCE_MILLIS = 300L
const val SPECIES_MAX_QUERY_LENGTH = 100

/** The photo of a species card, with what the licence requires the app to show. */
data class MediaUi(
    val url: String,
    val attributionText: String,
    val licenseType: String,
)

/**
 * A taxon found by the search. [scientificNameFull] carries the authorship, which the mockup
 * shows ("Papaver dubium L."). [photo] is the one preview image the API serves; null when the
 * server has no cached image for the taxon yet.
 */
data class SpeciesCandidate(
    val taxonId: String,
    val scientificNameFull: String,
    val vernacularName: String?,
    val photo: MediaUi?,
) {
    /** Same rule as the feed cards: the French name when known, otherwise the scientific name. */
    val displayName: String
        get() = vernacularName?.takeIf { it.isNotBlank() } ?: scientificNameFull
}

data class SpeciesPage(
    val items: List<SpeciesCandidate>,
    val page: Int,
    val totalElements: Long,
    val hasMore: Boolean,
)

sealed interface SpeciesSearchError : Error {
    /** No answer from the server: no connection or a timeout. */
    data object Network : SpeciesSearchError

    /** A 5xx answer. */
    data object Server : SpeciesSearchError

    /** A 400: the screen let through a term or an exclusion the server refuses. */
    data object Validation : SpeciesSearchError

    /** A 401 or 403: the session expired, which is not the same as "no species found". */
    data object Auth : SpeciesSearchError

    data object Unknown : SpeciesSearchError
}

interface SpeciesSearchRepository {
    /** One page of registered taxa matching [term], without the [excludeTaxonIds]. */
    suspend fun search(term: String, excludeTaxonIds: List<String>, page: Int): Result<SpeciesPage, SpeciesSearchError>
}
