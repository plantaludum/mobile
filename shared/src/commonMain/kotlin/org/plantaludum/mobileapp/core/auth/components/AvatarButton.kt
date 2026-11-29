package org.plantaludum.mobileapp.core.auth.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme

@Composable
fun AvatarButton(
    avatarImageUrl: String?,
    avatarFallback: String,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .size(32.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable {
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (avatarImageUrl != null) {
            Image(
                painter = rememberAsyncImagePainter(model = avatarImageUrl),
                contentDescription = avatarFallback,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(text = avatarFallback, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview
@Composable
fun AvatarButtonPreview() {
    AvatarButton(
        "https://cdn.jsdelivr.net/gh/alohe/memojis/png/vibrent_6.png",
        "CB"
    )
}


@Preview
@Composable
fun AvatarButtonFallbackPreview() {
    AvatarButton(
        null,
        "CB"
    )
}
