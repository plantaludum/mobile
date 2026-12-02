package org.plantaludum.mobileapp.features.search.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository

/**
 * Quiz search over the accessible catalogue: full-text on the quiz title, optionally restricted
 * by origin and ordered by an explicit sort.
 *
 * Network only: the Explorer feed cache is never read nor written, so an offline search fails
 * with [DataError.Remote] instead of presenting cached feed quizzes as results. Taxon metadata
 * (card reference data) is resolved read-only so result cards render like the feed ones.
 */
interface SearchQuizRepository {
    suspend fun searchQuizzes(
        name: String,
        filters: QuizFilters = QuizFilters.SearchDefault,
        authorId: String? = null,
        page: Int = 0,
        size: Int = QuizRepository.DEFAULT_PAGE_SIZE,
    ): Result<QuizPage, DataError.Remote>
}
