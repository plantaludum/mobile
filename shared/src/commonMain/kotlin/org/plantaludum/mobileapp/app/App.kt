package org.plantaludum.mobileapp.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import co.touchlab.kermit.Logger
import coil3.compose.setSingletonImageLoaderFactory
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.auth.service.AppEntry
import org.plantaludum.mobileapp.core.auth.service.AppEntryPoint
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.network.ConnectionMonitor
import org.plantaludum.mobileapp.core.preferences.AppAppearance
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.core.ui.components.LocalConnectionStatus
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.createImageLoader
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.core.ui.theme.SystemBarsAppearance
import org.plantaludum.mobileapp.core.ui.theme.isDark
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeScreenRoot
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel

@Composable
@Preview
fun App() {
    Logger.setTag("Plantaludum")

    setSingletonImageLoaderFactory { context -> createImageLoader(context) }

    val appearance by koinInject<AppAppearance>().appearance.collectAsStateWithLifecycle()
    val darkTheme = appearance.isDark(systemIsDark = isSystemInDarkTheme())
    SystemBarsAppearance(appearance, darkTheme)

    PlantaludumTheme(darkTheme = darkTheme) {
        val appEntry = koinInject<AppEntry>()
        val appVersion = koinInject<AppVersion>()
        // Only the first decision chooses the start destination. After it, the navigation reacts
        // to events, so that a guest choice stored on the Welcome screen does not move anything.
        val start by produceState<AppEntryPoint?>(initialValue = null, appEntry) {
            value = appEntry.entryPoint.first { it != AppEntryPoint.Loading }
        }
        val connectionStatus by koinInject<ConnectionMonitor>().status.collectAsStateWithLifecycle()
        CompositionLocalProvider(LocalConnectionStatus provides connectionStatus) {
            ProvidePlantNameDisplay {
                AppBackground {
                    when (start) {
                        // Neither the Welcome screen nor the main area may be shown before the decision.
                        null -> LoadingScreen(version = appVersion.name())
                        AppEntryPoint.Welcome -> AppNavHost(startDestination = Route.OnboardingGraph)
                        else -> AppNavHost(startDestination = Route.Main())
                    }
                }
            }
        }
    }
}

/**
 * Gives the stored choice of the species names to every screen of [content]. Reading it above the
 * navigation redraws the screens of the back stack too, and loads nothing again.
 */
@Composable
internal fun ProvidePlantNameDisplay(content: @Composable () -> Unit) {
    val display by koinInject<UserPreferences>().plantNameDisplay.collectAsStateWithLifecycle(PlantNameDisplay.BOTH)
    CompositionLocalProvider(LocalPlantNameDisplay provides display, content = content)
}

/**
 * The background of the theme under every screen. The window has the colour of the phone setting,
 * which would show through a screen without a background and during a transition.
 */
@Composable
internal fun AppBackground(content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
}

/** The onboarding and the main area, which it builds again after a sign-in made inside it. */
@Composable
internal fun AppNavHost(startDestination: Route) {
    val navController = rememberNavController()
    ReportScreenViews(navController)

    val sessionRepository = koinInject<SessionRepository>()
    val sessionState by sessionRepository.state.collectAsStateWithLifecycle()

    var previousState by remember { mutableStateOf<SessionState?>(null) }
    LaunchedEffect(sessionState) {
        val current = sessionState
        when (current) {
            is SessionState.Authenticated ->
                // A sign-in from the guest profile happens inside the main area, which the
                // profile rebuilds itself: only a sign-in from the Welcome screen moves here.
                if (navController.currentDestination?.hasRoute<Route.Welcome>() == true) {
                    navController.navigate(Route.Main()) {
                        popUpTo<Route.OnboardingGraph> { inclusive = true }
                        launchSingleTop = true
                    }
                }

            SessionState.Unauthenticated ->
                // Only redirect on an actual logout (was authenticated before).
                if (previousState is SessionState.Authenticated) {
                    navController.navigate(Route.OnboardingGraph) {
                        popUpTo<Route.Main> { inclusive = true }
                        launchSingleTop = true
                    }
                }

            SessionState.Loading -> Unit
        }
        previousState = current
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        navigation<Route.OnboardingGraph>(
            startDestination = Route.Welcome
        ) {
            composable<Route.Welcome> {
                WelcomeScreenRoot(
                    viewModel = koinViewModel<WelcomeViewModel>(),
                    onContinueWithoutAccount = {
                        // Guest entry: open the shell without a token.
                        // The API's search/feed endpoints are permitAll and scope the
                        // result to GLOBAL quizzes for anonymous callers.
                        navController.navigate(Route.Main()) {
                            popUpTo<Route.OnboardingGraph> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
        }

        composable<Route.Main> { entry ->
            ConsentGate {
                AppShell(
                    opensProfile = entry.toRoute<Route.Main>().opensProfile,
                    // A new shell replaces the one of the guest visit, so that no tab keeps content
                    // loaded without a token.
                    onSignedInFromProfile = {
                        navController.navigate(Route.Main(opensProfile = true)) {
                            popUpTo<Route.Main> { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}
