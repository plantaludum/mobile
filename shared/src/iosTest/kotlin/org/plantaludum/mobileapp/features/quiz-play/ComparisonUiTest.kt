package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.ComparedPlant
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toResult
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameScreen
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.COMPARISON_CHOSEN_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.COMPARISON_RIGHT_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.ComparisonContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.ComparisonExit
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.RESULT_LIST_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.mistakeTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_action_continue
import plantaludum.shared.generated.resources.play_compare_back
import plantaludum.shared.generated.resources.play_compare_no_photo
import plantaludum.shared.generated.resources.play_compare_skipped
import plantaludum.shared.generated.resources.play_compare_time_up
import plantaludum.shared.generated.resources.play_result_cd_compare
import plantaludum.shared.generated.resources.play_result_right_answer
import plantaludum.shared.generated.resources.play_result_your_answer
import plantaludum.shared.generated.resources.species_cd_open_page
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class Texts {
    var right = ""
    var yours = ""
    var next = ""
    var back = ""
    var skipped = ""
    var timeUp = ""
    var noPhoto = ""
    var compare = ""
    var openPage = ""
}

@OptIn(ExperimentalTestApi::class)
class ComparisonUiTest {

    private val right = ComparedPlant(
        PlantLabel("1", "Petit coquelicot", "Papaver dubium"),
        PlantPhoto(1, "https://example.org/1.jpg", "Adrian Matala", "CC_BY_NC"),
    )
    private val chosen = ComparedPlant(
        PlantLabel("2", "Souci officinal", "Calendula officinalis"),
        PlantPhoto(2, "https://example.org/2.jpg", "Camille Roux", "CC_BY"),
    )

    /** The texts that a screen reader announces for a node, with those of its merged children. */
    private fun SemanticsNodeInteraction.spoken(): List<String> =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    private val openedPlants = mutableListOf<String>()

    private fun comparisonTest(
        comparison: Comparison,
        exit: ComparisonExit,
        check: ComposeUiTest.(texts: Texts, exits: () -> Int) -> Unit,
    ) = runComposeUiTest {
        val texts = Texts()
        var exits = 0
        setContent {
            texts.read()
            PlantaludumTheme { ComparisonContent(comparison, exit, onExit = { exits++ }, onPlantClick = { openedPlants += it }) }
        }
        check(texts) { exits }
    }

    @Composable
    private fun Texts.read() {
        right = stringResource(Res.string.play_result_right_answer)
        yours = stringResource(Res.string.play_result_your_answer)
        next = stringResource(Res.string.play_action_continue)
        back = stringResource(Res.string.play_compare_back)
        skipped = stringResource(Res.string.play_compare_skipped)
        timeUp = stringResource(Res.string.play_compare_time_up)
        noPhoto = stringResource(Res.string.play_compare_no_photo)
        compare = stringResource(Res.string.play_result_cd_compare)
        openPage = stringResource(Res.string.species_cd_open_page)
    }

    @Test
    fun eachPlantIsAnnouncedWithItsLabelAndBothNames() =
        comparisonTest(Comparison(2, Outcome.Wrong(chosen.label), right, chosen), ComparisonExit.CONTINUE) { texts, _ ->
            assertEquals(
                listOf(texts.right, "Petit coquelicot", "Papaver dubium"),
                onNodeWithTag(COMPARISON_RIGHT_TAG).spoken(),
            )
            assertEquals(
                listOf(texts.yours, "Souci officinal", "Calendula officinalis"),
                onNodeWithTag(COMPARISON_CHOSEN_TAG).performScrollTo().spoken(),
            )
            // The label is a text and not only a colour.
            assertTrue(texts.right.isNotBlank() && texts.yours.isNotBlank() && texts.right != texts.yours)
        }

