package org.plantaludum.mobileapp.features.profile.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_sign_out

internal const val PROFILE_SIGN_OUT_TAG = "profile-sign-out"

/** Profile of the signed-in user: who is signed in, and the sign-out action. */
@Composable
internal fun AccountProfileContent(
    state: ProfileState.Account,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileHero(name = state.username) {
            Text(
                text = state.initials,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(
            onClick = { onAction(ProfileAction.OnSignOutClick) },
            enabled = !state.isSigningOut,
            modifier = Modifier.testTag(PROFILE_SIGN_OUT_TAG),
        ) {
            Text(stringResource(Res.string.profile_sign_out))
        }
    }
}
