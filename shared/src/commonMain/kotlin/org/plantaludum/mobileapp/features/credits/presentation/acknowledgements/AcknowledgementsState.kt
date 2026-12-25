package org.plantaludum.mobileapp.features.credits.presentation.acknowledgements

import org.plantaludum.mobileapp.features.credits.data.CreditedProject

data class AcknowledgementsState(val projects: List<CreditedProject> = emptyList())

sealed interface AcknowledgementsAction {
    data object OnBackClick : AcknowledgementsAction

    /** A project: opens its page in the browser. */
    data class OnProjectClick(val url: String) : AcknowledgementsAction
}