    @Test
    fun eachPlantIsAButtonThatSaysItOpensTheSpeciesPage() =
        comparisonTest(Comparison(2, Outcome.Wrong(chosen.label), right, chosen), ComparisonExit.CONTINUE) { texts, exits ->
            listOf(COMPARISON_RIGHT_TAG, COMPARISON_CHOSEN_TAG).forEach { tag ->
                val config = onNodeWithTag(tag).performScrollTo().fetchSemanticsNode().config
                assertEquals(Role.Button, config.getOrNull(SemanticsProperties.Role), tag)
                assertEquals(texts.openPage, config.getOrNull(SemanticsActions.OnClick)?.label, tag)
            }
            assertTrue(texts.openPage.isNotBlank())

            onNodeWithTag(COMPARISON_RIGHT_TAG).performScrollTo().performClick()
            onNodeWithTag(COMPARISON_CHOSEN_TAG).performScrollTo().performClick()

            assertEquals(listOf("1", "2"), openedPlants)
            assertEquals(0, exits())
        }

    @Test
    fun aTapOnThePhotoOfAPlantOpensItsSpeciesPageToo() =
        comparisonTest(Comparison(2, Outcome.Wrong(chosen.label), right, chosen), ComparisonExit.CONTINUE) { _, _ ->
            onNodeWithText("Adrian Matala", substring = true).performTouchInput { click(center) }

            assertEquals(listOf("1"), openedPlants)
        }

    @Test
    fun theComparisonOfAGameAndOfTheResultGiveThePlantToTheScreen() = runComposeUiTest {
        val comparison = Comparison(2, Outcome.Wrong(chosen.label), right, chosen)
        val saved = savedGame(played = List(8) { Played.SKIPPED })
        val result = saved.state.toResult(GameSettings.Level(GameLevel.INTERMEDIATE), 84.seconds)
        var state by mutableStateOf<GameUiState>(GameUiState.Finished(saved.quiz.name, result, comparison = comparison))
        val actions = mutableListOf<GameAction>()
        setContent {
            PlantaludumTheme { GameScreen(state, onAction = { actions += it }, onPlantClick = { openedPlants += it }) }
        }

        onNodeWithTag(COMPARISON_CHOSEN_TAG).performScrollTo().performClick()
        assertEquals(listOf("2"), openedPlants)

        state = GameUiState.Playing(
            quizName = saved.quiz.name, game = saved.state, elapsedSeconds = 40, remainingSeconds = null,
            comparison = comparison, photos = emptyMap(), isPhotoVisible = true,
        )
        waitForIdle()
        onNodeWithTag(COMPARISON_RIGHT_TAG).performScrollTo().performClick()

        assertEquals(listOf("2", "1"), openedPlants)
        assertTrue(actions.none { it is GameAction.OnContinue || it is GameAction.OnCloseComparison })
    }

    @Test
    fun theCreditOfEachPhotoIsShown() =
        comparisonTest(Comparison(2, Outcome.Wrong(chosen.label), right, chosen), ComparisonExit.CONTINUE) { _, _ ->
            onNodeWithText("Adrian Matala", substring = true).assertIsDisplayed()
            onNodeWithText("Camille Roux", substring = true).performScrollTo().assertIsDisplayed()
        }

    @Test
    fun duringAGameTheActionIsContinue() =
        comparisonTest(Comparison(2, Outcome.Wrong(chosen.label), right, chosen), ComparisonExit.CONTINUE) { texts, exits ->
            onNode(hasText(texts.next) and hasClickAction()).assertIsDisplayed().performClick()
            assertEquals(1, exits())
        }

    @Test
    fun fromTheResultTheActionIsBack() =
        comparisonTest(Comparison(2, Outcome.Wrong(chosen.label), right, chosen), ComparisonExit.BACK) { texts, exits ->
            onNode(hasText(texts.back) and hasClickAction()).assertIsDisplayed().performClick()
            onNode(hasText(texts.next) and hasClickAction()).assertDoesNotExist()
            assertEquals(1, exits())
        }

