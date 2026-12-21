package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.PlantaludumDatabaseConstructor
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.`quiz-play`.data.repository.DefaultSeenPhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SEEN_PHOTO_LIMIT
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The repository of the seen photos on a real Room database, for the same reason as [QuizGameStoreTest]. */
class SeenPhotoStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    private var now = 1_000L
    private val seen = DefaultSeenPhotoRepository(database.seenPhotoDao(), TimeProvider { now++ })

    @AfterTest
    fun close() = database.close()

    @Test
    fun thePhotosOfAPlantAreReadFromTheOldestSeenToTheLatest() = runBlocking {
        assertIs<Result.Success<Unit>>(seen.markSeen("daisy", 30))
        seen.markSeen("oak", 7)
        seen.markSeen("daisy", 10)
        seen.markSeen("daisy", 20)

        assertEquals(mapOf("daisy" to listOf(30L, 10L, 20L), "oak" to listOf(7L)), seen.seenPhotoIds(listOf("daisy", "oak", "fern")))
        assertEquals(mapOf("oak" to listOf(7L)), seen.seenPhotoIds(listOf("oak")))
        assertEquals(emptyMap(), seen.seenPhotoIds(emptyList()))
    }

    @Test
    fun aPhotoSeenTwiceKeepsOneRowWithItsLatestTime() = runBlocking {
        seen.markSeen("daisy", 1)
        seen.markSeen("daisy", 2)
        seen.markSeen("daisy", 1)

        assertEquals(listOf(2L, 1L), seen.seenPhotoIds(listOf("daisy")).getValue("daisy"))
        assertEquals(2, database.seenPhotoDao().getSeen(listOf("daisy")).size)
    }

    @Test
    fun onlyTheLatestPhotosOfEachPlantAreKept() = runBlocking {
        seen.markSeen("oak", 9_000)
        (1L..SEEN_PHOTO_LIMIT + 2L).forEach { seen.markSeen("daisy", it) }

        val ids = seen.seenPhotoIds(listOf("daisy", "oak"))

        assertEquals((3L..SEEN_PHOTO_LIMIT + 2L).toList(), ids.getValue("daisy"))
        assertEquals(listOf(9_000L), ids.getValue("oak"))
    }

    @Test
    fun theSeenPhotosSurviveTheCachePurgeOfASignOut() = runBlocking {
        seen.markSeen("daisy", 1)
        seen.markSeen("daisy", 2)

        database.cacheMaintenanceDao().clearCache()

        assertEquals(listOf(1L, 2L), seen.seenPhotoIds(listOf("daisy")).getValue("daisy"))
    }
}
