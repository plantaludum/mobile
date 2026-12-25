package org.plantaludum.mobileapp.features.profile.presentation.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsButton
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsSheet
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.profile.domain.MemberSince
import org.plantaludum.mobileapp.features.profile.domain.PublicQuiz
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPage
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPhoto
import org.plantaludum.mobileapp.features.profile.presentation.AccountErrorKind
import org.plantaludum.mobileapp.features.profile.presentation.AccountFigures
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.profile.presentation.components.Figures
import org.plantaludum.mobileapp.features.profile.presentation.components.LoadError
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_LOADING_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.ProfileHero
import org.plantaludum.mobileapp.features.profile.presentation.components.QuizCarouselCard
import org.plantaludum.mobileapp.features.profile.presentation.components.SectionLink
import org.plantaludum.mobileapp.features.profile.presentation.components.SectionLoading
import org.plantaludum.mobileapp.features.profile.presentation.components.SectionMessage
import org.plantaludum.mobileapp.features.profile.presentation.components.memberSinceText
import org.plantaludum.mobileapp.features.profile.presentation.contentOrNull
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_account_gone
import plantaludum.shared.generated.resources.profile_back
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_loading
import plantaludum.shared.generated.resources.profile_public_quizzes
import plantaludum.shared.generated.resources.profile_public_quizzes_count
import plantaludum.shared.generated.resources.profile_public_quizzes_empty
import plantaludum.shared.generated.resources.profile_public_quizzes_error
import plantaludum.shared.generated.resources.profile_public_quizzes_loading
import plantaludum.shared.generated.resources.profile_retry

internal const val USER_PROFILE_GONE_TAG = "user-profile-gone"
internal const val USER_PROFILE_GONE_BACK_TAG = "user-profile-gone-back"
internal const val USER_PROFILE_QUIZZES_TITLE_TAG = "user-profile-quizzes-title"
internal const val USER_PROFILE_QUIZZES_LOADING_TAG = "user-profile-quizzes-loading"
internal const val USER_PROFILE_QUIZZES_RETRY_TAG = "user-profile-quizzes-retry"

/**
 * Profile of the account [userId], for a guest and for a signed-in user alike. [username] is the
 * name that was tapped. [onOpenPublicQuizzes] gets the name the server gave, which may differ.
 */
