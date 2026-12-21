package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.core.database.game.SeenPhotoEntity
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v7 schema below is the DDL of
 * `schemas/.../7.json`. Room opens the file itself, as in [RoomMigration6To7Test], so a migrated
 * schema that differs from `8.json` fails the test.
 */
class RoomMigration7To8Test {

    private val v7Schema = listOf(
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
        "CREATE TABLE IF NOT EXISTS `quiz_game` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizName` TEXT NOT NULL, " +
            "`ownerSubject` TEXT, `status` TEXT NOT NULL, `settings` TEXT NOT NULL, `questionCount` INTEGER NOT NULL, " +
            "`questionIndex` INTEGER NOT NULL, `rightCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, " +
            "`updatedAt` INTEGER NOT NULL, `endedAt` INTEGER, `elapsedMs` INTEGER NOT NULL, `questionElapsedMs` INTEGER NOT NULL, " +
            "`photoJson` TEXT, `contentJson` TEXT NOT NULL, `outcomesJson` TEXT NOT NULL, PRIMARY KEY(`id`))",
        "CREATE INDEX IF NOT EXISTS `index_quiz_game_status_endedAt` ON `quiz_game` (`status`, `endedAt`)",
    )

    private val path = NSTemporaryDirectory() + "migration-7-8-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    private fun insertGame(id: String, owner: String?, status: String, endedAt: Long?) =
        "INSERT INTO quiz_game (id, quizId, quizName, ownerSubject, status, settings, questionCount, questionIndex, rightCount, " +
            "startedAt, updatedAt, endedAt, elapsedMs, questionElapsedMs, photoJson, contentJson, outcomesJson) VALUES " +
            "('$id', 'q-$id', 'Quiz $id', ${owner?.let { "'$it'" } ?: "NULL"}, '$status', 'level:EXPERT', 16, 3, 2, 1, 2, " +
            "${endedAt ?: "NULL"}, 30, 4, NULL, '{\"content\":\"$id\"}', '[\"$id\"]')"

    @Test
    fun migrationKeepsTheGamesAsPendingAndAddsTheSeenPhotosTableOfTheSchema() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v7Schema.forEach { connection.execSQL(it) }
            connection.execSQL(insertGame("done", owner = "sub", status = QuizGameStatus.COMPLETED, endedAt = 9))
            connection.execSQL(insertGame("going", owner = null, status = QuizGameStatus.IN_PROGRESS, endedAt = null))
            connection.execSQL("PRAGMA user_version = 7")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            val done = database.quizGameDao().getGame("done", subject = "sub")!!
            assertEquals("q-done", done.quizId)
            assertEquals("Quiz done", done.quizName)
            assertEquals("sub", done.ownerSubject)
            assertEquals(QuizGameStatus.COMPLETED, done.status)
            assertEquals(9L, done.endedAt)
            assertEquals(2, done.rightCount)
            assertEquals("{\"content\":\"done\"}", done.contentJson)
            assertEquals("[\"done\"]", done.outcomesJson)
            assertEquals(QuizGameSyncStatus.PENDING, done.syncStatus)

            val going = database.quizGameDao().getGame("going", subject = null)!!
            assertEquals(QuizGameStatus.IN_PROGRESS, going.status)
            assertEquals(3, going.questionIndex)
            assertEquals(QuizGameSyncStatus.PENDING, going.syncStatus)

            database.seenPhotoDao().markSeen(SeenPhotoEntity(photoId = 5, taxonId = "daisy", seenAt = 1), limit = 500)
            assertEquals(listOf(SeenPhotoEntity(5, "daisy", 1)), database.seenPhotoDao().getSeen(listOf("daisy")))
        } finally {
            database.close()
        }
    }
}
