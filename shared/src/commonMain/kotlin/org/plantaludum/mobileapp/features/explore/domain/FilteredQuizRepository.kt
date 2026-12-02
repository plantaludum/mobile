package org.plantaludum.mobileapp.features.explore.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/**
 * Explorer views restricted by a filter or a non-default sort.
 *
 * Network only (FR-009): the feed cache is never read nor written, so an offline filtered view
 * fails with [DataError.Remote] and can offer "See all quizzes" (the cached default feed).
 * Taxon metadata (card reference data) is resolved read-only so cards render like the feed's.
 *
 * [authorId] is resolved by the ViewModel from the signed-in profile and is only used for
 * [QuizOrigin.MINE].
 */
interface FilteredQuizRepository {
    suspend fun getQuizzes(
        filters: QuizFilters,
        authorId: String?,
        page: Int = 0,
        size: Int = QuizRepository.DEFAULT_PAGE_SIZE,
    ): Result<QuizPage, DataError.Remote>
}
