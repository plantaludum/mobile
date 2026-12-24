package org.plantaludum.mobileapp.features.onboarding.presentation.consent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.analytics.ConsentController

/**
 * The consent page only reports the answer. The gate that shows the page reads the consent
 * itself and opens the main area, also when the answer could not be stored.
 */
class ConsentViewModel(private val consent: ConsentController) : ViewModel() {

    private val _state = MutableStateFlow(ConsentState())
    val state: StateFlow<ConsentState> = _state.asStateFlow()

    fun onAction(action: ConsentAction) {
        if (_state.value.isAnswering) return
        _state.update { it.copy(isAnswering = true) }
        viewModelScope.launch {
            when (action) {
                ConsentAction.OnAcceptClick -> consent.accept()
                ConsentAction.OnRefuseClick -> consent.refuse()
            }
            _state.update { it.copy(isAnswering = false) }
        }
    }
}
