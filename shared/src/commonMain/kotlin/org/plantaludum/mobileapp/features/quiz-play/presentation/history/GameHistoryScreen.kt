package org.plantaludum.mobileapp.features.`quiz-play`.presentation.history

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.ListMessage
import org.plantaludum.mobileapp.core.ui.components.NextPageFooter
import org.plantaludum.mobileapp.core.ui.components.OnNearEndOfList
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsButton
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsSheet
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePeriod
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGameGroup
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.PastGameRow
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.pastGameCredits
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.history_earlier_in_month
import plantaludum.shared.generated.resources.history_error
import plantaludum.shared.generated.resources.history_month_year
import plantaludum.shared.generated.resources.history_this_week
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_game_history_empty
import plantaludum.shared.generated.resources.profile_game_history_loading
import plantaludum.shared.generated.resources.profile_retry
import kotlin.time.Instant

internal const val HISTORY_LIST_TAG = "history-list"
internal const val HISTORY_EXPLORE_TAG = "history-explore"

/**
 * Game history of the signed-in user. The navigation belongs to the caller: [onQuizClick] opens
 * the detail of the quiz of a game, and [onExploreClick] the Explore tab.
 */
@Composable
fun GameHistoryScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onQuizClick: (quizId: String) -> Unit = {},
    onExploreClick: () -> Unit = {},
    viewModel: GameHistoryViewModel = koinViewModel(),
    timeProvider: TimeProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Read again at each return to the screen, so that "Today" and "This week" do not outlive a stay in the background.
    var now by remember { mutableLongStateOf(timeProvider.nowMillis()) }
    LifecycleResumeEffect(timeProvider, viewModel) {
        now = timeProvider.nowMillis()
        viewModel.onAction(GameHistoryAction.OnResume)
        onPauseOrDispose { }
    }
    GameHistoryScreen(
        state = state,
        onAction = { action ->
            when (action) {
                GameHistoryAction.OnBackClick -> onBack()
                GameHistoryAction.OnExploreClick -> onExploreClick()
                is GameHistoryAction.OnGameClick -> onQuizClick(action.quizId)
                else -> viewModel.onAction(action)
            }
        },
        nowEpochMillis = now,
        contentPadding = contentPadding,
    )
}

/**
 * Game history screen (mockup "Historique des parties"). The photos of the rows are too small for
 * a credit, so "Photo credits" lists them at the end of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameHistoryScreen(
    state: GameHistoryState,
    onAction: (GameHistoryAction) -> Unit,
    nowEpochMillis: Long,
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val credits = pastGameCredits(state.games)
    val listState = rememberLazyListState()
    OnNearEndOfList(listState) { onAction(GameHistoryAction.OnNearEnd) }

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar through contentPadding; the top bar handles the top inset.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.profile_game_history)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(GameHistoryAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.profile_cd_back))
                    }
                },
                actions = { ConnectionStatusIcon() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag(HISTORY_LIST_TAG),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
            when {
                state.isLoading -> item(key = "loading") { ListLoading(stringResource(Res.string.profile_game_history_loading)) }
                state.failure != null -> item(key = "error") {
                    ListMessage(
                        message = stringResource(
                            when (state.failure) {
                                LoadFailure.NO_CONNECTION -> Res.string.profile_error_network
                                LoadFailure.OTHER -> Res.string.history_error
                            },
                        ),
                        actionLabel = stringResource(Res.string.profile_retry),
                        onAction = { onAction(GameHistoryAction.OnRetryClick) },
                    )
                }
                state.isEmpty -> item(key = "empty") {
                    ListMessage(
                        message = stringResource(Res.string.profile_game_history_empty),
                        actionLabel = stringResource(Res.string.games_explore),
                        actionTag = HISTORY_EXPLORE_TAG,
                        onAction = { onAction(GameHistoryAction.OnExploreClick) },
                    )
                }
            }
            state.groups.forEachIndexed { index, group ->
                item(key = "period-$index") { SectionTitle(group.period.title(formatter)) }
                items(group.games, key = { it.gameId }) { game ->
                    PastGameRow(
                        game = game,
                        day = formatter.relativeDay(game.endedAt.toEpochMilliseconds(), nowEpochMillis),
                        showsPlantCount = true,
                        onClick = { onAction(GameHistoryAction.OnGameClick(game.quizId)) },
                    )
                }
            }
            if (state.isLoadingNextPage || state.hasNextPageFailed) {
                item(key = "next-page") {
                    NextPageFooter(
                        isLoading = state.isLoadingNextPage,
                        hasFailed = state.hasNextPageFailed,
                        onRetry = { onAction(GameHistoryAction.OnRetryNextPageClick) },
                    )
                }
            }
            if (credits.isNotEmpty()) item(key = "credits") { PhotoCreditsButton(onClick = { showCredits = true }) }
        }
    }
    if (showCredits) PhotoCreditsSheet(credits, onDismiss = { showCredits = false })
}

/** The title of a period. A month that is a title of its own starts with a capital, whatever the case of the language. */
@Composable
private fun GamePeriod.title(formatter: LocaleFormatter): String = when (this) {
    GamePeriod.ThisWeek -> stringResource(Res.string.history_this_week)
    is GamePeriod.EarlierThisMonth -> stringResource(Res.string.history_earlier_in_month, formatter.monthName(month))
    is GamePeriod.Month -> {
        val name = formatter.monthName(month).replaceFirstChar { it.titlecase() }
        if (year == null) name else stringResource(Res.string.history_month_year, name, year)
    }
}

