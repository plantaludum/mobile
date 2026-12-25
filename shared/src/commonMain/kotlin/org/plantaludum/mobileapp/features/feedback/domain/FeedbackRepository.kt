package org.plantaludum.mobileapp.features.feedback.domain

import org.plantaludum.mobileapp.core.domain.EmptyResult

interface FeedbackRepository {
    /** A success means that the API has stored the feedback, not that someone has read it. */
    suspend fun send(feedback: Feedback): EmptyResult<FeedbackError>
}
