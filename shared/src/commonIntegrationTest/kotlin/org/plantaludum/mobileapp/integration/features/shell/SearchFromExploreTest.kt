package org.plantaludum.mobileapp.integration.features.shell

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.app.shell.TopLevelDestination
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_LIST_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_BACK_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_BAR_TAG
import org.plantaludum.mobileapp.features.search.presentation.search.SEARCH_LIST_TAG
import org.plantaludum.mobileapp.integration.harness.awaitSelectedTab
import org.plantaludum.mobileapp.integration.harness.integrationTest
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.search_invitation
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchFromExploreTest {

    @Test
    fun theFieldOfExploreOpensTheSearchReadyToTypeWithExploreSelectedAndBackReturnsToTheList() =
        integrationTest(longFeedReply()) {
            app.storeConsent(true)
            setScreen { AppShell() }
            awaitTag(FEED_LIST_TAG)
            val top = topOfQuiz(1)

            openSearch()

            awaitText(Res.string.search_invitation)
            onNode(hasSetTextAction()).assertIsFocused()
            // The bar is still shown: its selected item is there.
            awaitSelectedTab(TopLevelDestination.Explore)

            onNodeWithTag(SEARCH_BACK_TAG).performClick()

            awaitTag(FEED_LIST_TAG)
            awaitNoTag(SEARCH_BAR_TAG)
            awaitQuizAt(1, top)
            awaitSelectedTab(TopLevelDestination.Explore)
            assertEquals(listOf("explore", "search", "explore"), app.analytics.screens)
            awaitCalls(1)
        }

    @Test
    fun backFromAResultShowsTheSearchAsItWasLeft() =
        integrationTest(longFeedReply(), searchReply(), searchReply(type = COMMUNITY_TYPE), detailReply(15)) {
            setScreen { AppShell() }
            openSearch()
            searchQuizzes()
            filterByCommunity()
            awaitCalls(3)
            awaitText(quizName(1))
            val top = scrollToQuiz(SEARCH_LIST_TAG, 15)
            openQuiz(15)
            awaitDetail(SEARCH_LIST_TAG)
            awaitSelectedTab(TopLevelDestination.Explore)

            onNodeWithContentDescription(label(Res.string.favorites_cd_back)).performClick()

            awaitList(SEARCH_LIST_TAG)
            awaitText(SEARCH_TERM)
            awaitActiveFilters(1)
            awaitQuizAt(15, top)
            // The keyboard would cover the results again.
            ui.waitForIdle()
            onNode(hasSetTextAction()).assertIsNotFocused()
            awaitCalls(4)
        }

    @Test
    fun aSearchOpenedAgainFromTheListStartsEmpty() =
        integrationTest(longFeedReply(), searchReply(), searchReply(type = COMMUNITY_TYPE)) {
            setScreen { AppShell() }
            openSearch()
            searchQuizzes()
            filterByCommunity()
            awaitCalls(3)
            awaitText(quizName(1))

            onNodeWithTag(SEARCH_BACK_TAG).performClick()
            awaitTag(FEED_LIST_TAG)
            awaitNoTag(SEARCH_BAR_TAG)
            openSearch()

            awaitText(Res.string.search_invitation)
            awaitNoText(SEARCH_TERM)
            awaitNoActiveFilter()
            onNode(hasSetTextAction()).assertIsFocused()
            awaitCalls(3)
        }
}
