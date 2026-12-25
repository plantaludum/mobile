package org.plantaludum.mobileapp.features.feedback.presentation.feedback

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.feedback.domain.FEEDBACK_MESSAGE_MAX_LENGTH
import org.plantaludum.mobileapp.features.feedback.domain.Feedback
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackRepository

/**
 * The feedback form and its thank-you state. The form lives only here: leaving the screen drops
 * it, because there is no draft.
 */
class FeedbackViewModel(
    profileSource: ProfileSource,
    private val repository: FeedbackRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedbackState(isSignedIn = profileSource.profile.value != null))
    val state: StateFlow<FeedbackState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            profileSource.profile.collect { profile ->
                // A session that ends while the form is open takes the contact box away, and its
                // answer with it.
                _state.update { it.copy(isSignedIn = profile != null, contactAllowed = it.contactAllowed && profile != null) }
            }
        }
    }

    fun onAction(action: FeedbackAction) {
        when (action) {
            is FeedbackAction.OnTypeSelect -> edit { copy(type = action.type) }
            is FeedbackAction.OnMessageChange -> edit { copy(message = action.message.take(FEEDBACK_MESSAGE_MAX_LENGTH)) }
            is FeedbackAction.OnContactAllowedChange -> edit { copy(contactAllowed = action.allowed && isSignedIn) }
            FeedbackAction.OnSend -> send()
            // Navigation belongs to the screen root.
            FeedbackAction.OnClose -> Unit
        }
    }

    /**
     * A change to the form makes the last error obsolete, so it is cleared. The form does not
     * change while it is being sent, nor once it is sent.
     */
    private fun edit(change: FeedbackState.() -> FeedbackState) =
        _state.update { if (it.isSending || it.isSent) it else it.change().copy(error = null) }

    private fun send() {
        val form = _state.value
        val type = form.type
        // canSend is false while a request is in flight, which also drops a double tap.
        if (type == null || !form.canSend) return
        _state.update { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            val feedback = Feedback(type, form.message.trim(), contactAllowed = form.isSignedIn && form.contactAllowed)
            when (val result = repository.send(feedback)) {
                is Result.Success -> _state.update { it.copy(isSending = false, isSent = true) }
                is Result.Error -> _state.update { it.copy(isSending = false, error = result.error) }
            }
        }
    }
}
