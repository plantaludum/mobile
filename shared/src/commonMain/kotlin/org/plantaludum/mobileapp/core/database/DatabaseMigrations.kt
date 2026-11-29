package org.plantaludum.mobileapp.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection

/**
 * v1 → v2 (EXP-01): the taxon cache gains every metadata field (NQ3=C) plus the LRU/TTL
 * bookkeeping, and quizzes keep their server creation time to preserve the default order
 * when the list is served from cache.
 *
 * Additive only: existing rows keep their data; the new columns are nullable or defaulted.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE quiz ADD COLUMN createdAt TEXT NOT NULL DEFAULT ''")

        connection.exec("ALTER TABLE taxon ADD COLUMN vernacularName TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN imageAttributionText TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN imageLicenseType TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN classificationJson TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN metadataJson TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN lastAccessedAt INTEGER NOT NULL DEFAULT 0")

        // Legacy rows were read at least when cached; keep them eligible for LRU order.
        connection.exec("UPDATE taxon SET lastAccessedAt = cachedAt")
    }
}

/** Minimal DDL helper for a [SQLiteConnection] (no bindings needed for schema migrations). */
private fun SQLiteConnection.exec(sql: String) {
    prepare(sql).use { it.step() }
}
