package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.components.WelcomePhotoGrid
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.*

@Composable
fun WelcomeScreenRoot(
    viewModel: WelcomeViewModel = koinViewModel(),
    onContinueWithoutAccount: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    WelcomeScreen(
        state = state,
        onAction = { action ->
            // Anonymous browsing: nothing to persist and no token to fetch —
            // the caller owns the navigation into the app shell.
            if (action == WelcomeAction.OnContinueWithoutAccountClick) {
                onContinueWithoutAccount()
            }
            viewModel.onAction(action)
        }
    )
}

@Composable
fun WelcomeScreen(
    state: WelcomeState,
    onAction: (WelcomeAction) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Background
        WelcomePhotoGrid(
            photos = state.backgroundPhotos,
            modifier = Modifier.fillMaxWidth()
        )

        // Gradient
        val surfaceColor = MaterialTheme.colorScheme.surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            0.00f to surfaceColor,
                            0.50f to surfaceColor,
                            0.62f to surfaceColor.copy(alpha = 0.55f),
                            0.76f to surfaceColor.copy(alpha = 0.18f),
                            0.88f to surfaceColor.copy(alpha = 0.04f),
                            1.00f to Color.Transparent,
                            center = Offset(size.width / 2f, size.height * 1.35f),
                            radius = size.height * 1.5f
                        )
                    )
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(36.dp, Alignment.Bottom),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = buildAnnotatedString {
                        append(stringResource(Res.string.onboarding_welcome_title))
                        append(" ")
                        withStyle(
                            style = SpanStyle(
                                color = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            append(stringResource(Res.string.app_name))
                        }
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(Res.string.onboarding_welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(200.dp),
                    textAlign = TextAlign.Center,
                )
            }

            // Buttons
            Column {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onAction(WelcomeAction.OnSignUpClick)
                    }
                ) {
                    Text(text = stringResource(Res.string.onboarding_welcome_button_signup))
                }
                FilledTonalButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onAction(WelcomeAction.OnLoginClick)
                    }
                ) {
                    Text(text = stringResource(Res.string.onboarding_welcome_button_login))
                }
                FilledTonalButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    onClick = {
                        onAction(WelcomeAction.OnContinueWithoutAccountClick)
                    }
                ) {
                    Text(text = stringResource(Res.string.onboarding_welcome_button_without_account))
                }
            }
        }
    }
}

@Preview
@Composable
fun WelcomeScreenPreview() {
    WelcomeScreen(
        state = WelcomeState(
            backgroundPhotos = List(8) { index ->
                WelcomePhoto(
                    url = "https://example.org/$index.jpg",
                    attributionText = "Jane Doe — CC_BY_NC",
                    licenseType = "CC_BY_NC",
                )
            },
        ),
        onAction = {}
    )
}

@Preview
@Composable
fun WelcomeScreenWithoutPhotosPreview() {
    WelcomeScreen(
        state = WelcomeState(),
        onAction = {}
    )
}