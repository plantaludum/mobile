package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_GAME_HISTORY_TITLE_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.HISTORY_EXPLORE_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_BAR_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.Reply
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.finishedGamesPath
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.pageJson
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_show_all
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.search_invitation
import kotlin.test.Test
import kotlin.test.assertEquals

private const val USER = "u1"

class ExploreFromActionTest {

    private fun IntegrationTestScope.openGames() {
        tapTab(TopLevelDestination.Games)
        awaitTag(GAMES_LIST_TAG)
        awaitNoTag(FEED_LIST_TAG)
    }

    private fun IntegrationTestScope.tapExploreQuizzesOfGames() {
        val label = label(Res.string.games_explore)
        awaitText(label)
        onNodeWithText(label).performClick()
        awaitNoTag(GAMES_LIST_TAG)
    }

    @Test
    fun exploreQuizzesShowsTheListAndDropsTheQuizLeftOpenInExplore() =
        integrationTest(longFeedReply(), detailReply(1)) {
            app.storeConsent(true)
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openQuiz(1)
            awaitDetail(FEED_LIST_TAG)
            openGames()

            tapExploreQuizzesOfGames()

            awaitList(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            // A quiz still kept for Explore would be restored by this round trip.
            openGames()
            tapTab(TopLevelDestination.Explore)
            awaitList(FEED_LIST_TAG)
            // The quiz that is dropped is never shown again, so it is not counted a second time.
            assertEquals(listOf("explore", "quiz_detail", "games", "explore", "games", "explore"), app.analytics.screens)
        }

    @Test
    fun exploreQuizzesKeepsThePositionOfTheList() =
        integrationTest(longFeedReply()) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            val top = scrollToQuiz(FEED_LIST_TAG, 15)
            openGames()

            tapExploreQuizzesOfGames()

            awaitQuizAt(15, top)
            awaitCalls(1)
        }

    @Test
    fun theGameHistoryLeftByExploreQuizzesIsShownAgainByATapOnProfile() =
        integrationTest(
            longFeedReply(),
            Reply(finishedGamesPath(size = 20), pageJson(emptyList())),
            ambient = signedInReplies(USER),
        ) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Profile)
            awaitTag(PROFILE_GAME_HISTORY_TITLE_TAG)
            onNodeWithTag(PROFILE_GAME_HISTORY_TITLE_TAG).performScrollTo().performClick()
            awaitTag(HISTORY_EXPLORE_TAG)
            onNodeWithTag(HISTORY_EXPLORE_TAG).performClick()
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(HISTORY_EXPLORE_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)

            tapTab(TopLevelDestination.Profile)

            awaitTag(HISTORY_EXPLORE_TAG)
            awaitNoTag(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Profile)
        }

    @Test
    fun seeAllQuizzesShowsTheListAndForgetsTheSearch() =
        integrationTest(longFeedReply(), searchReply(), searchReply(type = COMMUNITY_TYPE, offline = true)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openSearch()
            searchQuizzes()
            app.network.setOnline(false)
            filterByCommunity()
            awaitText(Res.string.filters_show_all)

            onNodeWithText(label(Res.string.filters_show_all)).performClick()

            awaitTag(FEED_LIST_TAG)
            awaitNoTag(SEARCH_BAR_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            openSearch()
            awaitText(Res.string.search_invitation)
            awaitNoText(SEARCH_TERM)
            awaitNoActiveFilter()
        }
}
