package org.plantaludum.mobileapp.core.database

import androidx.room.RoomDatabase
import androidx.room.execSQL
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import androidx.sqlite.SQLiteStatement

// These helpers read the tables from the database itself and fill each one without knowing its
// columns, so that a table added later is covered by the tests that use them with no change.

private suspend fun <T> RoomDatabase.query(sql: String, read: (SQLiteStatement) -> T): List<T> =
    useReaderConnection { connection ->
        connection.usePrepared(sql) { statement ->
            buildList { while (statement.step()) add(read(statement)) }
        }
    }

/** The tables of the app, without those that SQLite and Room keep for themselves. */
internal suspend fun RoomDatabase.appTables(): List<String> = query(
    "SELECT name FROM sqlite_master WHERE type = 'table' " +
        "AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%' AND name != 'android_metadata'",
) { it.getText(0) }

internal suspend fun RoomDatabase.rowCount(table: String): Long = query("SELECT COUNT(*) FROM $table") { it.getLong(0) }.single()

/** The tables that hold at least one row. */
internal suspend fun RoomDatabase.tablesWithRows(): Set<String> = appTables().filter { rowCount(it) != 0L }.toSet()

/** One row with a value of the declared type in every column, so that no constraint on nulls fails. */
private suspend fun RoomDatabase.insertRow(table: String) {
    val columns = query("PRAGMA table_info($table)") { it.getText(1) to it.getText(2).uppercase() }
    val values = columns.joinToString { (_, type) ->
        when {
            "INT" in type -> "1"
            "REAL" in type || "FLOA" in type || "DOUB" in type -> "1.0"
            "BLOB" in type -> "x''"
            else -> "'x'"
        }
    }
    useWriterConnection { it.execSQL("INSERT INTO $table (${columns.joinToString { it.first }}) VALUES ($values)") }
}

/**
 * Adds one row to every table that has none and returns the tables. A table with a foreign key
 * is filled once its parents are, so the failures are tried again.
 */
internal suspend fun RoomDatabase.fillEveryTable(): List<String> {
    val tables = appTables()
    var pending = tables.filter { rowCount(it) == 0L }
    repeat(tables.size) {
        pending = pending.filter { table -> runCatching { insertRow(table) }.isFailure }
    }
    check(pending.isEmpty()) { "Tables the test could not fill: $pending" }
    return tables
}
