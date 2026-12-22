package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.sign_out
import plantaludum.shared.generated.resources.sign_out_dialog_cancel
import plantaludum.shared.generated.resources.sign_out_dialog_text
import plantaludum.shared.generated.resources.sign_out_dialog_title

const val SIGN_OUT_CONFIRM_TAG = "sign-out-confirm"
const val SIGN_OUT_CANCEL_TAG = "sign-out-cancel"

/**
 * Asks before a sign-out, and says what it erases from the device (Figma `1220:7772`). The
 * Settings screen and the Account screen show the same dialog. Dismissing it changes nothing.
 */
@Composable
fun SignOutDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.sign_out_dialog_title)) },
        text = { Text(stringResource(Res.string.sign_out_dialog_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(SIGN_OUT_CONFIRM_TAG)) {
                Text(stringResource(Res.string.sign_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.testTag(SIGN_OUT_CANCEL_TAG)) {
                Text(stringResource(Res.string.sign_out_dialog_cancel))
            }
        },
    )
}

@Preview
@Composable
private fun SignOutDialogPreview() {
    PlantaludumTheme { SignOutDialog(onCancel = {}, onConfirm = {}) }
}

@Preview(locale = "fr")
@Composable
private fun SignOutDialogFrenchPreview() = SignOutDialogPreview()
