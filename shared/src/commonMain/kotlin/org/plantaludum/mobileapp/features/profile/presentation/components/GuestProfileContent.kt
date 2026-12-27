package org.plantaludum.mobileapp.features.profile.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.User
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.ScrollToTopEffect
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.features.profile.presentation.ProfileAction
import org.plantaludum.mobileapp.features.profile.presentation.ProfileState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_create_account
import plantaludum.shared.generated.resources.profile_guest_device
import plantaludum.shared.generated.resources.profile_guest_name
import plantaludum.shared.generated.resources.profile_invitation_text
import plantaludum.shared.generated.resources.profile_invitation_title
import plantaludum.shared.generated.resources.profile_log_in
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_quizzes_reserved_text
import plantaludum.shared.generated.resources.profile_quizzes_reserved_title

internal const val PROFILE_CREATE_ACCOUNT_TAG = "profile-create-account"
internal const val PROFILE_LOG_IN_TAG = "profile-log-in"

internal val ProfileCardShape = RoundedCornerShape(20.dp)

/** Profile of a guest: who they are, why an account, and what they did on this device. */
@Composable
internal fun GuestProfileContent(
    state: ProfileState.Guest,
    onAction: (ProfileAction) -> Unit,
    scrollToTopRequests: Flow<Unit>,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    ScrollToTopEffect(scrollToTopRequests) { scrollState.animateScrollTo(0) }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ProfileHero(
            name = stringResource(Res.string.profile_guest_name),
            caption = stringResource(Res.string.profile_guest_device),
        ) {
            Icon(
                imageVector = Lucide.User,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(48.dp),
            )
        }
        InvitationCard(
            isAuthenticating = state.isAuthenticating,
            onAction = onAction,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        state.figures?.let { figures ->
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WeekCard(figures.week)
                FinishedGamesCard(figures.finishedGames)
            }
        }
        MyQuizzesSection()
    }
}

@Composable
private fun InvitationCard(isAuthenticating: Boolean, onAction: (ProfileAction) -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = ProfileCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(Res.string.profile_invitation_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = stringResource(Res.string.profile_invitation_text), style = MaterialTheme.typography.bodyMedium)
            // The two actions wrap on a narrow screen or with a large font, instead of being cut.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAction(ProfileAction.OnCreateAccountClick) },
                    enabled = !isAuthenticating,
                    modifier = Modifier.testTag(PROFILE_CREATE_ACCOUNT_TAG),
                ) {
                    Text(stringResource(Res.string.profile_create_account))
                }
                OutlinedButton(
                    onClick = { onAction(ProfileAction.OnLogInClick) },
                    enabled = !isAuthenticating,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    modifier = Modifier.testTag(PROFILE_LOG_IN_TAG),
                ) {
                    Text(stringResource(Res.string.profile_log_in))
                }
            }
        }
    }
}

@Composable
private fun MyQuizzesSection(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SectionTitle(
            title = stringResource(Res.string.profile_my_quizzes),
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = ProfileCardShape) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Lucide.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = stringResource(Res.string.profile_quizzes_reserved_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.profile_quizzes_reserved_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
