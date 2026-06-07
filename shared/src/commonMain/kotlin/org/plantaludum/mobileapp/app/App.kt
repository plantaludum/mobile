package org.plantaludum.mobileapp.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.onboarding.presentation.welcome.WelcomeScreenRoot
import org.plantaludum.mobileapp.onboarding.presentation.welcome.WelcomeViewModel

import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.compose_multiplatform

@Composable
@Preview
fun App() {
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