package org.plantaludum.mobileapp.features.settings.presentation.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.model.AccountActionOutcome
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.service.SignOutConfirmation
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
import org.plantaludum.mobileapp.core.auth.model.AccountAction as ServerAction

class AccountViewModel(
    profileSource: ProfileSource,
    private val session: SessionRepository,
    private val accountProfiles: AccountProfileRepository,
) : ViewModel() {

    private val signOut = SignOutConfirmation(session)
    private val actionInProgress = MutableStateFlow(false)
    private val deletionUnavailable = MutableStateFlow(false)

    // The last date known stays, as the account does, once the sign-out has erased the row kept.
    private val memberSince: Flow<Long?> = accountProfiles.observe()
        .mapNotNull { it?.memberSince?.toEpochMilliseconds() }
        .onStart<Long?> { emit(null) }

    init {
        // The entry shows what is kept, or nothing: a failure of this request is not shown.
        viewModelScope.launch { accountProfiles.refresh() }
    }

    val state: StateFlow<AccountState> = combine(
        // The last account stays on screen once the session is closed, by a sign-out or a
        // deletion, until the app leaves the main area.
        profileSource.profile.filterNotNull(),
        actionInProgress,
        deletionUnavailable,
        signOut.state,
        memberSince,
    ) { profile, inProgress, unavailable, signOut, memberSince ->
        profile.toState().copy(
            memberSince = memberSince,
            isActionInProgress = inProgress,
            isDeletionUnavailable = unavailable,
            isSignOutDialogOpen = signOut.isDialogOpen,
            isSigningOut = signOut.isSigningOut,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        profileSource.profile.value?.toState() ?: AccountState(),
    )

    fun onAction(action: AccountAction) {
        when (action) {
            AccountAction.OnEditInformationClick -> open(ServerAction.UpdateProfile)
            AccountAction.OnChangePasswordClick -> open(ServerAction.UpdatePassword)
            AccountAction.OnDeleteAccountClick -> open(ServerAction.DeleteAccount)
            AccountAction.OnDeletionMessageShown -> deletionUnavailable.value = false
            AccountAction.OnSignOutClick -> signOut.ask()
            AccountAction.OnSignOutDismiss -> signOut.dismiss()
            AccountAction.OnSignOutConfirm -> if (signOut.confirm()) viewModelScope.launch { signOut.signOut() }
            // Navigation, handled by the screen root.
            AccountAction.OnBackClick -> Unit
        }
    }

    private fun open(action: ServerAction) {
        if (!actionInProgress.compareAndSet(expect = false, update = true)) return
        deletionUnavailable.value = false
        viewModelScope.launch {
            try {
                // The session publishes the new account itself, and ends itself after a deletion.
                if (session.accountAction(action) == AccountActionOutcome.DeletionUnavailable) {
                    deletionUnavailable.value = true
                }
            } finally {
                actionInProgress.value = false
            }
        }
    }

    private fun UserProfile.toState() = AccountState(
        username = preferredUsername ?: name.orEmpty(),
        email = email,
        isEmailVerified = emailVerified,
    )
}
