package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.toQuiz
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteRepository
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizDeletion
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository

/** Pause between two silent loads while species are PENDING; the API waits up to 4 s itself. */
internal const val PENDING_RETRY_DELAY_MS = 3_000L

/**
 * Detail screen of one quiz. The heart comes from the favorites store; images come from the API
 * only. While the API still fetches images for some species (PENDING), the detail is loaded again
 * silently, at most [MAX_PENDING_RETRIES] times, [PENDING_RETRY_DELAY_MS] apart. The retries stop
 * when no species is PENDING, when a load fails (the shown detail stays), or when the screen goes
 * away, because they live in [viewModelScope].
 */
class QuizDetailViewModel(
    private val quizId: String,
    private val repository: QuizDetailRepository,
    private val favoriteRepository: FavoriteRepository,
    private val profileSource: ProfileSource,
    private val quizDeletion: QuizDeleteRepository,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    /** What the API answered, before the favorite state and the account are applied. */
    private val _state = MutableStateFlow<QuizDetailState>(QuizDetailState.Loading)

    /**
     * The screen state with the heart taken from the favorites store at every emission. The store
     * is the only source of the favorite state: copying it when the detail loads would keep a stale
     * value whenever the store emits while the request is still in flight.
     */
    val state: StateFlow<QuizDetailState> = combine(_state, favoriteRepository.favoriteIds, profileSource.profile) { screen, ids, profile ->
        screen.withFavorite(quizId in ids).withOwner(profile?.subject)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QuizDetailState.Loading)

    private val _events = Channel<QuizDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        load()
        connection.restored.onEach { reloadAfterRestoredConnection() }.launchIn(viewModelScope)
    }

    fun onAction(action: QuizDetailAction) {
        when (action) {
            QuizDetailAction.OnRetry -> load()
            QuizDetailAction.OnToggleFavorite -> toggleFavorite()
            QuizDetailAction.OnPlayClick -> play()
            QuizDetailAction.OnQuizChanged -> load()
            QuizDetailAction.OnDeleteClick -> updateContent { copy(deletion = QuizDeletion(quizId, detail.name)) }
            QuizDetailAction.OnDeleteDismissed -> updateContent { if (deletion?.isDeleting == true) this else copy(deletion = null) }
            QuizDetailAction.OnDeleteConfirmed -> delete()
            // Navigation belongs to the screen root.
            QuizDetailAction.OnBack, QuizDetailAction.OnEditClick, is QuizDetailAction.OnAuthorClick,
            is QuizDetailAction.OnSpeciesClick -> Unit
        }
    }

    /** A quiz that is no longer available stays so, and a detail received from the server is up to date. */
    private fun reloadAfterRestoredConnection() {
        when (_state.value) {
            is QuizDetailState.Snapshot -> load(keepSnapshot = true)
            is QuizDetailState.Error -> load()
            else -> Unit
        }
    }

    /**
     * [keepSnapshot] loads behind the saved detail, which stays on screen until the API answers
     * for the quiz: a load that fails then leaves the screen as it was.
     */
    private fun load(keepSnapshot: Boolean = false) {
        loadJob?.cancel()
        if (!keepSnapshot) _state.value = QuizDetailState.Loading
        loadJob = viewModelScope.launch {
            when (val result = repository.load(quizId)) {
                is QuizDetailResult.Loaded -> {
                    _state.value = QuizDetailState.Content(result.detail, isFavorite = false)
                    retryWhilePending(result.detail)
                }
                is QuizDetailResult.OfflineSnapshot -> _state.value = QuizDetailState.Snapshot(result.quiz, isFavorite = false)
                QuizDetailResult.NotFound -> _state.value = QuizDetailState.NotFound
                is QuizDetailResult.Error -> if (!keepSnapshot) _state.value = QuizDetailState.Error(result.error)
            }
        }
    }

    private suspend fun retryWhilePending(first: QuizDetail) {
        var detail = first
        var retries = 0
        while (detail.hasPendingSpecies() && retries < MAX_PENDING_RETRIES) {
            delay(PENDING_RETRY_DELAY_MS)
            retries++
            val next = (repository.load(quizId) as? QuizDetailResult.Loaded)?.detail
            if (next == null) {
                // A failed retry keeps what is shown and stops: the user can still retry by hand.
                _state.update { (it as? QuizDetailState.Content)?.copy(pendingRetries = MAX_PENDING_RETRIES) ?: it }
                return
            }
            detail = next
            _state.update { current ->
                if (current is QuizDetailState.Content) current.copy(detail = next, pendingRetries = retries) else current
            }
        }
    }

    private fun delete() {
        val deletion = (_state.value as? QuizDetailState.Content)?.deletion ?: return
        if (deletion.isDeleting) return
        updateContent { copy(deletion = deletion.copy(isDeleting = true, error = null)) }
        viewModelScope.launch {
            when (val result = quizDeletion.delete(quizId)) {
                is Result.Success -> {
                    loadJob?.cancel()
                    updateContent { copy(deletion = null) }
                    _events.send(QuizDetailEvent.Deleted(deletion.quizName))
                }
                is Result.Error -> updateContent { copy(deletion = deletion.copy(isDeleting = false, error = result.error)) }
            }
        }
    }

    private fun updateContent(change: QuizDetailState.Content.() -> QuizDetailState.Content) =
        _state.update { (it as? QuizDetailState.Content)?.change() ?: it }

    private fun play() {
        val event = when (_state.value) {
            is QuizDetailState.Content -> QuizDetailEvent.OpenGameSettings
            is QuizDetailState.Snapshot -> QuizDetailEvent.ShowConnectionNeeded
            else -> return
        }
        viewModelScope.launch { _events.send(event) }
    }

    private fun toggleFavorite() {
        val quiz = when (val current = state.value) {
            is QuizDetailState.Content -> current.detail.toQuiz()
            is QuizDetailState.Snapshot -> current.quiz
            else -> return
        }
        viewModelScope.launch { favoriteRepository.toggle(quiz) }
    }

    private fun QuizDetail.hasPendingSpecies(): Boolean = species.any { it.availability == ObservationsAvailability.PENDING }

    private fun QuizDetailState.withFavorite(isFavorite: Boolean): QuizDetailState = when (this) {
        is QuizDetailState.Content -> copy(isFavorite = isFavorite)
        is QuizDetailState.Snapshot -> copy(isFavorite = isFavorite)
        else -> this
    }

    /** The offline snapshot never has an owner: neither an edit nor a deletion works without a connection. */
    private fun QuizDetailState.withOwner(subject: String?): QuizDetailState = when (this) {
        is QuizDetailState.Content -> copy(isOwn = subject != null && !detail.isOfficial && detail.authorId == subject)
        else -> this
    }
}
