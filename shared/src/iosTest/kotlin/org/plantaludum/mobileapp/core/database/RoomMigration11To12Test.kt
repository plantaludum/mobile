package org.plantaludum.mobileapp.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.database.profile.AccountProfileEntity
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v11 schema below is the DDL of
 * `schemas/.../11.json`. Room opens the file itself, as in [RoomMigration6To7Test], so a migrated
 * schema that differs from `12.json` fails the test.
 */
class RoomMigration11To12Test {

    private val v11Schema = listOf(
        "CREATE TABLE IF NOT EXISTS `quiz` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL" +
            ", `cachedAt` INTEGER NOT NULL, `createdAt` TEXT NOT NULL, `authorName` TEXT, `isOfficial` INTEGER NOT NULL" +
            ", `authorId` TEXT, PRIMARY KEY(`id`))",
        "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` TEXT NOT NULL, `scientificName` TEXT NOT NULL, `commonName` " +
            "TEXT, `vernacularName` TEXT, `vernacularLanguage` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `ima" +
            "geLicenseType` TEXT, `classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `lastAcc" +
            "essedAt` INTEGER NOT NULL, PRIMARY KEY(`taxonId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` TEXT NOT NULL, PRIMAR" +
            "Y KEY(`quizId`, `taxonId`), FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE CA" +
            "SCADE , FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        "CREATE INDEX IF NOT EXISTS `index_quiz_taxon_cross_ref_taxonId` ON `quiz_taxon_cross_ref` (`taxonId`)",
        "CREATE TABLE IF NOT EXISTS `favorite_quiz` (`quizId` TEXT NOT NULL, `likedAt` TEXT NOT NULL, `ownerSubject" +
            "` TEXT, `name` TEXT, `createdAt` TEXT, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, `speciesJson` TEX" +
            "T, `authorId` TEXT, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `favorite_pending_op` (`quizId` TEXT NOT NULL, `subject` TEXT NOT NULL, `liked`" +
            " INTEGER NOT NULL, `queuedAt` INTEGER NOT NULL, PRIMARY KEY(`quizId`))",
        "CREATE TABLE IF NOT EXISTS `quiz_game` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizName` TEXT NOT NU" +
            "LL, `ownerSubject` TEXT, `status` TEXT NOT NULL, `settings` TEXT NOT NULL, `questionCount` INTEGER NOT NUL" +
            "L, `questionIndex` INTEGER NOT NULL, `rightCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, `updated" +
            "At` INTEGER NOT NULL, `endedAt` INTEGER, `elapsedMs` INTEGER NOT NULL, `questionElapsedMs` INTEGER NOT NUL" +
            "L, `photoJson` TEXT, `contentJson` TEXT NOT NULL, `outcomesJson` TEXT NOT NULL, `syncStatus` TEXT NOT NULL" +
            " DEFAULT 'PENDING', PRIMARY KEY(`id`))",
        "CREATE INDEX IF NOT EXISTS `index_quiz_game_status_endedAt` ON `quiz_game` (`status`, `endedAt`)",
        "CREATE TABLE IF NOT EXISTS `seen_photo` (`photoId` INTEGER NOT NULL, `taxonId` TEXT NOT NULL, `seenAt` INT" +
            "EGER NOT NULL, PRIMARY KEY(`photoId`))",
        "CREATE INDEX IF NOT EXISTS `index_seen_photo_taxonId_seenAt` ON `seen_photo` (`taxonId`, `seenAt`)",
        "CREATE TABLE IF NOT EXISTS `account_profile` (`subject` TEXT NOT NULL, `memberSince` INTEGER, `completedGa" +
            "meCount` INTEGER NOT NULL, `weekJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`subject`))",
        "CREATE TABLE IF NOT EXISTS `account_profile_section` (`subject` TEXT NOT NULL, `section` TEXT NOT NULL, `c" +
            "ontentJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`subject`, `section`))",
    )

    private val path = NSTemporaryDirectory() + "migration-11-12-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    @Test
    fun migrationKeepsTheAccountProfileAndGivesItNoAvatarAddress() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v11Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO account_profile (subject, memberSince, completedGameCount, weekJson, fetchedAt) VALUES ('user-a', 4, 12, '[]', 9)",
            )
            connection.execSQL("PRAGMA user_version = 11")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            val dao = database.accountProfileDao()
            val row = AccountProfileEntity("user-a", memberSince = 4, completedGameCount = 12, weekJson = "[]", fetchedAt = 9, avatarUrl = null)
            assertEquals(row, dao.observe("user-a").first())
            assertNull(dao.observeAvatarUrl("user-a").first())

            dao.upsert(row.copy(avatarUrl = "https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1"))
            assertEquals("https://api.example.org/api/v1/user-profiles/user-a/avatar?v=1", dao.observeAvatarUrl("user-a").first())
            assertNull(dao.observeAvatarUrl("user-b").first())
        } finally {
            database.close()
        }
    }
}
