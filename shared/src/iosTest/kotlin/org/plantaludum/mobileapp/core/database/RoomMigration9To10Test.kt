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
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionEntity
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * In `iosTest` for the same reason as [RoomMigration2To3Test]. The v9 schema below is the DDL of
 * `schemas/.../9.json`. Room opens the file itself, as in [RoomMigration6To7Test], so a migrated
 * schema that differs from `10.json` fails the test.
 */
class RoomMigration9To10Test {

    private val v9Schema = listOf(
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
    )

    private val path = NSTemporaryDirectory() + "migration-9-10-" + NSUUID().UUIDString + ".db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteTheFile() {
        listOf("", "-wal", "-shm").forEach { NSFileManager.defaultManager.removeItemAtPath(path + it, error = null) }
    }

    @Test
    fun migrationKeepsTheRowsAndAddsTheProfileSectionTableOfTheSchema() = runBlocking {
        val connection = BundledSQLiteDriver().open(path)
        try {
            v9Schema.forEach { connection.execSQL(it) }
            connection.execSQL(
                "INSERT INTO account_profile (subject, memberSince, completedGameCount, weekJson, fetchedAt) VALUES ('user-a', 4, 12, '[]', 9)",
            )
            connection.execSQL("INSERT INTO favorite_quiz (quizId, likedAt, isOfficial) VALUES ('q1', '2026-01-01T00:00:00Z', 0)")
            connection.execSQL("PRAGMA user_version = 9")
        } finally {
            connection.close()
        }

        val database = getRoomDatabase(
            Room.databaseBuilder<PlantaludumDatabase>(name = path, factory = { PlantaludumDatabaseConstructor.initialize() })
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        try {
            assertEquals(
                AccountProfileEntity("user-a", memberSince = 4, completedGameCount = 12, weekJson = "[]", fetchedAt = 9),
                database.accountProfileDao().observe("user-a").first(),
            )
            assertEquals(setOf("account_profile", "favorite_quiz"), database.tablesWithRows())

            val dao = database.accountProfileSectionDao()
            val quizzes = AccountProfileSection.MY_QUIZZES.name
            val games = AccountProfileSection.LAST_GAMES.name
            assertNull(dao.observe("user-a", quizzes).first())
            val row = AccountProfileSectionEntity("user-a", quizzes, contentJson = "{}", fetchedAt = 9)
            dao.upsert(row)
            dao.upsert(row.copy(contentJson = "{\"total\":1}", fetchedAt = 10))
            dao.upsert(row.copy(section = games, contentJson = "[]"))
            assertEquals(row.copy(contentJson = "{\"total\":1}", fetchedAt = 10), dao.observe("user-a", quizzes).first())
            assertEquals("[]", dao.observe("user-a", games).first()?.contentJson)
            assertNull(dao.observe("user-b", quizzes).first())
        } finally {
            database.close()
        }
    }
}
