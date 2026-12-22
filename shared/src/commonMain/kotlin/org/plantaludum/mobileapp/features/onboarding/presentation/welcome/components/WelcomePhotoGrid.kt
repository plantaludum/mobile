package org.plantaludum.mobileapp.features.onboarding.presentation.welcome.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto

@Composable
fun WelcomePhotoGrid(
    photos: List<WelcomePhoto>,
    modifier: Modifier = Modifier
) {
    val leftPhotos = photos.filterIndexed { i, _ -> i % 2 == 0 }.take(4)
    val rightPhotos = photos.filterIndexed { i, _ -> i % 2 == 1 }.take(4)

    Row(
        modifier = modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            leftPhotos.forEach { photo ->
                WelcomePhotoCard(
                    photo = photo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(202.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            rightPhotos.forEachIndexed { index, photo ->
                WelcomePhotoCard(
                    photo = photo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (index == 0) 176.dp else 202.dp)
                )
            }
        }
    }
}
