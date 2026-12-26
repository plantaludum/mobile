package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.delete_quiz_cancel
import plantaludum.shared.generated.resources.delete_quiz_confirm
import plantaludum.shared.generated.resources.delete_quiz_in_progress
import plantaludum.shared.generated.resources.delete_quiz_message
import plantaludum.shared.generated.resources.delete_quiz_title

const val DELETE_QUIZ_CONFIRM_TAG = "delete-quiz-confirm"
const val DELETE_QUIZ_CANCEL_TAG = "delete-quiz-cancel"

/**
 * Asks before a quiz is deleted, from its detail or from the My quizzes screen. The dialog cannot
 * be closed while [isDeleting], because the outcome of the request would then be hidden. After a
 * failure it stays open with [error], and "Delete" sends a new request.
 */
@Composable
fun DeleteQuizDialog(quizName: String, isDeleting: Boolean, error: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = { Text(stringResource(Res.string.delete_quiz_title, quizName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.delete_quiz_message))
                if (error != null) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag(DELETE_QUIZ_CONFIRM_TAG),
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = LocalContentColor.current, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.delete_quiz_in_progress))
                } else {
                    Text(stringResource(Res.string.delete_quiz_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting, modifier = Modifier.testTag(DELETE_QUIZ_CANCEL_TAG)) {
                Text(stringResource(Res.string.delete_quiz_cancel))
            }
        },
    )
}

@Preview
@Composable
private fun DeleteQuizDialogPreview() {
    PlantaludumTheme { DeleteQuizDialog("Alpine flowers", isDeleting = false, error = null, onConfirm = {}, onDismiss = {}) }
}

@Preview(locale = "fr")
@Composable
private fun DeleteQuizDialogErrorPreview() {
    PlantaludumTheme {
        DeleteQuizDialog("Fleurs des Alpes", isDeleting = false, error = "Le quiz n’a pas pu être supprimé.", onConfirm = {}, onDismiss = {})
    }
}

@Preview
@Composable
private fun DeleteQuizDialogProgressPreview() {
    PlantaludumTheme { DeleteQuizDialog("Alpine flowers", isDeleting = true, error = null, onConfirm = {}, onDismiss = {}) }
}
