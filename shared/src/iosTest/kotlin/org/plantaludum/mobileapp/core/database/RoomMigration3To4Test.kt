package org.plantaludum.mobileapp.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Lives in `iosTest` for the same reason as [RoomMigration2To3Test]: the bundled driver has no
 * native library on the Android host JVM. The v3 schema below is the DDL of `schemas/.../3.json`.
 */
class RoomMigration3To4Test {

    private val v3Schema = listOf(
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
    )

    private data class Column(val name: String, val type: String, val notNull: Boolean, val primaryKey: Boolean)

    private fun SQLiteConnection.columns(table: String): Map<String, Column> =
        prepare("PRAGMA table_info($table)").use { st ->
            buildMap {
                while (st.step()) {
                    val name = st.getText(1)
                    put(name, Column(name, st.getText(2), st.getLong(3) == 1L, st.getLong(5) > 0L))
                }
            }
        }

    private fun SQLiteConnection.count(table: String): Long =
        prepare("SELECT COUNT(*) FROM $table").use { st -> st.step(); st.getLong(0) }

    @Test
    fun migrationCreatesBothFavoriteTablesAndKeepsTheCache() {
        val connection = BundledSQLiteDriver().open(":memory:")
        try {
            v3Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial) " +
                    "VALUES ('q1', 'Fleurs des prés', 0, 42, '2026-01-01T10:00:00', 'jane', 0)",
            )
            connection.execSQL(
                "INSERT INTO taxon (taxonId, scientificName, cachedAt, lastAccessedAt) VALUES (7, 'Bellis perennis', 1, 1)",
            )

            MIGRATION_3_4.migrate(connection)

            assertEquals(
                mapOf(
                    "quizId" to Column("quizId", "TEXT", notNull = true, primaryKey = true),
                    "likedAt" to Column("likedAt", "TEXT", notNull = true, primaryKey = false),
                    "ownerSubject" to Column("ownerSubject", "TEXT", notNull = false, primaryKey = false),
                    "name" to Column("name", "TEXT", notNull = false, primaryKey = false),
                    "createdAt" to Column("createdAt", "TEXT", notNull = false, primaryKey = false),
                    "authorName" to Column("authorName", "TEXT", notNull = false, primaryKey = false),
                    "isOfficial" to Column("isOfficial", "INTEGER", notNull = true, primaryKey = false),
                    "speciesJson" to Column("speciesJson", "TEXT", notNull = false, primaryKey = false),
                ),
                connection.columns("favorite_quiz"),
            )
            assertEquals(
                mapOf(
                    "quizId" to Column("quizId", "TEXT", notNull = true, primaryKey = true),
                    "subject" to Column("subject", "TEXT", notNull = true, primaryKey = false),
                    "liked" to Column("liked", "INTEGER", notNull = true, primaryKey = false),
                    "queuedAt" to Column("queuedAt", "INTEGER", notNull = true, primaryKey = false),
                ),
                connection.columns("favorite_pending_op"),
            )
            assertEquals(0L, connection.count("favorite_quiz"))
            assertEquals(0L, connection.count("favorite_pending_op"))

            connection.prepare("SELECT name, isFavorite, authorName FROM quiz WHERE id = 'q1'").use { st ->
                check(st.step()) { "the cached quiz did not survive the migration" }
                assertEquals("Fleurs des prés", st.getText(0))
                assertEquals(0L, st.getLong(1))
                assertEquals("jane", st.getText(2))
            }
            assertEquals(1L, connection.count("taxon"))
        } finally {
            connection.close()
        }
    }
}
