package org.plantaludum.mobileapp.features.`quiz-play`.data.network

import co.touchlab.kermit.Logger
import com.plcoding.bookpedia.core.data.answeredCall
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.plantaludum.api.sdk.api.QuizGamesApi
import org.plantaludum.api.sdk.model.RecordUserQuizGameDtoIn
import org.plantaludum.api.sdk.model.UserQuizGameHistoryPageDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/** Server answer to a game, as the send queue needs it. */
enum class RecordOutcome {
    /** The account has the game: recorded now (201) or by an earlier sending (200). */
    RECORDED,

    /** 400, 404 or 409: the content is invalid, the quiz is gone or the id belongs to another user. Sending again would not help. */
    REFUSED,

    /**
     * Network failure, 401, 403 or 429: the next game would fail the same way, so the queue stops
     * until the next trigger.
     */
    UNREACHABLE,

    /** Any other answer, such as a 5xx: it may concern this game only, so the queue goes on. */
    FAILED,
}

/** The status that the history of the API can be restricted to. */
typealias GameHistoryStatus = QuizGamesApi.StatusGetQuizGameHistory

interface GameRemoteDataSource {
    suspend fun record(game: RecordUserQuizGameDtoIn): RecordOutcome

    /**
     * A page of the games of the account, the latest end time first. [status] restricts the page
     * and its totals to the games that ended in this status; null lists every game.
     *
     * A request that got no answer is [DataError.Remote.NO_INTERNET], because the game history
     * tells a missing connection from an answer of the server.
     */
    suspend fun history(page: Int, size: Int, status: GameHistoryStatus?): Result<UserQuizGameHistoryPageDtoOut, DataError.Remote>
}

class PlantaludumGameRemoteDataSource(
    private val apiClient: ApiClient,
) : GameRemoteDataSource {

    // safeCall folds 400, 404 and 409 into UNKNOWN, but the queue must tell them from a 5xx, so
    // the status is read here.
    override suspend fun record(game: RecordUserQuizGameDtoIn): RecordOutcome {
        val status = try {
            apiClient.quizGames.recordQuizGame(game).response.status.value
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Logger.w(e) { "Game ${game.id} not sent, it stays pending" }
            return RecordOutcome.UNREACHABLE
        }
        return when (status) {
            200, 201 -> RecordOutcome.RECORDED
            400, 404, 409 -> RecordOutcome.REFUSED
            401, 403, 429 -> RecordOutcome.UNREACHABLE
            else -> RecordOutcome.FAILED
        }
    }

    override suspend fun history(page: Int, size: Int, status: GameHistoryStatus?): Result<UserQuizGameHistoryPageDtoOut, DataError.Remote> =
        answeredCall<UserQuizGameHistoryPageDtoOut> {
            apiClient.quizGames.getQuizGameHistory(status = status, page = page, size = size).response
        }
}
