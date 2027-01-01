package org.plantaludum.mobileapp.features.`species-select`.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.ui.components.PlantaludumSearchBar
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError
import org.plantaludum.mobileapp.features.`species-select`.presentation.components.PhotoToggle
import org.plantaludum.mobileapp.features.`species-select`.presentation.components.SpecieCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.select_add_action
import plantaludum.shared.generated.resources.select_add_action_none
import plantaludum.shared.generated.resources.select_cancel_action
import plantaludum.shared.generated.resources.select_empty
import plantaludum.shared.generated.resources.select_error_auth
import plantaludum.shared.generated.resources.select_error_network
import plantaludum.shared.generated.resources.select_error_server
import plantaludum.shared.generated.resources.select_error_unknown
import plantaludum.shared.generated.resources.select_load_more_error
import plantaludum.shared.generated.resources.select_prompt
import plantaludum.shared.generated.resources.select_quiz_full
import plantaludum.shared.generated.resources.select_retry
import plantaludum.shared.generated.resources.select_search_label

/** Loads the next page when the last card is this close to the bottom of the list. */
private const val LOAD_MORE_THRESHOLD = 1

/**
 * The species-adding screen. "Add" hands the selection to [onConfirmed]; "Cancel" and the system
 * back leave without a result. [onSpeciesClick] opens the page of a species over this screen,
 * which keeps its search and its selection.
 */
@Composable
fun SpeciesSelectScreenRoot(
    excludedTaxonIds: List<String>,
    remainingSlots: Int,
    contentPadding: PaddingValues = PaddingValues(),
    onConfirmed: (List<SpeciesCandidate>) -> Unit = {},
    onCancel: () -> Unit = {},
    onSpeciesClick: (taxonId: String) -> Unit = {},
    viewModel: SpeciesSelectViewModel = koinViewModel { parametersOf(excludedTaxonIds, remainingSlots) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SpeciesSelectEvent.Confirmed -> onConfirmed(event.species)
                SpeciesSelectEvent.Cancelled -> onCancel()
            }
        }
    }
    SpeciesSelectScreen(
        state = state,
        onAction = { action ->
            when (action) {
                is SpeciesSelectAction.OnSpeciesDetailClick -> onSpeciesClick(action.taxonId)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Figma `469:6166`: a search bar with no app bar, the "Photo" toggle, the cards and the action bar.
 * Deviations from the mockup are deliberate: checkboxes instead of radio buttons, one photo per card,
 * no card of the draft shown or pre-selected, and the selection count on "Add".
 */
@Composable
fun SpeciesSelectScreen(
    state: SpeciesSelectState,
    onAction: (SpeciesSelectAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        // contentPadding holds the system bottom inset, because the shell shows no navigation bar here.
        // Consuming it keeps imePadding from adding that height again when the keyboard opens.
        modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        val density = LocalDensity.current
        var actionBarHeight by remember { mutableStateOf(0.dp) }
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding(),
        ) {
            Column(Modifier.fillMaxSize()) {
                SearchHeader(state, onAction)
                Results(state, onAction, bottomPadding = actionBarHeight, modifier = Modifier.weight(1f))
            }
            ActionBar(
                state = state,
                onAction = onAction,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { actionBarHeight = with(density) { it.height.toDp() } },
            )
        }
    }
}

@Composable
private fun SearchHeader(state: SpeciesSelectState, onAction: (SpeciesSelectAction) -> Unit) {
    val label = stringResource(Res.string.select_search_label)
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        PlantaludumSearchBar(
            query = state.query,
            onQueryChange = { onAction(SpeciesSelectAction.OnQueryChange(it)) },
            placeholder = label,
            contentDescription = label,
            modifier = Modifier.fillMaxWidth(),
        )
        // The height is reserved, so that the list does not move when a search starts or ends.
        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(2.dp)) {
            if (state.isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxSize())
        }
        PhotoToggle(
            checked = state.showPhotos,
            onToggle = { onAction(SpeciesSelectAction.OnTogglePhotos) },
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun Results(
    state: SpeciesSelectState,
    onAction: (SpeciesSelectAction) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // Saved, so that a configuration change keeps the scroll position and only a new first page resets it.
    var scrolledGeneration by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(state.resultsGeneration) {
        if (state.resultsGeneration != scrolledGeneration) {
            listState.scrollToItem(0)
            scrolledGeneration = state.resultsGeneration
        }
    }
    val shouldLoadMore by remember(state.results.size, state.hasMore) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            state.hasMore && lastVisible >= listState.layoutInfo.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore, state.results.size) {
        snapshotFlow { shouldLoadMore }
            .distinctUntilChanged()
            .collect { if (it) onAction(SpeciesSelectAction.OnLoadMore) }
    }

    when {
        state.term == null -> CenteredMessage(stringResource(Res.string.select_prompt), modifier)
        state.error != null && state.results.isEmpty() -> ErrorMessage(state.error, onAction, modifier)
        state.isEmptyResult -> CenteredMessage(stringResource(Res.string.select_empty, state.term), modifier)
        else -> LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(state.results, key = { it.taxonId }) { candidate ->
                SpecieCard(
                    candidate = candidate,
                    selected = candidate.taxonId in state.selectedIds,
                    enabled = state.isSelectable(candidate),
                    onToggle = { onAction(SpeciesSelectAction.OnToggle(candidate)) },
                    onDetailClick = { onAction(SpeciesSelectAction.OnSpeciesDetailClick(candidate.taxonId)) },
                    showPhoto = state.showPhotos,
                )
            }
            item(key = "footer") { Footer(state, onAction) }
        }
    }
}

@Composable
private fun Footer(state: SpeciesSelectState, onAction: (SpeciesSelectAction) -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        when {
            state.isLoadingMore -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            state.loadMoreError -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(Res.string.select_load_more_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { onAction(SpeciesSelectAction.OnRetry) }) { Text(stringResource(Res.string.select_retry)) }
            }
        }
    }
}

