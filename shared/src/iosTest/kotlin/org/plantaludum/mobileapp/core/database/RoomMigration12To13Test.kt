package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v12 schema below is the DDL of
 * `schemas/.../12.json`. Room opens the file itself, as in [RoomMigration6To7Test], so a migrated
 * schema that differs from `13.json` fails the test.
 */
class RoomMigration12To13Test {

    private val v12Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL," +
            " `cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
            "`authorId` TEXT, PRIMARY KEY(`id`))",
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

    private val path = NSTemporaryDirectory() + "migration-12-13-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    @Test
    fun migrationKeepsTheCachedQuizzesInTheirFormerOrderUntilAFirstPageReplacesThem() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v12Schema.forEach { connection.execSQL(it) }
            listOf("old" to "2026-01-01T10:00:00", "recent" to "2026-03-01T10:00:00").forEach { (id, createdAt) ->
                connection.execSQL(
                    "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial, authorId) " +
                        "VALUES ('$id', 'Quiz $id', 0, 5, '$createdAt', 'jane.doe', 0, 'author-1')",
                )
            }
            connection.execSQL("PRAGMA user_version = 12")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            val dao = database.quizDao()
            fun row(id: String, createdAt: String, feedPosition: Int) = QuizEntity(
                id, "Quiz $id", isFavorite = false, cachedAt = 5, createdAt = createdAt, authorName = "jane.doe", authorId = "author-1",
                feedPosition = feedPosition,
            )
            val old = row("old", "2026-01-01T10:00:00", feedPosition = 0)
            val recent = row("recent", "2026-03-01T10:00:00", feedPosition = 0)
            assertEquals(listOf(recent, old), dao.getQuizzesWithTaxons().map { it.quiz })

            dao.replaceFeed(listOf(old, recent.copy(feedPosition = 1)), emptyList(), emptyList())
            assertEquals(listOf(old, recent.copy(feedPosition = 1)), dao.getQuizzesWithTaxons().map { it.quiz })

            val next = row("next", "2026-06-01T10:00:00", feedPosition = 2)
            dao.addToFeed(listOf(next), emptyList(), emptyList())
            assertEquals(listOf("old", "recent", "next"), dao.getQuizzesWithTaxons().map { it.quiz.id })

            dao.replaceFeed(listOf(next.copy(feedPosition = 0), old.copy(feedPosition = 1)), emptyList(), emptyList())
            assertEquals(listOf(next.copy(feedPosition = 0), old.copy(feedPosition = 1)), dao.getQuizzesWithTaxons().map { it.quiz })
        } finally {
            database.close()
        }
    }
}
