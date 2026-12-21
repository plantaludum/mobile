package org.plantaludum.mobileapp.features.`quiz-play`

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.MIN_PLANTS
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toResult
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameScreen
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.PhotoStatus
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.play_action_play
import plantaludum.shared.generated.resources.play_action_skip
import plantaludum.shared.generated.resources.play_cd_answers_waiting
import plantaludum.shared.generated.resources.play_cd_leave
import plantaludum.shared.generated.resources.play_cd_photo_loading
import plantaludum.shared.generated.resources.play_impossible_back
import plantaludum.shared.generated.resources.play_impossible_message
import plantaludum.shared.generated.resources.play_impossible_title
import plantaludum.shared.generated.resources.play_level_intermediate
import plantaludum.shared.generated.resources.play_loading
import plantaludum.shared.generated.resources.play_no_photo_title
import plantaludum.shared.generated.resources.play_photo_failed_title
import plantaludum.shared.generated.resources.play_removed_names
import plantaludum.shared.generated.resources.play_removed_played
import plantaludum.shared.generated.resources.play_removed_title
import plantaludum.shared.generated.resources.play_result_finish
import plantaludum.shared.generated.resources.play_result_replay
import plantaludum.shared.generated.resources.play_skip_not_counted
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** The texts of the screens in the language of the simulator, read in the composition under test. */
private class LoadingTexts {
    var leave = ""
    var preparing = ""
    var intermediate = ""
    var removedTitle = ""
    var removedText = ""
    var play = ""
    var impossibleTitle = ""
    var impossibleText = ""
    var backToQuiz = ""
    var photoFailed = ""
    var retry = ""
    var photoLoading = ""
    var skip = ""
    var skipNotCounted = ""
    var answersWaiting = ""
    var noPhotoLoaded = ""
    var replay = ""
    var finish = ""
}

/**
 * What a screen reader finds while a game is prepared and while a photo is loading or has failed.
 * The plant of a question that can still be answered is named by its answer only.
 */
@OptIn(ExperimentalTestApi::class)
class GameLoadingUiTest {

    private val intermediate = GameSettings.Level(GameLevel.INTERMEDIATE)
    private val saved = savedGame(played = listOf(Played.RIGHT, Played.SKIPPED))
    private val question = saved.state.question!!

    private fun playing(status: PhotoStatus, isPhotoVisible: Boolean = false) = GameUiState.Playing(
        quizName = saved.quiz.name,
        game = saved.state,
        elapsedSeconds = 84,
        remainingSeconds = null,
        photos = question.photos.associate { it.id to status },
        isPhotoVisible = isPhotoVisible,
    )

    private fun screenTest(state: GameUiState, check: ComposeUiTest.(texts: LoadingTexts, actions: List<GameAction>) -> Unit) = runComposeUiTest {
        val texts = LoadingTexts()
        val actions = mutableListOf<GameAction>()
        setContent {
            texts.read()
            PlantaludumTheme { GameScreen(state, onAction = { actions += it }) }
        }
        check(texts, actions)
    }

    @Composable
    private fun LoadingTexts.read() {
        leave = stringResource(Res.string.play_cd_leave)
        preparing = stringResource(Res.string.play_loading)
        intermediate = stringResource(Res.string.play_level_intermediate)
        removedTitle = pluralStringResource(Res.plurals.play_removed_title, 1, 1)
        removedText = pluralStringResource(Res.plurals.play_removed_names, 1, "Petite pervenche") + " " +
            stringResource(Res.string.play_removed_played, 7, 8)
        play = stringResource(Res.string.play_action_play)
        impossibleTitle = stringResource(Res.string.play_impossible_title)
        impossibleText = stringResource(Res.string.play_impossible_message, MIN_PLANTS)
        backToQuiz = stringResource(Res.string.play_impossible_back)
        photoFailed = stringResource(Res.string.play_photo_failed_title)
        retry = stringResource(Res.string.feed_retry)
        photoLoading = stringResource(Res.string.play_cd_photo_loading, 1, question.photos.size)
        skip = stringResource(Res.string.play_action_skip)
        skipNotCounted = stringResource(Res.string.play_skip_not_counted)
        answersWaiting = stringResource(Res.string.play_cd_answers_waiting)
        noPhotoLoaded = stringResource(Res.string.play_no_photo_title)
        replay = stringResource(Res.string.play_result_replay)
        finish = stringResource(Res.string.play_result_finish)
    }

    private val isAnswer = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
    private val isAnnounced = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    /** A node whose texts or description contain [name]. */
    private fun names(name: String) = SemanticsMatcher("names $name") { node ->
        val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        val descriptions = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        (texts + descriptions).any { it.contains(name) }
    }

    /** The right plant is one of the answers, and nothing else on the screen names it. */
    private fun ComposeUiTest.assertThePlantIsNamedByItsAnswerOnly() {
        for (name in listOfNotNull(question.label.common, question.label.scientific)) {
            onAllNodes(names(name) and isAnswer).assertCountEquals(1)
            onAllNodes(names(name) and !isAnswer).assertCountEquals(0)
        }
    }

