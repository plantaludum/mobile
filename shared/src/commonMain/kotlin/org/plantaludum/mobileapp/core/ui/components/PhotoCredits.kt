package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.ImageOff
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_result_credits

const val PHOTO_CREDITS_BUTTON_TAG = "photo-credits-button"
const val PHOTO_CREDITS_SHEET_TAG = "photo-credits-sheet"

/** The credit of a photo too small to carry it, listed under [title], the name of what the photo illustrates. */
data class PhotoCredit(val title: String, val credit: String)

/** The author and the licence of a photo as a list of credits words them; the raw values when they cannot be made readable. */
fun photoCreditText(attributionText: String?, licenseType: String?): String =
    attributionLabel(attributionText, licenseType) ?: attributionText.orEmpty().ifBlank { licenseType.orEmpty() }

/**
 * A small photo, or a placeholder when there is none or when it cannot be loaded. It says nothing
 * to a screen reader: the text next to it names what it illustrates.
 */
@Composable
fun PhotoThumbnail(url: String?, modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        if (url == null) {
            PhotoPlaceholder()
            return@Box
        }
        val painter = rememberAsyncImagePainter(model = url)
        val painterState by painter.state.collectAsState()
        Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (painterState is AsyncImagePainter.State.Error) PhotoPlaceholder()
    }
}

@Composable
private fun PhotoPlaceholder() {
    Icon(Lucide.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
}

/** The entry that opens [PhotoCreditsSheet], at the end of a screen whose photos are too small for a credit. */
@Composable
fun PhotoCreditsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp).testTag(PHOTO_CREDITS_BUTTON_TAG)) {
        Text(stringResource(Res.string.play_result_credits))
    }
}

/** The author and the licence of each small photo of a screen, under the name of what it illustrates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoCreditsSheet(credits: List<PhotoCredit>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
                .testTag(PHOTO_CREDITS_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.play_result_credits),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            credits.forEach { credit ->
                Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
                    Text(credit.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(credit.credit, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
