package org.plantaludum.mobileapp.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * EXP-02C: the v2 → v3 migration is additive.
 *
 * Lives in `iosTest`, not `commonTest`: on the Android host JVM the bundled driver loads its
 * Android variant, whose native `sqliteJni` library is absent (plan risk M8, observed). The
 * native iOS target runs the real bundled SQLite; the Android device check is V6. Runs the real [MIGRATION_2_3] on a v2 schema (the
 * DDL of `schemas/.../2.json`) in an in-memory bundled SQLite: both columns appear with the right
 * nullability/default and an existing cached quiz survives untouched.
 */
class RoomMigration2To3Test {

    private val v2Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, " +
            "`cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` INTEGER NOT NULL, `scientificName` TEXT NOT NULL, `commonName` TEXT, " +
            "`vernacularName` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `imageLicenseType` TEXT, " +
            "`classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, " +
            "PRIMARY KEY(`taxonId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` INTEGER NOT NULL, " +
            "PRIMARY KEY(`quizId`, `taxonId`), FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
            "FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    )

    private data class Column(val name: String, val type: String, val notNull: Boolean, val default: String?)

    private fun SQLiteConnection.columns(table: String): Map<String, Column> =
        prepare("PRAGMA table_info($table)").use { st ->
            buildMap {
                while (st.step()) {
                    val name = st.getText(1)
                    put(name, Column(name, st.getText(2), st.getLong(3) == 1L, if (st.isNull(4)) null else st.getText(4)))
                }
            }
        }

    @Test
    fun migrationAddsBothColumnsAndKeepsExistingRows() {
        val connection = BundledSQLiteDriver().open(":memory:")
        try {
            v2Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt) VALUES ('q1', 'Fleurs des prés', 1, 42, '2026-01-01T10:00:00')",
            )

            MIGRATION_2_3.migrate(connection)

            val columns = connection.columns("quiz")
            assertEquals(Column("authorName", "TEXT", notNull = false, default = null), columns["authorName"])
            assertEquals(Column("isOfficial", "INTEGER", notNull = true, default = "0"), columns["isOfficial"])
            assertEquals(7, columns.size)

            connection.prepare("SELECT name, isFavorite, cachedAt, authorName, isOfficial FROM quiz WHERE id = 'q1'").use { st ->
                check(st.step()) { "the cached quiz did not survive the migration" }
                assertEquals("Fleurs des prés", st.getText(0))
                assertEquals(1L, st.getLong(1))
                assertEquals(42L, st.getLong(2))
                assertEquals(true, st.isNull(3))
                assertEquals(0L, st.getLong(4))
            }
        } finally {
            connection.close()
        }
    }
}
