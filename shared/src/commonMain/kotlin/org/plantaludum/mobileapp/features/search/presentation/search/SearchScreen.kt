package org.plantaludum.mobileapp.features.search.presentation.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Filter
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.search_cd_bar
import plantaludum.shared.generated.resources.search_cd_clear
import plantaludum.shared.generated.resources.search_cd_filter
import plantaludum.shared.generated.resources.search_error
import plantaludum.shared.generated.resources.search_error_network
import plantaludum.shared.generated.resources.search_error_timeout
import plantaludum.shared.generated.resources.search_invitation
import plantaludum.shared.generated.resources.search_loading
import plantaludum.shared.generated.resources.search_no_result
import plantaludum.shared.generated.resources.search_placeholder
import plantaludum.shared.generated.resources.search_retry
import plantaludum.shared.generated.resources.search_segment_people
import plantaludum.shared.generated.resources.search_segment_quiz
import plantaludum.shared.generated.resources.search_segment_species
import plantaludum.shared.generated.resources.search_too_short

/** Number of trailing items within which reaching the end triggers the next page. */
private const val LOAD_MORE_THRESHOLD = 3

@Composable
fun SearchScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SearchScreen(
        state = state,
        onAction = viewModel::onAction,
        contentPadding = contentPadding,
    )
}

/**
 * EXP-02A search tab: search field, scope segments (Quiz active, Species/People inert) and the
 * result list reusing the Explorer [QuizCard].
 *
 * Implementation note (plan, T093): Material3's `SearchBar` in 1.11.0-alpha07 is an expanding
 * container driven by `SearchBarState` whose purpose is to host the results inside itself; it
 * cannot host the persistent field + segments + separate result list the spec describes, so the
 * planned fallback (`OutlinedTextField` + leading search / trailing clear icons) is used — same
 * behaviour, stable API, no experimental opt-in for the field itself.
 */
@Composable
fun SearchScreen(
    state: SearchState,
    onAction: (SearchAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val listState = rememberLazyListState()

    // A new term replaces the list and restarts it at the top for that term (US2 #6).
    LaunchedEffect(state.term) {
        if (state.term != null) listState.scrollToItem(0)
    }

    // Infinite scroll: ask for the next page shortly before the end of the loaded list.
    val shouldLoadMore by remember(state.quizzes.size, state.page, state.endReached) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= listState.layoutInfo.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore, state.quizzes.size, state.endReached) {
        snapshotFlow { shouldLoadMore }
            .distinctUntilChanged()
            .collect { if (it) onAction(SearchAction.OnLoadMore) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchField(
                query = state.query,
                onQueryChange = { onAction(SearchAction.OnQueryChange(it)) },
            )
            SearchScopeSegments()
        }

        Box(Modifier.fillMaxSize()) {
            when {
                state.isInvitation -> MessageState(stringResource(Res.string.search_invitation))

                state.isTooShort -> MessageState(stringResource(Res.string.search_too_short))

                state.isFirstPageLoading -> LoadingState()

                state.error != null && state.quizzes.isEmpty() ->
                    ErrorState(
                        message = searchErrorMessage(state.error),
                        onRetry = { onAction(SearchAction.OnRetry) },
                    )

                state.isEmpty -> MessageState(
                    stringResource(Res.string.search_no_result, state.term ?: state.normalizedQuery)
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.quizzes, key = { it.id }) { quiz ->
                        QuizCard(quiz = quiz)
                    }

                    if (state.isLoadingMore) {
                        item { PageLoadingFooter() }
                    }

                    if (state.loadMoreError) {
                        item {
                            PageErrorFooter(
                                message = stringResource(Res.string.search_error),
                                retryLabel = stringResource(Res.string.search_retry),
                                onRetry = { onAction(SearchAction.OnRetry) },
                            )
                        }
                    }

                    if (state.endReached && state.quizzes.isNotEmpty()) {
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val barLabel = stringResource(Res.string.search_cd_bar)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = barLabel },
            placeholder = {
                Text(
                    text = stringResource(Res.string.search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(imageVector = Lucide.Search, contentDescription = null)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Lucide.X,
                            contentDescription = stringResource(Res.string.search_cd_clear),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        // The mock's filter icon stays visible but inert: filters are EXP-03 (Q6=A).
        IconButton(onClick = {}, enabled = false) {
            Icon(
                imageVector = Lucide.Filter,
                contentDescription = stringResource(Res.string.search_cd_filter),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchScopeSegments() {
    // Quiz is the only scope EXP-02A delivers; Species (EXP-02B) and People (out of MVP)
    // are visible but inert, as on the Figma screen 522:8880.
    val options: List<Pair<StringResource, Boolean>> = listOf(
        Res.string.search_segment_quiz to true,
        Res.string.search_segment_species to false,
        Res.string.search_segment_people to false,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        val modifiers = listOf(
            Modifier.weight(0.9f),
            Modifier.weight(0.9f),
            Modifier.weight(1f),
        )
        options.forEachIndexed { index, (label, active) ->
            ToggleButton(
                checked = active,
                onCheckedChange = { },
                enabled = active,
                modifier = modifiers[index].semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) {
                Text(
                    text = stringResource(label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.search_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MessageState(message: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRetry) {
                Text(stringResource(Res.string.search_retry))
            }
        }
    }
}

@Composable
private fun PageLoadingFooter() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PageErrorFooter(message: String, retryLabel: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(12.dp))
        Button(onClick = onRetry) {
            Text(retryLabel)
        }
    }
}

@Composable
private fun searchErrorMessage(error: SearchError): String = when (error) {
    SearchError.NO_INTERNET -> stringResource(Res.string.search_error_network)
    SearchError.TIMEOUT -> stringResource(Res.string.search_error_timeout)
    SearchError.SERVER, SearchError.UNKNOWN -> stringResource(Res.string.search_error)
}

@Preview
@Composable
fun SearchScreenPreview() {
    val species = listOf(
        QuizSpecies(1, "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
        QuizSpecies(2, "Bellis perennis L.", "Pâquerette", null, null, null),
    )
    SearchScreen(
        state = SearchState(
            query = "flore",
            term = "flore",
            quizzes = List(2) { Quiz(id = it.toString(), name = "Flore du printemps", species = species) },
            hasLoaded = true,
            endReached = true,
        ),
        onAction = {},
    )
}
