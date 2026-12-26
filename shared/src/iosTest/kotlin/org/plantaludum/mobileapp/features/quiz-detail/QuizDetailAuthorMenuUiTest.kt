package org.plantaludum.mobileapp.features.`quiz-detail`

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.favorites.quiz
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability.UNAVAILABLE
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_DELETE_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_EDIT_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QUIZ_DETAIL_MENU_TAG
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailAction
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailScreen
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.QuizDetailState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_cd_more_actions
import plantaludum.shared.generated.resources.quiz_action_delete
import plantaludum.shared.generated.resources.quiz_action_edit
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class QuizDetailAuthorMenuUiTest {

    private val actions = mutableListOf<QuizDetailAction>()
    private var more = ""
    private var edit = ""
    private var delete = ""

    private fun ComposeUiTest.show(state: QuizDetailState) = setContent {
        more = stringResource(Res.string.detail_cd_more_actions)
        edit = stringResource(Res.string.quiz_action_edit)
        delete = stringResource(Res.string.quiz_action_delete)
        PlantaludumTheme { QuizDetailScreen(state, onAction = { actions += it }) }
    }

    private fun content(isOwn: Boolean) = QuizDetailState.Content(quizDetail("q1", UNAVAILABLE), isFavorite = false, isOwn = isOwn)

    private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

    @Test
    fun theAuthorOpensAMenuWithTheEditAndTheDeletion() = runComposeUiTest {
        show(content(isOwn = true))
        val menu = onNodeWithTag(QUIZ_DETAIL_MENU_TAG).assertContentDescriptionEquals(more)
        assertEquals(Role.Button, menu.role())

        for ((tag, label) in listOf(QUIZ_DETAIL_EDIT_TAG to edit, QUIZ_DETAIL_DELETE_TAG to delete)) {
            menu.performClick()
            waitForIdle()
            val entry = onNodeWithTag(tag).assertTextEquals(label)
            assertEquals(Role.Button, entry.role())
            entry.performClick()
            waitForIdle()
            onNodeWithTag(tag).assertDoesNotExist()
        }
        assertEquals(listOf(QuizDetailAction.OnEditClick, QuizDetailAction.OnDeleteClick), actions)
    }

    @Test
    fun aGuestOrAnotherAccountHasNoMenu() = runComposeUiTest {
        show(content(isOwn = false))

        onNodeWithTag(QUIZ_DETAIL_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun theOfflineDetailHasNoMenu() = runComposeUiTest {
        show(QuizDetailState.Snapshot(quiz("q1"), isFavorite = true))

        onNodeWithTag(QUIZ_DETAIL_MENU_TAG).assertDoesNotExist()
    }
}
