package org.plantaludum.mobileapp.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection

/**
 * v1 → v2: the taxon cache gains every metadata field plus the LRU/TTL
 * bookkeeping, and quizzes keep their server creation time to preserve the default order
 * when the list is served from cache.
 *
 * Additive only: existing rows keep their data; the new columns are nullable or defaulted.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE quiz ADD COLUMN createdAt TEXT NOT NULL DEFAULT ''")

        connection.exec("ALTER TABLE taxon ADD COLUMN vernacularName TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN imageAttributionText TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN imageLicenseType TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN classificationJson TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN metadataJson TEXT")
        connection.exec("ALTER TABLE taxon ADD COLUMN lastAccessedAt INTEGER NOT NULL DEFAULT 0")

        // Legacy rows were read at least when cached; keep them eligible for LRU order.
        connection.exec("UPDATE taxon SET lastAccessedAt = cachedAt")
    }
}

/**
 * v2 → v3: quizzes keep their author username and their official origin so that the offline
 * feed shows the author line and the "Official" badge like the online one.
 *
 * Additive only: existing rows get `authorName = NULL` and `isOfficial = 0`, i.e. neither line nor
 * badge until the next network refresh (graceful degradation, no forced re-download).
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE quiz ADD COLUMN authorName TEXT")
        connection.exec("ALTER TABLE quiz ADD COLUMN isOfficial INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v3 -> v4: two durable tables for favorite quizzes and their pending server operations. They are
 * kept out of `CacheMaintenanceDao`, so neither logout nor cache purges remove them.
 *
 * Additive only: no existing row moves. `quiz.isFavorite` stays unused and is 0 on every cached row.
 * The DDL is copied from `schemas/.../4.json`; Room validates it against the entities at startup.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `favorite_quiz` (`quizId` TEXT NOT NULL, `likedAt` TEXT NOT NULL, " +
                "`ownerSubject` TEXT, `name` TEXT, `createdAt` TEXT, `authorName` TEXT, `isOfficial` INTEGER NOT NULL, " +
                "`speciesJson` TEXT, PRIMARY KEY(`quizId`))",
        )
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `favorite_pending_op` (`quizId` TEXT NOT NULL, `subject` TEXT NOT NULL, " +
                "`liked` INTEGER NOT NULL, `queuedAt` INTEGER NOT NULL, PRIMARY KEY(`quizId`))",
        )
    }
}

/**
 * v4 -> v5: taxon ids become Catalogue of Life ids (TEXT). The cached ids are GBIF
 * backbone keys the server no longer knows, so the taxon cache and the quiz cache it links are
 * dropped and refilled at the next refresh. A favorite keeps its row but loses its species
 * snapshot (it held the old ids); the next sync writes it again.
 * The DDL is copied from `schemas/.../5.json`; Room validates it against the entities at startup.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("DROP TABLE IF EXISTS `quiz_taxon_cross_ref`")
        connection.exec("DROP TABLE IF EXISTS `taxon`")
        connection.exec("DELETE FROM `quiz`")
        connection.exec("UPDATE `favorite_quiz` SET `speciesJson` = NULL")
        connection.exec(TAXON_V5_DDL)
        connection.exec(QUIZ_TAXON_CROSS_REF_V5_DDL)
        connection.exec("CREATE INDEX IF NOT EXISTS `index_quiz_taxon_cross_ref_taxonId` ON `quiz_taxon_cross_ref` (`taxonId`)")
    }
}

/**
 * v5 -> v6: the taxon cache records the requested language. Existing rows get null, so each one is
 * refreshed once by the next online load, and it stays readable offline until then.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE taxon ADD COLUMN vernacularLanguage TEXT")
    }
}

/**
 * v6 -> v7: a durable table for the games played on this device. It is kept out of
 * `CacheMaintenanceDao`, so neither sign-out nor cache purges remove a game.
 *
 * Additive only: no existing table changes. The DDL is copied from `schemas/.../7.json`; Room
 * validates it against the entity at startup.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec(QUIZ_GAME_V7_DDL)
        connection.exec("CREATE INDEX IF NOT EXISTS `index_quiz_game_status_endedAt` ON `quiz_game` (`status`, `endedAt`)")
    }
}

/**
 * v7 -> v8: a game records whether the account has it, and a durable table keeps the photos seen
 * in games. Every existing game becomes pending, so that the games finished before this version
 * are sent too. `seen_photo` is kept out of `CacheMaintenanceDao`.
 *
 * Additive only: no existing row is removed. The DDL is copied from `schemas/.../8.json`; Room
 * validates it against the entities at startup.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `quiz_game` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'PENDING'")
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `seen_photo` (`photoId` INTEGER NOT NULL, `taxonId` TEXT NOT NULL, " +
                "`seenAt` INTEGER NOT NULL, PRIMARY KEY(`photoId`))",
        )
        connection.exec("CREATE INDEX IF NOT EXISTS `index_seen_photo_taxonId_seenAt` ON `seen_photo` (`taxonId`, `seenAt`)")
    }
}

/**
 * v8 -> v9: a cache table keeps the last profile content received for an account. It is listed in
 * `CacheMaintenanceDao`, so a sign-out erases it.
 *
 * Additive only: no existing table changes. The DDL is copied from `schemas/.../9.json`; Room
 * validates it against the entity at startup.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `account_profile` (`subject` TEXT NOT NULL, `memberSince` INTEGER, " +
                "`completedGameCount` INTEGER NOT NULL, `weekJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`subject`))",
        )
    }
}

/**
 * v9 -> v10: a cache table keeps the last content received for each section of the profile of an
 * account. It is listed in `CacheMaintenanceDao`, so a sign-out erases it.
 *
 * Additive only: no existing table changes. The DDL is copied from `schemas/.../10.json`; Room
 * validates it against the entity at startup.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `account_profile_section` (`subject` TEXT NOT NULL, `section` TEXT NOT NULL, " +
                "`contentJson` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`subject`, `section`))",
        )
    }
}

/**
 * v10 -> v11: the cached quiz cards and the favorite snapshots keep the id of the author of a
 * community quiz. Existing rows get NULL: their card names the author without leading to them
 * until the quiz is received again.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `quiz` ADD COLUMN `authorId` TEXT")
        connection.exec("ALTER TABLE `favorite_quiz` ADD COLUMN `authorId` TEXT")
    }
}

/**
 * v11 → v12: `account_profile` keeps the address of the avatar of the account. Existing rows get
 * NULL: the initials stay shown until the profile is received again.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `account_profile` ADD COLUMN `avatarUrl` TEXT")
    }
}

/**
 * v12 -> v13: the cached quizzes keep their position in the feed as the server returned it.
 * Existing rows get 0, so they keep the order of their creation date until a first page replaces
 * the cached feed.
 */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec("ALTER TABLE `quiz` ADD COLUMN `feedPosition` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v13 -> v14: a cache table keeps the last answers received for each species detail. It is listed
 * in `CacheMaintenanceDao`, so a sign-out erases it.
 *
 * Additive only: no existing table changes. The DDL is copied from `schemas/.../14.json`; Room
 * validates it against the entity at startup.
 */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(connection: SQLiteConnection) {
        connection.exec(
            "CREATE TABLE IF NOT EXISTS `species_detail_cache` (`taxonId` TEXT NOT NULL, `language` TEXT NOT NULL, " +
                "`taxonJson` TEXT, `namesJson` TEXT, `descriptionJson` TEXT, `photosJson` TEXT, " +
                "`cachedAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, PRIMARY KEY(`taxonId`))",
        )
    }
}

