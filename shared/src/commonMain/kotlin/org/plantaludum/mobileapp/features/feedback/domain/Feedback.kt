package org.plantaludum.mobileapp.features.feedback.domain

enum class FeedbackType { Improvement, Idea, Bug, Other }

/** [contactAllowed] is the answer of the user; the API keeps an email only for a signed-in user. */
data class Feedback(
    val type: FeedbackType,
    val message: String,
    val contactAllowed: Boolean,
)

// The API refuses a message outside these lengths, counted once trimmed. They are copied by hand
// from the API: a change there must be copied here.
const val FEEDBACK_MESSAGE_MIN_LENGTH = 10
const val FEEDBACK_MESSAGE_MAX_LENGTH = 2000
