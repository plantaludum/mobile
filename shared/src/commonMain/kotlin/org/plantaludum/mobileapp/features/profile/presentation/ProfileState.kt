package org.plantaludum.mobileapp.features.profile.presentation

import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.myQuizCredits
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameCredits

/** The profile screen has two contents: the one of a guest and the one of a signed-in user. */
sealed interface ProfileState {

    data class Guest(
        /** Null until the games of the device are read, so that no figure shows a false zero first. */
        val figures: GuestFigures? = null,
        /** A sign-in or a sign-up started from this screen is in progress. */
        val isAuthenticating: Boolean = false,
    ) : ProfileState

    data class Account(
        val username: String,
        /** Fallback of the avatar, as on the avatar button. */
        val initials: String,
        val content: AccountContent = AccountContent.Loading,
        val myQuizzes: ProfileSection<MyQuizzesPreview> = ProfileSection.Loading,
        /** The last finished games of the account, the latest first. */
        val lastGames: ProfileSection<List<PastGame>> = ProfileSection.Loading,
        /** The avatar of the account; null until an address is kept for it. */
        val avatarUrl: String? = null,
    ) : ProfileState {
        /** The credit of every photo of the two sections, each too small to carry it. */
        val photoCredits: List<PhotoCredit>
            get() = myQuizCredits(myQuizzes.contentOrNull()?.quizzes.orEmpty()) + pastGameCredits(lastGames.contentOrNull().orEmpty())
    }
}

/**
 * A section of the profile of an account that has its own request, and so its own states: it
 * never waits for the figures or for the other section.
 */
sealed interface ProfileSection<out T> {
    /** Nothing is kept on the device and the first request is running. */
    data object Loading : ProfileSection<Nothing>

    /** [isStale] says that the last request failed, so [content] may not be up to date. */
    data class Loaded<T>(val content: T, val isStale: Boolean = false) : ProfileSection<T>

    /** The request failed and nothing is kept on the device. */
    data object Failed : ProfileSection<Nothing>
}

fun <T> ProfileSection<T>.contentOrNull(): T? = (this as? ProfileSection.Loaded)?.content

/** What the server knows of the account. The username and the initials come from the session and need none of it. */
sealed interface AccountContent {
    /** Nothing is kept on the device and the first request is running. */
    data object Loading : AccountContent

    /** [isStale] says that the last request failed, so [figures] may not be up to date. */
    data class Loaded(val figures: AccountFigures, val isStale: Boolean = false) : AccountContent

    /** The request failed and nothing is kept on the device. */
    data class Error(val kind: AccountErrorKind) : AccountContent
}

enum class AccountErrorKind { NO_CONNECTION, OTHER }

data class AccountFigures(
    /** Null when no date is known: the line is then not shown. */
    val memberSince: MemberSince?,
    val finishedGames: Int,
    /**
     * The finished games of each day of the current week, from Monday to Sunday. Null when the
     * days kept are those of another week: the card is then not shown.
     */
    val week: List<Int>?,
)

sealed interface ProfileAction {
    data object OnBackClick : ProfileAction
    data object OnCreateAccountClick : ProfileAction
    data object OnLogInClick : ProfileAction
    data object OnSettingsClick : ProfileAction

    /** "Edit my profile" of a signed-in user: opens the Account screen. */
    data object OnEditProfileClick : ProfileAction

    /** The screen is shown again, so the current week and the figures of the account may have changed. */
    data object OnResume : ProfileAction

    /** "Retry" of the figures, after a failed request. It asks for the two sections again too. */
    data object OnRetryClick : ProfileAction

    /** "Retry" of the "My quizzes" section alone. */
    data object OnRetryMyQuizzesClick : ProfileAction

    /** "Retry" of the "Game history" section alone. */
    data object OnRetryLastGamesClick : ProfileAction

    /** The title of the "My quizzes" section: opens the My quizzes screen. */
    data object OnMyQuizzesClick : ProfileAction

    /** The title of the "Game history" section: opens the Game history screen. */
    data object OnGameHistoryClick : ProfileAction

    /** A quiz of the carousel or a past game: opens the detail of the quiz. */
    data class OnQuizClick(val quizId: String) : ProfileAction
    data object OnCreateQuizClick : ProfileAction
    data object OnExploreClick : ProfileAction
}

sealed interface ProfileEvent {
    /** A sign-in or a sign-up started from the guest profile opened a session. */
    data object SignedIn : ProfileEvent
}
