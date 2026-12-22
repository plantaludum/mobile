package org.plantaludum.mobileapp.features.onboarding.presentation.welcome.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import org.plantaludum.mobileapp.core.ui.components.ImageAttribution
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto

/**
 * One background photo of the welcome screen, with its credit drawn over its bottom edge. The
 * photo is decorative, so screen readers skip it; the credit stays readable text.
 */
@Composable
fun WelcomePhotoCard(
    photo: WelcomePhoto,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box {
            Image(
                painter = rememberAsyncImagePainter(model = photo.url),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            ImageAttribution(
                attributionText = photo.attributionText,
                licenseType = photo.licenseType,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))))
                    .padding(top = 16.dp, bottom = 6.dp),
            )
        }
    }
}
