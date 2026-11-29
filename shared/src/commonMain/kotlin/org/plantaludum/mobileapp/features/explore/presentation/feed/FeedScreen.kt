package org.plantaludum.mobileapp.features.explore.presentation.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Crop
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Workflow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.auth.components.AvatarButton
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.FeedFab
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_menu
import plantaludum.shared.generated.resources.feed_filters_identification
import plantaludum.shared.generated.resources.feed_filters_quiz
import plantaludum.shared.generated.resources.feed_filters_species
import plantaludum.shared.generated.resources.feed_section_quiz

@Composable
fun FeedScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onProfileClick: () -> Unit = {},
    viewModel: FeedViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FeedScreen(
        state = state,
        onAction = { action ->
            // Navigation belongs to the caller; the rest is state.
            if (action is FeedAction.OnProfileClick) onProfileClick()
            else viewModel.onAction(action)
        },
        contentPadding = contentPadding,
    )
}

@Composable
fun FeedScreen(
    state: FeedState,
    onAction: (FeedAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    // Collapses to the small height while scrolled, expands again only at the top.
    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        // The shell reserves the bottom bar via contentPadding; the top inset is
        // handled by LargeTopAppBar's own windowInsets.
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FeedFab(
                onCreate = { onAction(FeedAction.OnCreateQuiz) },
                onPlay = {
                    state.quizzes.firstOrNull()?.let { onAction(FeedAction.OnQuizPlay(it.id)) }
                },
            )
        },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text("Explorer")
                },
                navigationIcon = {
                    IconButton(
                        onClick = {}
                    ) {
                        Icon(
                            imageVector = Lucide.Menu,
                            contentDescription = stringResource(Res.string.feed_cd_menu)
                        )
                    }
                },
                actions = {
                    if (state.profile != null) {
                        AvatarButton(
                            avatarImageUrl = null,
                            avatarFallback = state.profile.initials(),
                            onClick = { onAction(FeedAction.OnProfileClick) },
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {

            when {
                state.isLoading && state.quizzes.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }

                state.errorMessage != null && state.quizzes.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item { FeedFilters() }

                    items(state.quizzes, key = { it.id }) { quiz ->
                        QuizCard(
                            quiz = quiz,
                            onPlay = { onAction(FeedAction.OnQuizPlay(quiz.id)) },
                            onFavoriteToggle = { onAction(FeedAction.OnQuizFavoriteToggle(quiz.id)) },
                            onShare = { onAction(FeedAction.OnQuizShare(quiz.id)) },
                            onMenu = { onAction(FeedAction.OnQuizMenu(quiz.id)) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeedFilters() {
    val options = listOf(
        stringResource(Res.string.feed_filters_quiz),
        stringResource(Res.string.feed_filters_species),
        stringResource(Res.string.feed_filters_identification)
    )
    var selectedIndex by remember { mutableIntStateOf(0) }

    Row(
        Modifier.padding(horizontal = 8.dp),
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
            ToggleButton(
                checked = selectedIndex == index,
                onCheckedChange = { selectedIndex = index },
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
        QuizSpecies(1, "Papaver dubium. L", "Petit coquelicot", null),
        QuizSpecies(2, "Bellis perennis", "Pâquerette", null),
    )
    FeedScreen(
        state = FeedState(
            quizzes = List(3) { Quiz(id = it.toString(), name = "Nom du quiz", species = species) },
        ),
        onAction = {},
    )
}