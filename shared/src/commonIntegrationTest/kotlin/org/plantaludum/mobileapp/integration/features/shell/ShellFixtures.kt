package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import io.ktor.http.HttpMethod
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.core.database.favorite.FavoriteDao
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameDao
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_SEARCH_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOG_IN_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_BAR_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_ACCOUNT_CARD_TAG
import org.plantaludum.mobileapp.features.settings.presentation.settings.SETTINGS_LOG_IN_TAG
import org.plantaludum.mobileapp.integration.harness.FEED_PATH
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.TestApp
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.openSettings
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.profileSectionReplies
import org.plantaludum.mobileapp.integration.harness.shellSyncReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_cd_active_count
import plantaludum.shared.generated.resources.filters_cd_button
import plantaludum.shared.generated.resources.filters_origin_community
import kotlin.math.abs

internal const val AUTHOR_ID = "author-1"
internal const val AUTHOR_NAME = "flora_alpina"
internal const val SEARCH_TERM = "flore"

// Enough quizzes for the lists of Explore and of the search to scroll on every device.
private const val QUIZ_COUNT = 20

/** Finished games stored by [storeFinishedGames], the most that the Games screen lists. */
internal const val FINISHED_GAME_COUNT = 10

/** The origin filter "Community", as [searchReply] sends it to the API. */
internal const val COMMUNITY_TYPE = "USER_REGISTERED"

// A distance under one pixel is a rounding of the layout.
private const val SAME_POSITION_PX = 1f

internal fun quizName(number: Int) = "Flore $number"

// Without species: the feed caches each species with its taxon, which these scenarios are not about.
private fun quiz(number: Int) =
    """{"id":"q$number","name":"${quizName(number)}","type":"USER_REGISTERED","visibility":"GLOBAL",""" +
        """"createdAt":"1969-12-01T10:00:00","updatedAt":"1969-12-31T10:00:00",""" +
        """"author":"$AUTHOR_ID","authorName":"$AUTHOR_NAME","species":[]}"""

/** One page of Explore with [quizName] 1 to 20. */
internal fun longFeedReply() = Reply(FEED_PATH, pageJson(List(QUIZ_COUNT) { """{"type":"QUIZ","quiz":${quiz(it + 1)}}""" }))

/** One page of results for [SEARCH_TERM] with [quizName] 1 to 20. [type] is the origin filter sent to the API. */
internal fun searchReply(type: String? = null, offline: Boolean = false) = Reply(
    "/api/v1/quizzes/search?name=$SEARCH_TERM" + type?.let { "&type=$it" }.orEmpty() +
        "&direction=DESC&page=0&size=20&includeTaxonPreview=true&includeTaxon=true&includeAuthor=true&liked=false",
    pageJson(List(QUIZ_COUNT) { quiz(it + 1) }),
    offline = offline,
)

internal fun detailReply(number: Int) = Reply(
    "/api/v1/quizzes/q$number/detail",
    """{"id":"q$number","name":"${quizName(number)}","type":"USER_REGISTERED","visibility":"GLOBAL",""" +
        """"createdAt":"1969-12-01T10:00:00","authorId":"$AUTHOR_ID","authorName":"$AUTHOR_NAME","species":[""" +
        (1..4).joinToString(",") { """{"taxonId":"$it","observationsStatus":"UNAVAILABLE","observations":[]}""" } + "]}",
)

/**
 * What the shell and the profile screen of the signed-in user [subject] ask for by themselves, for
 * `ambient`. The profile asks for its sections when it opens, and again when its transition ends
 * after the first answers, so their number depends on the device.
 */
internal fun signedInReplies(subject: String): List<Reply> = shellSyncReplies(subject) + profileSectionReplies(subject)

internal fun IntegrationTestScope.awaitTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

internal fun IntegrationTestScope.awaitNoTag(tag: String) = waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }

/** Waits until the list [tag] is the screen shown, and the detail left for it is gone. */
internal fun IntegrationTestScope.awaitList(tag: String) {
    awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)
    awaitTag(tag)
}

internal fun IntegrationTestScope.awaitDetail(listTag: String) {
    awaitTag(QUIZ_DETAIL_AUTHOR_TAG)
    awaitNoTag(listTag)
}

/** Scrolls the list [listTag] to the quiz [number] and returns where its title is on the screen. */
internal fun IntegrationTestScope.scrollToQuiz(listTag: String, number: Int): Float {
    onNodeWithTag(listTag).performScrollToNode(hasText(quizName(number)))
    ui.waitForIdle()
    return topOfQuiz(number)
}

/** Where the title of the quiz [number] is on the screen. */
internal fun IntegrationTestScope.topOfQuiz(number: Int): Float =
    onNodeWithText(quizName(number)).fetchSemanticsNode().positionInRoot.y

internal fun IntegrationTestScope.awaitQuizAt(number: Int, top: Float) {
    awaitText(quizName(number))
    waitUntil { abs(topOfQuiz(number) - top) < SAME_POSITION_PX }
}

