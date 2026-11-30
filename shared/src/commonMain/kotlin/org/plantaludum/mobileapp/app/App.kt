package org.plantaludum.mobileapp.app

import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import coil3.compose.setSingletonImageLoaderFactory
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.auth.model.SessionState
import org.plantaludum.mobileapp.core.ui.createImageLoader
import org.plantaludum.mobileapp.app.shell.AppShell
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeScreenRoot
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel

@Composable
@Preview
fun App() {
    Logger.setTag("Plantaludum")

    setSingletonImageLoaderFactory { context -> createImageLoader(context) }

    PlantaludumTheme {
        val navController = rememberNavController()

        val sessionRepository = koinInject<SessionRepository>()
        val sessionState by sessionRepository.state.collectAsStateWithLifecycle()

        // Drive navigation from the session
        var previousState by remember { mutableStateOf<SessionState?>(null) }
        LaunchedEffect(sessionState) {
            val current = sessionState
            when (current) {
                is SessionState.Authenticated ->
                    navController.navigate(Route.Main) {
                        popUpTo<Route.OnboardingGraph> { inclusive = true }
                        launchSingleTop = true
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
            startDestination = Route.OnboardingGraph
        ) {
            navigation<Route.OnboardingGraph>(
                startDestination = Route.Welcome
            ) {
                composable<Route.Welcome> {
                    WelcomeScreenRoot(
                        viewModel = koinViewModel<WelcomeViewModel>(),
                        onContinueWithoutAccount = {
                            // Guest entry (clarify Q3=A): open the shell without a token.
                            // The API's search/feed endpoints are permitAll and scope the
                            // result to GLOBAL quizzes for anonymous callers.
                            navController.navigate(Route.Main) {
                                popUpTo<Route.OnboardingGraph> { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
            }

            composable<Route.Main> {
                AppShell()
            }
        }
    }
}