package org.plantaludum.mobileapp.features.feedback.presentation.feedback

import org.plantaludum.mobileapp.features.feedback.domain.FEEDBACK_MESSAGE_MAX_LENGTH
import org.plantaludum.mobileapp.features.feedback.domain.FEEDBACK_MESSAGE_MIN_LENGTH
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackError
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType

data class FeedbackState(
    /** Null until the user chooses one: the form opens without a type. */
    val type: FeedbackType? = null,
    val message: String = "",
    val contactAllowed: Boolean = false,
    /** A guest has no email to attach, so the form shows the contact box to a signed-in user only. */
    val isSignedIn: Boolean = false,
    val isSending: Boolean = false,
    val error: FeedbackError? = null,
    /** The API has accepted the feedback: the thank-you state replaces the form. */
    val isSent: Boolean = false,
) {
    /** Counted as the API counts it: without the spaces and line breaks at both ends. */
    val isMessageValid: Boolean
        get() = message.trim().length in FEEDBACK_MESSAGE_MIN_LENGTH..FEEDBACK_MESSAGE_MAX_LENGTH

    val canSend: Boolean get() = type != null && isMessageValid && !isSending && !isSent
}

sealed interface FeedbackAction {
    data class OnTypeSelect(val type: FeedbackType) : FeedbackAction
    data class OnMessageChange(val message: String) : FeedbackAction
    data class OnContactAllowedChange(val allowed: Boolean) : FeedbackAction
    data object OnSend : FeedbackAction

    /** The close icon, "Cancel" and "Done". */
    data object OnClose : FeedbackAction
}
