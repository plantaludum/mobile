package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme

/**
 * The avatar of an account: the image at [url], over [fallback]. The fallback is what is shown
 * without an address, while the image loads and after a load that failed, so the avatar is never
 * empty. The caller gives the size, the shape and the background through [modifier].
 *
 * The image has no description: an avatar stands next to the name of its account, and a screen
 * reader must not read it. A caller whose fallback has a text hides it itself.
 *
 * The image is asked without the token of the session: the address is public, and the server
 * answers 401 to an expired token even on a public address.
 */
@Composable
fun Avatar(
    url: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        var isShown by remember(url) { mutableStateOf(false) }
        if (!isShown) fallback()
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { isShown = it is AsyncImagePainter.State.Success },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Preview
@Composable
private fun AvatarFallbackPreview() {
    PlantaludumTheme {
        Avatar(
            url = null,
            modifier = Modifier.size(122.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Text("AM", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The image itself needs the network: a preview shows it only in the interactive mode. */
@Preview
@Composable
private fun AvatarImagePreview() {
    PlantaludumTheme {
        Avatar(
            url = "https://api.dicebear.com/9.x/shapes/svg?seed=alex",
            modifier = Modifier.size(122.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Text("AM", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
