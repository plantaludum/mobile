package org.plantaludum.mobileapp.features.`species-detail`

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedAction
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedScreen
import org.plantaludum.mobileapp.features.explore.presentation.feed.FeedState
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QUIZ_CARD_TITLE_TAG
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesAction
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesScreen
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesState
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailAction
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailScreen
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailState
import org.plantaludum.mobileapp.features.`quiz-detail`.speciesObservation
import org.plantaludum.mobileapp.features.search.presentation.search.SearchAction
import org.plantaludum.mobileapp.features.search.presentation.search.SearchScreen
import org.plantaludum.mobileapp.features.search.presentation.search.SearchState
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectAction
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectScreen
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectState
import org.plantaludum.mobileapp.features.`species-select`.presentation.components.SPECIE_CARD_DETAIL_TAG
import org.plantaludum.mobileapp.features.`species-select`.presentation.components.SpecieCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_info_show
import plantaludum.shared.generated.resources.detail_info_title
import plantaludum.shared.generated.resources.species_cd_open_page
import plantaludum.shared.generated.resources.species_cd_open_page_of
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val COQUELICOT = "Coquelicot"

/** The texts of the entry points in the language of the simulator, read in the composition under test. */
private class EntryTexts {
    var openPage = ""
    var openPageOfCoquelicot = ""
    var showInfo = ""
    var infoTitle = ""

    @Composable
    fun Read() {
        openPage = stringResource(Res.string.species_cd_open_page)
        openPageOfCoquelicot = stringResource(Res.string.species_cd_open_page_of, COQUELICOT)
        showInfo = stringResource(Res.string.detail_info_show)
        infoTitle = stringResource(Res.string.detail_info_title)
    }
}

private fun species(taxonId: String, vernacular: String, scientific: String) =
    QuizSpecies(taxonId, scientific, vernacular, imageUrl = null, attributionText = "Alex", licenseType = "CC_BY")

private fun quiz(id: String = "q1") = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(
        species("coquelicot-$id", COQUELICOT, "Papaver rhoeas L."),
        species("souci-$id", "Souci officinal", "Calendula officinalis L."),
        species("veronique-$id", "Véronique de Perse", "Veronica persica Poir."),
    ),
    authorName = "instelce",
    authorId = "author-$id",
)

private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
    config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

private fun SemanticsNodeInteraction.clickLabel() = fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label

/** The button that names [name], which is how a screen reader finds a species that opens its page. */
private fun speciesButton(name: String): SemanticsMatcher = hasText(name) and hasClickAction()

/** The four places that open the page of a species: what a tap sends, and what a screen reader announces. */
@OptIn(ExperimentalTestApi::class)
class SpeciesEntryPointsUiTest {

    private val texts = EntryTexts()
    private val openedSpecies = mutableListOf<String>()
    private var quizClicks = 0

    private fun ComposeUiTest.content(content: @Composable () -> Unit) = setContent {
        PlantaludumTheme {
            texts.Read()
            content()
        }
    }

    private fun ComposeUiTest.card() = content {
        QuizCard(
            quiz = quiz(),
            isFavorite = false,
            onToggleFavorite = {},
            modifier = Modifier.width(360.dp),
            onQuizClick = { quizClicks++ },
            onSpeciesClick = { openedSpecies += it },
        )
    }

    // Quiz card

    @Test
    fun aTapOnASpeciesOfAQuizCardSendsItsTaxonIdAndTheTitleBlockStillOpensTheQuiz() = runComposeUiTest {
        card()

        onNode(speciesButton(COQUELICOT)).performClick()
        assertEquals(listOf("coquelicot-q1"), openedSpecies)
        assertEquals(0, quizClicks)

        onNodeWithTag(QUIZ_CARD_TITLE_TAG).performClick()
        assertEquals(listOf("coquelicot-q1"), openedSpecies)
        assertEquals(1, quizClicks)
    }

    @Test
    fun aSwipeOnTheCarouselOfAQuizCardMovesItAndSendsNothing() = runComposeUiTest {
        card()
        val before = onNode(speciesButton(COQUELICOT)).fetchSemanticsNode().positionInRoot.x

        onNode(speciesButton(COQUELICOT)).performTouchInput { swipeLeft() }
        waitForIdle()

        assertTrue(openedSpecies.isEmpty())
        assertEquals(0, quizClicks)
        val after = onAllNodes(speciesButton(COQUELICOT)).fetchSemanticsNodes().firstOrNull()?.positionInRoot?.x
        assertTrue(after == null || after < before, "the carousel must move for the test to mean something")
    }

