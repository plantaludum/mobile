package org.plantaludum.mobileapp.features.`quiz-play`.presentation.games

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.Plus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.auth.components.AvatarButton
import org.plantaludum.mobileapp.core.auth.components.accountAvatarUrl
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.ScrollToTopEffect
import org.plantaludum.mobileapp.core.ui.components.PhotoCredit
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsButton
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsSheet
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.photoCredit
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.FavoritesSection
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.FirstQuizInvitation
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.RecentQuizRow
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components.ResumeCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.detail_not_found
import plantaludum.shared.generated.resources.detail_play_needs_connection
import plantaludum.shared.generated.resources.games_message_retry
import plantaludum.shared.generated.resources.games_recent_title
import plantaludum.shared.generated.resources.feed_cd_menu
import plantaludum.shared.generated.resources.games_title

internal const val GAMES_AVATAR_TAG = "games-avatar"
internal const val GAMES_MENU_TAG = "games-menu"
internal const val GAMES_CREATE_TAG = "games-create"
internal const val GAMES_LIST_TAG = "games-list"

/**
 * Games tab. The navigation belongs to the caller: [onQuizClick] opens the detail of a favorite or
 * of a recent quiz, [onResumeGame] and [onStartGame] open the game screen, and the settings of a
 * recent quiz are shown by the shell, over this screen.
 */
@Composable
fun GamesScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onMenuClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onQuizClick: (quizId: String) -> Unit = {},
    onCreateQuizClick: () -> Unit = {},
    onExploreClick: () -> Unit = {},
    onResumeGame: (quizId: String, settings: GameSettings, gameId: String) -> Unit = { _, _, _ -> },
    onStartGame: (quizId: String, settings: GameSettings) -> Unit = { _, _ -> },
    scrollToTopRequests: Flow<Unit> = emptyFlow(),
    viewModel: GamesViewModel = koinViewModel(),
    timeProvider: TimeProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnResumeGame by rememberUpdatedState(onResumeGame)
    val currentOnStartGame by rememberUpdatedState(onStartGame)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is GamesEvent.ResumeGame -> currentOnResumeGame(event.quizId, event.settings, event.gameId)
                is GamesEvent.StartGame -> currentOnStartGame(event.quizId, event.settings)
            }
        }
    }
    // Read again at each return to the screen, so that "Today" does not outlive midnight in the background.
    var now by remember { mutableLongStateOf(timeProvider.nowMillis()) }
    LifecycleResumeEffect(timeProvider) {
        now = timeProvider.nowMillis()
        onPauseOrDispose { }
    }
    GamesScreen(
        state = state,
        onAction = { action ->
            when (action) {
                is GamesAction.OnFavoriteClick -> onQuizClick(action.quizId)
                is GamesAction.OnRecentQuizClick -> onQuizClick(action.quizId)
                GamesAction.OnFavoritesClick -> onFavoritesClick()
                GamesAction.OnMenuClick -> onMenuClick()
                GamesAction.OnProfileClick -> onProfileClick()
                GamesAction.OnCreateQuizClick -> onCreateQuizClick()
                GamesAction.OnExploreClick -> onExploreClick()
                else -> viewModel.onAction(action)
            }
        },
        nowEpochMillis = now,
        contentPadding = contentPadding,
        avatarUrl = accountAvatarUrl(),
        scrollToTopRequests = scrollToTopRequests,
    )
}

