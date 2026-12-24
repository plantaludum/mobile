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
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MAX_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository

/**
 * The quiz creation form. The form lives only here: leaving the screen drops it, because there is
 * no draft.
 */
class CreateQuizViewModel(
    private val repository: QuizCreateRepository,
    private val analytics: Analytics = NoOpAnalytics,
) : ViewModel() {

    private val _state = MutableStateFlow(CreateQuizState())
    val state: StateFlow<CreateQuizState> = _state.asStateFlow()

    private val _events = Channel<CreateQuizEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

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
            // Navigation belongs to the screen root.
            CreateQuizAction.OnBack -> Unit
        }
    }

    private fun openSpeciesSelect() {
        val form = _state.value
        // The button is disabled at the cap; this guard keeps a stale tap from opening the screen.
        if (form.isAtCapacity) return
        viewModelScope.launch { _events.send(CreateQuizEvent.OpenSpeciesSelect(form.taxonIds, form.remainingSlots)) }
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
            when (val result = repository.create(form.name.trim(), form.visibility, form.taxonIds)) {
                // isSubmitting stays true so that the form cannot create a second quiz before the
                // screen navigates away.
                is Result.Success -> {
                    analytics.capture(AnalyticsEvent.QuizCreated(speciesCount = form.taxonIds.size))
                    _events.send(CreateQuizEvent.Created(result.data))
                }
                is Result.Error -> _state.update { it.copy(isSubmitting = false, error = result.error) }
            }
        }
    }
}
