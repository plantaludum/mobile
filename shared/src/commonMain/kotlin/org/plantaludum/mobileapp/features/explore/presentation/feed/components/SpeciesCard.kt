package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_unavailable

/**
 * A single plant preview inside a [QuizCard]'s horizontal carousel: scientific name (italic),
 * vernacular name when known (NQ1=A fallback is to show the scientific name only), the cover
 * image and its mandatory attribution (FR-009).
 *
 * The image area always keeps its height. It says "image unavailable" when the API has no
 * preview for the taxon (currently a data gap: not every taxon has ingested observations) or
 * when the download fails, so an empty box is never mistaken for a loading bug.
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
                text = species.scientificName,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (vernacular != null) {
                Text(
                    text = vernacular,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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

@Preview
@Composable
fun QuizSpeciesCardPreview() {
    QuizSpeciesCard(
        species = QuizSpecies(
            taxonId = 1,
            scientificName = "Papaver dubium L.",
            vernacularName = "Petit coquelicot",
            imageUrl = null,
            attributionText = "GBIF",
            licenseType = "CC BY 4.0",
        ),
    )
}
