package org.plantaludum.mobileapp.features.`species-detail`

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.PlantaludumDatabaseConstructor
import org.plantaludum.mobileapp.core.database.species.SpeciesDetailEntity
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailCachePolicy
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpeciesDetailStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    private val dao = database.speciesDetailDao()
    private val policy = SpeciesDetailCachePolicy()

    @AfterTest
    fun close() = database.close()

    private fun row(id: String, openedAt: Long, cachedAt: Long = openedAt, language: String = "fr") = SpeciesDetailEntity(
        taxonId = id, language = language, taxonJson = """{"id":"$id"}""", cachedAt = cachedAt, lastAccessedAt = openedAt,
    )

    @Test
    fun aSavedRowIsReadBackWithItsFourContentsAndItsLanguage() = runBlocking {
        val full = SpeciesDetailEntity(
            taxonId = "4C6QK", language = "fr", taxonJson = "{\"a\":1}", namesJson = "[]", descriptionJson = "{\"b\":2}",
            photosJson = "{\"c\":3}", cachedAt = 10, lastAccessedAt = 12,
        )

        dao.save(full, policy.maxEntries)

        assertEquals(full, dao.get("4C6QK"))
        assertNull(dao.get("other"))
    }

    @Test
    fun savingAgainReplacesTheRowOfTheSpecies() = runBlocking {
        dao.save(row("4C6QK", openedAt = 1), policy.maxEntries)

        dao.save(row("4C6QK", openedAt = 2, language = "en").copy(namesJson = "[]"), policy.maxEntries)

        assertEquals(1, dao.count())
        assertEquals(row("4C6QK", openedAt = 2, language = "en").copy(namesJson = "[]"), dao.get("4C6QK"))
    }

    @Test
    fun the201stSpeciesMakesTheLeastRecentlyOpenedLeave() = runBlocking {
        (1..200).forEach { dao.save(row("taxon-$it", openedAt = it.toLong()), policy.maxEntries) }
        assertEquals(200, dao.count())
        // The oldest copy was opened again, so it is no longer the first to leave.
        dao.touch("taxon-1", now = 500)

        dao.save(row("taxon-201", openedAt = 501), policy.maxEntries)

        assertEquals(200, dao.count())
        assertNull(dao.get("taxon-2"))
        assertEquals(500, dao.get("taxon-1")?.lastAccessedAt)
        assertEquals(1, dao.get("taxon-1")?.cachedAt)
        assertEquals("taxon-201", dao.get("taxon-201")?.taxonId)
        assertEquals("taxon-3", dao.get("taxon-3")?.taxonId)
    }

    @Test
    fun copiesOlderThan30DaysAreRemovedAndTheOthersKept() = runBlocking {
        val day = 24L * 60 * 60 * 1000
        val now = 100 * day
        dao.save(row("forty-days", openedAt = now - 40 * day), policy.maxEntries)
        dao.save(row("thirty-days", openedAt = now - 30 * day), policy.maxEntries)
        dao.save(row("yesterday", openedAt = now - day), policy.maxEntries)
        // Opening a copy does not make it younger.
        dao.touch("forty-days", now)

        dao.deleteCachedBefore(now - policy.ttlMillis)

        assertNull(dao.get("forty-days"))
        assertEquals(2, dao.count())
        assertEquals(now - 30 * day, dao.get("thirty-days")?.cachedAt)
    }

    @Test
    fun theSignOutPurgeEmptiesTheCopies() = runBlocking {
        dao.save(row("4C6QK", openedAt = 1), policy.maxEntries)
        dao.save(row("3W7ZK", openedAt = 2), policy.maxEntries)

        database.cacheMaintenanceDao().clearCache()

        assertEquals(0, dao.count())
        assertNull(dao.get("4C6QK"))
    }
}
