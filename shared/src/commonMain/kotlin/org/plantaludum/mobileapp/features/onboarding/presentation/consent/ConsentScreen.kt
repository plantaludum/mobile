package org.plantaludum.mobileapp.features.onboarding.presentation.consent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.consent_accept
import plantaludum.shared.generated.resources.consent_change_later
import plantaludum.shared.generated.resources.consent_holds
import plantaludum.shared.generated.resources.consent_intro
import plantaludum.shared.generated.resources.consent_never_holds
import plantaludum.shared.generated.resources.consent_refuse
import plantaludum.shared.generated.resources.consent_title

internal const val CONSENT_ACCEPT_TAG = "consent-accept"
internal const val CONSENT_REFUSE_TAG = "consent-refuse"

@Composable
fun ConsentScreenRoot(viewModel: ConsentViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ConsentScreen(state = state, onAction = viewModel::onAction)
}

/**
 * Asks whether the app may send usage statistics. The two actions are the same component with
 * the same width, so that neither answer is pushed forward. The page has no way back and no
 * navigation bar: an answer is the only way into the main area.
 */
@Composable
fun ConsentScreen(
    state: ConsentState,
    onAction: (ConsentAction) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Lucide.ChartColumn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(Res.string.consent_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Res.string.consent_intro,
                    Res.string.consent_holds,
                    Res.string.consent_never_holds,
                    Res.string.consent_change_later,
                ).forEach { paragraph ->
                    Text(
                        text = stringResource(paragraph),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = { onAction(ConsentAction.OnAcceptClick) },
                    enabled = !state.isAnswering,
                    modifier = Modifier.fillMaxWidth().testTag(CONSENT_ACCEPT_TAG),
                ) {
                    Text(stringResource(Res.string.consent_accept))
                }
                FilledTonalButton(
                    onClick = { onAction(ConsentAction.OnRefuseClick) },
                    enabled = !state.isAnswering,
                    modifier = Modifier.fillMaxWidth().testTag(CONSENT_REFUSE_TAG),
                ) {
                    Text(stringResource(Res.string.consent_refuse))
                }
            }
        }
    }
}

@Preview
@Composable
private fun ConsentScreenPreview() {
    PlantaludumTheme { ConsentScreen(state = ConsentState(), onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun ConsentScreenFrenchPreview() = ConsentScreenPreview()
