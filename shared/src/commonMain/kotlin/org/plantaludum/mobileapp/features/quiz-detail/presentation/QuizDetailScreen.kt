package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.components.SpeciesDetailCard
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.presentation.feed.ErrorState
import org.plantaludum.mobileapp.features.explore.presentation.feed.LoadingState
import org.plantaludum.mobileapp.features.explore.presentation.feed.MessageState
import org.plantaludum.mobileapp.features.explore.presentation.feed.OfflineBanner
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.FavoriteButton
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.OfficialBadge
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizSpeciesCard
import org.plantaludum.mobileapp.features.explore.presentation.feed.feedErrorMessage
import org.plantaludum.mobileapp.features.explore.presentation.feed.toFeedError
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_action_start
import plantaludum.shared.generated.resources.detail_by_author
import plantaludum.shared.generated.resources.detail_play_needs_connection
import plantaludum.shared.generated.resources.detail_not_found
import plantaludum.shared.generated.resources.detail_species_count
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.feed_cd_open_author_profile
import plantaludum.shared.generated.resources.feed_offline

@Composable
fun QuizDetailScreenRoot(
    quizId: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onPlay: () -> Unit = {},
    onAuthorClick: (authorId: String, authorName: String) -> Unit = { _, _ -> },
    viewModel: QuizDetailViewModel = koinViewModel(key = "quiz-detail-$quizId", parameters = { parametersOf(quizId) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentOnPlay by rememberUpdatedState(onPlay)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                QuizDetailEvent.OpenGameSettings -> currentOnPlay()
                QuizDetailEvent.ShowConnectionNeeded -> snackbarHostState.showSnackbar(getString(Res.string.detail_play_needs_connection))
            }
        }
    }
    QuizDetailScreen(
        state = state,
        onAction = { action ->
            when (action) {
                QuizDetailAction.OnBack -> onBack()
                is QuizDetailAction.OnAuthorClick -> onAuthorClick(action.authorId, action.authorName)
                else -> viewModel.onAction(action)
            }
        },
        snackbarHostState = snackbarHostState,
        contentPadding = contentPadding,
    )
}

/**
 * Quiz detail (Figma `890:4537`): title, author or official badge, species count, the species
 * with their images, and "Start a game" at the bottom. The trailing app-bar icon `97:2812` is not
 * drawn (out of scope); the heart is the only action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizDetailScreen(
    state: QuizDetailState,
    onAction: (QuizDetailAction) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    val header = state.header()
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding).nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumTopAppBar(
                title = {
                    Column {
                        Text(header?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        when {
                            header?.isOfficial == true -> OfficialBadge()
                            header?.author != null -> AuthorLine(
                                author = header.author,
                                onClick = header.authorId?.let { id -> { onAction(QuizDetailAction.OnAuthorClick(id, header.author)) } },
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(QuizDetailAction.OnBack) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
                    }
                },
                actions = {
                    if (header != null) {
                        FavoriteButton(isFavorite = header.isFavorite, onClick = { onAction(QuizDetailAction.OnToggleFavorite) })
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (state) {
                QuizDetailState.Loading -> LoadingState()
                QuizDetailState.NotFound -> NotFound(onBack = { onAction(QuizDetailAction.OnBack) })
                is QuizDetailState.Error -> ErrorState(feedErrorMessage(state.error.toFeedError())) { onAction(QuizDetailAction.OnRetry) }
                is QuizDetailState.Content -> SpeciesList(
                    speciesCount = state.detail.species.size,
                    onPlay = { onAction(QuizDetailAction.OnPlayClick) },
                ) {
                    items(state.displayedSpecies, key = { it.taxonId }) { species ->
                        SpeciesDetailCard(species, formatter)
                    }
                }
                is QuizDetailState.Snapshot -> SpeciesList(
                    speciesCount = state.quiz.species.size,
                    onPlay = { onAction(QuizDetailAction.OnPlayClick) },
                    banner = stringResource(Res.string.feed_offline),
                ) {
                    items(state.quiz.species, key = { it.taxonId }) { species ->
                        QuizSpeciesCard(species, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
        }
    }
}

const val QUIZ_DETAIL_AUTHOR_TAG = "quiz_detail_author"

/**
 * "By {author}": a text button that opens the profile of the author with [onClick], plain text
 * without, which is the case of the offline detail of a favorite saved without the author id.
 */
@Composable
private fun AuthorLine(author: String, onClick: (() -> Unit)?) {
    val openProfile = stringResource(Res.string.feed_cd_open_author_profile, author)
    Text(
        text = stringResource(Res.string.detail_by_author, author),
        style = MaterialTheme.typography.bodyMedium,
        color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        // A Material text button is 40 dp high and would not fit under the title in the collapsed
        // bar: the text keeps its height and `clickable` extends the touch area around it.
        modifier = Modifier.testTag(QUIZ_DETAIL_AUTHOR_TAG).then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button, onClick = onClick).clearAndSetSemantics { contentDescription = openProfile }
            } else {
                Modifier
            },
        ),
    )
}

private data class DetailHeader(val title: String, val author: String?, val authorId: String?, val isOfficial: Boolean, val isFavorite: Boolean)

private fun QuizDetailState.header(): DetailHeader? = when (this) {
    is QuizDetailState.Content -> DetailHeader(detail.name, detail.authorName, detail.authorId, detail.isOfficial, isFavorite)
    is QuizDetailState.Snapshot -> quiz.header(isFavorite)
    else -> null
}

private fun Quiz.header(isFavorite: Boolean) = DetailHeader(name, authorName, authorId, isOfficial, isFavorite)

@Composable
private fun SpeciesList(
    speciesCount: Int,
    onPlay: () -> Unit,
    banner: String? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Room for the play button, so the last species is never hidden behind it.
            contentPadding = PaddingValues(bottom = PLAY_AREA_HEIGHT, top = 16.dp),
        ) {
            banner?.let { item { OfflineBanner(it) } }
            item {
                Text(
                    text = pluralStringResource(Res.plurals.detail_species_count, speciesCount, speciesCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            content()
        }
        PlayButton(onPlay, Modifier.align(Alignment.BottomCenter))
    }
}

private val PLAY_AREA_HEIGHT = 93.dp

@Composable
private fun PlayButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PLAY_AREA_HEIGHT)
            .background(Brush.verticalGradient(
                listOf(Color.Transparent, MaterialTheme.colorScheme.surface),
                startY = 1f,
                endY = 100f
            ))
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
    ) {
        Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.detail_action_start))
        }
    }
}

@Composable
private fun NotFound(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.height(120.dp)) { MessageState(stringResource(Res.string.detail_not_found)) }
        Button(onClick = onBack) { Text(stringResource(Res.string.favorites_cd_back)) }
    }
}
