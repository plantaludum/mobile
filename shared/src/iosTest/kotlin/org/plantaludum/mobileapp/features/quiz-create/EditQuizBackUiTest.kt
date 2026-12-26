package org.plantaludum.mobileapp.features.`quiz-create`

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.ui.SystemBackHandler
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.EditableQuiz
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizScreenRoot
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizViewModel
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.edit_discard_title
import kotlin.test.Test

private object StoredQuiz : QuizCreateRepository {
    override suspend fun load(quizId: String): Result<EditableQuiz, QuizCreateError> =
        Result.Success(EditableQuiz("Alpine flowers", QuizVisibilityChoice.Private, List(4) { DraftSpecies("$it", null, "Species $it") }))

    override suspend fun create(name: String, visibility: QuizVisibilityChoice, taxonIds: List<String>): Result<String, QuizCreateError> =
        error("An edit creates nothing")

    override suspend fun update(quizId: String, name: String, visibility: QuizVisibilityChoice, species: List<DraftSpecies>): EmptyResult<QuizCreateError> =
        error("Leaving the form saves nothing")
}

@OptIn(ExperimentalTestApi::class)
class EditQuizBackUiTest {

    private val back = DirectNavigationEventInput()
    private val dispatcher = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(back) }
    }
    private var isOpen by mutableStateOf(true)
    private var discardTitle = ""

    /** The form over a handler that closes it, as the back of the navigation does in the app. */
    private fun ComposeUiTest.showForm() {
        val viewModel = CreateQuizViewModel(StoredQuiz, editedQuizId = "q1")
        setContent {
            discardTitle = stringResource(Res.string.edit_discard_title)
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides dispatcher) {
                PlantaludumTheme {
                    SystemBackHandler(enabled = isOpen) { isOpen = false }
                    if (isOpen) CreateQuizScreenRoot(onBack = { isOpen = false }, viewModel = viewModel)
                }
            }
        }
        waitForIdle()
        onNode(hasSetTextAction()).assertIsDisplayed()
    }

    private fun ComposeUiTest.pressBack() {
        runOnUiThread { back.backCompleted() }
        waitForIdle()
    }

    @Test
    fun theSystemBackOnAChangedFormAsksFirstAndKeepsTheForm() = runComposeUiTest {
        showForm()
        onNode(hasSetTextAction()).performTextReplacement("Meadow")
        waitForIdle()

        pressBack()

        onNodeWithText(discardTitle).assertIsDisplayed()
        onNodeWithText("Meadow").assertExists()
    }

    @Test
    fun theSystemBackOnAnUntouchedFormClosesIt() = runComposeUiTest {
        showForm()

        pressBack()

        onNode(hasSetTextAction()).assertDoesNotExist()
        onNodeWithText(discardTitle).assertDoesNotExist()
    }
}
