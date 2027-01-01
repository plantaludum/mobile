package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.ui.SystemBackHandler
import org.plantaludum.mobileapp.features.explore.presentation.feed.feedErrorMessage
import org.plantaludum.mobileapp.features.explore.presentation.feed.toFeedError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.ComparisonContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.ComparisonExit
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.GameNotPossibleContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.NoPhotoLoadedContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.PlantsRemovedContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.PreparingContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.QuestionContent
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.ResultContent
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_not_found
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.play_cd_close
import plantaludum.shared.generated.resources.play_loading

/**
 * The game of one quiz, from its preparation to its result. [resumedGameId] is the game to resume
 * from the device, or null for a new game with [settings], which the settings sheet announced on
 * [announcedPlants] plants (0 when unknown). [onLeave] returns to the screen from which
 * the game was started or resumed. [onPlantClick] opens the page of a plant of a comparison over
 * the game, which stays as it is under it. The shell hides the bottom bar, so [contentPadding] carries
 * only the system bottom inset and this screen handles the top inset itself.
 */
@Composable
fun GameScreenRoot(
    quizId: String,
    settings: GameSettings,
    resumedGameId: String? = null,
    announcedPlants: Int = 0,
    contentPadding: PaddingValues = PaddingValues(),
    onLeave: () -> Unit = {},
    onPlantClick: (taxonId: String) -> Unit = {},
    viewModel: GameViewModel = koinViewModel(parameters = { parametersOf(quizId, settings, resumedGameId, announcedPlants) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnLeave by rememberUpdatedState(onLeave)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                GameEvent.Leave -> currentOnLeave()
            }
        }
    }
    // The time stops in the background; the view model decides what else stops it.
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(GameAction.OnResume)
        onPauseOrDispose { viewModel.onAction(GameAction.OnPause) }
    }
    SystemBackHandler(enabled = true) { viewModel.onAction(GameAction.OnBack) }
    GameScreen(state = state, onAction = viewModel::onAction, contentPadding = contentPadding, onPlantClick = onPlantClick)
}

@Composable
fun GameScreen(
    state: GameUiState,
    onAction: (GameAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    onPlantClick: (taxonId: String) -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(contentPadding),
    ) {
        when (state) {
            GameUiState.Loading -> Message(onAction) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                MessageText(stringResource(Res.string.play_loading))
            }
            is GameUiState.Error -> Message(onAction) {
                MessageText(feedErrorMessage(state.error.toFeedError()), isError = true)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { onAction(GameAction.OnRetry) }) { Text(stringResource(Res.string.feed_retry)) }
                BackButton(onAction)
            }
            GameUiState.NotFound -> Message(onAction) {
                MessageText(stringResource(Res.string.detail_not_found))
                Spacer(Modifier.height(16.dp))
                BackButton(onAction)
            }
            is GameUiState.Preparing -> PreparingContent(state, onAction)
            is GameUiState.PlantsRemoved -> PlantsRemovedContent(state, onAction)
            is GameUiState.TooFewPlants -> GameNotPossibleContent(state.quizName, onAction)
            is GameUiState.Playing -> {
                val comparison = state.comparison
                if (comparison == null) {
                    QuestionContent(state, onAction)
                } else {
                    ComparisonContent(
                        comparison = comparison,
                        exit = ComparisonExit.CONTINUE,
                        onExit = { onAction(GameAction.OnContinue) },
                        onPhotoVisible = { onAction(GameAction.OnPhotoVisible(it)) },
                        onPlantClick = onPlantClick,
                    )
                }
            }
            is GameUiState.Finished -> {
                // Kept here and not in the result, which leaves the composition while a mistake is
                // compared: the list is then found at the same position.
                val resultScroll = rememberScrollState()
                val comparison = state.comparison
                if (!state.result.hasQuestionThatCounts) {
                    NoPhotoLoadedContent(state.quizName, onAction, isAbandonConfirmationOpen = state.isAbandonConfirmationOpen)
                } else if (comparison == null) {
                    ResultContent(
                        quizName = state.quizName,
                        result = state.result,
                        onAction = onAction,
                        scrollState = resultScroll,
                        isAbandonConfirmationOpen = state.isAbandonConfirmationOpen,
                    )
                } else {
                    ComparisonContent(
                        comparison = comparison,
                        exit = ComparisonExit.BACK,
                        onExit = { onAction(GameAction.OnCloseComparison) },
                        onPhotoVisible = { onAction(GameAction.OnPhotoVisible(it)) },
                        onPlantClick = onPlantClick,
                    )
                }
            }
        }
    }
}

/** A phase without a game: a cross to go back, and a centered message with its actions. */
@Composable
private fun Message(onAction: (GameAction) -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        IconButton(onClick = { onAction(GameAction.OnLeaveClick) }, modifier = Modifier.padding(4.dp)) {
            Icon(Lucide.X, contentDescription = stringResource(Res.string.play_cd_close))
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun MessageText(text: String, isError: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun BackButton(onAction: (GameAction) -> Unit) {
    OutlinedButton(onClick = { onAction(GameAction.OnLeaveClick) }) { Text(stringResource(Res.string.favorites_cd_back)) }
}
