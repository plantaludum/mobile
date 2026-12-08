package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_quiz_official

/**
 * "Official" badge of an EDITORIAL quiz (EXP-02C, decided at gate 2): the Lucide BadgeCheck icon
 * **alone**, 14 dp like the row's Leaf icon — no pill, no visible text, never interactive.
 *
 * Accessibility: the icon itself carries the localized "Official"/"Officiel" announcement
 * (`feed_quiz_official`, never displayed). Tint starts from `onSurfaceVariant` (the row's colour),
 * which meets the 3:1 non-text contrast on the M3 surfaces in light and dark themes; the final look
 * is validated visually by the user (V7).
 */
@Composable
fun OfficialBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Lucide.BadgeCheck,
        contentDescription = stringResource(Res.string.feed_quiz_official),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(14.dp),
    )
}
