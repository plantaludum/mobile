package org.plantaludum.mobileapp.features.explore

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedAction
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreen
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedState
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_AUTHOR_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_PLANT_COUNT_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_TITLE_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesAction
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesScreen
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesState
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_AUTHOR_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailAction
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailScreen
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailState
import org.plantaludum.mobileapp.features.search.presentation.search.SearchAction
import org.plantaludum.mobileapp.features.search.presentation.search.SearchScreen
import org.plantaludum.mobileapp.features.search.presentation.search.SearchState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_by_author
import plantaludum.shared.generated.resources.feed_cd_author
import plantaludum.shared.generated.resources.feed_cd_open_author_profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LONG_NAME = "botaniste75-qui-a-un-pseudonyme-vraiment-tres-long-et-meme-encore-plus-long"

/** The texts in the language of the simulator, read in the composition under test. */
private class AuthorTexts(private val name: String) {
    var openProfile = ""
    var author = ""
    var byAuthor = ""

    @Composable
    fun Read() {
        openProfile = stringResource(Res.string.feed_cd_open_author_profile, name)
        author = stringResource(Res.string.feed_cd_author, name)
        byAuthor = stringResource(Res.string.detail_by_author, name)
    }
}

private fun quiz(id: String = "q1", authorName: String? = "instelce", authorId: String? = "author-$id") = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(QuizSpecies("t-$id", "Papaver rhoeas L.", "Coquelicot")),
    authorName = authorName,
    authorId = authorId,
)

private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

private fun SemanticsNodeInteraction.isClickable() = SemanticsActions.OnClick in fetchSemanticsNode().config

@OptIn(ExperimentalTestApi::class)
class QuizAuthorControlUiTest {

    private var quizClicks = 0
    private var authorClicks = 0

    private fun ComposeUiTest.card(quiz: Quiz, isAuthorControl: Boolean = true): AuthorTexts {
        val texts = AuthorTexts(quiz.authorName.orEmpty())
        setContent {
            PlantaludumTheme {
                texts.Read()
                QuizCard(
                    quiz = quiz,
                    isFavorite = false,
                    onToggleFavorite = {},
                    modifier = Modifier.width(360.dp),
                    onQuizClick = { quizClicks++ },
                    onAuthorClick = if (isAuthorControl) ({ authorClicks++ }) else null,
                )
            }
        }
        return texts
    }