@Composable
fun UserProfileScreenRoot(
    userId: String,
    username: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onOpenPublicQuizzes: (username: String) -> Unit = {},
    onQuizClick: (quizId: String) -> Unit = {},
    viewModel: UserProfileViewModel = koinViewModel(key = "user-profile-$userId", parameters = { parametersOf(userId, username) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    UserProfileScreen(
        state = state,
        onAction = { action ->
            when (action) {
                UserProfileAction.OnBackClick -> onBack()
                UserProfileAction.OnPublicQuizzesClick -> onOpenPublicQuizzes(state.username)
                is UserProfileAction.OnQuizClick -> onQuizClick(action.quizId)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * User profile screen (mockup "Profil · autre utilisateur"). It has no way to the settings, to the
 * account or to anything private: the top bar holds the back arrow alone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    state: UserProfileState,
    onAction: (UserProfileAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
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
                    IconButton(onClick = { onAction(UserProfileAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.profile_cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        if (state.isNotFound) {
            AccountGone(onBack = { onAction(UserProfileAction.OnBackClick) }, modifier = Modifier.padding(innerPadding))
        } else {
            UserProfileContent(state, onAction, Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun UserProfileContent(state: UserProfileState, onAction: (UserProfileAction) -> Unit, modifier: Modifier = Modifier) {
    val figures = state.figures
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val credits = state.photoCredits
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileHero(
            name = state.username,
            caption = (figures as? UserFigures.Loaded)?.figures?.memberSince?.let { memberSinceText(it) },
            avatarUrl = state.avatarUrl,
        ) {
            Text(
                text = state.initial,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (figures) {
            UserFigures.Loading -> {
                val loading = stringResource(Res.string.profile_loading)
                CircularProgressIndicator(
                    modifier = Modifier.padding(top = 24.dp).testTag(PROFILE_LOADING_TAG).semantics { contentDescription = loading },
                )
            }
            is UserFigures.Error -> LoadError(figures.kind, onRetry = { onAction(UserProfileAction.OnRetryClick) })
            is UserFigures.Loaded -> Figures(figures.figures)
            UserFigures.NotFound -> Unit
        }
        PublicQuizzesSection(
            section = state.quizzes,
            canOpen = state.canOpenPublicQuizzes,
            onTitleClick = { onAction(UserProfileAction.OnPublicQuizzesClick) },
            onQuizClick = { onAction(UserProfileAction.OnQuizClick(it)) },
            onRetry = { onAction(UserProfileAction.OnRetryQuizzesClick) },
        )
        // The photos of the carousel are too small for a credit, so one entry lists them all.
        if (credits.isNotEmpty()) {
            PhotoCreditsButton(onClick = { showCredits = true }, modifier = Modifier.align(Alignment.Start))
        }
    }
    if (showCredits) PhotoCreditsSheet(credits, onDismiss = { showCredits = false })
}

/**
 * "Public quizzes" of the account: the number in the title once it is known, over the latest
 * quizzes in a row of Material cards. The title opens the Public quizzes screen when [canOpen].
 */
@Composable
private fun PublicQuizzesSection(
    section: ProfileSection<PublicQuizPage>,
    canOpen: Boolean,
    onTitleClick: () -> Unit,
    onQuizClick: (quizId: String) -> Unit,
    onRetry: () -> Unit,
) {
    val page = section.contentOrNull()
    val title = if (page == null) stringResource(Res.string.profile_public_quizzes)
    else stringResource(Res.string.profile_public_quizzes_count, page.total)
    Column(Modifier.fillMaxWidth()) {
        if (canOpen) {
            SectionLink(title = title, onClick = onTitleClick, modifier = Modifier.testTag(USER_PROFILE_QUIZZES_TITLE_TAG))
        } else {
            SectionTitle(
                title = title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(USER_PROFILE_QUIZZES_TITLE_TAG).heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
        }
        when {
            section is ProfileSection.Loading ->
                SectionLoading(stringResource(Res.string.profile_public_quizzes_loading), USER_PROFILE_QUIZZES_LOADING_TAG)
            page == null -> SectionMessage(stringResource(Res.string.profile_public_quizzes_error)) {
                OutlinedButton(onClick = onRetry, modifier = Modifier.testTag(USER_PROFILE_QUIZZES_RETRY_TAG)) {
                    Text(stringResource(Res.string.profile_retry))
                }
            }
            page.quizzes.isEmpty() -> SectionMessage(stringResource(Res.string.profile_public_quizzes_empty))
            else -> LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(page.quizzes, key = { it.id }) { quiz ->
                    QuizCarouselCard(
                        quizId = quiz.id,
                        name = quiz.name,
                        plantCount = quiz.plantCount,
                        photoUrl = quiz.photo?.url,
                        onClick = { onQuizClick(quiz.id) },
                    )
                }
            }
        }
    }
}

/** In place of the whole profile, without a name: nothing of an account that is gone is shown. */
@Composable
private fun AccountGone(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.profile_account_gone),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(USER_PROFILE_GONE_TAG),
        )
        Button(onClick = onBack, modifier = Modifier.testTag(USER_PROFILE_GONE_BACK_TAG)) {
            Text(stringResource(Res.string.profile_back))
        }
    }
}

private val previewFigures = UserFigures.Loaded(AccountFigures(memberSince = MemberSince.Years(2), finishedGames = 318, week = listOf(1, 2, 1, 0, 3, 1, 0)))

private fun previewQuiz(id: String, name: String, hasPhoto: Boolean = true) = PublicQuiz(
    id = id,
    name = name,
    plantCount = 12,
    photo = if (hasPhoto) PublicQuizPhoto("https://example.org/$id.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") else null,
)

private val previewQuizzes = ProfileSection.Loaded(
    PublicQuizPage(
        quizzes = listOf(
            previewQuiz("1", "Fleurs des Alpes"),
            previewQuiz("2", "Un quiz au nom assez long pour être coupé", hasPhoto = false),
            previewQuiz("3", "Arbres des parcs"),
        ),
        page = 0,
        totalPages = 2,
        total = 12,
    ),
)

@Composable
private fun ScreenPreview(
    figures: UserFigures = previewFigures,
    quizzes: ProfileSection<PublicQuizPage> = previewQuizzes,
    username: String = "flora_montana",
) {
    PlantaludumTheme { UserProfileScreen(state = UserProfileState(username, figures, quizzes), onAction = {}) }
}

@Preview
@Composable
private fun UserProfilePreview() = ScreenPreview()

@Preview(locale = "fr")
@Composable
private fun UserProfileFrenchPreview() = ScreenPreview()

/** A small screen with a one-letter name. */
@Preview(widthDp = 320, heightDp = 568)
@Composable
private fun UserProfileShortNamePreview() = ScreenPreview(username = "a")

@Preview
@Composable
private fun UserProfileWithoutGameNorQuizPreview() = ScreenPreview(
    figures = UserFigures.Loaded(AccountFigures(memberSince = null, finishedGames = 0, week = List(7) { 0 })),
    quizzes = ProfileSection.Loaded(PublicQuizPage(emptyList(), page = 0, totalPages = 0, total = 0)),
)

@Preview
@Composable
private fun UserProfileLoadingPreview() = ScreenPreview(figures = UserFigures.Loading, quizzes = ProfileSection.Loading)

@Preview
@Composable
private fun UserProfileNoConnectionPreview() =
    ScreenPreview(figures = UserFigures.Error(AccountErrorKind.NO_CONNECTION), quizzes = ProfileSection.Failed)

@Preview(locale = "fr")
@Composable
private fun UserProfileErrorPreview() = ScreenPreview(figures = UserFigures.Error(AccountErrorKind.OTHER))

@Preview
@Composable
private fun UserProfileQuizzesFailedPreview() = ScreenPreview(quizzes = ProfileSection.Failed)

@Preview
@Composable
private fun UserProfileGonePreview() = ScreenPreview(figures = UserFigures.NotFound)

@Preview(locale = "fr")
@Composable
private fun UserProfileGoneFrenchPreview() = ScreenPreview(figures = UserFigures.NotFound)
