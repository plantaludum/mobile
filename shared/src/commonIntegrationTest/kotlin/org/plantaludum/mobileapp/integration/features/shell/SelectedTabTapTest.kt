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
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.MY_QUIZZES_LIST_TAG
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.myQuizTag
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EDIT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EXPLORE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_MY_QUIZZES_TITLE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.profileQuizTag
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.GAMES_FAVORITES_TITLE_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_BAR_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.authorQuizzesPath
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.quizJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import org.plantaludum.mobileapp.integration.harness.userProfileReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.search_invitation
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

private const val USER = "u1"

class SelectedTabTapTest {

    @Test
    fun aTapOnExploreFromAQuizOfTheSearchShowsTheListAndForgetsTheSearch() =
        integrationTest(longFeedReply(), searchReply(), detailReply(15)) {
            setScreen { AppShell() }
            openSearch()
            searchQuizzes()
            scrollToQuiz(SEARCH_LIST_TAG, 15)
            openQuiz(15)
            awaitDetail(SEARCH_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)

            tapTab(TopLevelDestination.Explore)

            awaitList(FEED_LIST_TAG)
            awaitNoTag(SEARCH_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            openSearch()
            awaitText(Res.string.search_invitation)
            awaitNoText(SEARCH_TERM)
            awaitCalls(3)
        }

    @Test
    fun aTapOnExploreFromTheSearchShowsTheList() =
        integrationTest(longFeedReply()) {
            setScreen { AppShell() }
            openSearch()

            tapTab(TopLevelDestination.Explore)

            awaitTag(FEED_LIST_TAG)
            awaitNoTag(SEARCH_BAR_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            awaitCalls(1)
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
    fun aTapOnProfileFromAQuizOfMyQuizzesShowsTheProfile() =
        integrationTest(
            longFeedReply(),
            Reply(authorQuizzesPath(USER, size = 20), pageJson(listOf(quizJson("q2", quizName(2))))),
            detailReply(2),
            ambient = signedInReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_MY_QUIZZES_TITLE_TAG)
            onNodeWithTag(PROFILE_MY_QUIZZES_TITLE_TAG).performScrollTo().performClick()
            awaitTag(myQuizTag("q2"))
            awaitNoTag(PROFILE_MY_QUIZZES_TITLE_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
            onNodeWithTag(myQuizTag("q2")).performClick()
            awaitDetail(MY_QUIZZES_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)

            tapTab(TopLevelDestination.Profile)

            awaitTag(PROFILE_MY_QUIZZES_TITLE_TAG)
            awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)
            awaitNoTag(MY_QUIZZES_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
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

    @Test
    fun aTapOnProfileFromItsScreenScrollsItToTheTop() =
        integrationTest(longFeedReply(), ambient = signedInReplies(USER)) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_EXPLORE_TAG)
            ui.waitForIdle()
            val top = topOf(PROFILE_EDIT_TAG)
            onNodeWithTag(PROFILE_EXPLORE_TAG).performScrollTo()
            ui.waitForIdle()
            assertTrue(topOf(PROFILE_EDIT_TAG) < top, "the profile does not scroll on this device")

            tapTab(TopLevelDestination.Profile)

            waitUntil { abs(topOf(PROFILE_EDIT_TAG) - top) < 1f }
            awaitSelectedTab(TopLevelDestination.Profile)
        }

    // Read without clipping, so that a node scrolled out of the screen has a position too.
    private fun IntegrationTestScope.topOf(tag: String): Float = onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
}
