package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Trash2
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.components.SpeciesDetailCard
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizDeletionDialog
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizzesChangedResult
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.presentation.feed.ErrorState
import org.plantaludum.mobileapp.features.explore.presentation.feed.LoadingState
import org.plantaludum.mobileapp.features.explore.presentation.feed.MessageState
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.FavoriteButton
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.OfficialBadge
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizSpeciesCard
import org.plantaludum.mobileapp.features.explore.presentation.feed.feedErrorMessage
import org.plantaludum.mobileapp.features.explore.presentation.feed.toFeedError
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_action_start
import plantaludum.shared.generated.resources.detail_by_author
import plantaludum.shared.generated.resources.detail_cd_more_actions
import plantaludum.shared.generated.resources.quiz_action_delete
import plantaludum.shared.generated.resources.quiz_action_edit
import plantaludum.shared.generated.resources.detail_play_needs_connection
import plantaludum.shared.generated.resources.detail_not_found
import plantaludum.shared.generated.resources.detail_species_count
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.feed_cd_open_author_profile

@Composable
fun QuizDetailScreenRoot(
    quizId: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onPlay: () -> Unit = {},
    onAuthorClick: (authorId: String, authorName: String) -> Unit = { _, _ -> },
    onSpeciesClick: (taxonId: String) -> Unit = {},
    onEdit: () -> Unit = {},
    onDeleted: (quizName: String) -> Unit = {},
    /** Saved state of this screen's navigation entry, where the edit form says that it saved the quiz. */
    changedResult: SavedStateHandle? = null,
    viewModel: QuizDetailViewModel = koinViewModel(key = "quiz-detail-$quizId", parameters = { parametersOf(quizId) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentOnPlay by rememberUpdatedState(onPlay)
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    if (changedResult != null) {
        val changed by changedResult.getStateFlow(QuizzesChangedResult.CHANGED, false).collectAsStateWithLifecycle()
        LaunchedEffect(changed) {
            if (!changed) return@LaunchedEffect
            changedResult[QuizzesChangedResult.CHANGED] = false
            viewModel.onAction(QuizDetailAction.OnQuizChanged)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                QuizDetailEvent.OpenGameSettings -> currentOnPlay()
                QuizDetailEvent.ShowConnectionNeeded -> snackbarHostState.showSnackbar(getString(Res.string.detail_play_needs_connection))
                is QuizDetailEvent.Deleted -> currentOnDeleted(event.quizName)
            }
        }
    }
    QuizDetailScreen(
        state = state,
        onAction = { action ->
            when (action) {
                QuizDetailAction.OnBack -> onBack()
                QuizDetailAction.OnEditClick -> onEdit()
                is QuizDetailAction.OnAuthorClick -> onAuthorClick(action.authorId, action.authorName)
                is QuizDetailAction.OnSpeciesClick -> onSpeciesClick(action.taxonId)
                else -> viewModel.onAction(action)
            }
        },
        snackbarHostState = snackbarHostState,
        contentPadding = contentPadding,
    )
}

/**
 * Quiz detail (Figma `890:4537`): title, author or official badge, species count, the species
 * with their images, and "Start a game" at the bottom. The trailing app-bar icon `97:2812` opens
 * the menu of the author, and is drawn on their own quiz only.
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
                    ConnectionStatusIcon()
                    if (header != null) {
                        FavoriteButton(isFavorite = header.isFavorite, onClick = { onAction(QuizDetailAction.OnToggleFavorite) })
                    }
                    if (state is QuizDetailState.Content && state.isOwn) {
                        AuthorMenu(
                            onEdit = { onAction(QuizDetailAction.OnEditClick) },
                            onDelete = { onAction(QuizDetailAction.OnDeleteClick) },
                        )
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
                        SpeciesDetailCard(
                            species = species,
                            formatter = formatter,
                            onNamesClick = { onAction(QuizDetailAction.OnSpeciesClick(species.taxonId)) },
                        )
                    }
                }
                is QuizDetailState.Snapshot -> SpeciesList(
                    speciesCount = state.quiz.species.size,
                    onPlay = { onAction(QuizDetailAction.OnPlayClick) },
                ) {
                    items(state.quiz.species, key = { it.taxonId }) { species ->
                        QuizSpeciesCard(
                            species = species,
                            modifier = Modifier.padding(vertical = 12.dp),
                            onNamesClick = { onAction(QuizDetailAction.OnSpeciesClick(species.taxonId)) },
                        )
                    }
                }
            }
        }
        (state as? QuizDetailState.Content)?.deletion?.let { deletion ->
            QuizDeletionDialog(
                deletion = deletion,
                onConfirm = { onAction(QuizDetailAction.OnDeleteConfirmed) },
                onDismiss = { onAction(QuizDetailAction.OnDeleteDismissed) },
            )
        }
    }
}

const val QUIZ_DETAIL_AUTHOR_TAG = "quiz_detail_author"
const val QUIZ_DETAIL_MENU_TAG = "quiz_detail_menu"
const val QUIZ_DETAIL_EDIT_TAG = "quiz_detail_edit"
const val QUIZ_DETAIL_DELETE_TAG = "quiz_detail_delete"

/** "Edit" and "Delete" of the author of the quiz. */
@Composable
private fun AuthorMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag(QUIZ_DETAIL_MENU_TAG)) {
            Icon(Lucide.EllipsisVertical, contentDescription = stringResource(Res.string.detail_cd_more_actions))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.quiz_action_edit)) },
                leadingIcon = { Icon(Lucide.Pencil, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEdit()
                },
                modifier = Modifier.testTag(QUIZ_DETAIL_EDIT_TAG).semantics { role = Role.Button },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.quiz_action_delete)) },
                leadingIcon = { Icon(Lucide.Trash2, contentDescription = null) },
                onClick = {
                    expanded = false
                    onDelete()
                },
                modifier = Modifier.testTag(QUIZ_DETAIL_DELETE_TAG).semantics { role = Role.Button },
            )
        }
    }
}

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
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Room for the play button, so the last species is never hidden behind it.
            contentPadding = PaddingValues(bottom = PLAY_AREA_HEIGHT, top = 16.dp),
        ) {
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
