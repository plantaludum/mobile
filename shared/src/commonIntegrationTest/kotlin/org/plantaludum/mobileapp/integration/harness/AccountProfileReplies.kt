package org.plantaludum.mobileapp.integration.harness

internal const val OWN_PROFILE_PATH = "/api/v1/user-profiles/me"

/** The device of a scenario is in UTC. */
internal const val STATISTICS_PATH = "/api/v1/quiz-statistics?timeZone=UTC"

/** A scenario starts at time 0, a Thursday: its week runs from Monday 29 December 1969. */
internal val WEEK_OF_TIME_ZERO = listOf("1969-12-29", "1969-12-30", "1969-12-31", "1970-01-01", "1970-01-02", "1970-01-03", "1970-01-04")

/**
 * The two answers that a screen of a signed-in user asks for when it opens: the profile screen
 * and the Account screen. [week] holds the finished games of the current week, from Monday.
 */
internal fun accountProfileReplies(
    subject: String,
    username: String = subject,
    memberSince: String? = "1969-12-10T09:30:00Z",
    completedGameCount: Int = 0,
    week: List<Int> = List(7) { 0 },
): List<Reply> {
    val since = memberSince?.let { "\"$it\"" } ?: "null"
    val days = WEEK_OF_TIME_ZERO.zip(week).joinToString(",") { (date, count) -> """{"date":"$date","completedGameCount":$count}""" }
    return listOf(
        Reply(OWN_PROFILE_PATH, """{"id":"$subject","username":"$username","memberSince":$since}"""),
        Reply(STATISTICS_PATH, """{"completedGameCount":$completedGameCount,"week":[$days]}"""),
    )
}

/** The same two requests without network. */
internal fun accountProfileOffline(): List<Reply> = listOf(Reply(OWN_PROFILE_PATH, offline = true), Reply(STATISTICS_PATH, offline = true))