internal fun IntegrationTestScope.openQuiz(number: Int) {
    awaitText(quizName(number))
    onNodeWithText(quizName(number)).performClick()
}

/** Opens the search from the field at the top of Explore. */
internal fun IntegrationTestScope.openSearch() {
    awaitTag(FEED_SEARCH_TAG)
    onNodeWithTag(FEED_SEARCH_TAG).performClick()
    awaitTag(SEARCH_BAR_TAG)
    awaitNoTag(FEED_SEARCH_TAG)
}

/** Types [SEARCH_TERM] and waits for the results, because their list is shown empty while the user types. */
internal fun IntegrationTestScope.searchQuizzes() {
    waitUntil { onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
    onNode(hasSetTextAction()).performTextInput(SEARCH_TERM)
    awaitTag(SEARCH_LIST_TAG)
    awaitText(quizName(1))
}

/** Chooses the origin "Community" in the filters of the search, then closes their sheet. */
internal fun IntegrationTestScope.filterByCommunity() {
    val community = hasText(label(Res.string.filters_origin_community))
    onNode(hasContentDescription(filterButtonLabel(), substring = true)).performClick()
    waitUntil { onAllNodes(community).fetchSemanticsNodes().isNotEmpty() }
    onNode(community).performClick()
    onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)
    waitUntil { onAllNodes(community).fetchSemanticsNodes().isEmpty() }
}

/** Waits until the filter button of the search announces [count] active filters. */
internal fun IntegrationTestScope.awaitActiveFilters(count: Int) {
    val button = hasContentDescription(filterButtonLabel(), substring = true) and
        hasContentDescription(label(Res.plurals.filters_cd_active_count, count), substring = true)
    waitUntil { onAllNodes(button).fetchSemanticsNodes().isNotEmpty() }
}

/** Waits until the filter button of the search announces no active filter. */
internal fun IntegrationTestScope.awaitNoActiveFilter() {
    val button = hasContentDescription(filterButtonLabel(), substring = true)
    val active = button and hasContentDescription(label(Res.plurals.filters_cd_active_count, 1), substring = true)
    waitUntil { onAllNodes(button).fetchSemanticsNodes().isNotEmpty() && onAllNodes(active).fetchSemanticsNodes().isEmpty() }
}

// The label of the button without its two arguments.
private fun IntegrationTestScope.filterButtonLabel() = label(Res.string.filters_cd_button).substringBefore("%1")

/** Stores one finished game of the quizzes 1 to [FINISHED_GAME_COUNT], the last one played most recently. */
internal fun IntegrationTestScope.storeFinishedGames() = runBlocking {
    (1..FINISHED_GAME_COUNT).forEach { number ->
        app.get<QuizGameDao>().insert(
            QuizGameEntity(
                id = "g$number", quizId = "q$number", quizName = quizName(number), ownerSubject = null,
                status = QuizGameStatus.COMPLETED, settings = "level:EXPERT", questionCount = 8, questionIndex = 8, rightCount = 7,
                startedAt = 0, updatedAt = number.toLong(), endedAt = number.toLong(), elapsedMs = 0, questionElapsedMs = 0,
                photoJson = null, contentJson = "{}", outcomesJson = "[]",
            ),
        )
    }
}

/** Stores one favorite, whose section is the first of the Games screen. */
internal fun IntegrationTestScope.storeFavorite() = runBlocking {
    app.get<FavoriteDao>().upsertFavorite(
        FavoriteQuizEntity(quizId = "favorite", likedAt = "1970-01-01T00:00:00Z", ownerSubject = null, name = "Prairie", speciesJson = "[]"),
    )
}

/** The account that a guest signs in to with [acceptSignIn]. */
internal const val NEW_ACCOUNT = "u1"

/** The answer of the guest to the usage statistics, sent to the new account that has none. */
internal fun acceptedConsentReply() =
    Reply(TestApp.CONSENT_PATH, """{"status":"ACCEPTED","answeredAt":"1970-01-01T00:00:00Z"}""", method = HttpMethod.Put)

/** Makes the login page open [NEW_ACCOUNT] the next time a screen shows it. */
internal fun IntegrationTestScope.acceptSignIn() {
    app.session.signsInAs = app.session.account(NEW_ACCOUNT, username = "alex")
}

/** Signs a guest in from the account card of the Settings screen. */
internal fun IntegrationTestScope.logInFromTheSettings() {
    acceptSignIn()
    openSettings()
    onNodeWithTag(SETTINGS_ACCOUNT_CARD_TAG).performClick()
    awaitTag(SETTINGS_LOG_IN_TAG)
    onNodeWithTag(SETTINGS_LOG_IN_TAG).performClick()
}

internal fun IntegrationTestScope.awaitProfileOfTheNewAccount() {
    awaitTag(PROFILE_EDIT_TAG)
    awaitNoTag(PROFILE_LOG_IN_TAG)
    awaitNoTag(SETTINGS_ACCOUNT_CARD_TAG)
    awaitSelectedTab(TopLevelDestination.Profile)
}
