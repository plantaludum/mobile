package org.plantaludum.mobileapp.app

import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeScreenRoot
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel

@Composable
@Preview
fun App() {
    Logger.setTag("Plantaludum")

    PlantaludumTheme {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = Route.OnboardingGraph
        ) {
            navigation<Route.OnboardingGraph>(
                startDestination = Route.Welcome
            ) {
                composable<Route.Welcome> {
                    val viewModel = koinViewModel<WelcomeViewModel>()

                    WelcomeScreenRoot(
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}