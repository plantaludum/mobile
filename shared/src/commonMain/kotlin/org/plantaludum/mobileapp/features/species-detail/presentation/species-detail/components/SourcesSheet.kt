package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.credits.presentation.components.openInBrowser
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSourceKind
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SheetLine
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.species_cd_open_source
import plantaludum.shared.generated.resources.species_no_source
import plantaludum.shared.generated.resources.species_source_description
import plantaludum.shared.generated.resources.species_source_kind_doi
import plantaludum.shared.generated.resources.species_source_kind_isbn
import plantaludum.shared.generated.resources.species_source_kind_observation
import plantaludum.shared.generated.resources.species_source_kind_reference
import plantaludum.shared.generated.resources.species_source_kind_unknown
import plantaludum.shared.generated.resources.species_source_kind_url
import plantaludum.shared.generated.resources.species_sources_title
import plantaludum.shared.generated.resources.species_state_unverified
import plantaludum.shared.generated.resources.species_state_verified

const val SPECIES_SOURCES_SHEET_TAG = "species-sources-sheet"
const val SPECIES_SOURCES_STATE_TAG = "species-sources-state"
const val SPECIES_SOURCE_TAG = "species-source"

/**
 * The sheet of one line of the detail (Figma `1474:8447` and `1474:8464`): its label and its
 * value, whether it is verified, and its sources. A line made of several values lists each of
 * them with its own state and sources. A source that is a web address opens in the browser.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourcesSheet(line: SheetLine, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                .testTag(SPECIES_SOURCES_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
                Text(line.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(line.text, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            if (line.parts.isEmpty()) {
                VerificationState(line.verified)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Sources(line.sources)
            } else {
                line.parts.forEach { part ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
                        Text(part.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(part.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    VerificationState(part.verified)
                    Sources(part.sources)
                }
            }
            Text(
                text = stringResource(Res.string.species_source_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The verification state in words, with an icon that differs by its shape as well as by its colour. */
@Composable
private fun VerificationState(verified: Boolean) {
    val background = if (verified) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
    val content = if (verified) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(SPECIES_SOURCES_STATE_TAG)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (verified) Lucide.BadgeCheck else Lucide.Info, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        Text(
            text = stringResource(if (verified) Res.string.species_state_verified else Res.string.species_state_unverified),
            style = MaterialTheme.typography.labelLarge,
            color = content,
        )
    }
}

@Composable
private fun Sources(sources: List<DescriptionSource>) {
    Text(
        text = stringResource(Res.string.species_sources_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
    if (sources.isEmpty()) {
        Text(
            text = stringResource(Res.string.species_no_source),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    sources.forEach { Source(it) }
}

@Composable
private fun Source(source: DescriptionSource) {
    val uriHandler = LocalUriHandler.current
    val isLink = source.kind == DescriptionSourceKind.URL && WEB_ADDRESS.containsMatchIn(source.reference)
    val open = stringResource(Res.string.species_cd_open_source)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(SPECIES_SOURCE_TAG)
            .then(
                if (isLink) {
                    Modifier.clickable(onClickLabel = open, role = Role.Button) { uriHandler.openInBrowser(source.reference.trim()) }
                } else {
                    Modifier.semantics(mergeDescendants = true) { }
                },
            )
            .padding(vertical = 4.dp),
    ) {
        Text(sourceKindLabel(source.kind), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = source.reference,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isLink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

private val WEB_ADDRESS = Regex("^\\s*https?://", RegexOption.IGNORE_CASE)

@Composable
private fun sourceKindLabel(kind: DescriptionSourceKind): String = stringResource(
    when (kind) {
        DescriptionSourceKind.ISBN -> Res.string.species_source_kind_isbn
        DescriptionSourceKind.URL -> Res.string.species_source_kind_url
        DescriptionSourceKind.DOI -> Res.string.species_source_kind_doi
        DescriptionSourceKind.REFERENCE -> Res.string.species_source_kind_reference
        DescriptionSourceKind.OBSERVATION -> Res.string.species_source_kind_observation
        DescriptionSourceKind.UNKNOWN -> Res.string.species_source_kind_unknown
    },
)