@Composable
private fun CenteredMessage(text: String, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorMessage(error: SpeciesSearchError, onAction: (SpeciesSelectAction) -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(error.message()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // Retrying cannot repair an expired session: the user has to sign in again.
        if (error != SpeciesSearchError.Auth) {
            TextButton(onClick = { onAction(SpeciesSelectAction.OnRetry) }) { Text(stringResource(Res.string.select_retry)) }
        }
    }
}

/** "Add (n)" and "Cancel" on one row, on a gradient over the end of the list (Figma `469:6166`). */
@Composable
private fun ActionBar(state: SpeciesSelectState, onAction: (SpeciesSelectAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MaterialTheme.colorScheme.surface),
                    startY = 1f,
                    endY = 100f,
                ),
            )
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Says why the other cards are disabled.
        if (state.isAtCapacity) {
            Text(
                text = stringResource(Res.string.select_quiz_full),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        ActionButtons(state, onAction)
    }
}

@Composable
private fun ActionButtons(state: SpeciesSelectState, onAction: (SpeciesSelectAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        val count = state.selected.size
        Button(
            onClick = { onAction(SpeciesSelectAction.OnConfirm) },
            enabled = state.canConfirm,
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            modifier = Modifier.weight(1f),
        ) {
            val label = if (count == 0) {
                stringResource(Res.string.select_add_action_none)
            } else {
                pluralStringResource(Res.plurals.select_add_action, count, count)
            }
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { onAction(SpeciesSelectAction.OnCancel) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
            )
        ) {
            Text(stringResource(Res.string.select_cancel_action), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun SpeciesSearchError.message(): StringResource = when (this) {
    SpeciesSearchError.Network -> Res.string.select_error_network
    SpeciesSearchError.Server -> Res.string.select_error_server
    SpeciesSearchError.Auth -> Res.string.select_error_auth
    SpeciesSearchError.Validation, SpeciesSearchError.Unknown -> Res.string.select_error_unknown
}
