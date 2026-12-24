package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.list_loading_more
import plantaludum.shared.generated.resources.list_next_page_error
import plantaludum.shared.generated.resources.profile_retry

const val LIST_LOADING_TAG = "list-loading"
const val LIST_RETRY_TAG = "list-retry"
const val LIST_NEXT_PAGE_RETRY_TAG = "list-next-page-retry"
const val LIST_NEXT_PAGE_LOADING_TAG = "list-next-page-loading"

/** Items left under the last visible one when the next page is asked for. */
private const val NEXT_PAGE_THRESHOLD = 5

/** The first page of a list is loading. [label] is what a screen reader announces. */
@Composable
fun ListLoading(label: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.testTag(LIST_LOADING_TAG).semantics { contentDescription = label })
    }
}

/** A text in place of a list, with an optional action under it: an error with "Retry", or an empty state. */
@Composable
fun ListMessage(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionTag: String = LIST_RETRY_TAG,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null) {
            Button(onClick = onAction, modifier = Modifier.testTag(actionTag)) { Text(actionLabel) }
        }
    }
}

/** The end of a paged list while its next page loads, or after it failed. Draws nothing otherwise. */
@Composable
fun NextPageFooter(isLoading: Boolean, hasFailed: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    when {
        hasFailed -> Row(
            modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.list_next_page_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry, modifier = Modifier.testTag(LIST_NEXT_PAGE_RETRY_TAG)) {
                Text(stringResource(Res.string.profile_retry))
            }
        }
        isLoading -> {
            val label = stringResource(Res.string.list_loading_more)
            Box(modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp).testTag(LIST_NEXT_PAGE_LOADING_TAG).semantics { contentDescription = label },
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

/** Calls [onNearEnd] each time the list shows one of its last items, so that the caller loads the next page. */
@Composable
fun OnNearEndOfList(state: LazyListState, onNearEnd: () -> Unit) {
    val currentOnNearEnd by rememberUpdatedState(onNearEnd)
    val isNearEnd by remember(state) {
        derivedStateOf {
            val layout = state.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            layout.totalItemsCount > 0 && last >= layout.totalItemsCount - 1 - NEXT_PAGE_THRESHOLD
        }
    }
    // Keyed on the item count too: a page that leaves the end in view must ask for the following one.
    val itemCount by remember(state) { derivedStateOf { state.layoutInfo.totalItemsCount } }
    LaunchedEffect(isNearEnd, itemCount) {
        if (isNearEnd) currentOnNearEnd()
    }
}
