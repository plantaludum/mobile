package org.plantaludum.mobileapp.features.`quiz-play`.data.repository

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.game.QuizGameDao
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.encodeOutcomes
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.encodePhoto
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.listPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.rightCount
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toColumn
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toEntity
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toFinishedGameOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toGameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toRecentQuizOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toSavedGameOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RECENT_QUIZ_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame

/**
 * Games in the local database only. This class is the single place that reads the account for a
 * screen: every query gets its subject from here, so that no screen can forget the filter and show
 * the games of another account. The owner of a game is the account signed in when it starts; a
 * game finished without an account gets one later, from `GameSync`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultQuizGameRepository(
    private val dao: QuizGameDao,
    private val profileSource: ProfileSource,
    private val timeProvider: TimeProvider,
) : QuizGameRepository {

    private val subject: String? get() = profileSource.profile.value?.subject
    private val subjects: Flow<String?> = profileSource.profile.map { it?.subject }.distinctUntilChanged()

    override val gameInProgress: Flow<GameInProgress?> = subjects.flatMapLatest { subject ->
        dao.observeInProgress(subject).map { rows -> rows.firstReadable()?.toGameInProgress() }
    }

    override val recentQuizzes: Flow<List<RecentQuiz>> = subjects.flatMapLatest { subject ->
        dao.observeLastCompletedPerQuiz(subject, RECENT_QUIZ_LIMIT).map { rows -> rows.mapNotNull { it.toRecentQuizOrNull() } }
    }

    override fun observeFinishedGames(): Flow<List<FinishedGame>> = subjects.flatMapLatest { subject ->
        dao.observeCompleted(subject).map { rows -> rows.mapNotNull { it.toFinishedGameOrNull() } }
    }.flowOn(Dispatchers.Default)

    override suspend fun hasGameInProgress(): Boolean = dao.getInProgress(subject).firstReadable() != null

    override suspend fun load(gameId: String): SavedGame? = dao.getGame(gameId, subject)?.readable()

    override suspend fun start(game: SavedGame): EmptyResult<DataError.Local> = write("start", game.id) {
        dao.start(game.toEntity(ownerSubject = subject, now = timeProvider.nowMillis()))
    }

    override suspend fun save(game: SavedGame): EmptyResult<DataError.Local> = write("save", game.id) {
        update(game, GameStatus.IN_PROGRESS)
    }

    override suspend fun complete(game: SavedGame): EmptyResult<DataError.Local> = write("complete", game.id) {
        update(game, if (game.state.countedQuestions.isEmpty()) GameStatus.ABANDONED else GameStatus.COMPLETED)
    }

    override suspend fun abandon(gameId: String): EmptyResult<DataError.Local> = write("abandon", gameId) {
        dao.abandon(gameId, timeProvider.nowMillis())
    }

    private suspend fun update(game: SavedGame, status: GameStatus) {
        val now = timeProvider.nowMillis()
        dao.updateProgress(
            id = game.id,
            status = status.toColumn(),
            questionIndex = game.state.index,
            rightCount = game.rightCount,
            updatedAt = now,
            endedAt = now.takeIf { status != GameStatus.IN_PROGRESS },
            elapsedMs = game.previousQuestionsElapsed.inWholeMilliseconds,
            questionElapsedMs = game.questionElapsed.inWholeMilliseconds,
            photoJson = encodePhoto(game.listPhoto),
            outcomesJson = encodeOutcomes(game.state.outcomes),
        )
    }

    /** A failed write is reported and logged, never thrown: the game goes on in memory. */
    private suspend fun write(what: String, gameId: String, block: suspend () -> Unit): EmptyResult<DataError.Local> =
        try {
            block()
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Could not $what the game $gameId" }
            Result.Error(DataError.Local.UNKNOWN)
        }

    private fun QuizGameEntity.readable(): SavedGame? =
        toSavedGameOrNull().also { if (it == null) Logger.w { "The saved game $id cannot be read and is ignored" } }

    private fun List<QuizGameEntity>.firstReadable(): SavedGame? = firstNotNullOfOrNull { it.readable() }
}
