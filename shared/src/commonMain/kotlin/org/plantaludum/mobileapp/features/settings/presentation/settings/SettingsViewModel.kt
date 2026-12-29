package org.plantaludum.mobileapp.features.settings.presentation.settings

import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import org.plantaludum.mobileapp.core.analytics.Consent
import org.plantaludum.mobileapp.core.analytics.ConsentController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.AuthenticationAttempt
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.service.SignOutConfirmation
import org.plantaludum.mobileapp.core.data.AccountAvatarSource
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.preferences.AppAppearance
import org.plantaludum.mobileapp.core.preferences.UserPreferences

class SettingsViewModel(
    private val profileSource: ProfileSource,
    private val session: SessionRepository,
    appVersion: AppVersion,
    private val consent: ConsentController,
    avatars: AccountAvatarSource,
    private val appearance: AppAppearance,
    private val preferences: UserPreferences,
) : ViewModel() {

    private val version = appVersion.name()
    private val authentication = AuthenticationAttempt()
    private val signOut = SignOutConfirmation(session)
    private val guestChoiceOpen = MutableStateFlow(false)
    private val appearanceChoiceOpen = MutableStateFlow(false)
    private val plantNamesChoiceOpen = MutableStateFlow(false)

    /**
     * The account that is signing out. It stays on screen until the app leaves the main area,
     * otherwise the settings of a guest would show for an instant once the session is closed.
     */
    private val leaving = MutableStateFlow<SettingsAccount?>(null)

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state: StateFlow<SettingsState> = combine(
        profileSource.profile,
        leaving,
        guestChoiceOpen,
        authentication.inProgress,
        signOut.state,
    ) { profile, leaving, guestChoiceOpen, authenticating, signOut ->
        SettingsState(
            account = leaving ?: profile?.toAccount(),
            version = version,
            // Never over the browser of an attempt, whatever the order of the taps.
            isGuestChoiceOpen = guestChoiceOpen && !authenticating,
            isAuthenticating = authenticating,
            isSignOutDialogOpen = signOut.isDialogOpen,
            isSigningOut = signOut.isSigningOut,
        )
    }.combine(consent.consent) { state, consent ->
        // The stored answer, so that a change that could not be saved shows as not made.
        state.copy(usageStatistics = consent == Consent.Accepted)
    }.combine(avatars.observe()) { state, avatarUrl ->
        // The account that is signing out keeps its avatar: the address is gone with its session.
        state.copy(account = state.account?.let { it.copy(avatarUrl = avatarUrl ?: it.avatarUrl) })
    }.combine(appearance.appearance) { state, appearance ->
        state.copy(appearance = appearance)
    }.combine(appearanceChoiceOpen) { state, open ->
        state.copy(isAppearanceChoiceOpen = open)
    }.combine(preferences.plantNameDisplay) { state, display ->
        // The stored choice, so that a change that could not be saved shows as not made.
        state.copy(plantNameDisplay = display)
    }.combine(plantNamesChoiceOpen) { state, open ->
        state.copy(isPlantNamesChoiceOpen = open)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        SettingsState(
            account = profileSource.profile.value?.toAccount(),
            version = version,
            usageStatistics = consent.consent.value == Consent.Accepted,
            appearance = appearance.appearance.value,
        ),
    )

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.OnGuestCardClick -> guestChoiceOpen.value = true
            SettingsAction.OnGuestChoiceDismiss -> guestChoiceOpen.value = false
            SettingsAction.OnCreateAccountClick -> authenticate { session.register(AuthOrigin.Settings) }
            SettingsAction.OnLogInClick -> authenticate { session.login(AuthOrigin.Settings) }
            SettingsAction.OnSignOutClick -> if (profileSource.profile.value != null) signOut.ask()
            SettingsAction.OnSignOutDismiss -> signOut.dismiss()
            SettingsAction.OnSignOutConfirm -> confirmSignOut()
            SettingsAction.OnAppearanceClick -> appearanceChoiceOpen.value = true
            SettingsAction.OnAppearanceDismiss -> appearanceChoiceOpen.value = false
            is SettingsAction.OnAppearanceSelect -> viewModelScope.launch {
                appearance.set(action.appearance)
                appearanceChoiceOpen.value = false
            }
            SettingsAction.OnPlantNamesClick -> plantNamesChoiceOpen.value = true
            SettingsAction.OnPlantNamesDismiss -> plantNamesChoiceOpen.value = false
            is SettingsAction.OnPlantNamesChange -> viewModelScope.launch {
                preferences.setPlantNameDisplay(action.display)
                plantNamesChoiceOpen.value = false
            }
            is SettingsAction.OnUsageStatisticsChange -> viewModelScope.launch {
                if (action.enabled) consent.accept() else consent.refuse()
            }
            // Navigation, handled by the screen root.
            SettingsAction.OnCloseClick, SettingsAction.OnAccountClick, SettingsAction.OnFeedbackClick,
            SettingsAction.OnCreditsClick -> Unit
        }
    }

    private fun authenticate(attempt: suspend () -> Result<Unit>) {
        guestChoiceOpen.value = false
        viewModelScope.launch {
            val signedIn = authentication.run(attempt)
            // A card tapped while the page was opening must not show the choice once it closes.
            guestChoiceOpen.value = false
            if (signedIn) _events.send(SettingsEvent.SignedIn)
        }
    }

    private fun confirmSignOut() {
        if (!signOut.confirm()) return
        leaving.value = profileSource.profile.value?.toAccount()?.copy(avatarUrl = state.value.account?.avatarUrl)
        viewModelScope.launch {
            if (!signOut.signOut()) leaving.value = null
        }
    }

    private fun UserProfile.toAccount() = SettingsAccount(
        username = preferredUsername ?: name.orEmpty(),
        initials = initials(),
    )
}