private val previewFormatter = object : LocaleFormatter {
    private val months = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = months.getOrNull(month - 1).orEmpty()
    override fun languageName(code: String): String? = null
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        2L -> RelativeDay.Weekday("Lundi")
        else -> RelativeDay.Date("14 nov. 2026")
    }
}

private fun previewGame(id: String, name: String?, day: Long, settings: GameSettings, right: Int, questions: Int) = PastGame(
    gameId = id,
    quizId = "quiz-$id",
    quizName = name,
    photo = name?.let { PlantPhoto(0, "https://example.org/$id.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") },
    endedAt = Instant.fromEpochMilliseconds(day),
    settings = settings,
    plantCount = questions / 2,
    rightCount = right,
    questionCount = questions,
)

private val previewGroups = listOf(
    PastGameGroup(
        GamePeriod.ThisWeek,
        listOf(
            previewGame("1", "Fleurs des champs", 0, GameSettings.Level(GameLevel.EXPERT), 7, 8),
            previewGame("2", "Plantes médicinales", 1, GameSettings.Level(GameLevel.DISCOVERY), 16, 16),
        ),
    ),
    PastGameGroup(
        GamePeriod.EarlierThisMonth(12),
        listOf(previewGame("3", null, 2, GameSettings.Custom(GameRules(10, 2, NameDisplay.BOTH, false)), 9, 20)),
    ),
    PastGameGroup(GamePeriod.Month(11, null), listOf(previewGame("4", "Arbres des parcs", 3, GameSettings.Level(GameLevel.INTERMEDIATE), 1, 12))),
    PastGameGroup(GamePeriod.Month(12, 2025), listOf(previewGame("5", "Un quiz au nom assez long pour passer à la ligne", 3, GameSettings.Level(GameLevel.EXPERT), 5, 8))),
)

@Composable
private fun HistoryPreview(state: GameHistoryState) {
    PlantaludumTheme { GameHistoryScreen(state = state, onAction = {}, nowEpochMillis = 0, formatter = previewFormatter) }
}

@Preview
@Composable
private fun GameHistoryPreview() = HistoryPreview(GameHistoryState(groups = previewGroups, isLoading = false))

@Preview(locale = "fr")
@Composable
private fun GameHistoryFrenchPreview() = GameHistoryPreview()

@Preview
@Composable
private fun GameHistoryLoadingPreview() = HistoryPreview(GameHistoryState())

@Preview
@Composable
private fun GameHistoryEmptyPreview() = HistoryPreview(GameHistoryState(isLoading = false))

@Preview
@Composable
private fun GameHistoryNoConnectionPreview() = HistoryPreview(GameHistoryState(isLoading = false, failure = LoadFailure.NO_CONNECTION))

@Preview(locale = "fr")
@Composable
private fun GameHistoryErrorPreview() = HistoryPreview(GameHistoryState(isLoading = false, failure = LoadFailure.OTHER))

@Preview
@Composable
private fun GameHistoryNextPageLoadingPreview() =
    HistoryPreview(GameHistoryState(groups = previewGroups.take(1), isLoading = false, isLoadingNextPage = true))

@Preview
@Composable
private fun GameHistoryNextPageErrorPreview() =
    HistoryPreview(GameHistoryState(groups = previewGroups.take(1), isLoading = false, hasNextPageFailed = true))
