package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_action_play
import plantaludum.shared.generated.resources.feed_cd_create

/**
 * Floating "create / play" button group shown above the navigation bar.
 * ponytail: approximates the M3 connected button group with two rounded segments.
 */
@Composable
fun FeedFab(
    onCreate: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {

}

@Preview
@Composable
fun FeedFabPreview() {
    FeedFab(onCreate = {}, onPlay = {})
}