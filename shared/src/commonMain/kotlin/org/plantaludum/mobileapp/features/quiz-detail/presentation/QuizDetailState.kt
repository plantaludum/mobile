package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.explore.domain.Quiz

/** Retries of a detail with PENDING species, silent and spaced, before giving up (FR-014). */
internal const val MAX_PENDING_RETRIES = 3

sealed interface QuizDetailState {
    data object Loading : QuizDetailState

    data class Content(
        val detail: QuizDetail,
        val isFavorite: Boolean,
        /** Retries already made for PENDING species. */
        val pendingRetries: Int = 0,
    ) : QuizDetailState {
        /**
         * Once the retries are spent, a species still PENDING is shown as unavailable. This is a
         * display rule only; the next load starts again from the API answer.
         */
        val displayedSpecies: List<QuizDetailSpecies>
            get() = if (pendingRetries < MAX_PENDING_RETRIES) detail.species else detail.species.map {
                if (it.availability == ObservationsAvailability.PENDING) it.copy(availability = ObservationsAvailability.UNAVAILABLE) else it
            }
    }

    /** Offline favorite: names and one image per species, no information panel. */
    data class Snapshot(val quiz: Quiz, val isFavorite: Boolean) : QuizDetailState

    data object NotFound : QuizDetailState

    data class Error(val error: DataError.Remote) : QuizDetailState
}

sealed interface QuizDetailAction {
    data object OnRetry : QuizDetailAction
    data object OnToggleFavorite : QuizDetailAction
    data object OnPlayClick : QuizDetailAction
    data object OnBack : QuizDetailAction
}

/** One-shot effects for the screen. */
sealed interface QuizDetailEvent {
    /** "Start a game" while the game flow does not exist yet. */
    data object ShowComingSoon : QuizDetailEvent
}
