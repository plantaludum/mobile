package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlinx.coroutines.flow.Flow
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import kotlin.time.Instant

/** Games of one page of the Game history screen. */
const val GAME_HISTORY_PAGE_SIZE = 20

/** Games of the "Game history" section of the profile. */
const val LAST_GAMES_LIMIT = 3

/** A game that the account finished, on any device, as the game history lists it. */
data class PastGame(
    val gameId: String,
    val quizId: String,
    /** Null when the account can no longer read the quiz: the game is then listed as unavailable and opens nothing. */
    val quizName: String?,
    /** A photo of a plant of the quiz; null when none is known or when the quiz is unavailable. */
    val photo: PlantPhoto?,
    val endedAt: Instant,
    val settings: GameSettings,
    /** Plants really played. */
    val plantCount: Int,
    val rightCount: Int,
    val questionCount: Int,
) {
    val isQuizAvailable: Boolean get() = quizName != null
}

data class PastGamePage(
    val games: List<PastGame>,
    /** Zero-based index of this page. */
    val page: Int,
    val totalPages: Int,
)

/**
 * The finished games of the signed-in account, read from the server: the device holds only a part
 * of the games of an account, so it cannot list them.
 */
interface GameHistoryRepository {
    /**
     * A page of [GAME_HISTORY_PAGE_SIZE] finished games, the latest first. Network only.
     * [DataError.Remote.NO_INTERNET] is a missing connection. A guest gets an empty page.
     */
    suspend fun page(page: Int): Result<PastGamePage, DataError.Remote>

    /**
     * The [LAST_GAMES_LIMIT] last finished games kept for the account signed in now; null when
     * nothing is kept or for a guest. It follows a change of account and never gives the games of
     * another one.
     */
    fun observePreview(): Flow<List<PastGame>?>

    /** Asks the server for the last finished games and keeps them. A failure leaves what is kept. */
    suspend fun refreshPreview(): EmptyResult<DataError>
}
