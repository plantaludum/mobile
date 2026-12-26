package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.DeleteQuizDialog
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizDeleteError
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.delete_quiz_error
import plantaludum.shared.generated.resources.delete_quiz_error_network

/** A deletion that waits for its confirmation, is being sent, or failed. */
data class QuizDeletion(
    val quizId: String,
    val quizName: String,
    val isDeleting: Boolean = false,
    val error: QuizDeleteError? = null,
)

@Composable
fun QuizDeletionDialog(deletion: QuizDeletion, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DeleteQuizDialog(
        quizName = deletion.quizName,
        isDeleting = deletion.isDeleting,
        error = when (deletion.error) {
            QuizDeleteError.NO_CONNECTION -> stringResource(Res.string.delete_quiz_error_network)
            QuizDeleteError.OTHER -> stringResource(Res.string.delete_quiz_error)
            null -> null
        },
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}
