package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_attribution

/**
 * GBIF attribution/licence line for a remote image (FR-009, SC-005).
 *
 * The API's `attributionText` already embeds the licence (`"Alexpttnt — CC_BY_NC"`) and its
 * `licenseType` repeats it, so appending both produced `"Alexpttnt — CC_BY_NC · CC_BY_NC"`.
 * [attributionLabel] keeps a single source and only falls back to the licence when the
 * attribution text is missing.
 */
@Composable
fun ImageAttribution(
    attributionText: String?,
    licenseType: String?,
    modifier: Modifier = Modifier,
) {
    val attribution = attributionLabel(attributionText, licenseType) ?: return

    Text(
        text = stringResource(Res.string.feed_image_attribution, attribution),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp),
    )
}

/** The text after "Photo: " for one preview, or null when neither field carries anything. */
internal fun attributionLabel(attributionText: String?, licenseType: String?): String? =
    attributionText?.takeIf { it.isNotBlank() }
        ?: licenseType?.takeIf { it.isNotBlank() }
