package org.plantaludum.mobileapp.integration.harness

/** The page of the quizzes of [subject], latest first, optionally of one [visibility]. */
internal fun authorQuizzesPath(subject: String, size: Int, visibility: String? = null, page: Int = 0): String =
    "/api/v1/quizzes/search?" + visibility?.let { "visibility=$it&" }.orEmpty() +
        "author=$subject&direction=DESC&page=$page&size=$size&includeTaxonPreview=true&includeTaxon=true&includeAuthor=false&liked=false"

/** The page of the finished games of the account, latest first. */
internal fun finishedGamesPath(size: Int, page: Int = 0): String = "/api/v1/quiz-games?status=COMPLETED&page=$page&size=$size"

internal const val PROFILE_QUIZZES_SIZE = 10
internal const val PROFILE_GAMES_SIZE = 3

/** One quiz of a page of quizzes. The first plant has no photo, the second has one. */
internal fun quizJson(id: String, name: String, visibility: String = "GLOBAL", updatedAt: String = "1969-12-31T10:00:00"): String =
    """{"id":"$id","name":"$name","type":"USER_REGISTERED","visibility":"$visibility","createdAt":"1969-12-01T10:00:00","updatedAt":"$updatedAt",""" +
        """"species":[{"taxonId":"1","observationIds":[]},{"taxonId":"2","observationIds":[],""" +
        """"preview":{"url":"https://example.org/$id.jpg","type":"StillImage","attributionText":"Alex — CC_BY","licenseType":"CC_BY","allowsReuse":true}}]}"""

/** One finished game of a page of games. Without a [quizName] the quiz is no longer available. */
internal fun gameJson(id: String, quizName: String?, finishedAt: String = "1970-01-01T00:00:00Z"): String {
    val quiz = if (quizName == null) {
        """"quizName":null,"quizPhoto":null"""
    } else {
        """"quizName":"$quizName","quizPhoto":{"url":"https://example.org/$id.jpg","type":"StillImage","attributionText":"Sam — CC_BY","licenseType":"CC_BY","allowsReuse":true}"""
    }
    return """{"id":"$id","userId":"u1","quizId":"quiz-$id","status":"COMPLETED",""" +
        """"settings":{"level":"EXPERT","plantCount":4,"photosPerQuestion":1,"names":"SCIENTIFIC","timeLimitSeconds":20},""" +
        """"questionCount":8,"rightAnswerCount":7,"durationSeconds":240,"startedAt":"$finishedAt","finishedAt":"$finishedAt","errors":[],$quiz}"""
}

/** A page of [items] already written as JSON. [total] is the number of items of every page. */
internal fun pageJson(items: List<String>, total: Int = items.size, size: Int = 20): String =
    """{"items":[${items.joinToString(",")}],"page":0,"size":$size,"totalElements":$total,"totalPages":${if (total == 0) 0 else (total + size - 1) / size}}"""

/**
 * The two answers that the profile screen of a signed-in user asks for beside
 * [accountProfileReplies]: its latest quizzes and its last finished games.
 */
internal fun profileSectionReplies(
    subject: String,
    quizzes: List<String> = emptyList(),
    quizTotal: Int = quizzes.size,
    games: List<String> = emptyList(),
): List<Reply> = listOf(
    Reply(authorQuizzesPath(subject, PROFILE_QUIZZES_SIZE), pageJson(quizzes, quizTotal, PROFILE_QUIZZES_SIZE)),
    Reply(finishedGamesPath(PROFILE_GAMES_SIZE), pageJson(games, size = PROFILE_GAMES_SIZE)),
)

/** The same two requests without network. */
internal fun profileSectionsOffline(subject: String): List<Reply> = listOf(
    Reply(authorQuizzesPath(subject, PROFILE_QUIZZES_SIZE), offline = true),
    Reply(finishedGamesPath(PROFILE_GAMES_SIZE), offline = true),
)