    @Test
    fun aSpeciesOfAQuizCardIsAnnouncedAsAButtonThatOpensTheSpeciesPage() = runComposeUiTest {
        card()

        val coquelicot = onNode(speciesButton(COQUELICOT))
        assertEquals(Role.Button, coquelicot.role())
        assertEquals(texts.openPage, coquelicot.clickLabel())
        assertTrue(texts.openPage.isNotBlank())
        assertEquals(listOf(COQUELICOT, "Papaver rhoeas L."), coquelicot.spoken().take(2))
    }

    @Test
    fun theCardsOfExploreSendTheTaxonIdOfTheTappedSpecies() = runComposeUiTest {
        val actions = mutableListOf<FeedAction>()
        content {
            FeedScreen(state = FeedState(quizzes = listOf(quiz("q1"), quiz("q2")), hasLoaded = true), onAction = { actions += it })
        }

        onAllNodes(speciesButton(COQUELICOT)).onFirst().performClick()

        assertEquals(listOf<FeedAction>(FeedAction.OnSpeciesClick("coquelicot-q1")), actions.filterIsInstance<FeedAction.OnSpeciesClick>())
        assertTrue(actions.none { it is FeedAction.OnQuizClick })
    }

    @Test
    fun theCardsOfSearchSendTheTaxonIdOfTheTappedSpecies() = runComposeUiTest {
        val actions = mutableListOf<SearchAction>()
        content {
            SearchScreen(
                state = SearchState(query = "quiz", term = "quiz", quizzes = listOf(quiz("q1"), quiz("q2")), hasLoaded = true),
                onAction = { actions += it },
            )
        }

        onAllNodes(speciesButton(COQUELICOT)).onFirst().performClick()

        assertEquals(listOf<SearchAction>(SearchAction.OnSpeciesClick("coquelicot-q1")), actions.filterIsInstance<SearchAction.OnSpeciesClick>())
        assertTrue(actions.none { it is SearchAction.OnQuizClick })
    }

    @Test
    fun theCardsOfTheFavoritesSendTheTaxonIdOfTheTappedSpecies() = runComposeUiTest {
        val actions = mutableListOf<FavoritesAction>()
        content {
            FavoritesScreen(
                state = FavoritesState(quizzes = listOf(quiz("q1")), favoriteIds = setOf("q1"), hasLoaded = true, endReached = true),
                onAction = { actions += it },
            )
        }

        onNode(speciesButton(COQUELICOT)).performClick()

        assertEquals(listOf<FavoritesAction>(FavoritesAction.OnSpeciesClick("coquelicot-q1")), actions.filterIsInstance<FavoritesAction.OnSpeciesClick>())
        assertTrue(actions.none { it is FavoritesAction.OnQuizClick })
    }

    // Quiz detail

    private fun ComposeUiTest.detail(state: QuizDetailState): List<QuizDetailAction> {
        val actions = mutableListOf<QuizDetailAction>()
        content { QuizDetailScreen(state = state, onAction = { actions += it }) }
        return actions
    }

    private val onlineDetail = QuizDetailState.Content(
        detail = QuizDetail(
            id = "q1", name = "Flore", authorName = null, authorId = null, isOfficial = true, createdAt = "2026-01-01T00:00:00",
            species = listOf(
                QuizDetailSpecies(
                    taxonId = "4QHKG", scientificName = "Papaver rhoeas L.", vernacularName = "coquelicot",
                    availability = ObservationsAvailability.READY, observations = listOf(speciesObservation(1)),
                ),
            ),
        ),
        isFavorite = false,
    )

    @Test
    fun aTapOnTheNamesOfASpeciesOfTheQuizDetailSendsItsTaxonId() = runComposeUiTest {
        val actions = detail(onlineDetail)

        onNode(speciesButton(COQUELICOT)).performClick()

        assertEquals(listOf<QuizDetailAction>(QuizDetailAction.OnSpeciesClick("4QHKG")), actions)
    }

    @Test
    fun aTapOnAnImageOfTheQuizDetailStillShowsItsInformationPanel() = runComposeUiTest {
        val actions = detail(onlineDetail)

        onNode(hasContentDescription(texts.showInfo) and hasClickAction()).performClick()
        waitForIdle()

        onNodeWithText(texts.infoTitle).assertIsDisplayed()
        assertTrue(actions.isEmpty(), "$actions")
    }

