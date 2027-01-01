package org.plantaludum.mobileapp.features.search.presentation.search

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.QuizTab
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.authorClick
import org.plantaludum.mobileapp.features.explore.presentation.filters.QuizFilterButton
import org.plantaludum.mobileapp.features.explore.presentation.filters.QuizFilterSheet
import org.plantaludum.mobileapp.features.explore.presentation.filters.label
import org.plantaludum.mobileapp.features.search.presentation.search.components.QuizSearchBar
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_reset
import plantaludum.shared.generated.resources.filters_show_all
import plantaludum.shared.generated.resources.search_cd_back
import plantaludum.shared.generated.resources.search_error
import plantaludum.shared.generated.resources.search_error_network
import plantaludum.shared.generated.resources.search_error_timeout
import plantaludum.shared.generated.resources.search_filtered_empty
import plantaludum.shared.generated.resources.search_invitation
import plantaludum.shared.generated.resources.search_loading
import plantaludum.shared.generated.resources.search_no_result
import plantaludum.shared.generated.resources.search_retry
import plantaludum.shared.generated.resources.search_segment_people
import plantaludum.shared.generated.resources.search_segment_quiz
import plantaludum.shared.generated.resources.search_segment_species
import plantaludum.shared.generated.resources.search_too_short

/** Number of trailing items within which reaching the end triggers the next page. */
private const val LOAD_MORE_THRESHOLD = 3

internal const val SEARCH_LIST_TAG = "search-list"
internal const val SEARCH_BACK_TAG = "search-back"
internal const val SEARCH_BAR_TAG = "search-bar"

@Composable
fun SearchScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onShowAllQuizzes: () -> Unit = {},
    onQuizClick: (String) -> Unit = {},
    onAuthorClick: (authorId: String, authorName: String) -> Unit = { _, _ -> },
    onSpeciesClick: (taxonId: String) -> Unit = {},
    viewModel: SearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SearchScreen(
        state = state,
        onAction = { action ->
            // Navigation belongs to the caller; the rest is state.
            when (action) {
                is SearchAction.OnQuizClick -> onQuizClick(action.quizId)
                is SearchAction.OnAuthorClick -> onAuthorClick(action.authorId, action.authorName)
                is SearchAction.OnSpeciesClick -> onSpeciesClick(action.taxonId)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
        onBack = onBack,
        onShowAllQuizzes = onShowAllQuizzes,
        scrollToTopEvents = viewModel.scrollToTopEvents,
    )
}

/**
 * Search screen, opened from Explore: back control, search field, scope segments (Quiz active, Species/People inert) and the
 * result list reusing the Explorer [QuizCard].
 *
 * The field is [QuizSearchBar] (Figma `522:9181` resting state, plus a clear button and a focus
 * treatment added in round 4 of the user feedback of 2026-12-06); see its KDoc for the rationale.
 */
@Composable
fun SearchScreen(
    state: SearchState,
    onAction: (SearchAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onShowAllQuizzes: () -> Unit = {},
    scrollToTopEvents: Flow<Unit> = emptyFlow(),
) {
    val listState = rememberLazyListState()

    // Saved, so that the keyboard does not open again when the user returns from a quiz or from another tab.
    val barFocus = remember { FocusRequester() }
    var hasTakenFocus by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (hasTakenFocus) return@LaunchedEffect
        hasTakenFocus = true
        barFocus.requestFocus()
    }

    // A new term or a filter/sort change restarts the list at the top. This is a one-shot event,
    // not an effect keyed on the term: the screen comes back into composition when the user
    // returns from a quiz detail, and an effect keyed on the unchanged term would run again and
    // drop the scroll position that the list state restored.
    LaunchedEffect(scrollToTopEvents) {
        scrollToTopEvents.collect { listState.scrollToItem(0) }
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
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SearchField(
                query = state.query,
                onQueryChange = { onAction(SearchAction.OnQueryChange(it)) },
                activeFilterCount = state.activeFilterCount,
                sortLabel = state.filters.sort.label(),
                onFilterClick = { onAction(SearchAction.OnOpenFilters) },
                onBack = onBack,
                barFocus = barFocus,
                // The touch target of the back control has its own margin around the icon.
                modifier = Modifier.padding(start = 4.dp, end = 16.dp),
            )
            SearchScopeSegments(Modifier.padding(horizontal = 16.dp))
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
                        actionLabel = if (state.isFiltered) {
                            stringResource(Res.string.filters_show_all)
                        } else {
                            null
                        },
                        onAction = onShowAllQuizzes,
                    )

                state.isEmpty && state.isFiltered -> MessageState(
                    message = stringResource(
                        Res.string.search_filtered_empty,
                        state.term ?: state.normalizedQuery,
                    ),
                    actionLabel = stringResource(Res.string.filters_reset),
                    onAction = { onAction(SearchAction.OnResetFilters) },
                )

                state.isEmpty -> MessageState(
                    stringResource(Res.string.search_no_result, state.term ?: state.normalizedQuery)
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().testTag(SEARCH_LIST_TAG),
                ) {
                    items(state.quizzes, key = { it.id }) { quiz ->
                        QuizCard(
                            quiz = quiz,
                            isFavorite = quiz.id in state.favoriteIds,
                            onToggleFavorite = { onAction(SearchAction.OnToggleFavorite(quiz)) },
                            onQuizClick = { onAction(SearchAction.OnQuizClick(quiz.id)) },
                            onAuthorClick = quiz.authorClick { id, name -> onAction(SearchAction.OnAuthorClick(id, name)) },
                            onSpeciesClick = { onAction(SearchAction.OnSpeciesClick(it)) },
                        )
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

    if (state.isFilterSheetOpen) {
        QuizFilterSheet(
            filters = state.filters,
            availableSorts = QuizFilters.availableSorts(QuizTab.SEARCH),
            canFilterMine = state.canFilterMine,
            onOriginChange = { onAction(SearchAction.OnOriginChange(it)) },
            onSortChange = { onAction(SearchAction.OnSortChange(it)) },
            onReset = { onAction(SearchAction.OnResetFilters) },
            onDismiss = { onAction(SearchAction.OnDismissFilters) },
        )
    }
}

/**
 * Field row: the back control, the search bar ([QuizSearchBar], user feedback 2026-12-06 rounds 3–4) and the filter
 * entry point with its active-count badge.
 */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    activeFilterCount: Int,
    sortLabel: String,
    onFilterClick: () -> Unit,
    onBack: () -> Unit,
    barFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag(SEARCH_BACK_TAG)) {
            Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.search_cd_back))
        }
        QuizSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            modifier = Modifier.weight(1f).focusRequester(barFocus).testTag(SEARCH_BAR_TAG),
        )
        QuizFilterButton(
            activeCount = activeFilterCount,
            sortLabel = sortLabel,
            onClick = onFilterClick,
            modifier = Modifier.size(56.dp)
        )
        ConnectionStatusIcon()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchScopeSegments(modifier: Modifier = Modifier) {
    // Quiz is the only shipped scope; Species and People are visible but inert, as on the
    // Figma screen 522:8880.
    val options: List<Pair<StringResource, Boolean>> = listOf(
        Res.string.search_segment_quiz to true,
        Res.string.search_segment_species to false,
        Res.string.search_segment_people to false,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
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
private fun MessageState(
    message: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null) {
                Spacer(Modifier.height(12.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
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
            if (actionLabel != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onAction) {
                    Text(actionLabel)
                }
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
        QuizSpecies("4QHKG", "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
        QuizSpecies("3J3SK", "Bellis perennis L.", "Pâquerette", null, null, null),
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
