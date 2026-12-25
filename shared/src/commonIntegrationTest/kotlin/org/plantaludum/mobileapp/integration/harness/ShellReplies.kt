package org.plantaludum.mobileapp.integration.harness

/** The first page of Explore, which the app shell shows first. */
internal const val FEED_PATH = "/api/v1/feed?page=0&size=20&includeTaxon=true&includeTaxonPreview=true&includeAuthor=true"

/**
 * The answers to what the app shell of the signed-in user [subject] sends by itself: the favorites
 * and the games of the account, both empty, and the profile of the account. The first two are
 * asked at the sign-in and again each time the shell is resumed, so their number depends on the
 * device: pass them as `ambient`.
 */
internal fun shellSyncReplies(subject: String): List<Reply> = listOf(
    Reply("/api/v1/quiz-likes", "[]"),
    Reply(finishedGamesPath(size = 100), pageJson(emptyList(), size = 100)),
) + accountProfileReplies(subject)
