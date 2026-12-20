package org.plantaludum.mobileapp.features.`quiz-play`.presentation.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_abandon_confirm
import plantaludum.shared.generated.resources.play_abandon_keep
import plantaludum.shared.generated.resources.play_abandon_message
import plantaludum.shared.generated.resources.play_abandon_title

/**
 * Asks before a new game replaces the game in progress. The settings and the result show the same
 * dialog, because only one game can be resumed. Dismissing it keeps the game in progress.
 */
@Composable
fun AbandonGameDialog(onKeep: () -> Unit, onAbandon: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(Res.string.play_abandon_title)) },
        text = { Text(stringResource(Res.string.play_abandon_message)) },
        confirmButton = { TextButton(onClick = onAbandon) { Text(stringResource(Res.string.play_abandon_confirm)) } },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(Res.string.play_abandon_keep)) } },
    )
}

@Preview
@Composable
private fun AbandonGameDialogPreview() {
    PlantaludumTheme { AbandonGameDialog(onKeep = {}, onAbandon = {}) }
}
