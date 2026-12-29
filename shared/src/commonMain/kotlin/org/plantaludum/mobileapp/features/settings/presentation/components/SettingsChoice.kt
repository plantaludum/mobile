package org.plantaludum.mobileapp.features.settings.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.plantaludum.mobileapp.core.ui.components.SectionTitle

/** One option of a [SettingsChoiceSheet]. A null [line] is not drawn. */
internal data class SettingsChoiceOption<T>(
    val value: T,
    val label: String,
    val line: String? = null,
    val tag: String,
)

/**
 * A choice of one value among a few, in a bottom sheet over the settings. The sheet is not a
 * route. The caller closes it: [onSelect] and [onDismiss] only report what the user did.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> SettingsChoiceSheet(
    title: String,
    options: List<SettingsChoiceOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        SettingsChoiceContent(title, options, selected, onSelect)
    }
}

/** The content of a [SettingsChoiceSheet]: a title, then the options in the order given, with [selected] marked. */
@Composable
internal fun <T> SettingsChoiceContent(
    title: String,
    options: List<SettingsChoiceOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
        SectionTitle(title = title, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 8.dp))
        Column(modifier = Modifier.selectableGroup()) {
            options.forEach { option ->
                SettingsChoiceRow(option, selected = option.value == selected, onClick = { onSelect(option.value) })
            }
        }
    }
}

@Composable
private fun <T> SettingsChoiceRow(option: SettingsChoiceOption<T>, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag(option.tag)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The row carries the action and the state, so the radio button itself is only drawn.
        RadioButton(selected = selected, onClick = null)
        Column {
            Text(option.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (option.line != null) {
                Text(option.line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
