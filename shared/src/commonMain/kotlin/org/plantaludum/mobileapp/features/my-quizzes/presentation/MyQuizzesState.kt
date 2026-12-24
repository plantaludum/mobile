package org.plantaludum.mobileapp.features.`my-quizzes`.presentation

import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.core.ui.components.photoCreditText
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter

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

    /** The screen is shown again after the creation form published a quiz. */
    data object OnQuizCreated : MyQuizzesAction
}
