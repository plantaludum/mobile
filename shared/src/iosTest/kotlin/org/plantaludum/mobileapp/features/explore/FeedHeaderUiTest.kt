package org.plantaludum.mobileapp.features.explore

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.FEED_SEARCH_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedAction
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedError
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreen
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_title
import plantaludum.shared.generated.resources.feed_search
import kotlin.test.Test
import kotlin.test.assertEquals

/** The search field at the top of Explore, in each state of the feed. */
@OptIn(ExperimentalTestApi::class)
class FeedHeaderUiTest {

    private class Texts {
        var search = ""
        var favorites = ""

        @Composable
        fun Read() {
            search = stringResource(Res.string.feed_search)
            favorites = stringResource(Res.string.favorites_title)
        }
    }

    private fun assertSearchFieldOpensTheSearch(state: FeedState) = runComposeUiTest {
        val texts = Texts()
        val actions = mutableListOf<FeedAction>()
        setContent {
            PlantaludumTheme {
                texts.Read()
                FeedScreen(state = state, onAction = { actions += it })
            }
        }

        val field = onNodeWithTag(FEED_SEARCH_TAG)
        field.assertIsDisplayed().assertHasClickAction().assertTextEquals(texts.search)
        assertEquals(Role.Button, field.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        // A button that looks like a field: nothing is typed on Explore.
        onNode(hasSetTextAction()).assertDoesNotExist()
        onNodeWithText(texts.favorites).assertDoesNotExist()

        actions.clear()
        field.performClick()
        assertEquals(1, actions.count { it == FeedAction.OnSearchClick })
    }

    @Test
    fun theSearchFieldIsAboveTheQuizzes() =
        assertSearchFieldOpensTheSearch(FeedState(quizzes = listOf(Quiz("q1", "Flore", listOf(QuizSpecies("t1", "Papaver rhoeas L.")))), hasLoaded = true))

    @Test
    fun theSearchFieldIsShownWhileTheFeedLoads() = assertSearchFieldOpensTheSearch(FeedState(isLoading = true))

    @Test
    fun theSearchFieldIsShownWhenTheFeedIsEmpty() = assertSearchFieldOpensTheSearch(FeedState(hasLoaded = true))

    @Test
    fun theSearchFieldIsShownWhenTheFeedFails() =
        assertSearchFieldOpensTheSearch(FeedState(error = FeedError.NO_INTERNET, hasLoaded = true))
}
