package org.plantaludum.mobileapp.features.`my-quizzes`.presentation

import org.plantaludum.mobileapp.core.ui.components.ConnectionStatusIcon
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import org.jetbrains.compose.resources.getString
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
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesFilter
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.MyQuizRow
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.SwipeActionsBox
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizDeletionDialog
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.QuizzesChangedResult
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.delete_quiz_done
import plantaludum.shared.generated.resources.my_quizzes_error
import plantaludum.shared.generated.resources.my_quizzes_filter_all
import plantaludum.shared.generated.resources.my_quizzes_filter_all_count
import plantaludum.shared.generated.resources.my_quizzes_filter_private
import plantaludum.shared.generated.resources.my_quizzes_filter_public
import plantaludum.shared.generated.resources.my_quizzes_filter_unlisted
import plantaludum.shared.generated.resources.my_quizzes_none_private
import plantaludum.shared.generated.resources.my_quizzes_none_public
import plantaludum.shared.generated.resources.my_quizzes_none_unlisted
import plantaludum.shared.generated.resources.profile_cd_back
import plantaludum.shared.generated.resources.profile_error_network
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_my_quizzes_empty
import plantaludum.shared.generated.resources.profile_my_quizzes_loading
import plantaludum.shared.generated.resources.profile_retry
import kotlin.time.Instant

internal const val MY_QUIZZES_LIST_TAG = "my-quizzes-list"
internal const val MY_QUIZZES_FILTERS_TAG = "my-quizzes-filters"
internal const val MY_QUIZZES_CREATE_TAG = "my-quizzes-create"
internal const val MY_QUIZZES_EMPTY_CREATE_TAG = "my-quizzes-empty-create"

internal fun myQuizzesFilterTag(filter: MyQuizzesFilter) = "my-quizzes-filter-${filter.name}"

/**
 * Quizzes of the signed-in user. The navigation belongs to the caller: [onQuizClick] opens the
 * detail of a quiz, [onEditQuiz] its edit form and [onCreateQuizClick] the creation form.
 * [changedResult] is the saved state of the back stack entry of this screen, where the other
 * screens leave a [QuizzesChangedResult]: the list is then loaded again, and only then, so that a
 * return from a detail keeps the filter and the position.
 */
@Composable
fun MyQuizzesScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onQuizClick: (quizId: String) -> Unit = {},
    onCreateQuizClick: () -> Unit = {},
    onEditQuiz: (quizId: String) -> Unit = {},
    changedResult: SavedStateHandle? = null,
    viewModel: MyQuizzesViewModel = koinViewModel(),
    timeProvider: TimeProvider = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (changedResult != null) {
        val changed by changedResult.getStateFlow(QuizzesChangedResult.CHANGED, false).collectAsStateWithLifecycle()
        LaunchedEffect(changed) {
            if (!changed) return@LaunchedEffect
            changedResult[QuizzesChangedResult.CHANGED] = false
            viewModel.onAction(MyQuizzesAction.OnQuizzesChanged)
        }
        val deletedName by changedResult.getStateFlow<String?>(QuizzesChangedResult.DELETED_NAME, null).collectAsStateWithLifecycle()
        LaunchedEffect(deletedName) {
            val name = deletedName ?: return@LaunchedEffect
            changedResult[QuizzesChangedResult.DELETED_NAME] = null
            viewModel.onAction(MyQuizzesAction.OnQuizDeletedFromDetail(name))
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MyQuizzesEvent.ShowQuizDeleted -> snackbarHostState.showSnackbar(getString(Res.string.delete_quiz_done, event.quizName))
            }
        }
    }
    // Read again at each return to the screen, so that "today" does not outlive midnight in the background.
    var now by remember { mutableLongStateOf(timeProvider.nowMillis()) }
    LifecycleResumeEffect(timeProvider) {
        now = timeProvider.nowMillis()
        onPauseOrDispose { }
    }
    MyQuizzesScreen(
        state = state,
        onAction = { action ->
            when (action) {
                MyQuizzesAction.OnBackClick -> onBack()
                MyQuizzesAction.OnCreateClick -> onCreateQuizClick()
                is MyQuizzesAction.OnQuizClick -> onQuizClick(action.quizId)
                is MyQuizzesAction.OnEditClick -> onEditQuiz(action.quizId)
                else -> viewModel.onAction(action)
            }
        },
        nowEpochMillis = now,
        snackbarHostState = snackbarHostState,
        contentPadding = contentPadding,
    )
}

