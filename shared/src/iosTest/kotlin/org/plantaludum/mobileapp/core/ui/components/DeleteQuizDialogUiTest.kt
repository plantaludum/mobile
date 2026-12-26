package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.delete_quiz_cancel
import plantaludum.shared.generated.resources.delete_quiz_confirm
import plantaludum.shared.generated.resources.delete_quiz_message
import plantaludum.shared.generated.resources.delete_quiz_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DeleteQuizDialogUiTest {

    private val taps = mutableListOf<String>()
    private var title = ""
    private var message = ""
    private var confirm = ""
    private var cancel = ""

    private fun ComposeUiTest.show(isDeleting: Boolean = false, error: String? = null) = setContent {
        title = stringResource(Res.string.delete_quiz_title, "Alpine flowers")
        message = stringResource(Res.string.delete_quiz_message)
        confirm = stringResource(Res.string.delete_quiz_confirm)
        cancel = stringResource(Res.string.delete_quiz_cancel)
        PlantaludumTheme {
            DeleteQuizDialog("Alpine flowers", isDeleting, error, onConfirm = { taps += "confirm" }, onDismiss = { taps += "dismiss" })
        }
    }

    @Test
    fun theDialogNamesTheQuizWarnsAndReadsItsTwoButtons() = runComposeUiTest {
        show()

        assertTrue("Alpine flowers" in title)
        onNodeWithText(title).assertIsDisplayed()
        onNodeWithText(message).assertIsDisplayed()
        for ((tag, label) in listOf(DELETE_QUIZ_CONFIRM_TAG to confirm, DELETE_QUIZ_CANCEL_TAG to cancel)) {
            val button = onNodeWithTag(tag).assertIsEnabled().assertTextEquals(label)
            assertEquals(Role.Button, button.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
            button.performClick()
        }
        assertEquals(listOf("confirm", "dismiss"), taps)
    }

    @Test
    fun bothButtonsAreLockedWhileTheQuizIsDeleted() = runComposeUiTest {
        show(isDeleting = true)

        onNodeWithTag(DELETE_QUIZ_CONFIRM_TAG).assertIsNotEnabled()
        onNodeWithTag(DELETE_QUIZ_CANCEL_TAG).assertIsNotEnabled()
    }

    @Test
    fun aFailureIsShownAndAllowsAnotherAttempt() = runComposeUiTest {
        show(error = "No connection")

        onNodeWithText("No connection").assertIsDisplayed()
        onNodeWithTag(DELETE_QUIZ_CONFIRM_TAG).assertIsEnabled()
    }
}
