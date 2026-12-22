package org.plantaludum.mobileapp.features.profile.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.profile.domain.DayActivity
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.presentation.components.AccountProfileContent
import org.plantaludum.mobileapp.features.profile.presentation.components.GuestProfileContent
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_cd_settings

/**
 * Profile of the guest or of the signed-in user. [onOpenSettings] is the gear icon, and
 * [onOpenAccount] the "Edit my profile" button of a signed-in user. [onSignedIn] is called once a sign-in or a
 * sign-up started from the guest profile opened a session: the caller then rebuilds the main area.
 */
@Composable
fun ProfileScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onSignedIn: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ProfileEvent.SignedIn -> currentOnSignedIn()
            }
        }
    }
    // The week is computed again at each return to the screen, so that it does not outlive Sunday in the background.
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(ProfileAction.OnResume)
        onPauseOrDispose { }
    }
    ProfileScreen(
        state = state,
        onAction = { action ->
            when (action) {
                ProfileAction.OnBackClick -> onBack()
                ProfileAction.OnSettingsClick -> onOpenSettings()
                ProfileAction.OnEditProfileClick -> onOpenAccount()
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Profile screen (Figma `1219:7040` for a guest). The game history of the mockup is not drawn:
 * it has no screen yet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileState,
    onAction: (ProfileAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar through contentPadding; the top bar handles the top inset.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { onAction(ProfileAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.profile_cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = { onAction(ProfileAction.OnSettingsClick) }) {
                        Icon(Lucide.Settings, contentDescription = stringResource(Res.string.profile_cd_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        when (state) {
            is ProfileState.Guest -> GuestProfileContent(state, onAction, Modifier.padding(innerPadding))
            is ProfileState.Account -> AccountProfileContent(state, onAction, Modifier.padding(innerPadding))
        }
    }
}

@Preview
@Composable
private fun GuestProfilePreview() {
    PlantaludumTheme {
        ProfileScreen(
            state = ProfileState.Guest(
                figures = GuestFigures(
                    finishedGames = 5,
                    speciesEncountered = 17,
                    week = listOf(
                        DayActivity.EMPTY, DayActivity.LIGHT, DayActivity.EMPTY, DayActivity.EMPTY,
                        DayActivity.STRONG, DayActivity.EMPTY, DayActivity.EMPTY,
                    ),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview(locale = "fr")
@Composable
private fun GuestProfileFrenchPreview() = GuestProfilePreview()

@Preview
@Composable
private fun GuestProfileWithoutGamePreview() {
    PlantaludumTheme {
        ProfileScreen(
            state = ProfileState.Guest(figures = GuestFigures(0, 0, List(7) { DayActivity.EMPTY })),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun AccountProfilePreview() {
    PlantaludumTheme {
        ProfileScreen(state = ProfileState.Account(username = "alex", initials = "AM"), onAction = {})
    }
}

@Preview(locale = "fr")
@Composable
private fun AccountProfileFrenchPreview() = AccountProfilePreview()
