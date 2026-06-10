package org.plantaludum.mobileapp.features.onboarding.presentation.welcome.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import org.plantaludum.mobileapp.features.onboarding.domain.Plant

@Composable
fun PlantCard(
    plant: Plant,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        if (plant.imagesUrl.isNotEmpty()) {
            Image(
                painter = rememberAsyncImagePainter(model = plant.imagesUrl[0]),
                contentDescription = plant.scientificName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
