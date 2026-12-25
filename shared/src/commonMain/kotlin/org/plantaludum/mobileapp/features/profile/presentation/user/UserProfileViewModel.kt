package org.plantaludum.mobileapp.features.profile.presentation.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.mondayOfWeek
import org.plantaludum.mobileapp.core.domain.today
import org.plantaludum.mobileapp.features.profile.domain.UserProfileError
import org.plantaludum.mobileapp.features.profile.domain.UserProfileFigures
import org.plantaludum.mobileapp.features.profile.domain.UserProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.countsOfWeek
import org.plantaludum.mobileapp.features.profile.domain.memberSince
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection

/**
 * The profile of [userId], asked to the server each time the screen opens. [username] is the name
 * that was tapped: it is shown until the server gives the current one.
 */
class UserProfileViewModel(
    private val userId: String,
    username: String,
    private val profiles: UserProfileRepository,
    private val calendar: Calendar,
) : ViewModel() {

    private val _state = MutableStateFlow(UserProfileState(username = username))
    val state: StateFlow<UserProfileState> = _state.asStateFlow()

    // Two requests that share no result: each part is shown as soon as its own answer arrives.
    private var figuresRequest: Job? = null
    private var quizzesRequest: Job? = null

    init {
        loadFigures()
        loadQuizzes()
    }

    fun onAction(action: UserProfileAction) {
        when (action) {
            UserProfileAction.OnRetryClick -> {
                loadFigures()
                loadQuizzes()
            }
            UserProfileAction.OnRetryQuizzesClick -> loadQuizzes()
            // Navigation, handled by the screen root.
            UserProfileAction.OnBackClick, UserProfileAction.OnPublicQuizzesClick, is UserProfileAction.OnQuizClick -> Unit
        }
    }

    private fun loadFigures() {
        if (figuresRequest?.isActive == true) return
        _state.update { it.copy(figures = UserFigures.Loading) }
        figuresRequest = viewModelScope.launch {
            val answer = profiles.figures(userId)
            _state.update { state ->
                when (answer) {
                    is Result.Success -> state.copy(
                        username = answer.data.profile.username,
                        avatarUrl = answer.data.profile.avatarUrl,
                        figures = UserFigures.Loaded(answer.data.toFigures()),
                    )
                    is Result.Error -> state.copy(
                        figures = when (answer.error) {
                            UserProfileError.NOT_FOUND -> UserFigures.NotFound
                            UserProfileError.NO_INTERNET -> UserFigures.Error(AccountErrorKind.NO_CONNECTION)
                            UserProfileError.OTHER -> UserFigures.Error(AccountErrorKind.OTHER)
                        },
                    )
                }
            }
        }
    }

    private fun loadQuizzes() {
        if (quizzesRequest?.isActive == true) return
        _state.update { it.copy(quizzes = ProfileSection.Loading) }
        quizzesRequest = viewModelScope.launch {
            val answer = profiles.firstQuizzes(userId)
            _state.update {
                it.copy(
                    quizzes = when (answer) {
                        is Result.Success -> ProfileSection.Loaded(answer.data)
                        is Result.Error -> ProfileSection.Failed
                    },
                )
            }
        }
    }

    private fun UserProfileFigures.toFigures(): AccountFigures {
        val zone = calendar.timeZone
        val today = calendar.today()
        return AccountFigures(
            memberSince = profile.memberSince?.let { memberSince(it.toLocalDateTime(zone).date, today) },
            finishedGames = play.completedGameCount,
            // The server built the week for the zone that was sent. Days of another week, as around
            // midnight on Sunday, are not shown under the names of the days of this one.
            week = play.week.countsOfWeek(today.mondayOfWeek()),
        )
    }
}
