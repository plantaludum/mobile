package org.plantaludum.mobileapp.features.favorites.domain

import kotlinx.coroutines.flow.Flow
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizPage

/**
 * Favorite quizzes of this device. The local store is the single source of truth for the heart
 * of every card; a signed-in account also mirrors its favorites as server likes.
 */
interface FavoriteRepository {
    /** Ids of the favorite quizzes, updated on every toggle and reconciliation. */
    val favoriteIds: Flow<Set<String>>

    /** Favorites whose card snapshot is known on this device, most recently liked first. */
    fun observeFavoriteQuizzes(): Flow<List<Quiz>>

    /** Flips the favorite state locally at once, then sends it to the server when signed in. */
    suspend fun toggle(quiz: Quiz)

    /**
     * Removes the quiz from the device, with its operation that waits to be sent. Nothing is sent:
     * this is for a quiz that the server has deleted, and its likes with it.
     */
    suspend fun forget(quizId: String)

    /**
     * Sends the pending operations of the signed-in account, then reads its server likes once per
     * session and reconciles the store. Does nothing while anonymous.
     */
    suspend fun sync()

    /** Refreshes the stored card snapshot of the given quizzes that are already favorites. */
    suspend fun rememberSnapshots(quizzes: List<Quiz>)

    /** One page of the signed-in account's liked quizzes, ordered by like time, newest first. */
    suspend fun likedPage(page: Int, size: Int): Result<QuizPage, DataError.Remote>
}
