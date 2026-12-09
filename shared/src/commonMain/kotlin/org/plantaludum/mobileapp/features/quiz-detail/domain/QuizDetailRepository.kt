package org.plantaludum.mobileapp.features.`quiz-detail`.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.explore.domain.Quiz

/** Read-only source of the detail screen; it writes neither Room nor the taxon cache. */
interface QuizDetailRepository {
    suspend fun load(quizId: String): QuizDetailResult
}

sealed interface QuizDetailResult {
    data class Loaded(val detail: QuizDetail) : QuizDetailResult

    /**
     * Offline, for a favorite: the card snapshot stored by the favorites feature. It has one
     * image per species and none of the facts of the information panel.
     */
    data class OfflineSnapshot(val quiz: Quiz) : QuizDetailResult

    /** Unknown quiz, or a quiz the caller may not read: the API does not tell them apart. */
    data object NotFound : QuizDetailResult

    data class Error(val error: DataError.Remote) : QuizDetailResult
}
