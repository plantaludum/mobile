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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import org.plantaludum.mobileapp.core.domain.PlantNames
import org.plantaludum.mobileapp.core.domain.plantNames
import org.plantaludum.mobileapp.core.ui.components.ImageAttribution
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.PlantNameLines
import org.plantaludum.mobileapp.core.ui.components.opensSpeciesPage
import coil3.compose.rememberAsyncImagePainter
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_unavailable

/**
 * A single plant preview inside a [QuizCard]'s horizontal carousel: the names of the plant as
 * chosen in the settings ([LocalPlantNameDisplay]), the cover image and its mandatory attribution.
 *
 * The name block and the image area keep a constant height so the images line up from one card
 * to the next (side by side in a carousel, and down the feed):
 * - [PlantNameLines] has the same number of lines for every plant;
 * - the image area always keeps its height. It says "image unavailable" when the API has no
 *   preview for the taxon (currently a data gap: not every taxon has ingested observations) or
 *   when the download fails, so an empty box is never mistaken for a loading bug.
 *
 * With [onNamesClick], the names are a button that opens the page of the species. A caller that
 * makes the whole card a button, as [QuizCard] does, leaves it null.
 */
@Composable
fun QuizSpeciesCard(
    species: QuizSpecies,
    modifier: Modifier = Modifier,
    onNamesClick: (() -> Unit)? = null,
) {
    val display = LocalPlantNameDisplay.current
    val names = plantNames(species.vernacularName, species.scientificName, display)
        ?: PlantNames(first = species.scientificName, firstIsScientific = true)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PlantNameLines(
            names = names,
            display = display,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onNamesClick != null) Modifier.opensSpeciesPage(onNamesClick) else Modifier)
                .padding(horizontal = 16.dp),
        )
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
                    contentDescription = names.first,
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
