package org.plantaludum.mobileapp.core.auth.model

/**
 * An action on the account that the authentication server runs on its own pages. [parameter] is
 * the value of `kc_action` in the authorization request, in the case the server expects.
 */
enum class AccountAction(val parameter: String) {
    UpdateProfile("UPDATE_PROFILE"),
    UpdatePassword("UPDATE_PASSWORD"),
    DeleteAccount("delete_account"),
}

/** What the server said about the action when it returned to the app. */
enum class AccountActionStatus {
    Success,
    Cancelled,

    /** The server could not run the action, as when it is disabled in the realm. */
    Error,

    /** The server gave no status, or one this version does not know. */
    Unknown;

    companion object {
        fun fromParameter(value: String?): AccountActionStatus = when (value) {
            "success" -> Success
            "cancelled" -> Cancelled
            "error" -> Error
            else -> Unknown
        }
    }
}

/** The tokens the server issued at the end of an account action. They are not stored yet. */
data class AccountActionResult(val tokens: TokenSet, val status: AccountActionStatus)

/** What an account action changed for the screen that started it. */
enum class AccountActionOutcome {
    /** The user is still signed in. The account shown is the current one. */
    SignedIn,

    /** The server refused to delete the account. The user is still signed in. */
    DeletionUnavailable,

    /** The account no longer exists. The session is closed and the device is erased. */
    AccountDeleted,
}
