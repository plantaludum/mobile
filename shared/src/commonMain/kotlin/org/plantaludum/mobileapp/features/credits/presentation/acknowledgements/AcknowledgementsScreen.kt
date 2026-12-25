package org.plantaludum.mobileapp.features.credits.presentation.acknowledgements

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.data.CREDITED_PROJECTS
import org.plantaludum.mobileapp.features.credits.data.CreditedProject
import org.plantaludum.mobileapp.features.credits.presentation.components.CreditsScaffold
import org.plantaludum.mobileapp.features.credits.presentation.components.groupedEntryShape
import org.plantaludum.mobileapp.features.credits.presentation.components.openInBrowser
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.acknowledgements_intro
import plantaludum.shared.generated.resources.acknowledgements_licence
import plantaludum.shared.generated.resources.credits_acknowledgements

/** The tag of the entry of a credited project, by its name. */
internal fun creditedProjectTag(name: String) = "credited-project-$name"

/** Projects credited by Plantaludum, from the list bundled with the app: the page needs no network. */
@Composable
fun AcknowledgementsScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    viewModel: AcknowledgementsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    AcknowledgementsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                AcknowledgementsAction.OnBackClick -> onBack()
                is AcknowledgementsAction.OnProjectClick -> uriHandler.openInBrowser(action.url)
            }
        },
        contentPadding = contentPadding,
    )
}

/** Acknowledgements page (Figma `1328:9084`). */
@Composable
fun AcknowledgementsScreen(
    state: AcknowledgementsState,
    onAction: (AcknowledgementsAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    CreditsScaffold(
        title = stringResource(Res.string.credits_acknowledgements),
        onBack = { onAction(AcknowledgementsAction.OnBackClick) },
        contentPadding = contentPadding,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "introduction") {
                Text(
                    text = stringResource(Res.string.acknowledgements_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 14.dp),
                )
            }
            itemsIndexed(state.projects, key = { _, project -> project.url }) { index, project ->
                SettingsEntry(
                    icon = null,
                    title = project.name,
                    line = project.authorLicenseAndSentence(),
                    onClick = { onAction(AcknowledgementsAction.OnProjectClick(project.url)) },
                    trailingIcon = Lucide.ExternalLink,
                    modifier = Modifier.clip(groupedEntryShape(index, state.projects.size)).testTag(creditedProjectTag(project.name)),
                )
            }
        }
    }
}

/** The author and the licence on a first line, then what Plantaludum owes to the project. */
@Composable
private fun CreditedProject.authorLicenseAndSentence(): String {
    val license = license?.let { stringResource(Res.string.acknowledgements_licence, it) }
    return listOfNotNull(author, license).joinToString(" · ") + "\n" + stringResource(sentence)
}

@Preview
@Composable
private fun AcknowledgementsPreview() {
    PlantaludumTheme { AcknowledgementsScreen(state = AcknowledgementsState(CREDITED_PROJECTS), onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun AcknowledgementsFrenchPreview() = AcknowledgementsPreview()
