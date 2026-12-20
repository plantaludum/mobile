package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v6 schema below is the DDL of
 * `schemas/.../6.json`.
 *
 * The database is a file opened by Room itself, unlike the earlier migration tests: Room compares
 * the migrated schema with the entities when it opens, so a `quiz_game` table that differs from
 * `7.json` fails the test.
 */
class RoomMigration6To7Test {

    private val v6Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, " +
            "`cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
            "PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` TEXT NOT NULL, `scientificName` TEXT NOT NULL, `commonName` TEXT, " +
            "`vernacularName` TEXT, `vernacularLanguage` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, " +
            "`imageLicenseType` TEXT, `classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, " +
            "`lastAccessedAt` INTEGER NOT NULL, PRIMARY KEY(`taxonId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` TEXT NOT NULL, " +
            "PRIMARY KEY(`quizId`, `taxonId`), FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
            "FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_quiz_taxon_cross_ref_taxonId` ON `quiz_taxon_cross_ref` (`taxonId`)",
        "CREATE TABLE IF NOT EXISTS `favorite_quiz` (`quizId` TEXT NOT NULL, `likedAt` TEXT NOT NULL, " +
            "`ownerSubject` TEXT, `name` TEXT, `createdAt` TEXT, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
            "`speciesJson` TEXT, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `favorite_pending_op` (`quizId` TEXT NOT NULL, `subject` TEXT NOT NULL, " +
            "`liked` INTEGER NOT NULL, `queuedAt` INTEGER NOT NULL, PRIMARY KEY(`quizId`))",
    )

    private val path = NSTemporaryDirectory() + "migration-6-7-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    @Test
    fun migrationKeepsTheFavoritesAndAddsTheGamesTableOfTheSchema() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v6Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO favorite_quiz (quizId, likedAt, ownerSubject, name, isOfficial, speciesJson) " +
                    "VALUES ('q1', '2026-01-02T10:00:00.000Z', 'sub', 'Fleurs des prés', 0, '[]')",
            )
            connection.execSQL("INSERT INTO favorite_pending_op (quizId, subject, liked, queuedAt) VALUES ('q1', 'sub', 1, 5)")
            connection.execSQL("PRAGMA user_version = 6")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            val favorite = database.favoriteDao().getFavorites().single()
            assertEquals("q1", favorite.quizId)
            assertEquals("Fleurs des prés", favorite.name)
            assertEquals("sub", favorite.ownerSubject)
            assertEquals(listOf("q1"), database.favoriteDao().getPendingOps("sub").map { it.quizId })

            val game = QuizGameEntity(
                id = "g1", quizId = "q1", quizName = "Fleurs des prés", ownerSubject = null,
                status = QuizGameStatus.IN_PROGRESS, settings = "level:EXPERT", questionCount = 16, questionIndex = 2,
                rightCount = 1, startedAt = 1, updatedAt = 2, endedAt = null, elapsedMs = 3, questionElapsedMs = 4,
                photoJson = null, contentJson = "{}", outcomesJson = "[]",
            )
            database.quizGameDao().insert(game)
            assertEquals(game, database.quizGameDao().getGame("g1", subject = null))
        } finally {
            database.close()
        }
    }
}
