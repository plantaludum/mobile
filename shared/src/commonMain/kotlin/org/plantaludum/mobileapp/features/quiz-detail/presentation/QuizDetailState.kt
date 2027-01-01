package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizDeletion
import org.plantaludum.mobileapp.features.explore.domain.Quiz

/** Retries of a detail with PENDING species, silent and spaced, before giving up. */
internal const val MAX_PENDING_RETRIES = 3

sealed interface QuizDetailState {
    data object Loading : QuizDetailState

    data class Content(
        val detail: QuizDetail,
        val isFavorite: Boolean,
        /** Retries already made for PENDING species. */
        val pendingRetries: Int = 0,
        /** The signed-in account wrote this quiz, so it can edit and delete it. */
        val isOwn: Boolean = false,
        /** The deletion asked from the menu; null when its dialog is closed. */
        val deletion: QuizDeletion? = null,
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

    /** "Edit" of the author menu: opens the edit form. */
    data object OnEditClick : QuizDetailAction

    /** "Delete" of the author menu: asks for a confirmation. */
    data object OnDeleteClick : QuizDetailAction
    data object OnDeleteConfirmed : QuizDetailAction
    data object OnDeleteDismissed : QuizDetailAction

    /** The screen is shown again after the quiz was edited. */
    data object OnQuizChanged : QuizDetailAction

    /** A tap on "By {author}": opens the profile of the author. */
    data class OnAuthorClick(val authorId: String, val authorName: String) : QuizDetailAction

    /** A tap on the names of a species: opens the page of the species. */
    data class OnSpeciesClick(val taxonId: String) : QuizDetailAction
}

/** One-shot effects for the screen. */
sealed interface QuizDetailEvent {
    /** "Start a game" on a quiz loaded from the API: the game settings open over the detail. */
    data object OpenGameSettings : QuizDetailEvent

    /** "Start a game" on the offline snapshot of a favorite, which has too few photos for a game. */
    data object ShowConnectionNeeded : QuizDetailEvent

    /** The quiz no longer exists: the detail closes, and the screen under it names the quiz. */
    data class Deleted(val quizName: String) : QuizDetailEvent
}
