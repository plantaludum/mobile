package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

sealed interface WelcomeAction {
    data object OnSignUpClick: WelcomeAction
    data object OnLoginClick: WelcomeAction
    data object OnContinueWithoutAccountClick: WelcomeAction
}
