package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.species.SpeciesDetailEntity
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v13 schema below is the DDL of
 * `schemas/.../13.json`. Room opens the file itself, as in [RoomMigration6To7Test], so a migrated
 * schema that differs from `14.json` fails the test.
 */
class RoomMigration13To14Test {

    private val v13Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL," +
            " `cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
            "`authorId` TEXT, `feedPosition` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` TEXT NOT NULL, `scientificName` TEXT NOT NULL, `commonName` T" +
            "EXT, `vernacularName` TEXT, `vernacularLanguage` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `image" +
            "LicenseType` TEXT, `classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `lastAccess" +
            "edAt` INTEGER NOT NULL, PRIMARY KEY(`taxonId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` TEXT NOT NULL, PRIMARY" +
            " KEY(`quizId`, `taxonId`), FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE CASC" +
            "ADE , FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_quiz_taxon_cross_ref_taxonId` ON `quiz_taxon_cross_ref` (`taxonId`)",
        "CREATE TABLE IF NOT EXISTS `favorite_quiz` (`quizId` TEXT NOT NULL, `likedAt` TEXT NOT NULL, `ownerSubject`" +
            " TEXT, `name` TEXT, `createdAt` TEXT, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, `speciesJson` TEXT," +
            " `authorId` TEXT, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `favorite_pending_op` (`quizId` TEXT NOT NULL, `subject` TEXT NOT NULL, `liked` " +
            "INTEGER NOT NULL, `queuedAt` INTEGER NOT NULL, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_game` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizName` TEXT NOT NUL" +
            "L, `ownerSubject` TEXT, `status` TEXT NOT NULL, `settings` TEXT NOT NULL, `questionCount` INTEGER NOT NULL," +
            " `questionIndex` INTEGER NOT NULL, `rightCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `updatedAt`" +
            " INTEGER NOT NULL, `endedAt` INTEGER, `elapsedMs` INTEGER NOT NULL, `questionElapsedMs` INTEGER NOT NULL, `" +
            "photoJson` TEXT, `contentJson` TEXT NOT NULL, `outcomesJson` TEXT NOT NULL, `syncStatus` TEXT NOT NULL DEFA" +
            "ULT 'PENDING', PRIMARY KEY(`id`))",
        "CREATE INDEX IF NOT EXISTS `index_quiz_game_status_endedAt` ON `quiz_game` (`status`, `endedAt`)",
        "CREATE TABLE IF NOT EXISTS `seen_photo` (`photoId` INTEGER NOT NULL, `taxonId` TEXT NOT NULL, `seenAt` INTE" +
            "GER NOT NULL, PRIMARY KEY(`photoId`))",
        "CREATE INDEX IF NOT EXISTS `index_seen_photo_taxonId_seenAt` ON `seen_photo` (`taxonId`, `seenAt`)",
        "CREATE TABLE IF NOT EXISTS `account_profile` (`subject` TEXT NOT NULL, `memberSince` INTEGER, `completedGam" +
            "eCount` INTEGER NOT NULL, `weekJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, `avatarUrl` TEXT, PRIMARY" +
            " KEY(`subject`))",
        "CREATE TABLE IF NOT EXISTS `account_profile_section` (`subject` TEXT NOT NULL, `section` TEXT NOT NULL, `co" +
            "ntentJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`subject`, `section`))",
    )

    private val path = NSTemporaryDirectory() + "migration-13-14-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    @Test
    fun migrationAddsAnEmptySpeciesDetailCacheAndKeepsTheCachedQuizzes() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v13Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial, authorId, feedPosition) " +
                    "VALUES ('q1', 'Quiz q1', 0, 5, '2026-01-01T10:00:00', 'jane.doe', 0, 'author-1', 3)",
            )
            connection.execSQL("PRAGMA user_version = 13")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            val dao = database.speciesDetailDao()
            assertEquals(0, dao.count())
            assertNull(dao.get("4C6QK"))

            val row = SpeciesDetailEntity(
                taxonId = "4C6QK", language = "fr", taxonJson = "{}", photosJson = "{}", cachedAt = 10, lastAccessedAt = 10,
            )
            dao.save(row, maxEntries = 200)
            assertEquals(row, dao.get("4C6QK"))

            val quiz = database.quizDao().getQuizzesWithTaxons().single().quiz
            assertEquals("q1", quiz.id)
            assertEquals(3, quiz.feedPosition)
        } finally {
            database.close()
        }
    }
}