    @Test
    fun theAuthorAndTheTitleBlockAreTwoClickAreas() = runComposeUiTest {
        card(quiz())

        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()
        assertEquals(1 to 0, authorClicks to quizClicks)

        onNodeWithTag(QUIZ_CARD_TITLE_TAG).performTouchInput { click(Offset(4f, 4f)) }
        assertEquals(1 to 1, authorClicks to quizClicks)

        // The two are siblings: the author is not a part of the title block.
        val block = onNodeWithTag(QUIZ_CARD_TITLE_TAG).fetchSemanticsNode()
        val author = onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).fetchSemanticsNode()
        assertFalse(generateSequence(author.parent) { it.parent }.any { it.id == block.id })
    }

    @Test
    fun theAuthorIsAnnouncedOnceAsAButtonThatOpensTheProfileAndTheTitleBlockNoLongerNamesTheAuthor() = runComposeUiTest {
        val texts = card(quiz())

        val author = onNodeWithTag(QUIZ_CARD_AUTHOR_TAG)
        assertEquals(listOf(texts.openProfile), author.spoken())
        assertEquals(Role.Button, author.role())
        assertTrue(author.isClickable())

        val block = onNodeWithTag(QUIZ_CARD_TITLE_TAG)
        assertEquals(Role.Button, block.role())
        assertTrue(block.spoken().none { "instelce" in it }, "the title block announces ${block.spoken()}")
        assertTrue("Quiz q1" in block.spoken())
    }

    @Test
    fun withoutACallbackTheAuthorIsPlainTextAnnouncedAsTheAuthor() = runComposeUiTest {
        val texts = card(quiz(), isAuthorControl = false)

        val author = onNodeWithTag(QUIZ_CARD_AUTHOR_TAG)
        assertEquals(listOf(texts.author), author.spoken())
        assertFalse(author.isClickable())
        assertEquals(null, author.role())
    }

    @Test
    fun aLongNameIsCutInTheCardAndNeverShrinksThePlantCount() = runComposeUiTest {
        val name = androidx.compose.runtime.mutableStateOf("al")
        setContent {
            PlantaludumTheme {
                QuizCard(quiz(authorName = name.value), isFavorite = false, onToggleFavorite = {}, modifier = Modifier.width(360.dp), onAuthorClick = {})
            }
        }
        val countWidth = onNodeWithTag(QUIZ_CARD_PLANT_COUNT_TAG, useUnmergedTree = true).fetchSemanticsNode().size.width
        assertTrue(countWidth > 0)

        name.value = LONG_NAME
        waitForIdle()

        val count = onNodeWithTag(QUIZ_CARD_PLANT_COUNT_TAG, useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(countWidth, count.size.width)
        val author = onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).fetchSemanticsNode().boundsInRoot
        val block = onNodeWithTag(QUIZ_CARD_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(author.left > count.boundsInRoot.right, "the author starts after the plant count")
        assertTrue(author.right <= block.right, "the author stays in the title row: $author in $block")
        assertTrue(author.width > 0f)
    }

    @Test
    fun aShortNameHasTheMinimumTouchTargetAndLeavesTheTapsOnThePlantCountToTheTitleBlock() = runComposeUiTest {
        card(quiz(authorName = "a"))
        val minimum = with(density) { 48.dp.toPx() }

        val author = onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).fetchSemanticsNode()
        assertTrue(author.boundsInRoot.height < minimum, "the line itself stays lower than the target")
        assertTrue(author.touchBoundsInRoot.width >= minimum, "touch width ${author.touchBoundsInRoot.width} < $minimum")
        assertTrue(author.touchBoundsInRoot.height >= minimum, "touch height ${author.touchBoundsInRoot.height} < $minimum")

        // The plant count is inside the touch area of the author, and still opens the quiz.
        onNodeWithTag(QUIZ_CARD_PLANT_COUNT_TAG, useUnmergedTree = true).performTouchInput { click() }
        assertEquals(0 to 1, authorClicks to quizClicks)

        onNodeWithTag(QUIZ_CARD_AUTHOR_TAG).performClick()
        assertEquals(1 to 1, authorClicks to quizClicks)
    }

    @Test
    fun theCardsOfExploreSendTheIdAndTheNameOfTheTappedAuthor() = runComposeUiTest {
        val actions = mutableListOf<FeedAction>()
        setContent {
            PlantaludumTheme {
                FeedScreen(
                    state = FeedState(quizzes = listOf(quiz("q1", "instelce"), quiz("q2", "flora_montana")), hasLoaded = true),
                    onAction = { actions += it },
                )
            }
        }

        onAllNodesWithTag(QUIZ_CARD_AUTHOR_TAG)[1].performClick()

        assertEquals(listOf<FeedAction>(FeedAction.OnAuthorClick("author-q2", "flora_montana")), actions.filterIsInstance<FeedAction.OnAuthorClick>())
    }

    @Test
    fun theCardsOfSearchSendTheIdAndTheNameOfTheTappedAuthor() = runComposeUiTest {
        val actions = mutableListOf<SearchAction>()
        setContent {
            PlantaludumTheme {
                SearchScreen(
                    state = SearchState(query = "quiz", term = "quiz", quizzes = listOf(quiz("q1", "instelce"), quiz("q2", "flora_montana")), hasLoaded = true),
                    onAction = { actions += it },
                )
            }
        }

        onAllNodesWithTag(QUIZ_CARD_AUTHOR_TAG)[1].performClick()

        assertEquals(listOf<SearchAction>(SearchAction.OnAuthorClick("author-q2", "flora_montana")), actions.filterIsInstance<SearchAction.OnAuthorClick>())
    }

    @Test
    fun theCardsOfTheFavoritesSendTheIdAndTheNameOfTheTappedAuthorAndACardSavedWithoutAnIdIsNotAControl() = runComposeUiTest {
        val actions = mutableListOf<FavoritesAction>()
        setContent {
            PlantaludumTheme {
                FavoritesScreen(
                    state = FavoritesState(
                        quizzes = listOf(quiz("q1", "instelce"), quiz("q2", "old_card", authorId = null)),
                        favoriteIds = setOf("q1", "q2"),
                        hasLoaded = true,
                        endReached = true,
                    ),
                    onAction = { actions += it },
                )
            }
        }

        val authors = onAllNodesWithTag(QUIZ_CARD_AUTHOR_TAG)
        authors.assertCountEquals(2)
        assertFalse(authors[1].isClickable())
        authors[0].performClick()

        assertEquals(listOf<FavoritesAction>(FavoritesAction.OnAuthorClick("author-q1", "instelce")), actions.filterIsInstance<FavoritesAction.OnAuthorClick>())
    }

    private fun ComposeUiTest.detail(state: QuizDetailState, actions: MutableList<QuizDetailAction>): AuthorTexts {
        val texts = AuthorTexts("flora_montana")
        setContent {
            PlantaludumTheme {
                texts.Read()
                QuizDetailScreen(state = state, onAction = { actions += it })
            }
        }
        return texts
    }

    private fun detailOf(authorId: String?) = QuizDetail(
        id = "q1", name = "Flore", authorName = "flora_montana", authorId = authorId, isOfficial = false,
        createdAt = "2026-01-01T00:00:00", species = emptyList(),
    )

    @Test
    fun theAuthorOfTheDetailIsAButtonThatOpensTheProfileWhenTheIdIsKnown() = runComposeUiTest {
        val actions = mutableListOf<QuizDetailAction>()
        val texts = detail(QuizDetailState.Content(detailOf("author-1"), isFavorite = false), actions)

        val author = onNodeWithTag(QUIZ_DETAIL_AUTHOR_TAG)
        assertEquals(listOf(texts.openProfile), author.spoken())
        assertEquals(Role.Button, author.role())
        author.performClick()

        assertEquals(listOf<QuizDetailAction>(QuizDetailAction.OnAuthorClick("author-1", "flora_montana")), actions)
    }

    @Test
    fun theAuthorOfTheOfflineDetailOfAFavoriteIsAButtonWhenItsCardKeptTheId() = runComposeUiTest {
        val actions = mutableListOf<QuizDetailAction>()
        detail(QuizDetailState.Snapshot(quiz("q1", "flora_montana", authorId = "author-1"), isFavorite = true), actions)

        onNodeWithTag(QUIZ_DETAIL_AUTHOR_TAG).performClick()

        assertEquals(listOf<QuizDetailAction>(QuizDetailAction.OnAuthorClick("author-1", "flora_montana")), actions)
    }

    @Test
    fun theAuthorOfTheDetailIsPlainTextWhenTheIdIsNotKnown() = runComposeUiTest {
        val actions = mutableListOf<QuizDetailAction>()
        val texts = detail(QuizDetailState.Snapshot(quiz("q1", "flora_montana", authorId = null), isFavorite = true), actions)

        val author = onNodeWithTag(QUIZ_DETAIL_AUTHOR_TAG)
        assertEquals(listOf(texts.byAuthor), author.spoken())
        assertFalse(author.isClickable())
        author.performTouchInput { click() }

        assertEquals(emptyList(), actions)
    }

    @Test
    fun theDetailWithoutAnAuthorNameShowsNoAuthorEvenWhenTheIdIsKnown() = runComposeUiTest {
        detail(QuizDetailState.Content(detailOf("author-1").copy(authorName = null), isFavorite = false), mutableListOf())

        onAllNodesWithTag(QUIZ_DETAIL_AUTHOR_TAG).assertCountEquals(0)
    }
}
