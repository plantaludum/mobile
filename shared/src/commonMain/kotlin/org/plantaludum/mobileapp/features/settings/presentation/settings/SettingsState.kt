package org.plantaludum.mobileapp.features.settings.presentation.settings

data class SettingsState(
    /** Null for a guest. */
    val account: SettingsAccount? = null,
    /** The version name of the installed build. */
    val version: String = "",
    /** The choice between "Create an account" and "Log in" is shown. */
    val isGuestChoiceOpen: Boolean = false,
    /** A sign-in or a sign-up started from this screen is in progress. */
    val isAuthenticating: Boolean = false,
    val isSignOutDialogOpen: Boolean = false,
    val isSigningOut: Boolean = false,
    /** The stored answer to the consent to usage statistics: on only when it was accepted. */
    val usageStatistics: Boolean = false,
)

data class SettingsAccount(
    val username: String,
    /** Fallback of the avatar, as on the avatar button. */
    val initials: String,
    /** The avatar of the account; null until an address is kept for it. */
    val avatarUrl: String? = null,
)

sealed interface SettingsAction {
    data object OnCloseClick : SettingsAction

    /** The account card of a signed-in user: opens the Account screen. */
    data object OnAccountClick : SettingsAction

    /** The account card of a guest: opens the choice. */
    data object OnGuestCardClick : SettingsAction

    /** "Send feedback": opens the feedback form. */
    data object OnFeedbackClick : SettingsAction

    /** "Credits": opens the Credits screen. */
    data object OnCreditsClick : SettingsAction
    data object OnGuestChoiceDismiss : SettingsAction
    data object OnCreateAccountClick : SettingsAction
    data object OnLogInClick : SettingsAction
    data object OnSignOutClick : SettingsAction
    data object OnSignOutDismiss : SettingsAction
    data object OnSignOutConfirm : SettingsAction
    data class OnUsageStatisticsChange(val enabled: Boolean) : SettingsAction
}

sealed interface SettingsEvent {
    /** A sign-in or a sign-up started from the settings of a guest opened a session. */
    data object SignedIn : SettingsEvent
}
