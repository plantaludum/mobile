package org.plantaludum.mobileapp.integration.harness

import org.plantaludum.mobileapp.config.BuildKonfig

internal const val OWN_PROFILE_PATH = "/api/v1/user-profiles/me"

/** The device of a scenario is in UTC. */
internal const val STATISTICS_PATH = "/api/v1/quiz-statistics?timeZone=UTC"

/** A scenario starts at time 0, a Thursday: its week runs from Monday 29 December 1969. */
internal val WEEK_OF_TIME_ZERO = listOf("1969-12-29", "1969-12-30", "1969-12-31", "1970-01-01", "1970-01-02", "1970-01-03", "1970-01-04")

/** The address of the avatar of [userId] as the API gives it, relative to its root. */
internal fun avatarPath(userId: String, revision: Int = 1): String = "/api/v1/user-profiles/$userId/avatar?v=$revision"

/** The address that the app loads for [path]: the one to look for in `app.imageRequests`. */
internal fun avatarUrl(path: String): String = BuildKonfig.API_BASE_URL.trimEnd('/') + path

/**
 * The two answers that the app asks for when a session starts, and that the profile screen and
 * the Account screen of a signed-in user ask for when they open. [week] holds the finished games
 * of the current week, from Monday. [avatarPath] is the avatar address of the answer; null for an
 * account without one.
 */
internal fun accountProfileReplies(
    subject: String,
    username: String = subject,
    memberSince: String? = "1969-12-10T09:30:00Z",
    completedGameCount: Int = 0,
    week: List<Int> = List(7) { 0 },
    avatarPath: String? = null,
): List<Reply> {
    val avatar = avatarPath?.let { "\"$it\"" } ?: "null"
    val since = memberSince?.let { "\"$it\"" } ?: "null"
    val days = WEEK_OF_TIME_ZERO.zip(week).joinToString(",") { (date, count) -> """{"date":"$date","completedGameCount":$count}""" }
    return listOf(
        Reply(OWN_PROFILE_PATH, """{"id":"$subject","username":"$username","memberSince":$since,"avatarUrl":$avatar}"""),
        Reply(STATISTICS_PATH, """{"completedGameCount":$completedGameCount,"week":[$days]}"""),
    )
}

/** The same two requests without network. */
internal fun accountProfileOffline(): List<Reply> = listOf(Reply(OWN_PROFILE_PATH, offline = true), Reply(STATISTICS_PATH, offline = true))
