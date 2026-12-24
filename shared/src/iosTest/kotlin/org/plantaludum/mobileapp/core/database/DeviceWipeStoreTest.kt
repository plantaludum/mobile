package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.profile.AccountProfileEntity
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionEntity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The tables are read from the database itself, so a table added later is checked without a
 * change here: the test then fails until `DeviceMaintenanceDao` erases that table too.
 */
class DeviceWipeStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    @AfterTest
    fun close() = database.close()

    @Test
    fun theWipeLeavesNoRowInAnyTableOfTheDatabase() = runBlocking {
        val tables = database.fillEveryTable()
        assertTrue(tables.containsAll(listOf("quiz", "taxon", "quiz_game", "favorite_quiz", "seen_photo")), "tables found: $tables")
        assertEquals(tables.toSet(), database.tablesWithRows(), "tables filled before the wipe")

        database.deviceMaintenanceDao().clearEverything()

        assertEquals(emptySet(), database.tablesWithRows(), "tables the wipe did not empty")
    }

    @Test
    fun theSignOutPurgeKeepsTheDurableTablesThatTheWipeErases() = runBlocking {
        database.fillEveryTable()

        database.cacheMaintenanceDao().clearCache()

        assertEquals(setOf("favorite_quiz", "favorite_pending_op", "quiz_game", "seen_photo"), database.tablesWithRows())
    }

    @Test
    fun theSignOutPurgeErasesTheAccountProfileKept() = runBlocking {
        val dao = database.accountProfileDao()
        dao.upsert(AccountProfileEntity("user-a", memberSince = 1, completedGameCount = 12, weekJson = "[]", fetchedAt = 2))
        assertEquals(12, dao.observe("user-a").first()?.completedGameCount)

        database.cacheMaintenanceDao().clearCache()

        assertNull(dao.observe("user-a").first())
    }

    @Test
    fun theSignOutPurgeErasesTheProfileSectionsKept() = runBlocking {
        val dao = database.accountProfileSectionDao()
        AccountProfileSection.entries.forEach { section ->
            dao.upsert(AccountProfileSectionEntity("user-a", section.name, contentJson = "{}", fetchedAt = 2))
        }
        assertEquals(2L, database.rowCount("account_profile_section"))

        database.cacheMaintenanceDao().clearCache()

        assertEquals(0L, database.rowCount("account_profile_section"))
        AccountProfileSection.entries.forEach { assertNull(dao.observe("user-a", it.name).first()) }
    }
}
