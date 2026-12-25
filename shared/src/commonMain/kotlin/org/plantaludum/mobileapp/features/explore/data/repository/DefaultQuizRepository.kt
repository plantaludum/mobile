package org.plantaludum.mobileapp.features.explore.data.repository

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.languages
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.network.QuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy

@OptIn(ExperimentalTime::class)
class DefaultQuizRepository(
    private val quizRemoteDataSource: QuizRemoteDataSource,
    private val quizLocalDataSource: QuizLocalDataSource,
    private val taxonMetadataResolver: TaxonMetadataResolver,
    private val deviceLanguage: DeviceLanguage,
    private val taxonCachePolicy: TaxonCachePolicy = TaxonCachePolicy(),
    private val timeProvider: TimeProvider = TimeProvider { Clock.System.now().toEpochMilliseconds() },
) : QuizRepository {

    // Network first: on success the page (plus every page loaded so far) is cached; on a
    // network error the cache answers page by page (best-effort offline).
    override suspend fun getQuizzes(
        page: Int,
        size: Int,
    ): Result<QuizPage, DataError.Remote> {
        // Read before the request so that the cache marker matches the languages sent with it.
        val languages = deviceLanguage.languages()
        return when (val remote = quizRemoteDataSource.getFeed(page, size)) {
            is Result.Success -> {
                val now = timeProvider.nowMillis()
                val taxons = taxonMetadataResolver.resolve(
                    species = remote.data.items.flatMap { it.species },
                    now = now,
                    policy = taxonCachePolicy,
                    languages = languages,
                )
                val quizzes = remote.data.items.map { it.toQuiz(taxons) }

                // Pages accumulate in the cache so an offline reopen can scroll what was seen.
                if (page == 0) {
                    quizLocalDataSource.replaceFeed(quizzes, taxons.values.toList(), now, taxonCachePolicy)
                } else {
                    quizLocalDataSource.addFeedPage(quizzes, page * size, taxons.values.toList(), now, taxonCachePolicy)
                }

                Result.Success(QuizPage(quizzes, remote.data.page, remote.data.totalPages))
            }

            is Result.Error -> {
                val cached = quizLocalDataSource.getCachedQuizzes()
                if (cached.isEmpty()) {
                    remote
                } else {
                    val totalPages = if (size <= 0) 0 else (cached.size + size - 1) / size
                    Result.Success(
                        QuizPage(
                            quizzes = cached.drop(page * size).take(size),
                            page = page,
                            totalPages = totalPages,
                            isFromCache = true,
                        )
                    )
                }
            }
        }
    }
}
