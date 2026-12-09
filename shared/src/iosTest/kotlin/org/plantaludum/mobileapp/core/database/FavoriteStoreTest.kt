package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.favorite.FavoritePendingOpEntity
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Real Room database (bundled SQLite), which only runs on iOS in this project. */
class FavoriteStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    private val favorites = database.favoriteDao()

    @AfterTest
    fun close() = database.close()

    private fun favorite(id: String, likedAt: String, owner: String? = null) =
        FavoriteQuizEntity(quizId = id, likedAt = likedAt, ownerSubject = owner, name = "Quiz $id")

    @Test
    fun favoritesAreListedMostRecentFirstWithAStableTieBreak() = runBlocking {
        favorites.upsertFavorite(favorite("b", "2026-01-02T00:00:00Z"))
        favorites.upsertFavorite(favorite("a", "2026-01-02T00:00:00Z"))
        favorites.upsertFavorite(favorite("c", "2026-01-03T00:00:00Z"))

        assertEquals(listOf("c", "a", "b"), favorites.observeFavorites().first().map { it.quizId })
        assertEquals(setOf("a", "b", "c"), favorites.observeFavoriteIds().first().toSet())
    }

    @Test
    fun toggleKeepsOnePendingOperationPerQuiz() = runBlocking {
        val quiz = favorite("q1", "2026-01-01T00:00:00Z")

        assertTrue(favorites.toggle(quiz, subject = "user-1", queuedAt = 1))
        assertEquals(false, favorites.toggle(quiz, subject = "user-1", queuedAt = 2))

        assertEquals(emptyList(), favorites.getFavorites())
        assertEquals(
            listOf(FavoritePendingOpEntity("q1", "user-1", liked = false, queuedAt = 2)),
            favorites.getPendingOps("user-1"),
        )
    }

    @Test
    fun favoritesAndPendingOperationsSurviveTheCachePurge() = runBlocking {
        database.quizDao().upsertQuizKeepingFavorite("q1", "Quiz q1", 1, "2026-01-01", null, false)
        favorites.toggle(favorite("q1", "2026-01-01T00:00:00Z"), subject = "user-1", queuedAt = 1)

        database.cacheMaintenanceDao().clearCache()

        assertEquals(emptyList<QuizEntity>(), database.quizDao().getQuizzesWithTaxons().map { it.quiz })
        assertEquals(listOf("q1"), favorites.getFavorites().map { it.quizId })
        assertEquals(listOf("q1"), favorites.getPendingOps("user-1").map { it.quizId })
    }

    @Test
    fun reconcileAppliesTheServerAndQueuesAnonymousFavorites() = runBlocking {
        favorites.upsertFavorite(favorite("anon-old", "2026-01-01T00:00:00Z"))
        favorites.upsertFavorite(favorite("anon-new", "2026-01-02T00:00:00Z"))
        favorites.upsertFavorite(favorite("mine-removed", "2026-01-01T00:00:00Z", owner = "user-1"))
        favorites.upsertFavorite(favorite("other-account", "2026-01-01T00:00:00Z", owner = "user-2"))

        favorites.reconcile("user-1", mapOf("server-only" to "2026-01-05T00:00:00Z"), queuedAtStart = 10)

        val rows = favorites.getFavorites().associateBy { it.quizId }
        assertEquals(setOf("anon-old", "anon-new", "server-only"), rows.keys)
        assertTrue(rows.values.all { it.ownerSubject == "user-1" })
        assertEquals(
            listOf("anon-old" to 10L, "anon-new" to 11L),
            favorites.getPendingOps("user-1").map { it.quizId to it.queuedAt },
        )
    }
}
