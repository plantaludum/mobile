package org.plantaludum.mobileapp.features.explore.presentation.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.auth.components.AvatarButton
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.QuizTab
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import org.plantaludum.mobileapp.features.explore.presentation.filters.QuizFilterButton
import org.plantaludum.mobileapp.features.explore.presentation.filters.QuizFilterResetAction
import org.plantaludum.mobileapp.features.explore.presentation.filters.QuizFilterSheet
import org.plantaludum.mobileapp.features.explore.presentation.filters.label
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_menu
import plantaludum.shared.generated.resources.feed_empty
import plantaludum.shared.generated.resources.feed_error
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.feed_error_timeout
import plantaludum.shared.generated.resources.feed_filtered_empty
import plantaludum.shared.generated.resources.feed_filters_identification
import plantaludum.shared.generated.resources.feed_filters_quiz
import plantaludum.shared.generated.resources.feed_filters_species
import plantaludum.shared.generated.resources.feed_loading
import plantaludum.shared.generated.resources.feed_offline
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.feed_tab_explore
import plantaludum.shared.generated.resources.filters_reset
import plantaludum.shared.generated.resources.filters_show_all

/** Number of trailing items within which reaching the end triggers the next page. */
private const val LOAD_MORE_THRESHOLD = 3

@Composable
fun FeedScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onProfileClick: () -> Unit = {},
    viewModel: FeedViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FeedScreen(
        state = state,
        onAction = { action ->
            // Navigation belongs to the caller; the rest is state.
            if (action is FeedAction.OnProfileClick) onProfileClick()
            else viewModel.onAction(action)
        },
        contentPadding = contentPadding,
        scrollToTopEvents = viewModel.scrollToTopEvents,
    )
}

@Composable
fun FeedScreen(
    state: FeedState,
    onAction: (FeedAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    scrollToTopEvents: Flow<Unit> = emptyFlow(),
) {
    // Collapses to the small height while scrolled, expands again only at the top.
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()

    // A filter/tri change or a reset restarts the list at the top (FR-008).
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
            .collect { if (it) onAction(FeedAction.OnLoadMore) }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar via contentPadding; the top inset is
        // handled by LargeTopAppBar's own windowInsets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeTopAppBar(
                title = {
                    // EXP-01 only ships the Quiz segment; the title is externalized.
                    Text(stringResource(Res.string.feed_tab_explore))
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(FeedAction.OnMenuClick) }) {
                        Icon(
                            imageVector = Lucide.Menu,
                            contentDescription = stringResource(Res.string.feed_cd_menu)
                        )
                    }
                },
                actions = {
                    // Reset first so it stays reachable outside the sheet while scrolling.
                    // Neither action depends on the profile: the avatar's `if` below is isolated.
                    if (state.isFiltered) {
                        QuizFilterResetAction(
                            onClick = { onAction(FeedAction.OnResetFilters) },
                        )
                    }
                    QuizFilterButton(
                        activeCount = state.activeFilterCount,
                        sortLabel = state.filters.sort.label(),
                        onClick = { onAction(FeedAction.OnOpenFilters) },
                    )
                    if (state.profile != null) {
                        AvatarButton(
                            avatarImageUrl = null,
                            avatarFallback = state.profile.initials(),
                            onClick = { onAction(FeedAction.OnProfileClick) },
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading && state.quizzes.isEmpty() ->
                    LoadingState()

                state.error != null && state.quizzes.isEmpty() ->
                    ErrorState(
                        message = feedErrorMessage(state.error),
                        onRetry = { onAction(FeedAction.OnRetry) },
                        actionLabel = if (state.isFiltered) {
                            stringResource(Res.string.filters_show_all)
                        } else {
                            null
                        },
                        onAction = { onAction(FeedAction.OnShowAllQuizzes) },
                    )

                state.isEmpty && state.isFiltered ->
                    MessageState(
                        message = stringResource(Res.string.feed_filtered_empty),
                        actionLabel = stringResource(Res.string.filters_reset),
                        onAction = { onAction(FeedAction.OnResetFilters) },
                    )

                state.isEmpty ->
                    MessageState(stringResource(Res.string.feed_empty))

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // A reload keeps the previous list on screen; a thin bar says it is busy.
                    if (state.isReloadingWithList) {
                        item {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }

                    item { FeedFilters() }

                    if (state.isFromCache) {
                        item { OfflineBanner(stringResource(Res.string.feed_offline)) }
                    }

                    items(state.quizzes, key = { it.id }) { quiz ->
                        QuizCard(quiz = quiz)
                    }

                    if (state.isLoadingMore) {
                        item { PageLoadingFooter() }
                    }

                    if (state.loadMoreError) {
                        item {
                            PageErrorFooter(
                                message = stringResource(Res.string.feed_error),
                                retryLabel = stringResource(Res.string.feed_retry),
                                onRetry = { onAction(FeedAction.OnRetry) },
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
            defaultFilters = QuizFilters.ExploreDefault,
            availableSorts = QuizFilters.availableSorts(QuizTab.EXPLORE),
            canFilterMine = state.canFilterMine,
            onOriginChange = { onAction(FeedAction.OnOriginChange(it)) },
            onSortChange = { onAction(FeedAction.OnSortChange(it)) },
            onReset = { onAction(FeedAction.OnResetFilters) },
            onDismiss = { onAction(FeedAction.OnDismissFilters) },
        )
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(Res.string.feed_loading),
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
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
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
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRetry) {
                Text(stringResource(Res.string.feed_retry))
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
private fun OfflineBanner(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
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
private fun feedErrorMessage(error: FeedError): String = when (error) {
    FeedError.NO_INTERNET -> stringResource(Res.string.feed_error_network)
    FeedError.TIMEOUT -> stringResource(Res.string.feed_error_timeout)
    FeedError.SERVER, FeedError.UNKNOWN -> stringResource(Res.string.feed_error)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeedFilters() {
    val options = listOf(
        stringResource(Res.string.feed_filters_quiz),
        stringResource(Res.string.feed_filters_species),
        stringResource(Res.string.feed_filters_identification)
    )

    Row(
        Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(
            ButtonGroupDefaults.ConnectedSpaceBetween
        )
    ) {
        val modifiers = listOf(
            Modifier.weight(0.9f),
            Modifier.weight(0.9f),
            Modifier.weight(1f)
        )
        options.forEachIndexed { index, label ->
            // EXP-01 ships only the Quiz segment: the others are visible but inert.
            ToggleButton(
                checked = index == 0,
                onCheckedChange = { },
                enabled = index == 0,
                modifier = modifiers[index].semantics { role = Role.RadioButton },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
            ) {
                Text(label)
            }
        }
    }
}

@Preview
@Composable
fun FeedScreenPreview() {
    val species = listOf(
        QuizSpecies(1, "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
        QuizSpecies(2, "Bellis perennis L.", "Pâquerette", null, null, null),
    )
    FeedScreen(
        state = FeedState(
            quizzes = List(3) { Quiz(id = it.toString(), name = "Nom du quiz", species = species) },
            endReached = true,
            hasLoaded = true,
        ),
        onAction = {},
    )
}
