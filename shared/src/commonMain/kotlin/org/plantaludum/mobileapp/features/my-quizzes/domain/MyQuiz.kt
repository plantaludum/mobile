package org.plantaludum.mobileapp.features.`my-quizzes`.domain

import kotlinx.coroutines.flow.Flow
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import kotlin.time.Instant

/** Quizzes of one page of the My quizzes screen. */
const val MY_QUIZZES_PAGE_SIZE = 20

/** Quizzes of the "My quizzes" section of the profile. */
const val MY_QUIZZES_PREVIEW_LIMIT = 10

/** Who can see a quiz, as its author reads it. */
enum class QuizVisibility { PUBLIC, PRIVATE, UNLISTED, FRIENDS }

/** A filter of the My quizzes screen. There is none for [QuizVisibility.FRIENDS]: such a quiz is listed under [ALL] only. */
enum class MyQuizzesFilter(val visibility: QuizVisibility?) {
    ALL(null),
    PUBLIC(QuizVisibility.PUBLIC),
    PRIVATE(QuizVisibility.PRIVATE),
    UNLISTED(QuizVisibility.UNLISTED),
}

/** A photo of a plant of a quiz, with the credit that must stay reachable from the screen that shows it. */
data class MyQuizPhoto(val url: String, val attributionText: String?, val licenseType: String?)

/** A quiz created by the signed-in user, as the profile and the My quizzes screen list it. */
data class MyQuiz(
    val id: String,
    val name: String,
    val plantCount: Int,
    /** Null when no photo is known for the plants of the quiz. */
    val photo: MyQuizPhoto?,
    val visibility: QuizVisibility,
    /** When the quiz was last edited; null when the date of the server cannot be read. */
    val updatedAt: Instant?,
)

data class MyQuizPage(
    val quizzes: List<MyQuiz>,
    /** Zero-based index of this page. */
    val page: Int,
    val totalPages: Int,
    /** Quizzes that match the filter, across all pages. */
    val total: Int,
)

/** The "My quizzes" section of the profile: [total] counts every quiz of the user, [quizzes] are the most recent ones. */
data class MyQuizzesPreview(val total: Int, val quizzes: List<MyQuiz>)

/** The quizzes that the signed-in user created, of every visibility, the most recently created first. */
interface MyQuizzesRepository {
    /**
     * A page of [MY_QUIZZES_PAGE_SIZE] quizzes. Network only. [DataError.Remote.NO_INTERNET] is a
     * missing connection. A guest gets an empty page and no request is sent: without an author,
     * the server would list the quizzes of everyone.
     */
    suspend fun page(filter: MyQuizzesFilter, page: Int): Result<MyQuizPage, DataError.Remote>

    /**
     * The section kept for the account signed in now; null when nothing is kept or for a guest.
     * It follows a change of account and never gives the quizzes of another one.
     */
    fun observePreview(): Flow<MyQuizzesPreview?>

    /** Asks the server for the section and keeps it. A failure leaves what is kept. */
    suspend fun refreshPreview(): EmptyResult<DataError>
}