/**
 * My quizzes screen (mockup "Mes quiz"). The photos of the rows are too small for a credit, so
 * "Photo credits" lists them at the end of the screen. A row has no menu: a swipe toward the end
 * edits its quiz and a swipe toward the start deletes it, after a confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyQuizzesScreen(
    state: MyQuizzesState,
    onAction: (MyQuizzesAction) -> Unit,
    nowEpochMillis: Long,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contentPadding: PaddingValues = PaddingValues(),
    formatter: LocaleFormatter = PlatformLocaleFormatter,
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val credits = state.photoCredits
    val listState = rememberLazyListState()
    OnNearEndOfList(listState) { onAction(MyQuizzesAction.OnNearEnd) }
    // A language that names its months without a capital does the same for its days of the week.
    val weekdayInLowercase = remember(formatter) { formatter.monthName(1).firstOrNull()?.isLowerCase() == true }
    // The empty state carries the action itself.
    val showsCreateButton = !state.hasNoQuiz

    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar through contentPadding; the top bar handles the top inset.
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.profile_my_quizzes)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(MyQuizzesAction.OnBackClick) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.profile_cd_back))
                    }
                },
                actions = { ConnectionStatusIcon() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        floatingActionButton = {
            if (showsCreateButton) {
                val label = stringResource(Res.string.create_menu_quiz)
                ExtendedFloatingActionButton(
                    onClick = { onAction(MyQuizzesAction.OnCreateClick) },
                    // The button clears the semantics of its text: the icon is what names it for a screen reader.
                    icon = { Icon(Lucide.Plus, contentDescription = label) },
                    text = { Text(label) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag(MY_QUIZZES_CREATE_TAG),
                )
            }
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            VisibilityFilters(state.filter, state.total, onSelect = { onAction(MyQuizzesAction.OnFilterSelect(it)) })
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().testTag(MY_QUIZZES_LIST_TAG),
                // The room under the last item lets it scroll clear of the creation button.
                contentPadding = PaddingValues(bottom = if (showsCreateButton) FAB_CLEARANCE else 24.dp),
            ) {
                when {
                    state.isLoading -> item(key = "loading") { ListLoading(stringResource(Res.string.profile_my_quizzes_loading)) }
                    state.failure != null -> item(key = "error") {
                        ListMessage(
                            message = stringResource(
                                when (state.failure) {
                                    LoadFailure.NO_CONNECTION -> Res.string.profile_error_network
                                    LoadFailure.OTHER -> Res.string.my_quizzes_error
                                },
                            ),
                            actionLabel = stringResource(Res.string.profile_retry),
                            onAction = { onAction(MyQuizzesAction.OnRetryClick) },
                        )
                    }
                    state.hasNoQuiz -> item(key = "empty") {
                        ListMessage(
                            message = stringResource(Res.string.profile_my_quizzes_empty),
                            actionLabel = stringResource(Res.string.create_menu_quiz),
                            actionTag = MY_QUIZZES_EMPTY_CREATE_TAG,
                            onAction = { onAction(MyQuizzesAction.OnCreateClick) },
                        )
                    }
                    state.hasNoMatch -> item(key = "no-match") {
                        ListMessage(
                            message = stringResource(
                                when (state.filter) {
                                    MyQuizzesFilter.PRIVATE -> Res.string.my_quizzes_none_private
                                    MyQuizzesFilter.UNLISTED -> Res.string.my_quizzes_none_unlisted
                                    // "All" never lacks a match: without any quiz, the empty state is shown.
                                    MyQuizzesFilter.PUBLIC, MyQuizzesFilter.ALL -> Res.string.my_quizzes_none_public
                                },
                            ),
                        )
                    }
                }
                items(state.quizzes, key = { it.id }) { quiz ->
                    SwipeActionsBox(
                        onEdit = { onAction(MyQuizzesAction.OnEditClick(quiz.id)) },
                        onDelete = { onAction(MyQuizzesAction.OnDeleteClick(quiz)) },
                    ) { rowModifier ->
                        MyQuizRow(
                            quiz = quiz,
                            editedDay = quiz.updatedAt?.let { formatter.relativeDay(it.toEpochMilliseconds(), nowEpochMillis) },
                            weekdayInLowercase = weekdayInLowercase,
                            onClick = { onAction(MyQuizzesAction.OnQuizClick(quiz.id)) },
                            modifier = rowModifier,
                        )
                    }
                }
                if (state.isLoadingNextPage || state.hasNextPageFailed) {
                    item(key = "next-page") {
                        NextPageFooter(
                            isLoading = state.isLoadingNextPage,
                            hasFailed = state.hasNextPageFailed,
                            onRetry = { onAction(MyQuizzesAction.OnRetryNextPageClick) },
                        )
                    }
                }
                if (credits.isNotEmpty()) item(key = "credits") { PhotoCreditsButton(onClick = { showCredits = true }) }
            }
        }
    }
    state.deletion?.let { deletion ->
        QuizDeletionDialog(
            deletion = deletion,
            onConfirm = { onAction(MyQuizzesAction.OnDeleteConfirmed) },
            onDismiss = { onAction(MyQuizzesAction.OnDeleteDismissed) },
        )
    }
    if (showCredits) PhotoCreditsSheet(credits, onDismiss = { showCredits = false })
}

/** The four filters as one choice: each chip is announced as a radio button, selected or not. */
@Composable
private fun VisibilityFilters(selected: MyQuizzesFilter, total: Int?, onSelect: (MyQuizzesFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .selectableGroup()
            .testTag(MY_QUIZZES_FILTERS_TAG),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MyQuizzesFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = {
                    Text(
                        when (filter) {
                            MyQuizzesFilter.ALL ->
                                if (total == null) stringResource(Res.string.my_quizzes_filter_all)
                                else stringResource(Res.string.my_quizzes_filter_all_count, total)
                            MyQuizzesFilter.PUBLIC -> stringResource(Res.string.my_quizzes_filter_public)
                            MyQuizzesFilter.PRIVATE -> stringResource(Res.string.my_quizzes_filter_private)
                            MyQuizzesFilter.UNLISTED -> stringResource(Res.string.my_quizzes_filter_unlisted)
                        },
                    )
                },
                modifier = Modifier.testTag(myQuizzesFilterTag(filter)).semantics { role = Role.RadioButton },
            )
        }
    }
}

