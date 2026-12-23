package org.plantaludum.mobileapp.features.settings.presentation.account

data class AccountState(
    val username: String = "",
    /** Null when the session does not hold the email address: the entry is then not shown. */
    val email: String? = null,
    /** Null when the session does not say whether the address is verified. */
    val isEmailVerified: Boolean? = null,
    /** Epoch milliseconds. Null while no member-since date is known: the entry is then not shown. */
    val memberSince: Long? = null,
    /** A page of the authentication server is open for an account action. */
    val isActionInProgress: Boolean = false,
    /** The server refused the deletion: the screen says so once. */
    val isDeletionUnavailable: Boolean = false,
    val isSignOutDialogOpen: Boolean = false,
    val isSigningOut: Boolean = false,
)

sealed interface AccountAction {
    data object OnBackClick : AccountAction
    data object OnEditInformationClick : AccountAction
    data object OnChangePasswordClick : AccountAction
    data object OnDeleteAccountClick : AccountAction

    /** The "could not be deleted" message was shown. */
    data object OnDeletionMessageShown : AccountAction
    data object OnSignOutClick : AccountAction
    data object OnSignOutDismiss : AccountAction
    data object OnSignOutConfirm : AccountAction
}
