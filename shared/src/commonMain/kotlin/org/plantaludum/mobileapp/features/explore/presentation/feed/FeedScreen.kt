package org.plantaludum.mobileapp.features.explore.presentation.feed

import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
import androidx.compose.animation.core.animate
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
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
import org.plantaludum.mobileapp.core.auth.components.accountAvatarUrl
import org.plantaludum.mobileapp.core.ui.ScrollToTopEffect
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.CreationFabMenu
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.FavoritesShortcut
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.authorClick
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_menu
import plantaludum.shared.generated.resources.feed_empty
import plantaludum.shared.generated.resources.feed_error
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.feed_error_timeout
import plantaludum.shared.generated.resources.feed_filters_identification
import plantaludum.shared.generated.resources.feed_filters_quiz
import plantaludum.shared.generated.resources.feed_filters_species
import plantaludum.shared.generated.resources.feed_loading
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.feed_tab_explore

/** Number of trailing items within which reaching the end triggers the next page. */
private const val LOAD_MORE_THRESHOLD = 3

internal const val FEED_MENU_TAG = "feed-menu"
internal const val FEED_LIST_TAG = "feed-list"

@Composable
fun FeedScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onMenuClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onQuizClick: (String) -> Unit = {},
    onAuthorClick: (authorId: String, authorName: String) -> Unit = { _, _ -> },
    onCreateQuizClick: () -> Unit = {},
    scrollToTopRequests: Flow<Unit> = emptyFlow(),
    viewModel: FeedViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FeedScreen(
        state = state,
        onAction = { action ->
            // Navigation belongs to the caller; the rest is state.
            when (action) {
                FeedAction.OnMenuClick -> onMenuClick()
                FeedAction.OnProfileClick -> onProfileClick()
                FeedAction.OnFavoritesClick -> onFavoritesClick()
                is FeedAction.OnQuizClick -> onQuizClick(action.quizId)
                is FeedAction.OnAuthorClick -> onAuthorClick(action.authorId, action.authorName)
                FeedAction.OnCreateQuiz -> onCreateQuizClick()
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
        avatarUrl = accountAvatarUrl(),
        scrollToTopRequests = scrollToTopRequests,
    )
}

@Composable
fun FeedScreen(
    state: FeedState,
    onAction: (FeedAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    /** The avatar of the signed-in account, shown on the avatar button. */
    avatarUrl: String? = null,
    scrollToTopRequests: Flow<Unit> = emptyFlow(),
) {
    // Collapses to the small height while scrolled, expands again only at the top.
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    // Saved with the screen: the fresh list can arrive while another screen covers this one, and the
    // position restored on the way back would then point into the list that was replaced.
    var seenListResets by rememberSaveable { mutableIntStateOf(state.listResets) }
    LaunchedEffect(state.listResets) {
        if (seenListResets != state.listResets) {
            listState.scrollToItem(0)
            seenListResets = state.listResets
        }
    }

    ScrollToTopEffect(scrollToTopRequests) {
        listState.animateScrollToItem(0)
        // The top bar follows gestures only, so it would stay collapsed over the top of the list.
        val topBar = scrollBehavior.state
        topBar.contentOffset = 0f
        animate(initialValue = topBar.heightOffset, targetValue = 0f) { offset, _ -> topBar.heightOffset = offset }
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
                    // Only the Quiz segment is available; the title is externalized.
                    Text(stringResource(Res.string.feed_tab_explore))
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(FeedAction.OnMenuClick) }, modifier = Modifier.testTag(FEED_MENU_TAG)) {
                        Icon(
                            imageVector = Lucide.Menu,
                            contentDescription = stringResource(Res.string.feed_cd_menu)
                        )
                    }
                },
                actions = {
                    ConnectionStatusIcon()
                    AvatarButton(
                        profile = state.profile,
                        avatarUrl = avatarUrl,
                        onClick = { onAction(FeedAction.OnProfileClick) },
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        // Same rule as the avatar: an anonymous user has no creation entry and no sign-in prompt.
        val canCreate = state.profile != null
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // In the list the shortcut scrolls with the content; in the other states it stays on top,
                // so that the favorites remain reachable while the feed is loading, failed or offline.
                val showsList = state.quizzes.isNotEmpty() || !(state.isLoading || state.error != null || state.isEmpty)
                if (!showsList) FavoritesShortcut(onClick = { onAction(FeedAction.OnFavoritesClick) })
                when {
                    state.isLoading && state.quizzes.isEmpty() ->
                        LoadingState()

                    state.error != null && state.quizzes.isEmpty() ->
                        ErrorState(
                            message = feedErrorMessage(state.error),
                            onRetry = { onAction(FeedAction.OnRetry) },
                        )

                    state.isEmpty ->
                        MessageState(stringResource(Res.string.feed_empty))

                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().testTag(FEED_LIST_TAG),
                    ) {
                        item { FavoritesShortcut(onClick = { onAction(FeedAction.OnFavoritesClick) }) }
                        item { FeedFilters() }

                        items(state.quizzes, key = { it.id }) { quiz ->
                            QuizCard(
                                quiz = quiz,
                                isFavorite = quiz.id in state.favoriteIds,
                                onToggleFavorite = { onAction(FeedAction.OnToggleFavorite(quiz)) },
                                onQuizClick = { onAction(FeedAction.OnQuizClick(quiz.id)) },
                                onAuthorClick = quiz.authorClick { id, name -> onAction(FeedAction.OnAuthorClick(id, name)) },
                            )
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
                        // Room under the last card so that the FAB does not cover its heart.
                        if (canCreate) {
                            item { Spacer(Modifier.height(FAB_CLEARANCE)) }
                        }
                    }
                }
            }
            if (canCreate) CreationFabMenu(onCreateQuiz = { onAction(FeedAction.OnCreateQuiz) })
        }
    }
}

/** Height of the closed FAB (56 dp) plus its margins. */
private val FAB_CLEARANCE = 88.dp

@Composable
internal fun LoadingState() {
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
internal fun MessageState(message: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ErrorState(message: String, onRetry: () -> Unit) {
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
        }
    }
}

@Composable
internal fun PageLoadingFooter() {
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
internal fun PageErrorFooter(message: String, retryLabel: String, onRetry: () -> Unit) {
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
internal fun feedErrorMessage(error: FeedError): String = when (error) {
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
            // Only the Quiz segment is available: the others are visible but inert.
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
        QuizSpecies("4QHKG", "Papaver dubium L.", "Petit coquelicot", null, "GBIF", "CC BY 4.0"),
        QuizSpecies("3J3SK", "Bellis perennis L.", "Pâquerette", null, null, null),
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
