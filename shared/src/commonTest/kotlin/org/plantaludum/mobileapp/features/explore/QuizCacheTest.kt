package org.plantaludum.mobileapp.features.explore

import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.quiz.QuizDao
import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import org.plantaludum.mobileapp.core.database.quiz.QuizTaxonCrossRef
import org.plantaludum.mobileapp.core.database.quiz.QuizWithTaxons
import org.plantaludum.mobileapp.core.database.quiz.TaxonEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.local.RoomQuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.local.toCache
import org.plantaludum.mobileapp.features.explore.data.network.QuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.repository.DefaultQuizRepository
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.api.sdk.model.QuizDtoOut
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * In-memory [QuizDao] mirroring the SQL semantics (ON CONFLICT keeps isFavorite, FK cascade on
 * delete). It inherits the real [QuizDao.replaceFeed] body, so its orchestration is what's tested.
 */
private class FakeQuizDao : QuizDao {
    val quizzes = linkedMapOf<String, QuizEntity>()
    val taxons = linkedMapOf<Long, TaxonEntity>()
    val crossRefs = mutableListOf<QuizTaxonCrossRef>()

    override suspend fun getQuizzesWithTaxons(): List<QuizWithTaxons> =
        quizzes.values.map { quiz ->
            val linked = crossRefs.filter { it.quizId == quiz.id }.mapNotNull { taxons[it.taxonId] }
            QuizWithTaxons(quiz, linked)
        }

    override suspend fun upsertTaxons(taxons: List<TaxonEntity>) {
        taxons.forEach { this.taxons[it.taxonId] = it }
    }

    override suspend fun upsertQuizKeepingFavorite(id: String, name: String, cachedAt: Long) {
        val existing = quizzes[id]
        quizzes[id] = existing?.copy(name = name, cachedAt = cachedAt)
            ?: QuizEntity(id = id, name = name, isFavorite = false, cachedAt = cachedAt)
    }

    override suspend fun deleteStaleQuizzes(keepIds: List<String>) {
        val removed = quizzes.values.filter { it.id !in keepIds && !it.isFavorite }.map { it.id }
        removed.forEach { quizzes.remove(it) }
        crossRefs.removeAll { it.quizId in removed } // emulate ON DELETE CASCADE
    }

    override suspend fun deleteCrossRefsFor(quizIds: List<String>) {
        crossRefs.removeAll { it.quizId in quizIds }
    }

    override suspend fun insertCrossRefs(refs: List<QuizTaxonCrossRef>) {
        crossRefs.addAll(refs)
    }
}

private class FakeRemoteDataSource(
    var result: Result<List<QuizDtoOut>, DataError.Remote>,
) : QuizRemoteDataSource {
    override suspend fun searchQuizzes(count: Int) = result
}

private class FakeLocalDataSource(private var cached: List<Quiz> = emptyList()) : QuizLocalDataSource {
    var replaced: List<Quiz>? = null
    override suspend fun getCachedQuizzes(): List<Quiz> = cached
    override suspend fun replaceFeed(quizzes: List<Quiz>) {
        replaced = quizzes
        cached = quizzes
    }
}

private fun quiz(id: String, taxonId: Long) = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(QuizSpecies(taxonId = taxonId, scientificName = "Sci $taxonId", commonName = "", imageUrl = "http://img/$taxonId")),
)

class QuizCacheTest {

    @Test
    fun localDataSourceRoundTripPreservesSpecies() = runBlocking {
        val local = RoomQuizLocalDataSource(FakeQuizDao())
        val original = quiz("a", 1)

        local.replaceFeed(listOf(original))
        val readBack = local.getCachedQuizzes()

        assertEquals(1, readBack.size)
        assertEquals(original.id, readBack[0].id)
        assertEquals(original.species, readBack[0].species)
    }

    @Test
    fun replaceFeedKeepsFavoritesAndPurgesStale() = runBlocking {
        val dao = FakeQuizDao()
        // Seed A (soon-favorite) and B (plain) sharing no taxon.
        val seed = listOf(quiz("A", 1), quiz("B", 2)).toCache(now = 1L)
        dao.replaceFeed(seed.quizzes, seed.taxons, seed.crossRefs)
        dao.quizzes["A"] = dao.quizzes.getValue("A").copy(isFavorite = true)

        // New feed contains only C.
        val next = listOf(quiz("C", 3)).toCache(now = 2L)
        dao.replaceFeed(next.quizzes, next.taxons, next.crossRefs)

        val ids = dao.quizzes.keys
        assertTrue("A" in ids, "favorite quiz must survive leaving the feed")
        assertTrue("B" !in ids, "non-favorite stale quiz must be purged")
        assertTrue("C" in ids, "new feed quiz must be present")
        assertTrue(dao.crossRefs.none { it.quizId == "B" })
        assertTrue(dao.crossRefs.any { it.quizId == "A" })
    }

    @Test
    fun favoriteFlagNotClobberedOnRefetch() = runBlocking {
        val dao = FakeQuizDao()
        val seed = listOf(quiz("A", 1)).toCache(now = 1L)
        dao.replaceFeed(seed.quizzes, seed.taxons, seed.crossRefs)
        dao.quizzes["A"] = dao.quizzes.getValue("A").copy(isFavorite = true)

        // A comes back in a later feed (remote never sets isFavorite).
        val again = listOf(quiz("A", 1)).toCache(now = 5L)
        dao.replaceFeed(again.quizzes, again.taxons, again.crossRefs)

        assertTrue(dao.quizzes.getValue("A").isFavorite, "local favorite must survive a re-fetch")
    }

    @Test
    fun networkErrorServesCache() = runBlocking {
        val repo = DefaultQuizRepository(
            FakeRemoteDataSource(Result.Error(DataError.Remote.NO_INTERNET)),
            FakeLocalDataSource(cached = listOf(quiz("a", 1))),
        )

        val result = repo.getQuizzes(10)
        assertTrue(result is Result.Success)
        assertEquals(listOf("a"), result.data.map { it.id })
    }

    @Test
    fun networkErrorWithEmptyCacheReturnsError() = runBlocking {
        val repo = DefaultQuizRepository(
            FakeRemoteDataSource(Result.Error(DataError.Remote.NO_INTERNET)),
            FakeLocalDataSource(),
        )

        val result = repo.getQuizzes(10)
        assertTrue(result is Result.Error)
        assertEquals(DataError.Remote.NO_INTERNET, result.error)
    }
}
