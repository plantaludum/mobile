package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.room.execSQL
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The test reads the tables from the database itself and fills each one without knowing its
 * columns, so that a table added later is checked without a change here: the test then fails
 * until `DeviceMaintenanceDao` erases that table too.
 */
class DeviceWipeStoreTest {

    private val database = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
        factory = { PlantaludumDatabaseConstructor.initialize() },
    ).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

    @AfterTest
    fun close() = database.close()

    private suspend fun <T> query(sql: String, read: (androidx.sqlite.SQLiteStatement) -> T): List<T> =
        database.useReaderConnection { connection ->
            connection.usePrepared(sql) { statement ->
                buildList { while (statement.step()) add(read(statement)) }
            }
        }

    private suspend fun tables(): List<String> = query(
        "SELECT name FROM sqlite_master WHERE type = 'table' " +
            "AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%' AND name != 'android_metadata'",
    ) { it.getText(0) }

    private suspend fun rowCount(table: String): Long = query("SELECT COUNT(*) FROM $table") { it.getLong(0) }.single()

    /** One row with a value of the declared type in every column, so that no constraint on nulls fails. */
    private suspend fun insertRow(table: String) {
        val columns = query("PRAGMA table_info($table)") { it.getText(1) to it.getText(2).uppercase() }
        val values = columns.joinToString { (_, type) ->
            when {
                "INT" in type -> "1"
                "REAL" in type || "FLOA" in type || "DOUB" in type -> "1.0"
                "BLOB" in type -> "x''"
                else -> "'x'"
            }
        }
        database.useWriterConnection { it.execSQL("INSERT INTO $table (${columns.joinToString { it.first }}) VALUES ($values)") }
    }

    /** A table with a foreign key is filled once its parents are, so the failures are tried again. */
    private suspend fun fillEveryTable(tables: List<String>) {
        var pending = tables
        repeat(tables.size) {
            pending = pending.filter { table -> runCatching { insertRow(table) }.isFailure }
        }
        assertEquals(emptyList(), pending, "tables the test could not fill")
    }

    @Test
    fun theWipeLeavesNoRowInAnyTableOfTheDatabase() = runBlocking {
        val tables = tables()
        assertTrue(tables.containsAll(listOf("quiz", "taxon", "quiz_game", "favorite_quiz", "seen_photo")), "tables found: $tables")
        fillEveryTable(tables)
        assertEquals(emptyList(), tables.filter { rowCount(it) == 0L }, "tables left empty before the wipe")

        database.deviceMaintenanceDao().clearEverything()

        assertEquals(emptyList(), tables.filter { rowCount(it) != 0L }, "tables the wipe did not empty")
    }

    @Test
    fun theSignOutPurgeKeepsTheDurableTablesThatTheWipeErases() = runBlocking {
        val tables = tables()
        fillEveryTable(tables)

        database.cacheMaintenanceDao().clearCache()

        val kept = tables.filter { rowCount(it) != 0L }.toSet()
        assertEquals(setOf("favorite_quiz", "favorite_pending_op", "quiz_game", "seen_photo"), kept)
    }
}
