package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository

/**
 * The quiz creation form. The form lives only here: leaving the screen drops it, because there is
 * no draft.
 */
class CreateQuizViewModel(
    private val repository: QuizCreateRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CreateQuizState())
    val state: StateFlow<CreateQuizState> = _state.asStateFlow()

    private val _events = Channel<CreateQuizEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onAction(action: CreateQuizAction) {
        when (action) {
            is CreateQuizAction.OnNameChange -> edit { copy(name = action.name) }
            is CreateQuizAction.OnVisibilityChange -> edit { copy(visibility = action.visibility) }
            is CreateQuizAction.OnSpeciesChanged -> edit { copy(taxonIds = action.taxonIds) }
            // The single hook of the species selection (PLANT-35): navigate to it here once it exists.
            CreateQuizAction.OnAddSpeciesClick -> viewModelScope.launch { _events.send(CreateQuizEvent.ShowComingSoon) }
            CreateQuizAction.OnSubmit -> submit()
            // Navigation belongs to the screen root.
            CreateQuizAction.OnBack -> Unit
        }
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
                is Result.Success -> _events.send(CreateQuizEvent.Created(result.data))
                is Result.Error -> _state.update { it.copy(isSubmitting = false, error = result.error) }
            }
        }
    }
}
