package org.plantaludum.mobileapp.features.explore.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/** One page of the explore list, mirroring the API's paginated envelope. */
data class QuizPage(
    val quizzes: List<Quiz>,
    val page: Int,
    val totalPages: Int,
    /** True when the page was served from the local cache because the network failed. */
    val isFromCache: Boolean = false,
)

interface QuizRepository {
    /**
     * Loads [size] quizzes at zero-based [page], ordered `createdAt DESC, id ASC`.
     *
     * Network first; on failure a non-empty cache is served page by page (best-effort
     * offline). An error is returned only when no cache can answer.
     */
    suspend fun getQuizzes(page: Int = 0, size: Int = DEFAULT_PAGE_SIZE): Result<QuizPage, DataError.Remote>

    /**
     * Searches the accessible catalogue by quiz title (EXP-02A, Q1=B: title only).
     *
     * Network only: the Explorer feed cache is never read or written (FR-014), so an offline
     * search fails with [DataError.Remote] instead of presenting cached feed quizzes as
     * results. Taxon metadata (card reference data) is still resolved read-only so result
     * cards render like the Explorer ones.
     */
    suspend fun searchQuizzes(
        name: String,
        page: Int = 0,
        size: Int = DEFAULT_PAGE_SIZE,
    ): Result<QuizPage, DataError.Remote>

    companion object {
        const val DEFAULT_PAGE_SIZE = 20
    }
}
