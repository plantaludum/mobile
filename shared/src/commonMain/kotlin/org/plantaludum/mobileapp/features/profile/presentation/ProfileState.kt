package org.plantaludum.mobileapp.features.profile.presentation

import org.plantaludum.mobileapp.features.profile.domain.GuestFigures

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
    ) : ProfileState
}

sealed interface ProfileAction {
    data object OnBackClick : ProfileAction
    data object OnCreateAccountClick : ProfileAction
    data object OnLogInClick : ProfileAction
    data object OnSettingsClick : ProfileAction

    /** "Edit my profile" of a signed-in user: opens the Account screen. */
    data object OnEditProfileClick : ProfileAction

    /** The screen is shown again, so the current week may have changed. */
    data object OnResume : ProfileAction
}

sealed interface ProfileEvent {
    /** A sign-in or a sign-up started from the guest profile opened a session. */
    data object SignedIn : ProfileEvent
}
