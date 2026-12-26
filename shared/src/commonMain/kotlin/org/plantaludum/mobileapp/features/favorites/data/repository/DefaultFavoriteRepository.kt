package org.plantaludum.mobileapp.features.favorites.data.repository

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.NoOpAnalytics
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.favorite.FavoriteDao
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.languages
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.favorites.data.local.likedAtOf
import org.plantaludum.mobileapp.features.favorites.data.local.toFavoriteEntity
import org.plantaludum.mobileapp.features.favorites.data.local.toQuizOrNull
import org.plantaludum.mobileapp.features.favorites.data.network.FavoriteRemoteDataSource
import org.plantaludum.mobileapp.features.favorites.data.network.LikeOutcome
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Favorites store plus a minimal send queue. This is deliberately not a sync engine: the server
 * wins for a signed-in account, the queue keeps the last action per quiz, and no conflict is ever
 * shown to the user.
 *
 * Every server write goes through the queue, so an online toggle, an offline toggle and the push
 * of anonymous favorites at sign-in share one path and resume the same way after an interruption.
 *
 * [accountGate] is asked before any favorite request. It drops the bearer token cached by the HTTP
 * client when the account changed, otherwise the first request after a sign-in or an account
 * switch could still carry the previous account's token.
 */
@OptIn(ExperimentalTime::class)
class DefaultFavoriteRepository(
    private val favoriteDao: FavoriteDao,
    private val remote: FavoriteRemoteDataSource,
    private val profileSource: ProfileSource,
    private val taxonMetadataResolver: TaxonMetadataResolver,
    private val deviceLanguage: DeviceLanguage,
    private val appScope: CoroutineScope,
    private val timeProvider: TimeProvider,
    private val accountGate: AccountGate,
    private val taxonCachePolicy: TaxonCachePolicy = TaxonCachePolicy(),
    private val analytics: Analytics = NoOpAnalytics,
) : FavoriteRepository {

    private val syncMutex = Mutex()
    private var hydratedSubject: String? = null

    override val favoriteIds: Flow<Set<String>> = favoriteDao.observeFavoriteIds().map { it.toSet() }

    override fun observeFavoriteQuizzes(): Flow<List<Quiz>> =
        favoriteDao.observeFavorites().map { rows -> rows.mapNotNull { it.toQuizOrNull() } }

    override suspend fun toggle(quiz: Quiz) {
        val subject = profileSource.profile.value?.subject
        val added = favoriteDao.toggle(quiz.toFavoriteEntity(likedAt = nowIso()), subject, nextQueuedAt())
        // The action of the user, once: the server write below is queued and may be replayed.
        analytics.capture(if (added) AnalyticsEvent.FavoriteAdded(quiz.id) else AnalyticsEvent.FavoriteRemoved(quiz.id))
        appScope.launch { sync() }
    }

    override suspend fun forget(quizId: String) = favoriteDao.forget(quizId)

    override suspend fun sync() = syncMutex.withLock {
        val subject = currentSubject() ?: return@withLock
        if (!flush(subject)) return@withLock
        if (hydratedSubject == subject) return@withLock

        when (val likes = remote.likes()) {
            is Result.Error -> Logger.w { "Server likes not read (${likes.error}); retried at the next trigger" }
            is Result.Success -> {
                favoriteDao.reconcile(subject, likes.data.associate { it.quizId to likedAtOf(it.likedAt) }, nextQueuedAt())
                hydratedSubject = subject
                flush(subject)
            }
        }
    }

    override suspend fun rememberSnapshots(quizzes: List<Quiz>) {
        if (quizzes.isEmpty()) return
        favoriteDao.rememberSnapshots(quizzes.map { it.toFavoriteEntity(likedAt = "") })
    }

    override suspend fun likedPage(page: Int, size: Int): Result<QuizPage, DataError.Remote> {
        val subject = syncMutex.withLock { currentSubject() }
        val languages = deviceLanguage.languages()
        return when (val remotePage = remote.likedQuizzes(page, size)) {
            is Result.Error -> remotePage
            is Result.Success -> {
                val taxons = taxonMetadataResolver.resolve(
                    species = remotePage.data.items.flatMap { it.species },
                    now = timeProvider.nowMillis(),
                    policy = taxonCachePolicy,
                    languages = languages,
                )
                val quizzes = remotePage.data.items.map { it.toQuiz(taxons) }
                if (subject != null) {
                    val likedAt = nowIso()
                    favoriteDao.absorbServerPage(subject, quizzes.map { it.toFavoriteEntity(likedAt) })
                }
                Result.Success(QuizPage(quizzes, remotePage.data.page, remotePage.data.totalPages))
            }
        }
    }

    /**
     * Must run under [syncMutex], before any request is sent. The likes of the server are read
     * again for an account that is not the one they were last read for.
     */
    private suspend fun currentSubject(): String? {
        val subject = accountGate.currentSubject()
        if (subject != hydratedSubject) hydratedSubject = null
        return subject
    }

    /** Sends the queue of [subject] in order; false when it stopped on a retryable failure. */
    private suspend fun flush(subject: String): Boolean {
        for (op in favoriteDao.getPendingOps(subject)) {
            val outcome = if (op.liked) remote.like(op.quizId) else remote.unlike(op.quizId)
            when (outcome) {
                LikeOutcome.DONE -> favoriteDao.completePendingOp(op, dropFavorite = false)
                LikeOutcome.GONE -> favoriteDao.completePendingOp(op, dropFavorite = op.liked)
                LikeOutcome.REJECTED -> {
                    Logger.w { "Server refused ${if (op.liked) "like" else "unlike"} of ${op.quizId}; dropped" }
                    favoriteDao.completePendingOp(op, dropFavorite = op.liked)
                }
                LikeOutcome.RETRY -> return false
            }
        }
        return true
    }

    private fun nowIso(): String = likedAtOf(Instant.fromEpochMilliseconds(timeProvider.nowMillis()))

    // Strictly increasing so that the FIFO order holds even for two toggles in the same millisecond.
    private suspend fun nextQueuedAt(): Long =
        maxOf(timeProvider.nowMillis(), (favoriteDao.getLastQueuedAt() ?: Long.MIN_VALUE) + 1)
}
