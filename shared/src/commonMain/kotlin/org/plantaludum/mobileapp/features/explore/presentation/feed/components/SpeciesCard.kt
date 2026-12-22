package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import org.plantaludum.mobileapp.core.ui.components.ImageAttribution
import coil3.compose.rememberAsyncImagePainter
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_unavailable

/**
 * A single plant preview inside a [QuizCard]'s horizontal carousel: scientific name (italic),
 * vernacular name when known (the fallback is the scientific name alone), the cover
 * image and its mandatory attribution.
 *
 * The name block and the image area keep a constant height so the images line up from one card
 * to the next (side by side in a carousel, and down the feed):
 * - the vernacular line is always rendered, with a blank placeholder when the species has no
 *   name, so a 2-line card is never followed by a 1-line one; its style line height follows
 *   font scaling, and `maxLines = 1` stops a long name from growing the block again;
 * - the image area always keeps its height. It says "image unavailable" when the API has no
 *   preview for the taxon (currently a data gap: not every taxon has ingested observations) or
 *   when the download fails, so an empty box is never mistaken for a loading bug.
 */
@Composable
fun QuizSpeciesCard(
    species: QuizSpecies,
    modifier: Modifier = Modifier,
) {
    val vernacular = species.vernacularName?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = vernacularLineText(vernacular).replaceFirstChar(Char::titlecase),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                // One line max: a long vernacular must not make this card taller than its
                // neighbours and push its image out of line.
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = species.scientificName,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(223.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            val imageUrl = species.imageUrl
            if (imageUrl == null) {
                ImageUnavailable()
            } else {
                val painter = rememberAsyncImagePainter(model = displayImageUrl(imageUrl))
                val state by painter.state.collectAsState()
                Image(
                    painter = painter,
                    contentDescription = species.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (state is AsyncImagePainter.State.Error) {
                    ImageUnavailable()
                }
            }
        }
        ImageAttribution(
            attributionText = species.attributionText,
            licenseType = species.licenseType,
        )
    }
}

@Composable
private fun ImageUnavailable() {
    Text(
        text = stringResource(Res.string.feed_image_unavailable),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

/**
 * Text for the vernacular slot: the name, or a single space when there is none, so the line
 * always occupies the style's line height and the image below starts at the same y on every
 * card. A space (rather than an empty string) is what makes Text measure one line.
 */
internal fun vernacularLineText(vernacularName: String?): String =
    vernacularName?.takeIf { it.isNotBlank() } ?: " "

@Preview
@Composable
fun QuizSpeciesCardPreview() {
    // Side by side on purpose: the two cards must show their image at the same height.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuizSpeciesCard(
            species = QuizSpecies(
                taxonId = "4QHKG",
                scientificName = "Papaver dubium L.",
                vernacularName = "Petit coquelicot",
                imageUrl = null,
                attributionText = "GBIF",
                licenseType = "CC BY 4.0",
            ),
            modifier = Modifier.weight(1f),
        )
        QuizSpeciesCard(
            species = QuizSpecies(
                taxonId = "6WCT3",
                scientificName = "Veronica persica Poir.",
                vernacularName = null,
                imageUrl = null,
                attributionText = "GBIF",
                licenseType = "CC BY 4.0",
            ),
            modifier = Modifier.weight(1f),
        )
    }
}
