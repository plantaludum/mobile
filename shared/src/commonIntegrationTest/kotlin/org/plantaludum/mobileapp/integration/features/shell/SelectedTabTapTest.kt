package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_AUTHOR_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileQuizTag
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_AVATAR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_FAVORITES_TITLE_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.HISTORY_LIST_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.finishedGamesPath
import org.plantaludum.mobileapp.integration.harness.gameJson
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.quizJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import org.plantaludum.mobileapp.integration.harness.userProfileReplies
import kotlin.test.Test

private const val USER = "u1"

class SelectedTabTapTest {

    @Test
    fun aTapOnSearchFromAQuizShowsTheResultsAtTheSamePosition() =
        integrationTest(longFeedReply(), searchReply(), detailReply(15)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Search)
            searchQuizzes()
            val top = scrollToQuiz(SEARCH_LIST_TAG, 15)
            openQuiz(15)
            awaitDetail(SEARCH_LIST_TAG)

            tapTab(TopLevelDestination.Search)

            awaitList(SEARCH_LIST_TAG)
            awaitQuizAt(15, top)
            awaitText(SEARCH_TERM)
            awaitSelectedTab(TopLevelDestination.Search)
            awaitCalls(3)
        }

    @Test
    fun aTapOnExploreFromADeepStackShowsTheListAndDropsTheScreensAboveIt() {
        val profile = userProfileReplies(AUTHOR_ID, AUTHOR_NAME, quizzes = listOf(quizJson("q2", quizName(2)))).toTypedArray()
        integrationTest(longFeedReply(), *profile, detailReply(2), *profile) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            onAllNodesWithTag(QUIZ_CARD_AUTHOR_TAG).onFirst().performClick()
            awaitTag(profileQuizTag("q2"))
            awaitNoTag(FEED_LIST_TAG)
            onNodeWithTag(profileQuizTag("q2")).performScrollTo().performClick()
            awaitTag(QUIZ_DETAIL_AUTHOR_TAG)
            awaitNoTag(PROFILE_FINISHED_GAMES_TAG)
            onNodeWithTag(QUIZ_DETAIL_AUTHOR_TAG).performClick()
            awaitTag(PROFILE_FINISHED_GAMES_TAG)
            awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)

            tapTab(TopLevelDestination.Explore)

            awaitTag(FEED_LIST_TAG)
            awaitNoTag(PROFILE_FINISHED_GAMES_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            // A screen still kept for Explore would be restored by this round trip.
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_LIST_TAG)
            awaitNoTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Explore)
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(PROFILE_FINISHED_GAMES_TAG)
        }
    }

    @Test
    fun aTapOnGamesFromTheGameHistoryOpenedThroughTheProfileShowsGames() =
        integrationTest(
            longFeedReply(),
            Reply(finishedGamesPath(size = 20), pageJson(listOf(gameJson("g1", quizName = "Prairie")))),
            ambient = signedInReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_AVATAR_TAG)
            onNodeWithTag(GAMES_AVATAR_TAG).performClick()
            awaitTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            onNodeWithTag(PROFILE_GAME_HISTORY_TITLE_TAG).performScrollTo().performClick()
            awaitText("Prairie")
            awaitNoTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            awaitSelectedTab(TopLevelDestination.Games)

            tapTab(TopLevelDestination.Games)

            awaitTag(GAMES_LIST_TAG)
            awaitNoTag(HISTORY_LIST_TAG)
            awaitNoTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            awaitSelectedTab(TopLevelDestination.Games)
        }

    @Test
    fun aTapOnExploreFromItsListScrollsItToTheTopAndKeepsTheQuizzes() =
        integrationTest(longFeedReply()) {
            setScreen { AppShell() }
            awaitText(quizName(1))
            val top = topOfQuiz(1)
            // A gesture, and not a scroll by index, so that the top bar collapses too.
            repeat(3) { onNodeWithTag(FEED_LIST_TAG).performTouchInput { swipeUp() } }
            awaitNoText(quizName(1))

            tapTab(TopLevelDestination.Explore)

            awaitQuizAt(1, top)
            awaitCalls(1)

            // The next tap is served too.
            scrollToQuiz(FEED_LIST_TAG, 15)
            awaitNoText(quizName(1))
            tapTab(TopLevelDestination.Explore)
            awaitQuizAt(1, top)
        }

    @Test
    fun aTapOnSearchFromTheResultsScrollsThemToTheTopAndKeepsTheTextAndTheFilters() =
        integrationTest(longFeedReply(), searchReply(), searchReply(type = COMMUNITY_TYPE)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Search)
            searchQuizzes()
            filterByCommunity()
            awaitCalls(3)
            awaitText(quizName(1))
            scrollToQuiz(SEARCH_LIST_TAG, 15)
            awaitNoText(quizName(1))

            tapTab(TopLevelDestination.Search)

            awaitText(quizName(1))
            awaitText(SEARCH_TERM)
            awaitActiveFilters(1)
            awaitCalls(3)
        }

    @Test
    fun aTapOnGamesFromItsScreenScrollsItToTheTop() =
        integrationTest(longFeedReply()) {
            storeFinishedGames()
            storeFavorite()
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_FAVORITES_TITLE_TAG)
            awaitNoTag(FEED_LIST_TAG)
            scrollToQuiz(GAMES_LIST_TAG, 1)
            awaitNoTag(GAMES_FAVORITES_TITLE_TAG)

            tapTab(TopLevelDestination.Games)

            awaitTag(GAMES_FAVORITES_TITLE_TAG)
            awaitText(quizName(FINISHED_GAME_COUNT))
        }
}
