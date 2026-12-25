package org.plantaludum.mobileapp.features.profile.presentation

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.plantaludum.mobileapp.core.analytics.AuthOrigin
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
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.mondayOfWeek
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository
import org.plantaludum.mobileapp.features.profile.domain.AccountProfile
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.guestFigures
import org.plantaludum.mobileapp.features.profile.domain.memberSince
import org.plantaludum.mobileapp.features.profile.domain.weekCounts
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    profileSource: ProfileSource,
    private val session: SessionRepository,
    private val games: QuizGameRepository,
    private val accountProfiles: AccountProfileRepository,
    private val myQuizzes: MyQuizzesRepository,
    private val gameHistory: GameHistoryRepository,
    private val gameSync: GameSync,
    private val calendar: Calendar,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private val authentication = AuthenticationAttempt()
    private val now = MutableStateFlow(calendar.now())

    /**
     * One request of the account content, with what asks for it. The channel is conflated:
     * requests that arrive before one is served, as the opening and the first resume of the
     * screen, are served by one request.
     */
    private class Refresher(val refresh: suspend () -> EmptyResult<DataError>) {
        val requests = Channel<Unit>(Channel.CONFLATED)
        val isRefreshing = MutableStateFlow(false)

        /** Whether the last answer was a failure, which the screen shows as kept content or as an error. */
        var hasFailed = false

        /** A request that is running is recent enough for the user: asking again would only double it. */
        fun requestUnlessRunning() {
            if (!isRefreshing.value) requests.trySend(Unit)
        }
    }

    // Three requests that share no result: each part of the profile is shown as soon as its own answer arrives.
    private val figures = Refresher { accountProfiles.refresh() }
    private val quizzes = Refresher { myQuizzes.refreshPreview() }
    private val lastGames = Refresher { gameHistory.refreshPreview() }
    private val refreshers = listOf(figures, quizzes, lastGames)

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        // A part whose last request succeeded shows content of the server, so it is not asked again.
        viewModelScope.launch {
            connection.restored.collect { refreshers.filter { it.hasFailed }.forEach { it.requestUnlessRunning() } }
        }
    }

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
            ProfileAction.OnCreateAccountClick -> authenticate { session.register(AuthOrigin.Profile) }
            ProfileAction.OnLogInClick -> authenticate { session.login(AuthOrigin.Profile) }
            ProfileAction.OnResume -> {
                now.value = calendar.now()
                refreshers.forEach { it.requestUnlessRunning() }
            }
            ProfileAction.OnRetryClick -> refreshers.forEach { it.requestUnlessRunning() }
            ProfileAction.OnRetryMyQuizzesClick -> quizzes.requestUnlessRunning()
            ProfileAction.OnRetryLastGamesClick -> lastGames.requestUnlessRunning()
            // Navigation, handled by the screen root.
            ProfileAction.OnBackClick, ProfileAction.OnSettingsClick, ProfileAction.OnEditProfileClick,
            ProfileAction.OnMyQuizzesClick, ProfileAction.OnGameHistoryClick, is ProfileAction.OnQuizClick,
            ProfileAction.OnCreateQuizClick, ProfileAction.OnExploreClick -> Unit
        }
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
     * The account content while it is collected: what is kept on the device, refreshed when the
     * collection starts, at each request and each time the games of the device were sent. A new
     * collection forgets the failures of the previous one, so nothing of another account is
     * carried over.
     */
    private fun accountState(profile: UserProfile): Flow<ProfileState> = flow {
        val failures = refreshers.associateWith { MutableStateFlow<DataError?>(null) }
        refreshers.forEach {
            it.hasFailed = false
            it.isRefreshing.value = true
            it.requests.trySend(Unit)
        }
        coroutineScope {
            // Not through requestUnlessRunning: a request that is running may have been answered
            // before the games were sent.
            launch { gameSync.gamesSent.collect { refreshers.forEach { it.requests.trySend(Unit) } } }
            refreshers.forEach { refresher ->
                launch {
                    for (request in refresher.requests) {
                        refresher.isRefreshing.value = true
                        val failure = (refresher.refresh() as? Result.Error)?.error
                        refresher.hasFailed = failure != null
                        failures.getValue(refresher).value = failure
                        refresher.isRefreshing.value = false
                    }
                }
            }
            val content = combine(accountProfiles.observe(), failures.getValue(figures), figures.isRefreshing, now) { kept, failed, refreshing, instant ->
                when {
                    kept != null -> AccountContent.Loaded(kept.toFigures(instant, calendar.timeZone), isStale = failed != null)
                    failed != null && !refreshing -> AccountContent.Error(failed.toErrorKind())
                    else -> AccountContent.Loading
                }
            }
            emitAll(
                combine(
                    content,
                    section(myQuizzes.observePreview(), quizzes, failures.getValue(quizzes)),
                    section(gameHistory.observePreview(), lastGames, failures.getValue(lastGames)),
                    accountProfiles.observe().map { it?.avatarUrl }.distinctUntilChanged(),
                ) { figuresContent, quizzesSection, gamesSection, avatarUrl ->
                    profile.toAccount(figuresContent).copy(myQuizzes = quizzesSection, lastGames = gamesSection, avatarUrl = avatarUrl)
                },
            )
        }
    }

    private fun <T : Any> section(kept: Flow<T?>, refresher: Refresher, failure: Flow<DataError?>): Flow<ProfileSection<T>> =
        combine(kept, failure, refresher.isRefreshing) { content, failed, refreshing ->
            when {
                content != null -> ProfileSection.Loaded(content, isStale = failed != null)
                failed != null && !refreshing -> ProfileSection.Failed
                else -> ProfileSection.Loading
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
