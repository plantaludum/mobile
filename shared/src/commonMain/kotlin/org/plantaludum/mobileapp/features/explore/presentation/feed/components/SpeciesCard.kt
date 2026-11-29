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
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies

/**
 * A single plant preview inside a [QuizCard]'s horizontal carousel: scientific name (italic),
 * vernacular name when known (NQ1=A fallback is to show the scientific name only), the cover
 * image and its mandatory attribution (FR-009).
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
        ) {
            if (species.imageUrl != null) {
                Image(
                    painter = rememberAsyncImagePainter(model = species.imageUrl),
                    contentDescription = species.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        ImageAttribution(
            attributionText = species.attributionText,
            licenseType = species.licenseType,
        )
    }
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
