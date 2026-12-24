package org.plantaludum.mobileapp.features.profile.presentation.publicquizzes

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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.ListMessage
import org.plantaludum.mobileapp.core.ui.components.NextPageFooter
import org.plantaludum.mobileapp.core.ui.components.OnNearEndOfList
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsButton
import org.plantaludum.mobileapp.core.ui.components.PhotoCreditsSheet
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.QuizListRow
import org.plantaludum.mobileapp.features.profile.domain.PublicQuiz
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPhoto
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_public_quizzes
import plantaludum.shared.generated.resources.profile_public_quizzes_empty
import plantaludum.shared.generated.resources.profile_public_quizzes_loading
import plantaludum.shared.generated.resources.profile_retry
import plantaludum.shared.generated.resources.public_quizzes_error

internal const val PUBLIC_QUIZZES_LIST_TAG = "public-quizzes-list"
internal const val PUBLIC_QUIZZES_USERNAME_TAG = "public-quizzes-username"

internal fun publicQuizTag(quizId: String) = "public-quiz-$quizId"

/** Public quizzes of the account [userId], named [username] on the profile the screen was opened from. */
@Composable
fun PublicQuizzesScreenRoot(
    userId: String,
    username: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onQuizClick: (quizId: String) -> Unit = {},
    viewModel: PublicQuizzesViewModel = koinViewModel(key = "public-quizzes-$userId", parameters = { parametersOf(userId, username) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PublicQuizzesScreen(
        state = state,
        onAction = { action ->
            when (action) {
                PublicQuizzesAction.OnBackClick -> onBack()
                is PublicQuizzesAction.OnQuizClick -> onQuizClick(action.quizId)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Public quizzes screen. It only lists: no filter, no menu on a row and no creation button, also
 * when the author reads their own. The photos of the rows are too small for a credit, so "Photo
 * credits" lists them at the end of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicQuizzesScreen(
    state: PublicQuizzesState,
    onAction: (PublicQuizzesAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val credits = state.photoCredits
    val listState = rememberLazyListState()
    OnNearEndOfList(listState) { onAction(PublicQuizzesAction.OnNearEnd) }

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar through contentPadding; the top bar handles the top inset.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.profile_public_quizzes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = state.username,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag(PUBLIC_QUIZZES_USERNAME_TAG),
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(PublicQuizzesAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.profile_cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag(PUBLIC_QUIZZES_LIST_TAG),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            when {
                state.isLoading -> item(key = "loading") { ListLoading(stringResource(Res.string.profile_public_quizzes_loading)) }
                state.failure != null -> item(key = "error") {
                    ListMessage(
                        message = stringResource(
                            when (state.failure) {
                                LoadFailure.NO_CONNECTION -> Res.string.profile_error_network
                                LoadFailure.OTHER -> Res.string.public_quizzes_error
                            },
                        ),
                        actionLabel = stringResource(Res.string.profile_retry),
                        onAction = { onAction(PublicQuizzesAction.OnRetryClick) },
                    )
                }
                state.hasNoQuiz -> item(key = "empty") { ListMessage(message = stringResource(Res.string.profile_public_quizzes_empty)) }
            }
            items(state.quizzes, key = { it.id }) { quiz ->
                QuizListRow(
                    name = quiz.name,
                    details = pluralStringResource(Res.plurals.play_summary_plants, quiz.plantCount, quiz.plantCount),
                    photoUrl = quiz.photo?.url,
                    onClick = { onAction(PublicQuizzesAction.OnQuizClick(quiz.id)) },
                    modifier = Modifier.testTag(publicQuizTag(quiz.id)),
                )
            }
            if (state.isLoadingNextPage || state.hasNextPageFailed) {
                item(key = "next-page") {
                    NextPageFooter(
                        isLoading = state.isLoadingNextPage,
                        hasFailed = state.hasNextPageFailed,
                        onRetry = { onAction(PublicQuizzesAction.OnRetryNextPageClick) },
                    )
                }
            }
            if (credits.isNotEmpty()) item(key = "credits") { PhotoCreditsButton(onClick = { showCredits = true }) }
        }
    }
    if (showCredits) PhotoCreditsSheet(credits, onDismiss = { showCredits = false })
}

private fun previewQuiz(id: String, name: String, plants: Int, hasPhoto: Boolean = true) = PublicQuiz(
    id = id,
    name = name,
    plantCount = plants,
    photo = if (hasPhoto) PublicQuizPhoto("https://example.org/$id.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") else null,
)

private val previewQuizzes = listOf(
    previewQuiz("1", "Fleurs des Alpes", 12),
    previewQuiz("2", "Un quiz au nom assez long pour passer à la ligne sur un petit écran", 9, hasPhoto = false),
    previewQuiz("3", "Arbres des parcs", 1),
)

@Composable
private fun ScreenPreview(state: PublicQuizzesState) {
    PlantaludumTheme { PublicQuizzesScreen(state = state, onAction = {}) }
}

@Preview
@Composable
private fun PublicQuizzesPreview() = ScreenPreview(PublicQuizzesState("flora_montana", quizzes = previewQuizzes, isLoading = false))

@Preview(locale = "fr")
@Composable
private fun PublicQuizzesFrenchPreview() = PublicQuizzesPreview()

@Preview
@Composable
private fun PublicQuizzesLoadingPreview() = ScreenPreview(PublicQuizzesState("flora_montana"))

@Preview
@Composable
private fun PublicQuizzesEmptyPreview() = ScreenPreview(PublicQuizzesState("flora_montana", isLoading = false))

@Preview
@Composable
private fun PublicQuizzesNoConnectionPreview() =
    ScreenPreview(PublicQuizzesState("flora_montana", isLoading = false, failure = LoadFailure.NO_CONNECTION))

@Preview(locale = "fr")
@Composable
private fun PublicQuizzesErrorPreview() = ScreenPreview(PublicQuizzesState("flora_montana", isLoading = false, failure = LoadFailure.OTHER))

@Preview
@Composable
private fun PublicQuizzesNextPageErrorPreview() =
    ScreenPreview(PublicQuizzesState("flora_montana", quizzes = previewQuizzes, isLoading = false, hasNextPageFailed = true))
