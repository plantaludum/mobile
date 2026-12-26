package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.NoOpAnalytics
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MAX_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice

/**
 * The form of a quiz: it creates one, or edits [editedQuizId] when it is given. The form lives only
 * here: leaving the screen drops it, because there is no draft.
 */
class CreateQuizViewModel(
    private val repository: QuizCreateRepository,
    private val analytics: Analytics = NoOpAnalytics,
    private val editedQuizId: String? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        if (editedQuizId == null) CreateQuizState() else CreateQuizState(mode = QuizFormMode.Edit, load = QuizFormLoad.Loading),
    )
    val state: StateFlow<CreateQuizState> = _state.asStateFlow()

    private val _events = Channel<CreateQuizEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (editedQuizId != null) load(editedQuizId)
    }

    fun onAction(action: CreateQuizAction) {
        when (action) {
            is CreateQuizAction.OnNameChange -> edit { copy(name = action.name) }
            is CreateQuizAction.OnVisibilityChange -> edit { copy(visibility = action.visibility) }
            is CreateQuizAction.OnSpeciesAdded -> edit { copy(species = mergeSpecies(species, action.species)) }
            is CreateQuizAction.OnRemoveSpeciesClick -> _state.update { form ->
                form.copy(pendingRemoval = form.species.firstOrNull { it.taxonId == action.taxonId })
            }
            is CreateQuizAction.OnSpeciesRemoved -> edit {
                copy(species = species.filterNot { it.taxonId == action.taxonId }, pendingRemoval = null)
            }
            CreateQuizAction.OnRemovalDismissed -> _state.update { it.copy(pendingRemoval = null) }
            CreateQuizAction.OnAddSpeciesClick -> openSpeciesSelect()
            CreateQuizAction.OnSubmit -> submit()
            CreateQuizAction.OnBack -> leave()
            CreateQuizAction.OnDiscardConfirmed -> {
                _state.update { it.copy(pendingDiscard = false) }
                send(CreateQuizEvent.Close)
            }
            CreateQuizAction.OnDiscardDismissed -> _state.update { it.copy(pendingDiscard = false) }
            CreateQuizAction.OnRetryLoad -> if (editedQuizId != null && _state.value.load is QuizFormLoad.Failed) load(editedQuizId)
        }
    }

    private fun load(quizId: String) {
        _state.update { it.copy(load = QuizFormLoad.Loading) }
        viewModelScope.launch {
            when (val result = repository.load(quizId)) {
                is Result.Success -> _state.update { form ->
                    form.copy(
                        load = QuizFormLoad.Ready,
                        original = result.data,
                        name = result.data.name,
                        visibility = result.data.visibility ?: QuizVisibilityChoice.Private,
                        // After a process death on the species screen, its selection comes back while
                        // the form loads again.
                        species = mergeSpecies(result.data.species, form.species),
                    )
                }
                is Result.Error -> _state.update {
                    it.copy(
                        load = if (result.error == QuizCreateError.NotFound) QuizFormLoad.NotFound else QuizFormLoad.Failed(result.error),
                    )
                }
            }
        }
    }

    private fun leave() {
        val form = _state.value
        when {
            // Leaving during a save would hide its outcome.
            form.mode == QuizFormMode.Edit && form.isSubmitting -> Unit
            form.isDirty -> _state.update { it.copy(pendingDiscard = true) }
            else -> send(CreateQuizEvent.Close)
        }
    }

    private fun send(event: CreateQuizEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    private fun openSpeciesSelect() {
        val form = _state.value
        // The button is disabled at the cap; this guard keeps a stale tap from opening the screen.
        if (form.isAtCapacity) return
        send(CreateQuizEvent.OpenSpeciesSelect(form.taxonIds, form.remainingSlots))
    }

    /**
     * Appends [added] after [current]. The server excludes the draft from the search and the
     * species screen caps its selection, so a duplicate or an overflow means a broken guard
     * upstream: they are dropped here and logged instead of reaching the API.
     */
    private fun mergeSpecies(current: List<DraftSpecies>, added: List<DraftSpecies>): List<DraftSpecies> {
        val merged = (current + added).distinctBy { it.taxonId }
        if (merged.size < current.size + added.size) Logger.w { "Dropped species already in the quiz draft" }
        if (merged.size > MAX_SPECIES) Logger.w { "Dropped species beyond the $MAX_SPECIES-species cap" }
        return merged.take(MAX_SPECIES)
    }

    /** A change to the form makes the last error obsolete, so it is cleared. */
    private fun edit(change: CreateQuizState.() -> CreateQuizState) =
        _state.update { it.change().copy(error = null) }

    private fun submit() {
        val form = _state.value
        // canSubmit is false while a request is in flight, which also drops a double tap.
        if (!form.canSubmit) return
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = if (editedQuizId == null) create(form) else save(editedQuizId, form)
            when (result) {
                // isSubmitting stays true so that the form cannot send a second request before the
                // screen navigates away.
                is Result.Success -> _events.send(result.data)
                is Result.Error -> _state.update { it.copy(isSubmitting = false, error = result.error) }
            }
        }
    }

    private suspend fun create(form: CreateQuizState): Result<CreateQuizEvent, QuizCreateError> =
        repository.create(form.name.trim(), form.visibility, form.taxonIds)
            .onSuccess { analytics.capture(AnalyticsEvent.QuizCreated(speciesCount = form.taxonIds.size)) }
            .map { CreateQuizEvent.Created(it) }

    private suspend fun save(quizId: String, form: CreateQuizState): Result<CreateQuizEvent, QuizCreateError> =
        repository.update(quizId, form.name.trim(), form.visibility, form.species).map { CreateQuizEvent.Saved }
}
