package org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.quiz_action_delete
import plantaludum.shared.generated.resources.quiz_action_edit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A row whose swipe toward the end calls [onEdit] and toward the start [onDelete], when it is
 * released past half of the width. The row always comes back to its place. [content] must apply
 * the modifier it receives to the row, which offers the same two actions to a screen reader.
 *
 * `SwipeToDismissBox` does not fit: it settles off screen, a short fling is enough to dismiss it,
 * and its veto callback is deprecated and runs before the finger is lifted.
 */
@Composable
internal fun SwipeActionsBox(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (rowModifier: Modifier) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val currentOnEdit by rememberUpdatedState(onEdit)
    val currentOnDelete by rememberUpdatedState(onDelete)
    var width by remember { mutableIntStateOf(0) }
    // In pixels, positive toward the end of the screen.
    var swiped by remember { mutableFloatStateOf(0f) }
    var springBack by remember { mutableStateOf<Job?>(null) }
    val editLabel = stringResource(Res.string.quiz_action_edit)
    val deleteLabel = stringResource(Res.string.quiz_action_delete)

    Box(
        modifier
            .onSizeChanged { width = it.width }
            .draggable(
                state = rememberDraggableState { delta -> swiped = (swiped + delta).coerceIn(-width.toFloat(), width.toFloat()) },
                orientation = Orientation.Horizontal,
                reverseDirection = LocalLayoutDirection.current == LayoutDirection.Rtl,
                onDragStarted = { springBack?.cancel() },
                onDragStopped = {
                    val released = swiped
                    springBack = scope.launch { animate(initialValue = released, targetValue = 0f) { value, _ -> swiped = value } }
                    if (abs(released) > width / 2f) {
                        if (released > 0) currentOnEdit() else currentOnDelete()
                    }
                },
            ),
    ) {
        val direction by remember { derivedStateOf { swiped.compareTo(0f) } }
        if (direction != 0) SwipeBackground(isEdit = direction > 0, label = if (direction > 0) editLabel else deleteLabel, Modifier.matchParentSize())
        Box(Modifier.offset { IntOffset(swiped.roundToInt(), 0) }) {
            content(
                Modifier.semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(editLabel) { currentOnEdit(); true },
                        CustomAccessibilityAction(deleteLabel) { currentOnDelete(); true },
                    )
                },
            )
        }
    }
}

@Composable
private fun SwipeBackground(isEdit: Boolean, label: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (isEdit) colors.onSurface else colors.onError
    Row(
        modifier = modifier
            .background(if (isEdit) colors.surfaceContainerHighest else colors.error)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, if (isEdit) Alignment.Start else Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (isEdit) Lucide.Pencil else Lucide.Trash2, contentDescription = null, tint = contentColor)
        Text(label, color = contentColor, style = MaterialTheme.typography.labelLarge)
    }
}
