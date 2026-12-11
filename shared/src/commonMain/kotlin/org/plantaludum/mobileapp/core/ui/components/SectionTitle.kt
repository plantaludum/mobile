package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Title of a section of a screen, with optional content before it (an icon) and after it,
 * pushed to the end of the row (a counter, a "See all" link, an icon button).
 *
 * The title is announced as a heading, so that TalkBack and VoiceOver users can jump from section
 * to section. The [trailing] content gets its own semantics and is read after the title.
 */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = SectionTitleDefaults.ContentPadding,
    maxLines: Int = 1,
    spacing: Dp = SectionTitleDefaults.Spacing,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.let { CompositionLocalProvider(LocalContentColor provides color) { it() } }
        Text(
            text = title,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.let {
            Box(contentAlignment = Alignment.CenterEnd) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { it() }
                }
            }
        }
    }
}

object SectionTitleDefaults {
    /**
     * Inset that lines the title up with the text of a Material list item (16 dp) placed under
     * it, with room before the section content.
     */
    val ContentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp)

    val Spacing = 8.dp

    /** A short text for the trailing slot, such as a counter, in the trailing style. */
    @Composable
    fun TrailingText(text: String, modifier: Modifier = Modifier) {
        Text(text = text, modifier = modifier, maxLines = 1)
    }
}
