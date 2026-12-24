package org.plantaludum.mobileapp.features.profile.presentation

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import org.plantaludum.mobileapp.features.profile.domain.GuestFigures
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.presentation.components.AccountProfileContent
import org.plantaludum.mobileapp.features.profile.presentation.components.GuestProfileContent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_cd_settings
import kotlin.time.Instant

/**
 * Profile of the guest or of the signed-in user. [onOpenSettings] is the gear icon, and
 * [onOpenAccount] the "Edit my profile" button of a signed-in user. [onSignedIn] is called once a sign-in or a
 * sign-up started from the guest profile opened a session: the caller then rebuilds the main area.
 * The other callbacks are the ways out of the two sections of a signed-in user.
 */
@Composable
fun ProfileScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onSignedIn: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenMyQuizzes: () -> Unit = {},
    onOpenGameHistory: () -> Unit = {},
    onQuizClick: (quizId: String) -> Unit = {},
    onCreateQuizClick: () -> Unit = {},
    onExploreClick: () -> Unit = {},
    viewModel: ProfileViewModel = koinViewModel(),
    timeProvider: TimeProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ProfileEvent.SignedIn -> currentOnSignedIn()
            }
        }
    }
    // The week is computed again and the account is asked again at each return to the screen, so that
    // neither outlives a stay in the background.
    // The days of the past games are read against the same instant, taken again at each return.
    var now by remember { mutableLongStateOf(timeProvider.nowMillis()) }
    LifecycleResumeEffect(viewModel, timeProvider) {
        now = timeProvider.nowMillis()
        viewModel.onAction(ProfileAction.OnResume)
        onPauseOrDispose { }
    }
    ProfileScreen(
        state = state,
        onAction = { action ->
            when (action) {
                ProfileAction.OnBackClick -> onBack()
                ProfileAction.OnSettingsClick -> onOpenSettings()
                ProfileAction.OnEditProfileClick -> onOpenAccount()
                ProfileAction.OnMyQuizzesClick -> onOpenMyQuizzes()
                ProfileAction.OnGameHistoryClick -> onOpenGameHistory()
                is ProfileAction.OnQuizClick -> onQuizClick(action.quizId)
                ProfileAction.OnCreateQuizClick -> onCreateQuizClick()
                ProfileAction.OnExploreClick -> onExploreClick()
                else -> viewModel.onAction(action)
            }
        },
        nowEpochMillis = now,
        contentPadding = contentPadding,
    )
}

