package org.plantaludum.mobileapp.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Lives in `iosTest` for the same reason as [RoomMigration2To3Test]: the bundled driver has no
 * native library on the Android host JVM. The v4 schema below is the DDL of `schemas/.../4.json`.
 */
class RoomMigration4To5Test {

    private val v4Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, " +
            "`cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
            "PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` INTEGER NOT NULL, `scientificName` TEXT NOT NULL, `commonName` TEXT, " +
            "`vernacularName` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `imageLicenseType` TEXT, " +
            "`classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, " +
            "PRIMARY KEY(`taxonId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` INTEGER NOT NULL, " +
            "PRIMARY KEY(`quizId`, `taxonId`), FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
            "FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_quiz_taxon_cross_ref_taxonId` ON `quiz_taxon_cross_ref` (`taxonId`)",
        "CREATE TABLE IF NOT EXISTS `favorite_quiz` (`quizId` TEXT NOT NULL, `likedAt` TEXT NOT NULL, " +
            "`ownerSubject` TEXT, `name` TEXT, `createdAt` TEXT, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
            "`speciesJson` TEXT, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `favorite_pending_op` (`quizId` TEXT NOT NULL, `subject` TEXT NOT NULL, " +
            "`liked` INTEGER NOT NULL, `queuedAt` INTEGER NOT NULL, PRIMARY KEY(`quizId`))",
    )

    private fun SQLiteConnection.columnType(table: String, column: String): String =
        prepare("PRAGMA table_info($table)").use { st ->
            while (st.step()) if (st.getText(1) == column) return st.getText(2)
            error("$table.$column not found")
        }

    private fun SQLiteConnection.count(table: String): Long =
        prepare("SELECT COUNT(*) FROM $table").use { st -> st.step(); st.getLong(0) }

    @Test
    fun migrationEmptiesTheTaxonCacheWithTextIdsAndKeepsTheFavorites() {
        val connection = BundledSQLiteDriver().open(":memory:")
        try {
            v4Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial) " +
                    "VALUES ('q1', 'Fleurs des prés', 0, 42, '2026-01-01T10:00:00', 'jane', 0)",
            )
            connection.execSQL("INSERT INTO taxon (taxonId, scientificName, cachedAt, lastAccessedAt) VALUES (7, 'Bellis perennis', 1, 1)")
            connection.execSQL("INSERT INTO quiz_taxon_cross_ref (quizId, taxonId) VALUES ('q1', 7)")
            connection.execSQL(
                "INSERT INTO favorite_quiz (quizId, likedAt, name, isOfficial, speciesJson) " +
                    "VALUES ('q1', '2026-01-02T10:00:00', 'Fleurs des prés', 0, '[{\"taxonId\":7}]')",
            )
            connection.execSQL("INSERT INTO favorite_pending_op (quizId, subject, liked, queuedAt) VALUES ('q1', 'sub', 1, 5)")

            MIGRATION_4_5.migrate(connection)

            assertEquals("TEXT", connection.columnType("taxon", "taxonId"))
            assertEquals("TEXT", connection.columnType("quiz_taxon_cross_ref", "taxonId"))
            assertEquals(0L, connection.count("taxon"))
            assertEquals(0L, connection.count("quiz_taxon_cross_ref"))
            assertEquals(0L, connection.count("quiz"))
            assertEquals(1L, connection.count("favorite_pending_op"))
            connection.prepare("SELECT name, speciesJson FROM favorite_quiz WHERE quizId = 'q1'").use { st ->
                check(st.step()) { "the favorite did not survive the migration" }
                assertEquals("Fleurs des prés", st.getText(0))
                assertNull(if (st.isNull(1)) null else st.getText(1))
            }

            connection.execSQL("INSERT INTO taxon (taxonId, scientificName, cachedAt, lastAccessedAt) VALUES ('3W7ZK', 'Bellis perennis', 1, 1)")
            connection.execSQL(
                "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt, isOfficial) VALUES ('q2', 'Prés', 0, 1, '2026-01-03T10:00:00', 0)",
            )
            connection.execSQL("INSERT INTO quiz_taxon_cross_ref (quizId, taxonId) VALUES ('q2', '3W7ZK')")
            assertEquals(1L, connection.count("quiz_taxon_cross_ref"))
        } finally {
            connection.close()
        }
    }
}
