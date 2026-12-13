package org.plantaludum.mobileapp.features.`species-select`.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchError
import org.plantaludum.mobileapp.features.`species-select`.presentation.components.SpecieCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.select_add_action
import plantaludum.shared.generated.resources.select_add_action_none
import plantaludum.shared.generated.resources.select_cancel_action
import plantaludum.shared.generated.resources.select_capacity_reached
import plantaludum.shared.generated.resources.select_empty
import plantaludum.shared.generated.resources.select_error_auth
import plantaludum.shared.generated.resources.select_error_network
import plantaludum.shared.generated.resources.select_error_server
import plantaludum.shared.generated.resources.select_error_unknown
import plantaludum.shared.generated.resources.select_instruction
import plantaludum.shared.generated.resources.select_load_more_error
import plantaludum.shared.generated.resources.select_prompt
import plantaludum.shared.generated.resources.select_remaining_slots
import plantaludum.shared.generated.resources.select_retry
import plantaludum.shared.generated.resources.select_search_label
import plantaludum.shared.generated.resources.select_title

/** Loads the next page when the last card is this close to the bottom of the list. */
private const val LOAD_MORE_THRESHOLD = 1

/**
 * The species-adding screen. "Add" hands the selection to [onConfirmed]; "Cancel", the back
 * arrow and the system back leave without a result.
 */
@Composable
fun SpeciesSelectScreenRoot(
    excludedTaxonIds: List<String>,
    remainingSlots: Int,
    contentPadding: PaddingValues = PaddingValues(),
    onConfirmed: (List<SpeciesCandidate>) -> Unit = {},
    onCancel: () -> Unit = {},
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
    SpeciesSelectScreen(state = state, onAction = viewModel::onAction, contentPadding = contentPadding)
}

/**
 * Figma `469:6166`. Deviations from the mockup are deliberate (spec 008): checkboxes instead of
 * radio buttons, no card of the draft shown or pre-selected, and the selection count on "Add".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesSelectScreen(
    state: SpeciesSelectState,
    onAction: (SpeciesSelectAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        // Same inset handling as the creation form: the shell bottom bar is already in contentPadding.
        modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.select_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(SpeciesSelectAction.OnCancel) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        val density = LocalDensity.current
        var actionBarHeight by remember { mutableStateOf(0.dp) }
        Box(Modifier.fillMaxSize().padding(innerPadding).imePadding()) {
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
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = { onAction(SpeciesSelectAction.OnQueryChange(it)) },
            label = { Text(stringResource(Res.string.select_search_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        Text(
            text = stringResource(Res.string.select_instruction),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        CapacityMessage(state)
        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Says how many species can still be added, so that disabled cards are not a mystery. */
@Composable
private fun CapacityMessage(state: SpeciesSelectState) {
    val left = state.remainingSlots - state.selected.size
    val text = if (left <= 0) {
        stringResource(Res.string.select_capacity_reached)
    } else {
        pluralStringResource(Res.plurals.select_remaining_slots, left, left)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (left <= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Results(
    state: SpeciesSelectState,
    onAction: (SpeciesSelectAction) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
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
    Row(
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
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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