    @Test
    fun aSkippedQuestionShowsOnlyTheRightPlantAndSaysSo() =
        comparisonTest(Comparison(2, Outcome.Skipped, right, chosen = null), ComparisonExit.BACK) { texts, _ ->
            onNodeWithTag(COMPARISON_RIGHT_TAG).assertIsDisplayed()
            onNodeWithTag(COMPARISON_CHOSEN_TAG).assertDoesNotExist()
            onNodeWithText(texts.skipped).assertIsDisplayed()
        }

    @Test
    fun aQuestionOutOfTimeSaysSo() =
        comparisonTest(Comparison(2, Outcome.TimeUp, right, chosen = null), ComparisonExit.BACK) { texts, _ ->
            onNodeWithTag(COMPARISON_CHOSEN_TAG).assertDoesNotExist()
            onNodeWithText(texts.timeUp).assertIsDisplayed()
        }

    @Test
    fun aPlantWithoutAPhotoOrACommonNameShowsAPlaceholderAndTheNameItHas() {
        val bare = ComparedPlant(PlantLabel("3", null, "Calendula officinalis"), photo = null)
        comparisonTest(Comparison(2, Outcome.Wrong(bare.label), right, bare), ComparisonExit.CONTINUE) { texts, _ ->
            onNodeWithText(texts.noPhoto).performScrollTo().assertIsDisplayed()
            assertEquals(listOf(texts.yours, "Calendula officinalis"), onNodeWithTag(COMPARISON_CHOSEN_TAG).spoken())
        }
    }

    @Test
    fun theResultIsFoundAtTheSamePositionAfterAComparison() = runComposeUiTest {
        val played = List(8) { Played.SKIPPED }
        val saved = savedGame(played = played)
        val result = saved.state.toResult(GameSettings.Level(GameLevel.INTERMEDIATE), 84.seconds)
        var state by mutableStateOf(GameUiState.Finished(saved.quiz.name, result))
        val texts = Texts()
        setContent {
            texts.read()
            PlantaludumTheme {
                GameScreen(
                    state = state,
                    onAction = { action ->
                        state = when (action) {
                            is GameAction.OnMistakeClick ->
                                state.copy(comparison = saved.state.comparison(action.questionIndex, saved.quiz.plants))
                            GameAction.OnCloseComparison -> state.copy(comparison = null)
                            else -> state
                        }
                    },
                )
            }
        }
        fun scrollOffset() = onNodeWithTag(RESULT_LIST_TAG).fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].value()

        onNodeWithTag(mistakeTag(7)).performScrollTo()
        waitForIdle()
        val before = scrollOffset()
        assertTrue(before > 0f, "the list must be scrolled for the test to mean something")

        onNodeWithTag(mistakeTag(7)).performClick()
        waitForIdle()
        onNodeWithTag(RESULT_LIST_TAG).assertDoesNotExist()
        onNodeWithTag(COMPARISON_RIGHT_TAG).assertIsDisplayed()

        onNode(hasClickAction() and hasText(texts.back)).performClick()
        waitForIdle()

        assertEquals(before, scrollOffset())
        onNodeWithTag(mistakeTag(7)).assertIsDisplayed()
    }

    @Test
    fun eachMistakeIsAButtonThatSaysItCompares() = runComposeUiTest {
        val saved = savedGame(played = List(8) { Played.SKIPPED })
        val result = saved.state.toResult(GameSettings.Level(GameLevel.INTERMEDIATE), 84.seconds)
        val texts = Texts()
        val clicked = mutableListOf<GameAction>()
        setContent {
            texts.read()
            PlantaludumTheme { GameScreen(GameUiState.Finished(saved.quiz.name, result), onAction = { clicked += it }) }
        }

        val mistake = onNodeWithTag(mistakeTag(0)).performScrollTo()
        val label = mistake.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label

        assertEquals(texts.compare, label)
        mistake.performClick()
        assertEquals(listOf<GameAction>(GameAction.OnMistakeClick(0)), clicked)
    }
}
