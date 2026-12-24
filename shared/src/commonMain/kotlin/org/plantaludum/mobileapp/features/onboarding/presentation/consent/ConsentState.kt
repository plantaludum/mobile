package org.plantaludum.mobileapp.features.onboarding.presentation.consent

data class ConsentState(
    /** An answer is being stored: both actions wait, so that two taps cannot give two answers. */
    val isAnswering: Boolean = false,
)

sealed interface ConsentAction {
    data object OnAcceptClick : ConsentAction
    data object OnRefuseClick : ConsentAction
}
