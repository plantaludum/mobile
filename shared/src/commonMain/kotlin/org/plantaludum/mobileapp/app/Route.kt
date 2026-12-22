package org.plantaludum.mobileapp.app

import kotlinx.serialization.Serializable
import org.plantaludum.mobileapp.app.shell.TopLevelDestination

sealed interface Route {

    @Serializable
    data object OnboardingGraph: Route

    @Serializable
    data object Welcome: Route

    /**
     * App shell hosting the bottom-nav tabs. Reachable signed in or as a guest.
     *
     * [profileOrigin] is set when the shell is rebuilt after a sign-in from the guest profile: the
     * shell then opens the profile over this tab. It is the name of a [TopLevelDestination] and
     * not the enum, because the navigation library reads a nullable enum argument on Android only.
     */
    @Serializable
    data class Main(val profileOrigin: String? = null): Route {
        fun profileOriginTab(): TopLevelDestination? = TopLevelDestination.entries.firstOrNull { it.name == profileOrigin }
    }
}
