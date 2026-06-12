package org.plantaludum.mobileapp.features.`debug-profile`.presentation

sealed interface DebugProfileAction {

    data object LogoutAction: DebugProfileAction

    data object TestApiCall: DebugProfileAction

}