/**
 * Profile screen (Figma `1219:7040` for a guest, mockup "Profil · moi" for a signed-in user).
 * [nowEpochMillis] dates the past games of a signed-in user.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileState,
    onAction: (ProfileAction) -> Unit,
    nowEpochMillis: Long = 0,
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar through contentPadding; the top bar handles the top inset.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { onAction(ProfileAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.profile_cd_back))
                    }
                },
                actions = {
                    ConnectionStatusIcon()
                    IconButton(onClick = { onAction(ProfileAction.OnSettingsClick) }) {
                        Icon(Lucide.Settings, contentDescription = stringResource(Res.string.profile_cd_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        when (state) {
            is ProfileState.Guest -> GuestProfileContent(state, onAction, Modifier.padding(innerPadding))
            is ProfileState.Account -> AccountProfileContent(state, onAction, nowEpochMillis, formatter, Modifier.padding(innerPadding))
        }
    }
}

@Preview
@Composable
private fun GuestProfilePreview() {
    PlantaludumTheme {
        ProfileScreen(
            state = ProfileState.Guest(
                figures = GuestFigures(
                    finishedGames = 5,
                    week = listOf(0, 1, 0, 0, 2, 0, 0),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview(locale = "fr")
@Composable
private fun GuestProfileFrenchPreview() = GuestProfilePreview()

@Preview
@Composable
private fun GuestProfileWithoutGamePreview() {
    PlantaludumTheme {
        ProfileScreen(
            state = ProfileState.Guest(figures = GuestFigures(finishedGames = 0, week = List(7) { 0 })),
            onAction = {},
        )
    }
}

private val previewFigures = AccountFigures(memberSince = MemberSince.Weeks(3), finishedGames = 12, week = listOf(1, 0, 0, 2, 0, 0, 0))

private fun previewQuiz(id: String, name: String, visibility: QuizVisibility, hasPhoto: Boolean = true) = MyQuiz(
    id = id,
    name = name,
    plantCount = 7,
    photo = if (hasPhoto) MyQuizPhoto("https://example.org/$id.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") else null,
    visibility = visibility,
    updatedAt = null,
)

private fun previewGame(id: String, name: String?, settings: GameSettings, right: Int) = PastGame(
    gameId = id,
    quizId = "quiz-$id",
    quizName = name,
    photo = name?.let { PlantPhoto(0, "https://example.org/$id.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") },
    endedAt = Instant.fromEpochMilliseconds(0),
    settings = settings,
    plantCount = 4,
    rightCount = right,
    questionCount = 8,
)

private val previewMyQuizzes = ProfileSection.Loaded(
    MyQuizzesPreview(
        total = 4,
        quizzes = listOf(
            previewQuiz("1", "Fleurs des champs", QuizVisibility.PUBLIC),
            previewQuiz("2", "Un quiz au nom assez long pour passer à la ligne", QuizVisibility.PRIVATE, hasPhoto = false),
            previewQuiz("3", "Arbres des parcs", QuizVisibility.UNLISTED),
        ),
    ),
)

private val previewLastGames = ProfileSection.Loaded(
    listOf(
        previewGame("1", "Fleurs des champs", GameSettings.Level(GameLevel.EXPERT), 7),
        previewGame("2", null, GameSettings.Level(GameLevel.DISCOVERY), 8),
        previewGame("3", "Arbres des parcs", GameSettings.Level(GameLevel.INTERMEDIATE), 1),
    ),
)

@Composable
private fun AccountPreview(
    content: AccountContent,
    myQuizzes: ProfileSection<MyQuizzesPreview> = previewMyQuizzes,
    lastGames: ProfileSection<List<PastGame>> = previewLastGames,
) {
    PlantaludumTheme {
        ProfileScreen(
            state = ProfileState.Account(username = "alex", initials = "AM", content = content, myQuizzes = myQuizzes, lastGames = lastGames),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun AccountProfileEmptySectionsPreview() = AccountPreview(
    AccountContent.Loaded(previewFigures),
    myQuizzes = ProfileSection.Loaded(MyQuizzesPreview(total = 0, quizzes = emptyList())),
    lastGames = ProfileSection.Loaded(emptyList()),
)

@Preview(locale = "fr")
@Composable
private fun AccountProfileEmptySectionsFrenchPreview() = AccountProfileEmptySectionsPreview()

@Preview
@Composable
private fun AccountProfileLoadingSectionsPreview() =
    AccountPreview(AccountContent.Loaded(previewFigures), myQuizzes = ProfileSection.Loading, lastGames = ProfileSection.Loading)

@Preview
@Composable
private fun AccountProfileFailedSectionsPreview() =
    AccountPreview(AccountContent.Loaded(previewFigures), myQuizzes = ProfileSection.Failed, lastGames = ProfileSection.Failed)

@Preview
@Composable
private fun AccountProfilePreview() = AccountPreview(AccountContent.Loaded(previewFigures))

@Preview(locale = "fr")
@Composable
private fun AccountProfileFrenchPreview() = AccountProfilePreview()

@Preview
@Composable
private fun AccountProfileWithoutGamePreview() =
    AccountPreview(AccountContent.Loaded(AccountFigures(memberSince = MemberSince.Today, finishedGames = 0, week = List(7) { 0 })))

@Preview
@Composable
private fun AccountProfileStalePreview() =
    AccountPreview(AccountContent.Loaded(previewFigures.copy(memberSince = null, week = null), isStale = true))

@Preview
@Composable
private fun AccountProfileLoadingPreview() = AccountPreview(AccountContent.Loading)

@Preview
@Composable
private fun AccountProfileNoConnectionPreview() = AccountPreview(AccountContent.Error(AccountErrorKind.NO_CONNECTION))

@Preview(locale = "fr")
@Composable
private fun AccountProfileErrorPreview() = AccountPreview(AccountContent.Error(AccountErrorKind.OTHER))
