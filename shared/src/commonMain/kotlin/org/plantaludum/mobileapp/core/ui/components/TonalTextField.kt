package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme

/**
 * The form field of the app, in the rounded tonal style of Material 3 Expressive.
 *
 * It has no shape and no colors parameter, so that every form field keeps the same look. The
 * search bar is not a form field: see [PlantaludumSearchBar].
 */
@Composable
fun TonalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    supportingText: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        label = label,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        singleLine = singleLine,
        minLines = minLines,
        shape = TextFieldDefaults.roundedShape,
        colors = tonalFieldColors(),
    )
}

/**
 * The tonal colors of Material on a stronger container: their `surfaceContainer` is almost the
 * color of a bottom sheet (`surfaceContainerLow`), where a field would not stand out.
 */
@Composable
private fun tonalFieldColors(): TextFieldColors {
    val container = MaterialTheme.colorScheme.surfaceContainerHighest
    return TextFieldDefaults.tonalColors().copy(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        disabledContainerColor = container.copy(alpha = DisabledContainerAlpha),
    )
}

/** The opacity that Material gives to the container of a disabled tonal field. */
private const val DisabledContainerAlpha = 0.38f

@Preview
@Composable
private fun TonalTextFieldLightPreview() = TonalTextFieldStates(darkTheme = false)

@Preview
@Composable
private fun TonalTextFieldDarkPreview() = TonalTextFieldStates(darkTheme = true)

@Composable
private fun TonalTextFieldStates(darkTheme: Boolean) {
    PlantaludumTheme(darkTheme = darkTheme) {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                val label = @Composable { Text("Name of the quiz") }
                val width = Modifier.fillMaxWidth()
                TonalTextField("", onValueChange = {}, modifier = width, label = label, singleLine = true)
                TonalTextField("Trees of the Jura", onValueChange = {}, modifier = width, label = label, singleLine = true)
                TonalTextField("Trees of the Jura", onValueChange = {}, modifier = width, label = label, enabled = false)
                TonalTextField(
                    value = "A dark theme would help at night.",
                    onValueChange = {},
                    modifier = width,
                    label = { Text("Your message") },
                    minLines = 4,
                    supportingText = { Text("10 characters minimum") },
                )
            }
        }
    }
}