/** Height of the creation button and of its margins, kept free under the last item. */
private val FAB_CLEARANCE = 96.dp

private val previewFormatter = object : LocaleFormatter {
    override fun countryName(isoCode: String): String? = null
    override fun formatDate(isoDate: String): String = isoDate
    override fun formatTime(isoTime: String): String? = null
    override fun monthYear(epochMillis: Long): String = ""
    override fun monthName(month: Int): String = "janvier"
    override fun languageName(code: String): String? = null
    override fun relativeDay(epochMillis: Long, nowEpochMillis: Long): RelativeDay = when (epochMillis) {
        0L -> RelativeDay.Today
        1L -> RelativeDay.Yesterday
        2L -> RelativeDay.Weekday("Lundi")
        else -> RelativeDay.Date("3 mars 2026")
    }
}

private fun previewQuiz(id: String, name: String, plants: Int, visibility: QuizVisibility, day: Long?, hasPhoto: Boolean = true) = MyQuiz(
    id = id,
    name = name,
    plantCount = plants,
    photo = if (hasPhoto) MyQuizPhoto("https://example.org/$id.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") else null,
    visibility = visibility,
    updatedAt = day?.let(Instant::fromEpochMilliseconds),
)

private val previewQuizzes = listOf(
    previewQuiz("1", "Fleurs des champs", 7, QuizVisibility.PUBLIC, 1),
    previewQuiz("2", "Plantes médicinales", 9, QuizVisibility.PRIVATE, 0),
    previewQuiz("3", "Un quiz au nom assez long pour passer à la ligne", 12, QuizVisibility.UNLISTED, 2, hasPhoto = false),
    previewQuiz("4", "Arbres des parcs", 1, QuizVisibility.FRIENDS, 3),
    previewQuiz("5", "Mousses", 4, QuizVisibility.PRIVATE, null),
)

@Composable
private fun ScreenPreview(state: MyQuizzesState) {
    PlantaludumTheme { MyQuizzesScreen(state = state, onAction = {}, nowEpochMillis = 0, formatter = previewFormatter) }
}

@Preview
@Composable
private fun MyQuizzesPreview() = ScreenPreview(MyQuizzesState(total = 5, quizzes = previewQuizzes, isLoading = false))

@Preview(locale = "fr")
@Composable
private fun MyQuizzesFrenchPreview() = MyQuizzesPreview()

@Preview
@Composable
private fun MyQuizzesLoadingPreview() = ScreenPreview(MyQuizzesState())

@Preview
@Composable
private fun MyQuizzesEmptyPreview() = ScreenPreview(MyQuizzesState(total = 0, isLoading = false))

@Preview(locale = "fr")
@Composable
private fun MyQuizzesNoMatchPreview() = ScreenPreview(MyQuizzesState(filter = MyQuizzesFilter.PUBLIC, total = 5, isLoading = false))

@Preview
@Composable
private fun MyQuizzesNoConnectionPreview() =
    ScreenPreview(MyQuizzesState(filter = MyQuizzesFilter.PRIVATE, total = 5, isLoading = false, failure = LoadFailure.NO_CONNECTION))

@Preview(locale = "fr")
@Composable
private fun MyQuizzesErrorPreview() = ScreenPreview(MyQuizzesState(isLoading = false, failure = LoadFailure.OTHER))

@Preview
@Composable
private fun MyQuizzesNextPageErrorPreview() =
    ScreenPreview(MyQuizzesState(total = 25, quizzes = previewQuizzes, isLoading = false, hasNextPageFailed = true))
