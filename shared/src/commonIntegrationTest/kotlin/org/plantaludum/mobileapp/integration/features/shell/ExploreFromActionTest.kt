package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_AUTHOR_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_EXPLORE_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_AVATAR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.tapTab
import org.plantaludum.mobileapp.integration.harness.userProfileReplies
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_show_all
import plantaludum.shared.generated.resources.games_explore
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
    fun theProfileLeftByExploreQuizzesIsShownAgainByATapOnGames() =
        integrationTest(longFeedReply(), ambient = signedInReplies(USER)) {
            app.signIn(USER, username = "alex")
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openGames()
            onNodeWithTag(GAMES_AVATAR_TAG).performClick()
            awaitTag(PROFILE_EXPLORE_TAG)
            onNodeWithTag(PROFILE_EXPLORE_TAG).performScrollTo().performClick()
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(PROFILE_EXPLORE_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)

            tapTab(TopLevelDestination.Games)

            awaitTag(PROFILE_EXPLORE_TAG)
            awaitNoTag(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Games)
        }

    @Test
    fun seeAllQuizzesShowsTheListAndSearchKeepsItsTextAndItsFilters() {
        val profile = userProfileReplies(AUTHOR_ID, AUTHOR_NAME).toTypedArray()
        integrationTest(longFeedReply(), *profile, searchReply(), searchReply(type = COMMUNITY_TYPE, offline = true)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            onAllNodesWithTag(QUIZ_CARD_AUTHOR_TAG).onFirst().performClick()
            awaitTag(PROFILE_FINISHED_GAMES_TAG)
            tapTab(TopLevelDestination.Search)
            searchQuizzes()
            app.network.setOnline(false)
            filterByCommunity()
            awaitText(Res.string.filters_show_all)

            onNodeWithText(label(Res.string.filters_show_all)).performClick()

            awaitTag(FEED_LIST_TAG)
            awaitNoTag(PROFILE_FINISHED_GAMES_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            tapTab(TopLevelDestination.Search)
            awaitText(SEARCH_TERM)
            awaitActiveFilters(1)
            awaitText(Res.string.filters_show_all)
        }
    }
}