/**
 * Games screen (Figma `1064:6371`, and `1077:6421` when nothing was played). The photos of the
 * favorites and of the recent quizzes are too small for a credit, so "Photo credits" lists them at
 * the end of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    state: GamesState,
    onAction: (GamesAction) -> Unit,
    nowEpochMillis: Long,
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
    /** The avatar of the signed-in account, shown on the avatar button. */
    avatarUrl: String? = null,
    scrollToTopRequests: Flow<Unit> = emptyFlow(),
) {
    val listState = rememberLazyListState()
    ScrollToTopEffect(scrollToTopRequests) { listState.animateScrollToItem(0) }
    val snackbars = remember { SnackbarHostState() }
    val message = state.message
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        val text = getString(
            when (message) {
                GamesMessage.QUIZ_GONE -> Res.string.detail_not_found
                GamesMessage.NEEDS_CONNECTION -> Res.string.detail_play_needs_connection
                GamesMessage.TRY_AGAIN -> Res.string.games_message_retry
            },
        )
        // Cleared only afterwards: clearing changes the key of this effect, which would cancel the snackbar.
        snackbars.showSnackbar(text)
        onAction(GamesAction.OnMessageShown)
    }
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val canCreate = state.profile != null

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar through contentPadding; the top bar handles the top inset.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.games_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(GamesAction.OnMenuClick) }, modifier = Modifier.testTag(GAMES_MENU_TAG)) {
                        Icon(imageVector = Lucide.Menu, contentDescription = stringResource(Res.string.feed_cd_menu))
                    }
                },
                actions = {
                    ConnectionStatusIcon()
                    AvatarButton(
                        profile = state.profile,
                        avatarUrl = avatarUrl,
                        onClick = { onAction(GamesAction.OnProfileClick) },
                        modifier = Modifier.padding(end = 16.dp).testTag(GAMES_AVATAR_TAG),
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        floatingActionButton = {
            // Creating a quiz needs an account, and this screen never invites a guest to sign in.
            if (canCreate) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(GamesAction.OnCreateQuizClick) },
                    icon = { Icon(Lucide.Plus, contentDescription = null) },
                    text = { Text(stringResource(Res.string.create_menu_quiz)) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag(GAMES_CREATE_TAG),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag(GAMES_LIST_TAG),
            // The room under the last item lets it scroll clear of the creation button.
            contentPadding = PaddingValues(top = 8.dp, bottom = if (canCreate) FAB_CLEARANCE else 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            state.gameInProgress?.let { game ->
                item(key = "resume") {
                    ResumeCard(
                        game = game,
                        isChecking = state.isResuming,
                        onClick = { onAction(GamesAction.OnResumeClick) },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
                    )
                }
            }
            if (state.showsInvitation) {
                item(key = "invitation") {
                    FirstQuizInvitation(
                        onExplore = { onAction(GamesAction.OnExploreClick) },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
                    )
                }
            }
            if (state.favorites.isNotEmpty()) {
                item(key = "favorites") {
                    FavoritesSection(
                        favorites = state.favorites,
                        onTitleClick = { onAction(GamesAction.OnFavoritesClick) },
                        onFavoriteClick = { onAction(GamesAction.OnFavoriteClick(it)) },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }
            if (state.recentQuizzes.isNotEmpty()) {
                item(key = "recent-title") { SectionTitle(stringResource(Res.string.games_recent_title)) }
                items(state.recentQuizzes, key = { "recent-${it.quizId}" }) { recent ->
                    RecentQuizRow(
                        recent = recent,
                        day = formatter.relativeDay(recent.endedAt, nowEpochMillis),
                        isLoading = state.loadingQuizId == recent.quizId,
                        onClick = { onAction(GamesAction.OnRecentQuizClick(recent.quizId)) },
                        onReplay = { onAction(GamesAction.OnReplayClick(recent.quizId)) },
                    )
                }
            }
            if (state.photoCredits.isNotEmpty()) {
                item(key = "credits") { PhotoCreditsButton(onClick = { showCredits = true }) }
            }
        }
    }
    if (showCredits) {
        PhotoCreditsSheet(
            credits = state.photoCredits.map { PhotoCredit(it.quizName, photoCredit(it.photo)) },
            onDismiss = { showCredits = false },
        )
    }
}

/** Height of the creation button and of its margins, kept free under the last item. */
private val FAB_CLEARANCE = 96.dp

private fun previewPhoto(id: Long) = PlantPhoto(id, "https://example.org/$id.jpg", "Adrian Matala", "CC_BY_NC")

private val previewProfile = UserProfile("alex", "Alex Martin", "alex", null, null, "Alex", "Martin")

private val previewFormatter = object : LocaleFormatter {
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = ""
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        2L -> RelativeDay.Weekday("Lundi")
        else -> RelativeDay.Date("3 mars 2026")
    }
}

private val previewState = GamesState(
    areGamesLoaded = true,
    profile = previewProfile,
    gameInProgress = GameInProgress(
        gameId = "g1", quizId = "q1", quizName = "Plantes médicinales", questionNumber = 3, questionCount = 16,
        settings = GameSettings.Level(GameLevel.INTERMEDIATE), photo = previewPhoto(1),
    ),
    favorites = listOf(
        FavoriteCard("q1", "Plantes médicinales", 8, previewPhoto(2)),
        FavoriteCard("q2", "Fleurs des Alpes", 10, previewPhoto(3)),
        FavoriteCard("q3", "Arbres des parcs", 12, photo = null),
    ),
    recentQuizzes = listOf(
        RecentQuiz("g2", "q4", "Fleurs des champs", 0, GameSettings.Level(GameLevel.INTERMEDIATE), 13, 16, previewPhoto(4)),
        RecentQuiz("g3", "q1", "Plantes médicinales", 1, GameSettings.Level(GameLevel.DISCOVERY), 16, 16, previewPhoto(5)),
        RecentQuiz("g4", "q2", "Fleurs des Alpes", 2, GameSettings.Level(GameLevel.EXPERT), 9, 20, previewPhoto(6)),
        RecentQuiz(
            "g5", "q5", "Un quiz au nom assez long pour passer à la ligne", 3,
            GameSettings.Custom(GameRules(6, 2, NameDisplay.COMMON, timeLimited = true)), 4, 12, photo = null,
        ),
    ),
    loadingQuizId = "q2",
)

@Preview
@Composable
private fun GamesPreview() {
    PlantaludumTheme { GamesScreen(previewState, onAction = {}, nowEpochMillis = 0, formatter = previewFormatter) }
}

@Preview
@Composable
private fun GamesNothingPlayedPreview() {
    PlantaludumTheme {
        GamesScreen(GamesState(areGamesLoaded = true, profile = previewProfile), onAction = {}, nowEpochMillis = 0, formatter = previewFormatter)
    }
}

@Preview
@Composable
private fun GamesGuestFirstGamePreview() {
    PlantaludumTheme {
        GamesScreen(
            state = GamesState(areGamesLoaded = true, gameInProgress = previewState.gameInProgress, isResuming = true),
            onAction = {},
            nowEpochMillis = 0,
            formatter = previewFormatter,
        )
    }
}
