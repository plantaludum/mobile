package org.plantaludum.mobileapp.features.`my-quizzes`.presentation

import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.core.ui.components.photoCreditText
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizDeletion

data class MyQuizzesState(
    val filter: MyQuizzesFilter = MyQuizzesFilter.ALL,
    /** Every quiz of the user, whatever the filter: the number on "All". Null until it is known. */
    val total: Int? = null,
    /** The quizzes of [filter] loaded so far, the most recently created first. */
    val quizzes: List<MyQuiz> = emptyList(),
    /** The first page of [filter] is loading. */
    val isLoading: Boolean = true,
    /** The first page failed: nothing is listed. */
    val failure: LoadFailure? = null,
    val isLoadingNextPage: Boolean = false,
    /** A next page failed: the quizzes already listed stay, with "Retry" under them. */
    val hasNextPageFailed: Boolean = false,
    /** The deletion asked by a row; null when its dialog is closed. */
    val deletion: QuizDeletion? = null,
) {
    private val isLoadedEmpty: Boolean get() = !isLoading && failure == null && quizzes.isEmpty()

    /** The user created no quiz at all. */
    val hasNoQuiz: Boolean get() = isLoadedEmpty && (filter == MyQuizzesFilter.ALL || total == 0)

    /** The user has quizzes, none of the visibility of [filter]. */
    val hasNoMatch: Boolean get() = isLoadedEmpty && !hasNoQuiz

    val photoCredits: List<PhotoCredit> get() = myQuizCredits(quizzes)
}

/** The credit of the photo of each of [quizzes] that shows one, under the name of the quiz. */
fun myQuizCredits(quizzes: List<MyQuiz>): List<PhotoCredit> = quizzes.mapNotNull { quiz ->
    quiz.photo?.let { PhotoCredit(quiz.name, photoCreditText(it.attributionText, it.licenseType)) }
}

sealed interface MyQuizzesAction {
    data object OnBackClick : MyQuizzesAction
    data class OnQuizClick(val quizId: String) : MyQuizzesAction
    data object OnCreateClick : MyQuizzesAction
    data class OnFilterSelect(val filter: MyQuizzesFilter) : MyQuizzesAction

    /** "Retry" of the first page. */
    data object OnRetryClick : MyQuizzesAction

    /** The list shows one of its last quizzes. */
    data object OnNearEnd : MyQuizzesAction
    data object OnRetryNextPageClick : MyQuizzesAction

    /** The swipe of a row toward the end, or its accessibility action: opens the edit form. */
    data class OnEditClick(val quizId: String) : MyQuizzesAction

    /** The swipe of a row toward the start, or its accessibility action: asks for a confirmation. */
    data class OnDeleteClick(val quiz: MyQuiz) : MyQuizzesAction
    data object OnDeleteConfirmed : MyQuizzesAction
    data object OnDeleteDismissed : MyQuizzesAction

    /** The screen is shown again after a quiz was created, edited or deleted from another screen. */
    data object OnQuizzesChanged : MyQuizzesAction

    /** The screen is shown again after the detail deleted a quiz. */
    data class OnQuizDeletedFromDetail(val quizName: String) : MyQuizzesAction
}

/** One-shot effects for the screen. */
sealed interface MyQuizzesEvent {
    data class ShowQuizDeleted(val quizName: String) : MyQuizzesEvent
}
