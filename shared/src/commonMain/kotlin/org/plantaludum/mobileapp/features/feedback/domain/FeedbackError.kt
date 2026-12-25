package org.plantaludum.mobileapp.features.feedback.domain

import org.plantaludum.mobileapp.core.domain.Error

sealed interface FeedbackError : Error {
    /** No answer from the API. */
    data object Network : FeedbackError

    /** The API has received too many feedbacks from this user or this network for now. */
    data object TooManyRequests : FeedbackError

    data object Other : FeedbackError
}
