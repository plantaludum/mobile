package org.plantaludum.mobileapp.core.database

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** In `iosTest` for the same reason as [RoomMigration2To3Test]. The v5 DDL is that of `schemas/.../5.json`. */
class RoomMigration5To6Test {

    private val v5TaxonDdl =
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` TEXT NOT NULL, `scientificName` TEXT NOT NULL, `commonName` TEXT, " +
            "`vernacularName` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `imageLicenseType` TEXT, " +
            "`classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, " +
            "PRIMARY KEY(`taxonId`))"

    @Test
    fun migrationKeepsTheTaxonsWithoutALanguageMarker() {
        val connection = BundledSQLiteDriver().open(":memory:")
        try {
            connection.execSQL(v5TaxonDdl)
            connection.execSQL(
                "INSERT INTO taxon (taxonId, scientificName, vernacularName, cachedAt, lastAccessedAt) " +
                    "VALUES ('3W7ZK', 'Bellis perennis', 'Pâquerette', 1, 1)",
            )

            MIGRATION_5_6.migrate(connection)

            connection.prepare("SELECT vernacularName, vernacularLanguage FROM taxon WHERE taxonId = '3W7ZK'").use { st ->
                assertTrue(st.step())
                assertEquals("Pâquerette", st.getText(0))
                assertTrue(st.isNull(1))
            }
        } finally {
            connection.close()
        }
    }
}
