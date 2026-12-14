package org.plantaludum.mobileapp.features.`species-select`.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.select_photo_toggle
import plantaludum.shared.generated.resources.select_photo_toggle_off
import plantaludum.shared.generated.resources.select_photo_toggle_on

/** The "Photo" toggle button of Figma `999:9567`. It is filled when on and outlined when off. */
@Composable
fun PhotoToggle(checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val content = if (checked) colors.onSecondaryContainer else colors.onSurfaceVariant
    val stateLabel = stringResource(if (checked) Res.string.select_photo_toggle_on else Res.string.select_photo_toggle_off)
    Row(
        modifier = modifier
            .height(48.dp)
            .widthIn(min = 98.dp)
            .clip(CircleShape)
            .background(if (checked) colors.secondaryContainer else Color.Transparent)
            .border(BorderStroke(1.dp, if (checked) colors.secondaryContainer else colors.outline), CircleShape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() })
            .semantics { stateDescription = stateLabel }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Icon(Lucide.Image, contentDescription = null, modifier = Modifier.size(18.dp), tint = content)
        Text(stringResource(Res.string.select_photo_toggle), style = MaterialTheme.typography.labelLarge, color = content)
    }
}
