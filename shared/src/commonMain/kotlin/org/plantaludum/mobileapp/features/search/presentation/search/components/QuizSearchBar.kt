package org.plantaludum.mobileapp.features.search.presentation.search.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.search_cd_bar
import plantaludum.shared.generated.resources.search_cd_clear
import plantaludum.shared.generated.resources.search_placeholder

/** Figma `522:9181`: M3 search bar height. */
private val BarHeight = 56.dp

/** Figma `522:9181`: full pill, half of [BarHeight]. */
private val BarCornerRadius = 28.dp

/** Focus indicator thickness, the M3 focused text field indicator width. */
private val FocusIndicatorWidth = 2.dp

/**
 * Search tab field: a custom M3 search bar, stateless (the query lives in the ViewModel).
 *
 * Resting state follows Figma `522:9181`: 56 dp tall, 28 dp radius, `surfaceContainerHigh`,
 * leading search icon, `bodyLarge` text with a localized placeholder (user feedback 2026-12-06,
 * round 3). Material3's `SearchBar` is not used: in 1.11 it expands into a full-screen results
 * container that would restructure the screen's persistent field + segments + result list flow.
 *
 * Round 4 (user feedback 2026-12-06, PLANT-47), two deliberate additions the design does not show:
 * - **Clear button** — an explicit deviation from the design, which hides trailing elements: a
 *   trailing cross appears only when [query] is not empty and calls [onQueryChange] with `""`,
 *   so the ViewModel's usual flow runs (in-flight search cancelled, invitation state shown).
 * - **Focus treatment** — the design only covers the resting state. While focused, the container
 *   animates to `surfaceContainerHighest` and a 2 dp `primary` indicator outlines the pill; the
 *   indicator carries the non-text contrast the tonal step alone would not reach.
 *
 * The whole pill is the [BasicTextField] (icons live in its `decorationBox`, like M3 `TextField`),
 * so a tap anywhere on it focuses the field, and the field keeps its own semantics (editable text,
 * focus state, [Res.string.search_cd_bar] label) for TalkBack/VoiceOver. The animated colors are
 * read only inside `drawBehind`, so a focus transition redraws the pill without recomposing it.
 * The IME "Search" action closes the keyboard: results already follow the debounced typing.
 *
 * @param query current text, as held by the state holder.
 * @param onQueryChange every edit, including the clear button's `""`.
 * @param interactionSource optional hoisted source, e.g. to observe focus from the caller.
 */
@Composable
fun QuizSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by source.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme

    val containerColor by animateColorAsState(
        targetValue = if (isFocused) colors.surfaceContainerHighest else colors.surfaceContainerHigh,
        label = "searchBarContainer",
    )
    // Fade the primary indicator in and out on its own hue (no detour through transparent black).
    val indicatorColor by animateColorAsState(
        targetValue = if (isFocused) colors.primary else colors.primary.copy(alpha = 0f),
        label = "searchBarIndicator",
    )

    val textStyle = MaterialTheme.typography.bodyLarge
    val fieldTextStyle = remember(textStyle, colors.onSurface) { textStyle.copy(color = colors.onSurface) }
    val cursorBrush = remember(colors.primary) { SolidColor(colors.primary) }
    val barLabel = stringResource(Res.string.search_cd_bar)

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .height(BarHeight)
            .drawBehind {
                val radius = CornerRadius(BarCornerRadius.toPx())
                drawRoundRect(color = containerColor, cornerRadius = radius)
                if (indicatorColor.alpha > 0f) {
                    // Stroke centred on an inset path so it stays inside the pill.
                    val stroke = FocusIndicatorWidth.toPx()
                    val inset = stroke / 2
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(radius.x - inset),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .semantics { contentDescription = barLabel },
        textStyle = fieldTextStyle,
        singleLine = true,
        cursorBrush = cursorBrush,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        interactionSource = source,
        decorationBox = { innerTextField ->
            SearchBarDecoration(
                isEmpty = query.isEmpty(),
                onClear = { onQueryChange("") },
                innerTextField = innerTextField,
            )
        },
    )
}

@Composable
private fun SearchBarDecoration(
    isEmpty: Boolean,
    onClear: () -> Unit,
    innerTextField: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Lucide.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = if (isEmpty) 16.dp else 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (isEmpty) {
                Text(
                    text = stringResource(Res.string.search_placeholder),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            innerTextField()
        }
        // Deviation from Figma 522:9181 (trailing hidden): one-tap clear, only with text.
        if (!isEmpty) {
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = stringResource(Res.string.search_cd_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
fun QuizSearchBarPreview() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuizSearchBar(query = "", onQueryChange = {}, modifier = Modifier.fillMaxWidth())
        QuizSearchBar(query = "flore", onQueryChange = {}, modifier = Modifier.fillMaxWidth())
    }
}
