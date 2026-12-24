package org.plantaludum.mobileapp.core.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Takes the horizontal drags that the content of a row leaves, so that they do not reach an
 * ancestor that reacts to them, as the navigation drawer of the shell does. A row lets a drag
 * through when it cannot scroll, because its content fits in its width. Put it on the row itself:
 * the scroll of the row is handled first and keeps the drags that it uses.
 */
fun Modifier.keepHorizontalDrags(): Modifier = pointerInput(Unit) {
    detectHorizontalDragGestures { change, _ -> change.consume() }
}
