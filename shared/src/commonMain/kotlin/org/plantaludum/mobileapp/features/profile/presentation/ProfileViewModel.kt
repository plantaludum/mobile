package org.plantaludum.mobileapp.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.AuthenticationAttempt
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.domain.AccountProfile
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.guestFigures
import org.plantaludum.mobileapp.features.profile.domain.memberSince
import org.plantaludum.mobileapp.features.profile.domain.mondayOfWeek
import org.plantaludum.mobileapp.features.profile.domain.weekCounts
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    profileSource: ProfileSource,
    private val session: SessionRepository,
    private val games: QuizGameRepository,
    private val accountProfiles: AccountProfileRepository,
    private val gameSync: GameSync,
    private val calendar: Calendar,
) : ViewModel() {

    private val authentication = AuthenticationAttempt()
    private val now = MutableStateFlow(calendar.now())

    // Conflated: requests that arrive before one is served, as the opening and the first resume
    // of the screen, are served by one request.
    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)
    private val isRefreshing = MutableStateFlow(false)

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val state: StateFlow<ProfileState> = profileSource.profile
        .flatMapLatest { profile ->
            // The games of the device are read for a guest only: the device holds part of the games of an account.
            if (profile != null) accountState(profile) else guestState()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            profileSource.profile.value?.toAccount(AccountContent.Loading) ?: ProfileState.Guest(),
        )

    fun onAction(action: ProfileAction) {
        when (action) {
            ProfileAction.OnCreateAccountClick -> authenticate { session.register() }
            ProfileAction.OnLogInClick -> authenticate { session.login() }
            ProfileAction.OnResume -> {
                now.value = calendar.now()
                requestRefresh()
            }
            ProfileAction.OnRetryClick -> requestRefresh()
            // Navigation, handled by the screen root.
            ProfileAction.OnBackClick, ProfileAction.OnSettingsClick, ProfileAction.OnEditProfileClick -> Unit
        }
    }

    /** A request that is running is recent enough for the user: asking again would only double it. */
    private fun requestRefresh() {
        if (!isRefreshing.value) refreshRequests.trySend(Unit)
    }

    private fun authenticate(attempt: suspend () -> kotlin.Result<Unit>) {
        viewModelScope.launch {
            if (authentication.run(attempt)) _events.send(ProfileEvent.SignedIn)
        }
    }

    private fun guestState(): Flow<ProfileState> {
        val figures: Flow<GuestFigures?> = combine(games.observeFinishedGames(), now) { finished, instant ->
            guestFigures(finished, instant, calendar.timeZone)
        }
        return combine(figures.onStart { emit(null) }, authentication.inProgress) { loaded, authenticating ->
            ProfileState.Guest(figures = loaded, isAuthenticating = authenticating)
        }
    }

    /**
     * The account content while it is collected: the row kept, refreshed when the collection
     * starts, at each request and each time the games of the device were sent. A new collection
     * forgets the failure of the previous one, so nothing of another account is carried over.
     */
    private fun accountState(profile: UserProfile): Flow<ProfileState> = flow {
        val failure = MutableStateFlow<AccountErrorKind?>(null)
        isRefreshing.value = true
        refreshRequests.trySend(Unit)
        coroutineScope {
            // Not through requestRefresh: a request that is running may have been answered
            // before the games were sent.
            launch { gameSync.gamesSent.collect { refreshRequests.trySend(Unit) } }
            launch {
                for (request in refreshRequests) {
                    isRefreshing.value = true
                    failure.value = when (val result = accountProfiles.refresh()) {
                        is Result.Success -> null
                        is Result.Error -> result.error.toErrorKind()
                    }
                    isRefreshing.value = false
                }
            }
            emitAll(
                combine(accountProfiles.observe(), failure, isRefreshing, now) { kept, failed, refreshing, instant ->
                    profile.toAccount(
                        when {
                            kept != null -> AccountContent.Loaded(kept.toFigures(instant, calendar.timeZone), isStale = failed != null)
                            failed != null && !refreshing -> AccountContent.Error(failed)
                            else -> AccountContent.Loading
                        },
                    )
                },
            )
        }
    }

    private fun DataError.toErrorKind() =
        if (this == DataError.Remote.NO_INTERNET) AccountErrorKind.NO_CONNECTION else AccountErrorKind.OTHER

    private fun AccountProfile.toFigures(now: Instant, zone: TimeZone): AccountFigures {
        val today = now.toLocalDateTime(zone).date
        return AccountFigures(
            memberSince = memberSince?.let { memberSince(it.toLocalDateTime(zone).date, today) },
            finishedGames = completedGameCount,
            week = weekCounts(today.mondayOfWeek()),
        )
    }

    private fun UserProfile.toAccount(content: AccountContent) = ProfileState.Account(
        username = preferredUsername ?: name.orEmpty(),
        initials = initials(),
        content = content,
    )
}
