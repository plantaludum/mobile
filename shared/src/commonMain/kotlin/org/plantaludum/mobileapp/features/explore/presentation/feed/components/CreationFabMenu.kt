package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import org.plantaludum.mobileapp.core.ui.SystemBackHandler
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_fab_cd_close
import plantaludum.shared.generated.resources.create_fab_cd_open
import plantaludum.shared.generated.resources.create_menu_quiz

/**
 * Creation FAB menu (Figma `522:8044`), drawn over the content of a [BoxScope]. Closed it shows
 * "+", open it shows "×" and a single entry, "Create a quiz". The "Identification" entry of the
 * mockup is not drawn because that flow does not exist (spec 007-creer-quiz, D4).
 *
 * The Material menu closes only through its own button, so a tap outside the menu and the system
 * back are handled here.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoxScope.CreationFabMenu(
    onCreateQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SystemBackHandler(enabled = expanded) { expanded = false }

    if (expanded) {
        // Transparent layer that takes the taps outside the menu; it has no semantics, because
        // TalkBack users close the menu with its own button or with back.
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { expanded = false },
                ),
        )
    }

    val toggleLabel = stringResource(if (expanded) Res.string.create_fab_cd_close else Res.string.create_fab_cd_open)
    FloatingActionButtonMenu(
        expanded = expanded,
        modifier = modifier.align(Alignment.BottomEnd),
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = { expanded = it },
                modifier = Modifier.semantics {
                    contentDescription = toggleLabel
                    role = Role.Button
                },
            ) {
                val tint = lerp(
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    MaterialTheme.colorScheme.onPrimary,
                    checkedProgress,
                )
                Icon(
                    imageVector = if (checkedProgress > 0.5f) Lucide.X else Lucide.Plus,
                    contentDescription = null,
                    tint = tint,
                )
            }
        },
    ) {
        val label = stringResource(Res.string.create_menu_quiz)
        FloatingActionButtonMenuItem(
            onClick = {
                expanded = false
                onCreateQuiz()
            },
            text = { Text(label) },
            icon = { Icon(Lucide.Plus, contentDescription = null) },
        )
    }
}
