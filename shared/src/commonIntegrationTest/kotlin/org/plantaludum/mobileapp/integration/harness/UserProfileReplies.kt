package org.plantaludum.mobileapp.integration.harness

import io.ktor.http.HttpStatusCode

internal fun userProfilePath(userId: String): String = "/api/v1/user-profiles/$userId"

/** The device of a scenario is in UTC. */
internal fun userStatisticsPath(userId: String): String = "/api/v1/quiz-statistics/$userId?timeZone=UTC"

/** The page of the public community quizzes of [userId], latest first. */
internal fun publicQuizzesPath(userId: String, size: Int, page: Int = 0): String =
    "/api/v1/quizzes/search?visibility=GLOBAL&type=USER_REGISTERED&author=$userId&direction=DESC&page=$page&size=$size" +
        "&includeTaxonPreview=true&includeTaxon=true&includeAuthor=false&liked=false"

internal const val USER_PROFILE_QUIZZES_SIZE = 10
internal const val PUBLIC_QUIZZES_SIZE = 20

/**
 * The three answers that the profile of another account asks for when it opens: the profile, the
 * play figures and the latest public quizzes. [week] holds the finished games of the current
 * week, from Monday. [avatarPath] is the avatar address of the answer; null for an account
 * without one.
 */
internal fun userProfileReplies(
    userId: String,
    username: String,
    memberSince: String? = "1967-12-10T09:30:00Z",
    completedGameCount: Int = 0,
    week: List<Int> = List(7) { 0 },
    quizzes: List<String> = emptyList(),
    quizTotal: Int = quizzes.size,
    avatarPath: String? = null,
): List<Reply> {
    val avatar = avatarPath?.let { "\"$it\"" } ?: "null"
    val since = memberSince?.let { "\"$it\"" } ?: "null"
    val days = WEEK_OF_TIME_ZERO.zip(week).joinToString(",") { (date, count) -> """{"date":"$date","completedGameCount":$count}""" }
    return listOf(
        Reply(userProfilePath(userId), """{"id":"$userId","username":"$username","memberSince":$since,"avatarUrl":$avatar}"""),
        Reply(userStatisticsPath(userId), """{"completedGameCount":$completedGameCount,"week":[$days]}"""),
        Reply(publicQuizzesPath(userId, USER_PROFILE_QUIZZES_SIZE), pageJson(quizzes, quizTotal, USER_PROFILE_QUIZZES_SIZE)),
    )
}

/**
 * The same three requests for an account that no longer exists. The server still answers the
 * search, with no quiz.
 */
internal fun userProfileGoneReplies(userId: String): List<Reply> {
    val gone = """{"code":"USER_PROFILE_NOT_FOUND","message":"User profile not found"}"""
    return listOf(
        Reply(userProfilePath(userId), gone, HttpStatusCode.NotFound),
        Reply(userStatisticsPath(userId), gone, HttpStatusCode.NotFound),
        Reply(publicQuizzesPath(userId, USER_PROFILE_QUIZZES_SIZE), pageJson(emptyList(), size = USER_PROFILE_QUIZZES_SIZE)),
    )
}
