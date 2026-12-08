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

/**
 * v2 → v3 (EXP-02C): quizzes keep their author username and their official origin so that the
 * offline feed shows the author line and the "Official" badge like the online one.
 *
 * Additive only: existing rows get `authorName = NULL` and `isOfficial = 0`, i.e. neither line nor
 * badge until the next network refresh (graceful degradation, no forced re-download).
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE quiz ADD COLUMN authorName TEXT")
        connection.exec("ALTER TABLE quiz ADD COLUMN isOfficial INTEGER NOT NULL DEFAULT 0")
    }
}

/** Minimal DDL helper for a [SQLiteConnection] (no bindings needed for schema migrations). */
private fun SQLiteConnection.exec(sql: String) {
    prepare(sql).use { it.step() }
}
