package org.plantaludum.mobileapp.features.feedback

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackError
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_CANCEL_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_CONTACT_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_DONE_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_ERROR_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_MESSAGE_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FEEDBACK_SEND_TAG
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackAction
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackScreen
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.FeedbackState
import org.plantaludum.mobileapp.features.feedback.presentation.feedback.feedbackTypeTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feedback_cd_close
import plantaludum.shared.generated.resources.feedback_contact
import plantaludum.shared.generated.resources.feedback_contact_line
import plantaludum.shared.generated.resources.feedback_error_too_many
import plantaludum.shared.generated.resources.feedback_message_counter
import plantaludum.shared.generated.resources.feedback_message_min
import plantaludum.shared.generated.resources.feedback_note
import plantaludum.shared.generated.resources.feedback_send_unavailable
import plantaludum.shared.generated.resources.feedback_thanks_body
import plantaludum.shared.generated.resources.feedback_thanks_title
import plantaludum.shared.generated.resources.feedback_title
import plantaludum.shared.generated.resources.feedback_type_bug
import plantaludum.shared.generated.resources.feedback_type_bug_line
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The texts of the screen in the language of the simulator, read in the composition under test. */
private class FeedbackTexts {
    var title = ""
    var close = ""
    var bug = ""
    var bugLine = ""
    var contact = ""
    var contactLine = ""
    var note = ""
    var minimum = ""
    var counter = ""
    var sendUnavailable = ""
    var tooMany = ""
    var thanksTitle = ""
    var thanksBody = ""

    @Composable
    fun Read(typed: Int) {
        title = stringResource(Res.string.feedback_title)
        close = stringResource(Res.string.feedback_cd_close)
        bug = stringResource(Res.string.feedback_type_bug)
        bugLine = stringResource(Res.string.feedback_type_bug_line)
        contact = stringResource(Res.string.feedback_contact)
        contactLine = stringResource(Res.string.feedback_contact_line)
        note = stringResource(Res.string.feedback_note)
        minimum = stringResource(Res.string.feedback_message_min, 10)
        counter = stringResource(Res.string.feedback_message_counter, typed, 2000)
        sendUnavailable = stringResource(Res.string.feedback_send_unavailable, 10)
        tooMany = stringResource(Res.string.feedback_error_too_many)
        thanksTitle = stringResource(Res.string.feedback_thanks_title)
        thanksBody = stringResource(Res.string.feedback_thanks_body)
    }
}

@OptIn(ExperimentalTestApi::class)
class FeedbackScreenUiTest {

    private fun feedbackTest(state: FeedbackState, check: ComposeUiTest.(texts: FeedbackTexts, actions: List<FeedbackAction>) -> Unit) =
        runComposeUiTest {
            val texts = FeedbackTexts()
            val actions = mutableListOf<FeedbackAction>()
            setContent {
                texts.Read(typed = state.message.length)
                PlantaludumTheme { FeedbackScreen(state, onAction = { actions += it }) }
            }
            check(texts, actions)
        }

    private fun SemanticsNodeInteraction.spoken(): List<String> = fetchSemanticsNode().config.let { config ->
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }

    private fun <T> SemanticsNodeInteraction.property(key: androidx.compose.ui.semantics.SemanticsPropertyKey<T>): T? =
        fetchSemanticsNode().config.getOrNull(key)

    @Test
    fun anEmptyFormHasNoTypeChosenAndSendIsAnnouncedAsUnavailable() = feedbackTest(FeedbackState(isSignedIn = true)) { texts, actions ->
        onNodeWithText(texts.title).assertIsDisplayed()
        FeedbackType.entries.forEach { onNodeWithTag(feedbackTypeTag(it)).assertIsNotSelected() }

        val send = onNodeWithTag(FEEDBACK_SEND_TAG).assertIsNotEnabled()
        assertTrue(SemanticsProperties.Disabled in send.fetchSemanticsNode().config)
        assertEquals(texts.sendUnavailable, send.property(SemanticsProperties.StateDescription))
        send.performClick()
        assertEquals(emptyList(), actions)
    }

    @Test
    fun aTypeIsOneRadioButtonReadWithItsLineAndItsState() = feedbackTest(FeedbackState(type = FeedbackType.Idea)) { texts, actions ->
        val bug = onNodeWithTag(feedbackTypeTag(FeedbackType.Bug)).assertIsNotSelected()
        assertEquals(listOf(texts.bug, texts.bugLine), bug.spoken())
        assertEquals(Role.RadioButton, bug.property(SemanticsProperties.Role))
        onNodeWithTag(feedbackTypeTag(FeedbackType.Idea)).assertIsSelected()

        bug.performClick()
        assertEquals(listOf<FeedbackAction>(FeedbackAction.OnTypeSelect(FeedbackType.Bug)), actions)
    }

