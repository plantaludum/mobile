package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlinx.coroutines.flow.Flow
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult

/** Recent quizzes listed on the Games screen. */
const val RECENT_QUIZ_LIMIT = 10

/**
 * The games kept on this device. Every read keeps the games of the signed-in account and those
 * played without an account; a guest sees only the latter. The flows follow a change of account.
 * Sending them to the account is the work of [GameSync].
 */
interface QuizGameRepository {
    /** The game in progress played last, or null. Two can exist: one of the account and one without. */
    val gameInProgress: Flow<GameInProgress?>

    /** The [RECENT_QUIZ_LIMIT] quizzes finished most recently, each with its last finished game. */
    val recentQuizzes: Flow<List<RecentQuiz>>

    /**
     * Every finished game, oldest first. Abandoned games and the game in progress are left out.
     * Each emission decodes the content of every game, so collect it only while it is shown.
     */
    fun observeFinishedGames(): Flow<List<FinishedGame>>

    suspend fun hasGameInProgress(): Boolean

    /** The game with this id, whatever its status; null when it is unknown, unreadable or of another account. */
    suspend fun load(gameId: String): SavedGame?

    /**
     * Keeps a new game, owned by the account signed in now, and abandons every other game in
     * progress that this account can see.
     */
    suspend fun start(game: SavedGame): EmptyResult<DataError.Local>

    /** Writes the progress of a game in progress. A completed or abandoned game is left alone. */
    suspend fun save(game: SavedGame): EmptyResult<DataError.Local>

    /**
     * Writes the final state of a game that reached its end. It is completed, unless none of its
     * questions counts: it is then abandoned.
     */
    suspend fun complete(game: SavedGame): EmptyResult<DataError.Local>

    suspend fun abandon(gameId: String): EmptyResult<DataError.Local>
}