    @Test
    fun thePreparationIsAnnouncedWithTheSettingsAndTheCrossLeaves() =
        screenTest(GameUiState.Preparing(intermediate, quizName = "Fleurs des champs", plantCount = 8)) { texts, actions ->
            onNode(hasText(texts.preparing) and isHeading() and isAnnounced).assertIsDisplayed()
            onNodeWithText("Fleurs des champs").assertIsDisplayed()
            onNodeWithText(texts.intermediate).assertIsDisplayed()

            onNode(hasContentDescription(texts.leave) and hasClickAction()).performClick()

            assertEquals(listOf<GameAction>(GameAction.OnLeaveClick), actions)
        }

    @Test
    fun thePlantsRemovedAreNamedAndPlayStartsTheGame() {
        val state = GameUiState.PlantsRemoved(
            quizName = "Fleurs des champs",
            settings = intermediate,
            plantsWithoutPhoto = listOf(PlantLabel("4", "Petite pervenche", null)),
            plantsPlayed = 7,
            plantsAnnounced = 8,
        )
        screenTest(state) { texts, actions ->
            onNode(hasText(texts.removedTitle) and isHeading() and isAnnounced).assertIsDisplayed()
            onNodeWithText(texts.removedText).assertIsDisplayed()

            onNode(hasText(texts.play) and hasClickAction()).performClick()

            assertEquals(listOf<GameAction>(GameAction.OnPlay), actions)
        }
    }

    @Test
    fun aGameThatIsNotPossibleGivesTheReasonAndAWayBack() =
        screenTest(GameUiState.TooFewPlants("Fleurs des champs")) { texts, actions ->
            onNode(hasText(texts.impossibleTitle) and isHeading()).assertIsDisplayed()
            onNodeWithText(texts.impossibleText).assertIsDisplayed()
            onNodeWithText(texts.intermediate).assertDoesNotExist()

            onNode(hasText(texts.backToQuiz) and hasClickAction()).performClick()

            assertEquals(listOf<GameAction>(GameAction.OnLeaveClick), actions)
        }

    @Test
    fun aFailedPhotoIsAnnouncedWithoutNamingThePlantAndOffersRetry() =
        screenTest(playing(PhotoStatus.FAILED)) { texts, actions ->
            onNode(hasText(texts.photoFailed) and isAnnounced).assertIsDisplayed()
            assertThePlantIsNamedByItsAnswerOnly()

            onNode(hasText(texts.retry) and hasClickAction()).performClick()

            assertEquals(listOf<GameAction>(GameAction.OnPhotoRetry(question.photos.first())), actions)
        }

    @Test
    fun untilAPhotoIsVisibleTheAnswersAreNotAvailableAndTheScreenReaderHearsIt() =
        screenTest(playing(PhotoStatus.FAILED)) { texts, actions ->
            onAllNodes(isAnswer).assertCountEquals(question.answers.size)
            onAllNodes(isAnswer and isEnabled()).assertCountEquals(0)
            onNode(hasContentDescription(texts.answersWaiting) and isAnnounced).assertIsDisplayed()
            // The text next to "Skip" is the visible part of what the screen reader hears.
            assertEquals(true, texts.answersWaiting.contains(texts.skipNotCounted))

            onNode(hasText(texts.skip) and hasClickAction()).performClick()

            assertEquals(listOf<GameAction>(GameAction.OnSkip), actions)
        }

    @Test
    fun aPhotoThatIsLoadingSaysSoWithoutNamingThePlant() =
        screenTest(playing(PhotoStatus.LOADING)) { texts, _ ->
            onNodeWithContentDescription(texts.photoLoading).assertIsDisplayed()
            onNodeWithText(texts.retry).assertDoesNotExist()
            assertThePlantIsNamedByItsAnswerOnly()
            onAllNodes(isAnswer and isEnabled()).assertCountEquals(0)
        }

    @Test
    fun onceAnotherPhotoWasVisibleTheAnswersReactAndTheFailedPhotoStillOffersRetry() =
        screenTest(playing(PhotoStatus.FAILED, isPhotoVisible = true)) { texts, _ ->
            onAllNodes(isAnswer and isEnabled()).assertCountEquals(question.answers.size)
            onNode(hasText(texts.retry) and hasClickAction()).assertIsDisplayed()
            onNode(hasContentDescription(texts.answersWaiting)).assertDoesNotExist()
            assertThePlantIsNamedByItsAnswerOnly()
        }

    @Test
    fun aGameWithoutAnyQuestionThatCountsSaysThatNoPhotoCouldBeLoaded() {
        val passed = savedGame(played = List(8) { Played.NOT_SHOWN })
        val state = GameUiState.Finished(passed.quiz.name, passed.state.toResult(intermediate, 0.seconds))
        screenTest(state) { texts, actions ->
            onNode(hasText(texts.noPhotoLoaded) and isHeading()).assertIsDisplayed()

            onNode(hasText(texts.replay) and hasClickAction()).performClick()
            onNode(hasText(texts.finish) and hasClickAction()).performClick()

            assertEquals(listOf<GameAction>(GameAction.OnReplay, GameAction.OnFinish), actions)
        }
    }
}
