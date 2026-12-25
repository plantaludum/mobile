package org.plantaludum.mobileapp.features.credits.presentation.acknowledgements

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.plantaludum.mobileapp.features.credits.data.CreditedProject

/** [projects] is the list bundled with the app: the page shows it as it is, in its order. */
class AcknowledgementsViewModel(projects: List<CreditedProject>) : ViewModel() {

    private val _state = MutableStateFlow(AcknowledgementsState(projects))
    val state: StateFlow<AcknowledgementsState> = _state.asStateFlow()

    fun onAction(action: AcknowledgementsAction) {
        when (action) {
            // Navigation and the browser, handled by the screen root.
            AcknowledgementsAction.OnBackClick, is AcknowledgementsAction.OnProjectClick -> Unit
        }
    }
}
