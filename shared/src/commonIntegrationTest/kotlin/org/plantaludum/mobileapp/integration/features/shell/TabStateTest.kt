package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.GAMES_LIST_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import kotlin.test.Test

class TabStateTest {

    @Test
    fun aSearchLeftForGamesIsShownAgainWithItsTextItsFiltersAndItsResultsWithoutTheFocus() =
        integrationTest(longFeedReply(), searchReply(), searchReply(type = COMMUNITY_TYPE)) {
            setScreen { AppShell() }
            openSearch()
            searchQuizzes()
            filterByCommunity()
            awaitCalls(3)
            awaitText(quizName(1))
            val top = scrollToQuiz(SEARCH_LIST_TAG, 15)

            tapTab(TopLevelDestination.Games)
            awaitTag(GAMES_LIST_TAG)
            awaitNoTag(SEARCH_LIST_TAG)
            tapTab(TopLevelDestination.Explore)

            awaitTag(SEARCH_LIST_TAG)
            awaitNoTag(GAMES_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            awaitText(SEARCH_TERM)
            awaitActiveFilters(1)
            awaitQuizAt(15, top)
            ui.waitForIdle()
            onNode(hasSetTextAction()).assertIsNotFocused()
            awaitCalls(3)
        }

    @Test
    fun aQuizOpenedFromExploreIsShownAgainWhenTheUserReturnsToExplore() =
        integrationTest(longFeedReply(), detailReply(1)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openQuiz(1)
            awaitDetail(FEED_LIST_TAG)

            tapTab(TopLevelDestination.Games)
            awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)
            tapTab(TopLevelDestination.Explore)

            awaitDetail(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
            awaitList(FEED_LIST_TAG)
        }
}