private const val QUIZ_GAME_V7_DDL =
    "CREATE TABLE IF NOT EXISTS `quiz_game` (`id` TEXT NOT NULL, `quizId` TEXT NOT NULL, `quizName` TEXT NOT NULL, " +
        "`ownerSubject` TEXT, `status` TEXT NOT NULL, `settings` TEXT NOT NULL, `questionCount` INTEGER NOT NULL, " +
        "`questionIndex` INTEGER NOT NULL, `rightCount` INTEGER NOT NULL, `startedAt` INTEGER NOT NULL, " +
        "`updatedAt` INTEGER NOT NULL, `endedAt` INTEGER, `elapsedMs` INTEGER NOT NULL, `questionElapsedMs` INTEGER NOT NULL, " +
        "`photoJson` TEXT, `contentJson` TEXT NOT NULL, `outcomesJson` TEXT NOT NULL, PRIMARY KEY(`id`))"

private const val TAXON_V5_DDL =
    "CREATE TABLE IF NOT EXISTS `taxon` (`taxonId` TEXT NOT NULL, `scientificName` TEXT NOT NULL, `commonName` TEXT, " +
        "`vernacularName` TEXT, `imageUrl` TEXT, `imageAttributionText` TEXT, `imageLicenseType` TEXT, " +
        "`classificationJson` TEXT, `metadataJson` TEXT, `cachedAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, " +
        "PRIMARY KEY(`taxonId`))"

private const val QUIZ_TAXON_CROSS_REF_V5_DDL =
    "CREATE TABLE IF NOT EXISTS `quiz_taxon_cross_ref` (`quizId` TEXT NOT NULL, `taxonId` TEXT NOT NULL, " +
        "PRIMARY KEY(`quizId`, `taxonId`), " +
        "FOREIGN KEY(`quizId`) REFERENCES `quiz`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
        "FOREIGN KEY(`taxonId`) REFERENCES `taxon`(`taxonId`) ON UPDATE NO ACTION ON DELETE CASCADE )"

/** Minimal DDL helper for a [SQLiteConnection] (no bindings needed for schema migrations). */
private fun SQLiteConnection.exec(sql: String) {
    prepare(sql).use { it.step() }
}
