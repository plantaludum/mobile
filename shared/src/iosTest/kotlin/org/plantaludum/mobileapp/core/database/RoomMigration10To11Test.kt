package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v10 schema below is the DDL of
 * `schemas/.../10.json`. Room opens the file itself, as in [RoomMigration6To7Test], so a migrated
 * schema that differs from `11.json` fails the test.
 */
class RoomMigration10To11Test {

    private val v10Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NUL" +
            "L, `cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, `authorName` TEXT, `isOfficial` INTEGER NOT NU" +
            "LL, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` TEXT NOT NULL, `scientificName` TEXT NOT NULL, `commonName`" +
            " TEXT, `vernacularName` TEXT, `vernacularLanguage` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `i" +
            "mageLicenseType` TEXT, `classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `last" +
            "AccessedAt` INTEGER NOT NULL, PRIMARY KEY(`taxonId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` TEXT NOT NULL, PRIMA" +
            "RY KEY(`quizId`, `taxonId`), FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE " +
            "CASCADE , FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_quiz_taxon_cross_ref_taxonId` ON `quiz_taxon_cross_ref` (`taxonId`)",
        "CREATE TABLE IF NOT EXISTS `favorite_quiz` (`quizId` TEXT NOT NULL, `likedAt` TEXT NOT NULL, `ownerSubjec" +
            "t` TEXT, `name` TEXT, `createdAt` TEXT, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, `speciesJson` T" +
            "EXT, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `favorite_pending_op` (`quizId` TEXT NOT NULL, `subject` TEXT NOT NULL, `liked" +
            "` INTEGER NOT NULL, `queuedAt` INTEGER NOT NULL, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_game` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizName` TEXT NOT N" +
            "ULL, `ownerSubject` TEXT, `status` TEXT NOT NULL, `settings` TEXT NOT NULL, `questionCount` INTEGER NOT N" +
            "ULL, `questionIndex` INTEGER NOT NULL, `rightCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `upda" +
            "tedAt` INTEGER NOT NULL, `endedAt` INTEGER, `elapsedMs` INTEGER NOT NULL, `questionElapsedMs` INTEGER NOT" +
            " NULL, `photoJson` TEXT, `contentJson` TEXT NOT NULL, `outcomesJson` TEXT NOT NULL, `syncStatus` TEXT NOT" +
            " NULL DEFAULT 'PENDING', PRIMARY KEY(`id`))",
        "CREATE INDEX IF NOT EXISTS `index_quiz_game_status_endedAt` ON `quiz_game` (`status`, `endedAt`)",
        "CREATE TABLE IF NOT EXISTS `seen_photo` (`photoId` INTEGER NOT NULL, `taxonId` TEXT NOT NULL, `seenAt` IN" +
            "TEGER NOT NULL, PRIMARY KEY(`photoId`))",
        "CREATE INDEX IF NOT EXISTS `index_seen_photo_taxonId_seenAt` ON `seen_photo` (`taxonId`, `seenAt`)",
        "CREATE TABLE IF NOT EXISTS `account_profile` (`subject` TEXT NOT NULL, `memberSince` INTEGER, `completedG" +
            "ameCount` INTEGER NOT NULL, `weekJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`subject`" +
            "))",
        "CREATE TABLE IF NOT EXISTS `account_profile_section` (`subject` TEXT NOT NULL, `section` TEXT NOT NULL, `" +
            "contentJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`subject`, `section`))",
    )

    private val path = NSTemporaryDirectory() + "migration-10-11-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    @Test
    fun migrationKeepsTheQuizAndTheFavoriteAndGivesThemNoAuthorId() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v10Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO quiz (id, name, isFavorite, cachedAt, createdAt, authorName, isOfficial) " +
                    "VALUES ('q1', 'Flore', 0, 5, '2026-01-01T10:00:00', 'jane.doe', 0)",
            )
            connection.execSQL(
                "INSERT INTO favorite_quiz (quizId, likedAt, name, authorName, isOfficial) " +
                    "VALUES ('q2', '2026-01-01T00:00:00.000Z', 'Arbres', 'alex', 0)",
            )
            connection.execSQL("PRAGMA user_version = 10")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            assertEquals(
                QuizEntity("q1", "Flore", isFavorite = false, cachedAt = 5, createdAt = "2026-01-01T10:00:00", authorName = "jane.doe", authorId = null),
                database.quizDao().getQuizzesWithTaxons().single().quiz,
            )
            val favorite = FavoriteQuizEntity("q2", "2026-01-01T00:00:00.000Z", ownerSubject = null, name = "Arbres", authorName = "alex", authorId = null)
            assertEquals(favorite, database.favoriteDao().getFavorite("q2"))

            // The new column is written by both statements that list their columns by hand.
            database.quizDao().upsertQuizKeepingFavorite("q1", "Flore", 6, "2026-01-01T10:00:00", "jane.doe", false, "author-1", 0)
            assertEquals("author-1", database.quizDao().getQuizzesWithTaxons().single().quiz.authorId)
            database.favoriteDao().updateSnapshot("q2", "Arbres", null, "alex", false, null, "author-2")
            assertEquals(favorite.copy(authorId = "author-2"), database.favoriteDao().getFavorite("q2"))
        } finally {
            database.close()
        }
    }
}
