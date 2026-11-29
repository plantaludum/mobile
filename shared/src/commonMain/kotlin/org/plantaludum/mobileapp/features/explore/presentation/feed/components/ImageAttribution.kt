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
 * Renders nothing when the payload carries neither an attribution text nor a licence.
 */
@Composable
fun ImageAttribution(
    attributionText: String?,
    licenseType: String?,
    modifier: Modifier = Modifier,
) {
    val attribution = listOfNotNull(
        attributionText?.takeIf { it.isNotBlank() },
        licenseType?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    if (attribution.isEmpty()) return

    Text(
        text = stringResource(Res.string.feed_image_attribution, attribution),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp),
    )
}
