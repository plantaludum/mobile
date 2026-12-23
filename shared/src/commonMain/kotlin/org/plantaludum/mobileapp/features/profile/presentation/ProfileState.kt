package org.plantaludum.mobileapp.features.profile.presentation

import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.MemberSince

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
    ) : ProfileState
}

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

    /** "Retry" of the account content, after a failed request. */
    data object OnRetryClick : ProfileAction
}

sealed interface ProfileEvent {
    /** A sign-in or a sign-up started from the guest profile opened a session. */
    data object SignedIn : ProfileEvent
}
