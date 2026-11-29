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

/** A single plant preview inside a [QuizCard]'s horizontal carousel. */
@Composable
fun QuizSpeciesCard(
    species: QuizSpecies,
    modifier: Modifier = Modifier,
) {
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
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (species.commonName.isNotBlank()) {
                Text(
                    text = species.commonName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    contentDescription = species.scientificName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Preview
@Composable
fun QuizSpeciesCardPreview() {
    QuizSpeciesCard(
        species = QuizSpecies(
            taxonId = 1,
            scientificName = "Papaver dubium. L",
            commonName = "Petit coquelicot",
            imageUrl = null,
        ),
    )
}