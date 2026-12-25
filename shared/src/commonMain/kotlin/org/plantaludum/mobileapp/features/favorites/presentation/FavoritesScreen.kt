package org.plantaludum.mobileapp.features.favorites.presentation

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.auth.components.AvatarButton
import org.plantaludum.mobileapp.core.auth.components.accountAvatarUrl
import org.plantaludum.mobileapp.features.explore.presentation.feed.ErrorState
import org.plantaludum.mobileapp.features.explore.presentation.feed.LoadingState
import org.plantaludum.mobileapp.features.explore.presentation.feed.MessageState
import org.plantaludum.mobileapp.features.explore.presentation.feed.PageErrorFooter
import org.plantaludum.mobileapp.features.explore.presentation.feed.PageLoadingFooter
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.authorClick
import org.plantaludum.mobileapp.features.explore.presentation.feed.feedErrorMessage
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.favorites_empty
import plantaludum.shared.generated.resources.favorites_title
import plantaludum.shared.generated.resources.feed_error
import plantaludum.shared.generated.resources.feed_retry

private const val LOAD_MORE_THRESHOLD = 3

@Composable
fun FavoritesScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onQuizClick: (String) -> Unit = {},
    onAuthorClick: (authorId: String, authorName: String) -> Unit = { _, _ -> },
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FavoritesScreen(
        state = state,
        onAction = { action ->
            when (action) {
                FavoritesAction.OnBack -> onBack()
                FavoritesAction.OnProfileClick -> onProfileClick()
                is FavoritesAction.OnQuizClick -> onQuizClick(action.quizId)
                is FavoritesAction.OnAuthorClick -> onAuthorClick(action.authorId, action.authorName)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
        avatarUrl = accountAvatarUrl(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    state: FavoritesState,
    onAction: (FavoritesAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    /** The avatar of the signed-in account, shown on the avatar button. */
    avatarUrl: String? = null,
) {
    val listState = rememberLazyListState()
    val visible = state.visibleQuizzes
    val shouldLoadMore by remember(visible.size, state.endReached) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= listState.layoutInfo.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore, visible.size, state.endReached) {
        snapshotFlow { shouldLoadMore }
            .distinctUntilChanged()
            .collect { if (it) onAction(FavoritesAction.OnLoadMore) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.favorites_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(FavoritesAction.OnBack) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
                    }
                },
                actions = {
                    ConnectionStatusIcon()
                    AvatarButton(
                        profile = state.profile,
                        avatarUrl = avatarUrl,
                        onClick = { onAction(FavoritesAction.OnProfileClick) },
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                state.isLoading && visible.isEmpty() -> LoadingState()
                state.error != null && visible.isEmpty() ->
                    ErrorState(feedErrorMessage(state.error)) { onAction(FavoritesAction.OnRetry) }
                state.isEmpty -> MessageState(stringResource(Res.string.favorites_empty))
                else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(visible, key = { it.id }) { quiz ->
                        QuizCard(
                            quiz = quiz,
                            isFavorite = quiz.id in state.favoriteIds,
                            onToggleFavorite = { onAction(FavoritesAction.OnToggleFavorite(quiz)) },
                            onQuizClick = { onAction(FavoritesAction.OnQuizClick(quiz.id)) },
                            onAuthorClick = quiz.authorClick { id, name -> onAction(FavoritesAction.OnAuthorClick(id, name)) },
                        )
                    }
                    if (state.isLoadingMore) item { PageLoadingFooter() }
                    if (state.loadMoreError) {
                        item {
                            PageErrorFooter(
                                message = stringResource(Res.string.feed_error),
                                retryLabel = stringResource(Res.string.feed_retry),
                                onRetry = { onAction(FavoritesAction.OnRetry) },
                            )
                        }
                    }
                }
            }
        }
    }
}
