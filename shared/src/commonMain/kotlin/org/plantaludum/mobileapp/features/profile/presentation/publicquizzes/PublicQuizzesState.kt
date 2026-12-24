package org.plantaludum.mobileapp.features.profile.presentation.publicquizzes

import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.core.ui.components.photoCreditText
import org.plantaludum.mobileapp.features.profile.domain.PublicQuiz

data class PublicQuizzesState(
    /** The author of the quizzes, as the user profile named them. */
    val username: String,
    /** The quizzes loaded so far, the most recently created first. */
    val quizzes: List<PublicQuiz> = emptyList(),
    /** The first page is loading. */
    val isLoading: Boolean = true,
    /** The first page failed: nothing is listed. */
    val failure: LoadFailure? = null,
    val isLoadingNextPage: Boolean = false,
    /** A next page failed: the quizzes already listed stay, with "Retry" under them. */
    val hasNextPageFailed: Boolean = false,
) {
    /** The author unpublished their last public quiz since the profile counted it. */
    val hasNoQuiz: Boolean get() = !isLoading && failure == null && quizzes.isEmpty()

    val photoCredits: List<PhotoCredit> get() = publicQuizCredits(quizzes)
}

/** The credit of the photo of each of [quizzes] that shows one, under the name of the quiz. */
fun publicQuizCredits(quizzes: List<PublicQuiz>): List<PhotoCredit> = quizzes.mapNotNull { quiz ->
    quiz.photo?.let { PhotoCredit(quiz.name, photoCreditText(it.attributionText, it.licenseType)) }
}

sealed interface PublicQuizzesAction {
    data object OnBackClick : PublicQuizzesAction
    data class OnQuizClick(val quizId: String) : PublicQuizzesAction

    /** "Retry" of the first page. */
    data object OnRetryClick : PublicQuizzesAction

    /** The list shows one of its last quizzes. */
    data object OnNearEnd : PublicQuizzesAction
    data object OnRetryNextPageClick : PublicQuizzesAction
}