    @Test
    fun theNamesOfASpeciesOfTheQuizDetailAreAnnouncedAsAButtonThatOpensTheSpeciesPage() = runComposeUiTest {
        detail(onlineDetail)

        val names = onNode(speciesButton(COQUELICOT))
        assertEquals(Role.Button, names.role())
        assertEquals(texts.openPage, names.clickLabel())
        assertEquals(listOf(COQUELICOT, "Papaver rhoeas L."), names.spoken())
    }

    @Test
    fun theNamesOfASpeciesOfTheOfflineDetailOfAFavoriteOpenItsPageToo() = runComposeUiTest {
        val actions = detail(QuizDetailState.Snapshot(quiz(), isFavorite = true))

        val names = onNode(speciesButton(COQUELICOT))
        assertEquals(Role.Button, names.role())
        assertEquals(texts.openPage, names.clickLabel())
        assertEquals(listOf(COQUELICOT, "Papaver rhoeas L."), names.spoken())
        names.performClick()

        assertEquals(listOf<QuizDetailAction>(QuizDetailAction.OnSpeciesClick("coquelicot-q1")), actions)
    }

    // Species selection

    private val candidate = SpeciesCandidate("4QHKG", "Papaver rhoeas L.", "coquelicot", photo = null)

    private fun ComposeUiTest.selectionCard(toggles: MutableList<Unit>) = content {
        SpecieCard(
            candidate = candidate,
            selected = false,
            enabled = true,
            onToggle = { toggles += Unit },
            showPhoto = false,
            modifier = Modifier.width(360.dp),
            onDetailClick = { openedSpecies += candidate.taxonId },
        )
    }

    @Test
    fun theDetailControlOfASelectionCardOpensThePageWithoutChangingTheSelection() = runComposeUiTest {
        val toggles = mutableListOf<Unit>()
        selectionCard(toggles)

        onNodeWithTag(SPECIE_CARD_DETAIL_TAG).performClick()
        assertEquals(listOf("4QHKG"), openedSpecies)
        assertTrue(toggles.isEmpty())

        onNodeWithText(COQUELICOT, useUnmergedTree = true).performTouchInput { click() }
        assertEquals(1, toggles.size)
        assertEquals(listOf("4QHKG"), openedSpecies)
    }

    @Test
    fun aScreenReaderFindsACheckBoxThenASeparateButtonNamedWithTheSpecies() = runComposeUiTest {
        selectionCard(mutableListOf())

        val checkBox = onNode(hasText(COQUELICOT) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        assertEquals(ToggleableState.Off, checkBox.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ToggleableState))

        val detail = onNodeWithTag(SPECIE_CARD_DETAIL_TAG)
        assertEquals(Role.Button, detail.role())
        assertEquals(listOf(texts.openPageOfCoquelicot), detail.spoken())
        assertTrue(COQUELICOT in texts.openPageOfCoquelicot)

        // The button is not a part of the check box, and comes after it.
        val checkBoxNode = checkBox.fetchSemanticsNode()
        val detailNode = detail.fetchSemanticsNode()
        assertFalse(generateSequence(detailNode.parent) { it.parent }.any { it.id == checkBoxNode.id })
        val siblings = checkBoxNode.parent!!.children.map { it.id }
        assertTrue(siblings.indexOf(checkBoxNode.id) < siblings.indexOf(detailNode.id), "$siblings")
        assertFalse(texts.openPageOfCoquelicot in checkBox.spoken())
    }

    @Test
    fun theDetailControlOfACardThatCannotBeSelectedStillOpensThePage() = runComposeUiTest {
        content {
            SpecieCard(candidate, selected = false, enabled = false, onToggle = {}, showPhoto = false, onDetailClick = { openedSpecies += candidate.taxonId })
        }

        onNodeWithTag(SPECIE_CARD_DETAIL_TAG).performClick()

        assertEquals(listOf("4QHKG"), openedSpecies)
    }

    @Test
    fun theSelectionScreenSendsTheTaxonIdOfTheCardAndNoToggle() = runComposeUiTest {
        val other = SpeciesCandidate("6WCT3", "Veronica persica Poir.", "véronique de Perse", photo = null)
        val actions = mutableListOf<SpeciesSelectAction>()
        content {
            SpeciesSelectScreen(
                state = SpeciesSelectState(
                    query = "co", term = "co", results = listOf(candidate, other), selected = listOf(candidate), remainingSlots = 3, hasLoaded = true,
                ),
                onAction = { actions += it },
            )
        }

        onAllNodesWithTag(SPECIE_CARD_DETAIL_TAG)[1].performClick()

        assertEquals(listOf<SpeciesSelectAction>(SpeciesSelectAction.OnSpeciesDetailClick("6WCT3")), actions)
    }
}
