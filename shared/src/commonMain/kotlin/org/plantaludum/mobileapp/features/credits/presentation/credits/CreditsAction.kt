package org.plantaludum.mobileapp.features.credits.presentation.credits

sealed interface CreditsAction {
    data object OnBackClick : CreditsAction
    data object OnPhotoCreditsClick : CreditsAction
    data object OnLibrariesClick : CreditsAction
    data object OnAcknowledgementsClick : CreditsAction
}
