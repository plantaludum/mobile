package org.plantaludum.mobileapp.features.profile.domain

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Error
import org.plantaludum.mobileapp.core.domain.Result
import kotlin.time.Instant

/** Quizzes of one page of the Public quizzes screen. */
const val PUBLIC_QUIZZES_PAGE_SIZE = 20

/** Quizzes of the "Public quizzes" section of a user profile. */
const val PUBLIC_QUIZZES_PREVIEW_LIMIT = 10

/** What anyone may read of an account. */
data class PublicUserProfile(
    val username: String,
    /** Null when the server gives no date, or one that cannot be read. */
    val memberSince: Instant?,
    /** Absolute address of the avatar image; null when the server gave none. */
    val avatarUrl: String? = null,
)

/** How much an account played, as anyone may read it. */
data class UserPlayFigures(
    val completedGameCount: Int,
    /** The days of the current week in the time zone of the device, from Monday to Sunday. */
    val week: List<AccountWeekDay>,
)

/** The upper part of a user profile. It is shown only when both of its parts were received. */
data class UserProfileFigures(val profile: PublicUserProfile, val play: UserPlayFigures)

/** A photo of a plant of a quiz, with the credit that must stay reachable from the screen that shows it. */
data class PublicQuizPhoto(val url: String, val attributionText: String?, val licenseType: String?)

/**
 * A public quiz of an account, as a user profile lists it. It has neither the visibility nor the
 * edit day that the author reads on their own quizzes: every quiz listed is public, and the edit
 * day is of no use to a visitor.
 */
data class PublicQuiz(
    val id: String,
    val name: String,
    val plantCount: Int,
    /** Null when no photo is known for the plants of the quiz. */
    val photo: PublicQuizPhoto?,
)

data class PublicQuizPage(
    val quizzes: List<PublicQuiz>,
    /** Zero-based index of this page. */
    val page: Int,
    val totalPages: Int,
    /** Public quizzes of the account, across all pages. */
    val total: Int,
)

enum class UserProfileError : Error {
    /** The server says that no profile exists for the account: it was deleted, or never existed. */
    NOT_FOUND,

    /** The request got no answer. */
    NO_INTERNET,
    OTHER,
}

/**
 * What a user profile shows of another account. Every read asks the server and nothing is kept
 * on the device. No read depends on the session: a guest gets the same content.
 */
interface UserProfileRepository {
    /**
     * The public profile and the play figures of [userId], asked together. One failure fails
     * the read, and [UserProfileError.NOT_FOUND] wins over any other failure.
     */
    suspend fun figures(userId: String): Result<UserProfileFigures, UserProfileError>

    /**
     * The [PUBLIC_QUIZZES_PREVIEW_LIMIT] public quizzes of [userId] created most recently, with
     * the number of all of them. [DataError.Remote.NO_INTERNET] is a missing connection.
     */
    suspend fun firstQuizzes(userId: String): Result<PublicQuizPage, DataError.Remote>

    /** A page of [PUBLIC_QUIZZES_PAGE_SIZE] public quizzes of [userId], the most recently created first. */
    suspend fun quizzesPage(userId: String, page: Int): Result<PublicQuizPage, DataError.Remote>
}
