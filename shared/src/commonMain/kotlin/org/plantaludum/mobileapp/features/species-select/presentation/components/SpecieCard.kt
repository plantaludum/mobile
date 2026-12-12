package org.plantaludum.mobileapp.features.`species-select`.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.attributionLabel
import org.plantaludum.mobileapp.features.`species-select`.domain.MediaUi
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_attribution
import plantaludum.shared.generated.resources.feed_image_unavailable
import plantaludum.shared.generated.resources.select_card_state_selected
import plantaludum.shared.generated.resources.select_card_state_unselected

private val GALLERY_HEIGHT = 223.dp
private val PHOTO_SHAPE = RoundedCornerShape(12.dp)

/**
 * Species card of the search results (PLANT-63, Figma `109:4462`): names, up to three photos with
 * their credit, and a selected state. The mockup uses a radio button, but a quiz needs several
 * species, so the card behaves as a checkbox. The selected state shows as a border and a check
 * mark, not as a colour only. The card has no dependency on the selection screen, so another
 * screen can reuse it.
 */
@Composable
fun SpecieCard(
    candidate: SpeciesCandidate,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val stateLabel = stringResource(if (selected) Res.string.select_card_state_selected else Res.string.select_card_state_unselected)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primary.copy(alpha = 0.16f).compositeOver(colors.surface) else colors.surface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { stateDescription = stateLabel },
    ) {
        Column(
            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(candidate, selected, enabled)
            Gallery(candidate.media, modifier = Modifier.padding(horizontal = 12.dp))
        }
    }
}

@Composable
private fun Header(candidate: SpeciesCandidate, selected: Boolean, enabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // Without a French name, the scientific name alone stands for both lines.
            candidate.vernacularName?.takeIf { it.isNotBlank() }?.let { vernacular ->
                Text(
                    text = vernacular.replaceFirstChar(Char::titlecase),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = candidate.scientificNameFull,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // The whole card toggles, so the check box only shows the state.
        Checkbox(checked = selected, onCheckedChange = null, enabled = enabled, modifier = Modifier.padding(12.dp))
    }
}

/**
 * Photos share the width equally: three photos take a third each, one photo takes the whole
 * width. Without a photo (cold cache), one full-width box says the image is unavailable.
 */
@Composable
private fun Gallery(media: List<MediaUi>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().height(GALLERY_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (media.isEmpty()) {
            PhotoBox(Modifier.weight(1f)) { UnavailableText() }
        } else {
            media.forEach { photo -> Photo(photo, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Photo(photo: MediaUi, modifier: Modifier) {
    PhotoBox(modifier) {
        val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.url))
        val state by painter.state.collectAsState()
        // The card label already names the species, so the photo itself is not announced.
        Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (state is AsyncImagePainter.State.Error) UnavailableText()
        AttributionBadge(photo, Modifier.align(Alignment.BottomStart).padding(6.dp))
    }
}

/** The surface colour stays visible while a photo loads, which is the loading placeholder. */
@Composable
private fun PhotoBox(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(PHOTO_SHAPE)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The credit of each photo, required by its licence, drawn over the photo like the mockup. */
@Composable
private fun AttributionBadge(photo: MediaUi, modifier: Modifier) {
    val label = attributionLabel(photo.attributionText, photo.licenseType) ?: return
    Text(
        text = stringResource(Res.string.feed_image_attribution, label),
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun UnavailableText() {
    Text(
        text = stringResource(Res.string.feed_image_unavailable),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}
