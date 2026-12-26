package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import org.plantaludum.mobileapp.integration.harness.tapTab
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import kotlin.test.Test

class TabStateTest {

    @Test
    fun aQuizOpenedFromSearchIsShownAgainWhenTheUserReturnsToSearch() =
        integrationTest(longFeedReply(), searchReply(), detailReply(1)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Search)
            searchQuizzes()
            openQuiz(1)
            awaitDetail(SEARCH_LIST_TAG)

            tapTab(TopLevelDestination.Explore)
            awaitList(FEED_LIST_TAG)
            tapTab(TopLevelDestination.Search)

            awaitDetail(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Search)
            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
            awaitList(SEARCH_LIST_TAG)
            awaitText(SEARCH_TERM)
        }

    @Test
    fun aQuizOpenedFromExploreIsShownAgainWhenTheUserReturnsToExplore() =
        integrationTest(longFeedReply(), detailReply(1)) {
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            openQuiz(1)
            awaitDetail(FEED_LIST_TAG)

            tapTab(TopLevelDestination.Ranking)
            awaitNoTag(QUIZ_DETAIL_AUTHOR_TAG)
            tapTab(TopLevelDestination.Explore)

            awaitDetail(FEED_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)
            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()
            awaitList(FEED_LIST_TAG)
        }
}
