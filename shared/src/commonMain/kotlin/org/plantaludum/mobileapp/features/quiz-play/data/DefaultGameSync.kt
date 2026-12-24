package org.plantaludum.mobileapp.features.`quiz-play`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncDao
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameHistoryStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.RecordOutcome
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.toRecordDtoOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.toRestoredEntityOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RECENT_QUIZ_LIMIT

/** The largest page that the history of the API serves. */
internal const val HISTORY_PAGE_SIZE = 100

/**
 * A send queue for finished games, deliberately not a sync engine: a finished game never changes,
 * the server records an id once, and no conflict exists.
 *
 * [accountGate] is asked before every request. It drops the bearer token cached by the HTTP
 * client when the account changed, and it tells when the account that owns the queue has left.
 */
class DefaultGameSync(
    private val dao: QuizGameSyncDao,
    private val remote: GameRemoteDataSource,
    private val accountGate: AccountGate,
    private val appScope: CoroutineScope,
) : GameSync {

    private val mutex = Mutex()
    private var restoredSubject: String? = null

    // One slot kept for a collector that is busy: two passes close together need one refresh.
    private val _gamesSent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val gamesSent: SharedFlow<Unit> = _gamesSent.asSharedFlow()

    override fun requestSync() {
        appScope.launch { sync() }
    }

    override suspend fun sync() = mutex.withLock {
        // A failure of the local database must not reach the application scope, where it would
        // end the process: the games stay as they are for the next trigger.
        try {
            val subject = accountGate.currentSubject() ?: return@withLock
            // Before any request, so that the games already belong to the account when the network fails.
            dao.adoptCompleted(subject)
            if (!sendPending(subject)) return@withLock
            if (restoredSubject != subject && restore(subject)) restoredSubject = subject
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Games not synchronized; retried at the next trigger" }
        }
    }

    /** Sends the games of [subject], the oldest first; false when the queue stopped before its end. */
    private suspend fun sendPending(subject: String): Boolean {
        var sent = false
        try {
            for (game in dao.getPending(subject)) {
                if (accountGate.currentSubject() != subject) return false
                val body = game.toRecordDtoOrNull()
                if (body == null) {
                    // A row that cannot be read today will not be readable later either.
                    Logger.w { "The game ${game.id} cannot be read; it is never sent" }
                    dao.setSyncStatus(game.id, QuizGameSyncStatus.REFUSED)
                    continue
                }
                when (remote.record(body)) {
                    RecordOutcome.RECORDED -> {
                        sent = true
                        dao.setSyncStatus(game.id, QuizGameSyncStatus.SENT)
                    }
                    RecordOutcome.REFUSED -> {
                        Logger.w { "Server refused the game ${game.id}; it stays on the device" }
                        dao.setSyncStatus(game.id, QuizGameSyncStatus.REFUSED)
                    }
                    RecordOutcome.UNREACHABLE -> return false
                    RecordOutcome.FAILED -> Unit
                }
            }
            return true
        } finally {
            // Also when the queue stops or fails after a game was recorded: the account has changed.
            if (sent) _gamesSent.tryEmit(Unit)
        }
    }

    /**
     * Adds to the device the last completed game of each of the [RECENT_QUIZ_LIMIT] quizzes that
     * the account played most recently; false when the history could not be read to that point.
     */
    private suspend fun restore(subject: String): Boolean {
        val lastGameByQuiz = LinkedHashMap<String, QuizGameEntity>()
        var page = 0
        while (lastGameByQuiz.size < RECENT_QUIZ_LIMIT) {
            val history = when (val answer = remote.history(page, HISTORY_PAGE_SIZE, GameHistoryStatus.COMPLETED)) {
                is Result.Error -> {
                    Logger.w { "History of the games not read (${answer.error}); retried at the next trigger" }
                    return false
                }
                is Result.Success -> answer.data
            }
            // The history gives the latest game first, so the first game met on a quiz is its last one.
            // Only completed games are asked for, so that abandoned ones do not fill the pages.
            for (item in history.items) {
                if (lastGameByQuiz.size == RECENT_QUIZ_LIMIT) break
                if (item.quizId in lastGameByQuiz) continue
                item.toRestoredEntityOrNull(subject)?.let { lastGameByQuiz[item.quizId] = it }
            }
            page++
            if (history.items.isEmpty() || page >= history.totalPages) break
        }
        // The history was read with the token of [subject]; it must not land under another account.
        if (accountGate.currentSubject() != subject) return false
        dao.insertMissing(lastGameByQuiz.values.toList())
        return true
    }
}