    @Test
    fun theCounterAndTheMinimumAreReadWithTheMessageField() =
        feedbackTest(FeedbackState(type = FeedbackType.Bug, message = "x".repeat(42))) { texts, _ ->
            assertEquals("42 / 2000", texts.counter)
            val field = onNodeWithTag(FEEDBACK_MESSAGE_TAG).spoken()
            assertTrue(texts.counter in field, "$field")
            assertTrue(texts.minimum in field, "$field")
            onNodeWithTag(FEEDBACK_SEND_TAG).assertIsEnabled()
            assertNull(onNodeWithTag(FEEDBACK_SEND_TAG).property(SemanticsProperties.StateDescription))
        }

    @Test
    fun theContactRowIsOneCheckboxReadWithItsLineForASignedInUserOnly() {
        feedbackTest(FeedbackState(isSignedIn = true)) { texts, actions ->
            val row = onNodeWithTag(FEEDBACK_CONTACT_TAG).performScrollTo()
            assertEquals(listOf(texts.contact, texts.contactLine), row.spoken())
            assertEquals(Role.Checkbox, row.property(SemanticsProperties.Role))
            assertEquals(ToggleableState.Off, row.property(SemanticsProperties.ToggleableState))

            onNodeWithText(texts.contact).performClick()
            assertEquals(listOf<FeedbackAction>(FeedbackAction.OnContactAllowedChange(true)), actions)
        }
        feedbackTest(FeedbackState(isSignedIn = false)) { texts, _ ->
            onNodeWithTag(FEEDBACK_CONTACT_TAG).assertDoesNotExist()
            onNodeWithText(texts.note).assertExists()
        }
    }

    @Test
    fun whileSendingTheFormIsLockedAndTheTwoClosingControlsStayUsable() {
        val sending = FeedbackState(FeedbackType.Idea, "A dark theme, please.", isSignedIn = true, isSending = true)
        feedbackTest(sending) { texts, actions ->
            onNodeWithTag(FEEDBACK_SEND_TAG).assertIsNotEnabled()
            onNodeWithTag(feedbackTypeTag(FeedbackType.Bug)).assertIsNotEnabled()
            onNodeWithTag(FEEDBACK_MESSAGE_TAG).assertIsNotEnabled()
            onNodeWithTag(FEEDBACK_CONTACT_TAG).assertIsNotEnabled()

            onNodeWithTag(FEEDBACK_CANCEL_TAG).assertIsEnabled().performClick()
            onNodeWithContentDescription(texts.close).assertIsEnabled().performClick()
            assertEquals(listOf<FeedbackAction>(FeedbackAction.OnClose, FeedbackAction.OnClose), actions)
        }
    }

    @Test
    fun anErrorIsShownAboveTheActionsAndTheFormStaysFilled() {
        val failed = FeedbackState(FeedbackType.Bug, "The search field loses its text.", error = FeedbackError.TooManyRequests)
        feedbackTest(failed) { texts, _ ->
            assertEquals(listOf(texts.tooMany), onNodeWithTag(FEEDBACK_ERROR_TAG).spoken())
            val errorTop = onNodeWithTag(FEEDBACK_ERROR_TAG).fetchSemanticsNode().positionInRoot.y
            assertTrue(errorTop < onNodeWithTag(FEEDBACK_SEND_TAG).fetchSemanticsNode().positionInRoot.y)
            onNodeWithTag(feedbackTypeTag(FeedbackType.Bug)).assertIsSelected()
            onNodeWithTag(FEEDBACK_SEND_TAG).assertIsEnabled()
        }
    }

    @Test
    fun theThankYouStateReplacesTheFormAndItsIllustrationIsDecorative() = feedbackTest(FeedbackState(isSent = true)) { texts, actions ->
        onNodeWithText(texts.thanksTitle).assertIsDisplayed()
        onNodeWithText(texts.thanksBody).assertIsDisplayed()
        assertTrue(SemanticsProperties.Heading in onNodeWithText(texts.thanksTitle).fetchSemanticsNode().config)
        onNodeWithTag(FEEDBACK_SEND_TAG).assertDoesNotExist()
        onNodeWithTag(FEEDBACK_MESSAGE_TAG).assertDoesNotExist()
        onNodeWithText(texts.title).assertDoesNotExist()
        // The close icon is the only element with a description: the heart has none.
        onNodeWithContentDescription(texts.close).assertIsDisplayed()

        onNodeWithTag(FEEDBACK_DONE_TAG).performClick()
        onNodeWithContentDescription(texts.close).performClick()
        assertEquals(listOf<FeedbackAction>(FeedbackAction.OnClose, FeedbackAction.OnClose), actions)
    }
}
