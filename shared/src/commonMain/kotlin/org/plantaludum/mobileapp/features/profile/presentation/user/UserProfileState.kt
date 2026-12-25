package org.plantaludum.mobileapp.features.profile.presentation.user

import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPage
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.profile.presentation.contentOrNull
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.publicQuizCredits

/** The profile of another account, as anyone may read it. */
data class UserProfileState(
    /** The name that was tapped, then the one the server gives: the author may have been renamed since. */
    val username: String,
    val figures: UserFigures = UserFigures.Loading,
    /** The latest public quizzes of the account with their number. It never waits for [figures]. */
    val quizzes: ProfileSection<PublicQuizPage> = ProfileSection.Loading,
    /** The avatar of the account; null until the profile is received, and when the server gives none. */
    val avatarUrl: String? = null,
) {
    /** The account no longer exists: the screen then shows nothing else, even a section that was received. */
    val isNotFound: Boolean get() = figures == UserFigures.NotFound

    /** What the avatar shows without an image. */
    val initial: String get() = username.trim().take(1).uppercase()

    /**
     * The title of the section opens the Public quizzes screen. Not while the figures load: the
     * account may turn out not to exist, and its quizzes must then not be reachable.
     */
    val canOpenPublicQuizzes: Boolean
        get() = figures != UserFigures.Loading && !isNotFound && quizzes.contentOrNull()?.quizzes?.isNotEmpty() == true

    /** The credit of every photo of the carousel, each too small to carry it. */
    val photoCredits: List<PhotoCredit>
        get() = if (isNotFound) emptyList() else publicQuizCredits(quizzes.contentOrNull()?.quizzes.orEmpty())
}

/** The member-since line, the week and the finished games: the two requests that give them are one content. */
sealed interface UserFigures {
    data object Loading : UserFigures

    data class Loaded(val figures: AccountFigures) : UserFigures

    data class Error(val kind: AccountErrorKind) : UserFigures

    /** The server says that the account does not exist. */
    data object NotFound : UserFigures
}

sealed interface UserProfileAction {
    /** The back arrow, and "Back" of an account that no longer exists. */
    data object OnBackClick : UserProfileAction

    /** "Retry" of the figures, after a failed request. It asks for the quizzes again too. */
    data object OnRetryClick : UserProfileAction

    /** "Retry" of the "Public quizzes" section alone. */
    data object OnRetryQuizzesClick : UserProfileAction

    /** The title of the "Public quizzes" section: opens the Public quizzes screen. */
    data object OnPublicQuizzesClick : UserProfileAction

    /** A quiz of the carousel: opens the detail of the quiz. */
    data class OnQuizClick(val quizId: String) : UserProfileAction
}
