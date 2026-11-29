package org.plantaludum.mobileapp.features.`debug-profile`.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DebugProfileScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: DebugProfileViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DebugProfileScreen(
        state = state,
        onAction = { action ->
            viewModel.onAction(action)
        },
        contentPadding = contentPadding,
    )
}

@Composable
fun DebugProfileScreen(
    state: DebugProfileState,
    onAction: (DebugProfileAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // The shell supplies its own insets via contentPadding.
            .padding(contentPadding)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        val profile = state.profile

        Text(
            text = profile?.name
                ?: profile?.preferredUsername
                ?: "Connecté",
            style = MaterialTheme.typography.headlineMedium,
        )

        if (profile != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProfileRow("Identifiant", profile.subject)
                    ProfileRow("Nom d'utilisateur", profile.preferredUsername)
                    ProfileRow("Nom complet", profile.name)
                    ProfileRow("Prénom", profile.givenName)
                    ProfileRow("Nom", profile.familyName)
                    ProfileRow(
                        label = "Email",
                        value = profile.email?.let { email ->
                            when (profile.emailVerified) {
                                true -> "$email (vérifié)"
                                false -> "$email (non vérifié)"
                                null -> email
                            }
                        },
                    )
                }
            }
        } else {
            Text(
                text = "Aucune information utilisateur disponible.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.apiResult != null || state.apiError != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "GET /api/user/info",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    state.apiResult?.let { result ->
                        Text(text = result, style = MaterialTheme.typography.bodySmall)
                    }
                    state.apiError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        FilledTonalButton(
            onClick = {
                onAction(DebugProfileAction.TestApiCall)
            },
            enabled = !state.isCallingApi,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Text(if (state.isCallingApi) "Appel en cours…" else "Test API")
        }

        Button(
            onClick = {
                onAction(DebugProfileAction.LogoutAction)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Se déconnecter")
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value ?: "—",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp).weight(1f, fill = false),
        )
    }
}