package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ImageOff
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.MIN_PLANTS
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.components.AbandonGameDialog
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_action_play
import plantaludum.shared.generated.resources.play_impossible_back
import plantaludum.shared.generated.resources.play_impossible_message
import plantaludum.shared.generated.resources.play_impossible_title
import plantaludum.shared.generated.resources.play_loading
import plantaludum.shared.generated.resources.play_no_photo_message
import plantaludum.shared.generated.resources.play_no_photo_title
import plantaludum.shared.generated.resources.play_preparing_message
import plantaludum.shared.generated.resources.play_removed_names
import plantaludum.shared.generated.resources.play_removed_played
import plantaludum.shared.generated.resources.play_removed_title
import plantaludum.shared.generated.resources.play_result_finish
import plantaludum.shared.generated.resources.play_result_replay

/**
 * The game is being prepared (Figma `1077:6214`): the settings are recalled, and the cross leaves
 * without a confirmation because no game exists yet. A screen reader hears the title when the
 * screen appears.
 */
@Composable
fun PreparingContent(state: GameUiState.Preparing, onAction: (GameAction) -> Unit, modifier: Modifier = Modifier) {
    PreparationLayout(
        quizName = state.quizName,
        onLeave = { onAction(GameAction.OnLeaveClick) },
        illustration = {
            Box(
                modifier = Modifier.size(144.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(84.dp).clearAndSetSemantics { },
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
        title = stringResource(Res.string.play_loading),
        text = stringResource(Res.string.play_preparing_message),
        modifier = modifier,
        chips = { SettingsChips(state.settings, state.plantCount, Arrangement.Center) },
    )
}

/**
 * The game plays fewer plants than the settings announced (Figma `1111:6426`). The plants named
 * here have no photo, so they are never the answer of a question.
 */
@Composable
fun PlantsRemovedContent(state: GameUiState.PlantsRemoved, onAction: (GameAction) -> Unit, modifier: Modifier = Modifier) {
    val removed = state.plantsAnnounced - state.plantsPlayed
    val names = state.plantsWithoutPhoto.map { it.text }
    val played = stringResource(Res.string.play_removed_played, state.plantsPlayed, state.plantsAnnounced)
    PreparationLayout(
        quizName = state.quizName,
        onLeave = { onAction(GameAction.OnLeaveClick) },
        illustration = { MissingPhotoIllustration() },
        title = pluralStringResource(Res.plurals.play_removed_title, removed, removed),
        text = if (names.isEmpty()) played
        else pluralStringResource(Res.plurals.play_removed_names, names.size, names.joinToString(", ")) + " " + played,
        modifier = modifier,
        chips = { SettingsChips(state.settings, state.plantsPlayed, Arrangement.Center) },
        actions = {
            Button(onClick = { onAction(GameAction.OnPlay) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.play_action_play))
            }
        },
    )
}

/** Too few plants of the quiz still have a photo (Figma `1111:6488`). The button leaves, as the cross does. */
@Composable
fun GameNotPossibleContent(quizName: String?, onAction: (GameAction) -> Unit, modifier: Modifier = Modifier) {
    PreparationLayout(
        quizName = quizName,
        onLeave = { onAction(GameAction.OnLeaveClick) },
        illustration = { MissingPhotoIllustration() },
        title = stringResource(Res.string.play_impossible_title),
        text = stringResource(Res.string.play_impossible_message, MIN_PLANTS),
        modifier = modifier,
        sideMargin = 32.dp,
        actions = {
            Button(onClick = { onAction(GameAction.OnLeaveClick) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.play_impossible_back))
            }
        },
    )
}

/** The end of a game whose questions were all passed without a photo: there is no result to show. */
@Composable
fun NoPhotoLoadedContent(
    quizName: String,
    onAction: (GameAction) -> Unit,
    modifier: Modifier = Modifier,
    isAbandonConfirmationOpen: Boolean = false,
) {
    PreparationLayout(
        quizName = quizName,
        onLeave = { onAction(GameAction.OnLeaveClick) },
        illustration = { MissingPhotoIllustration() },
        title = stringResource(Res.string.play_no_photo_title),
        text = stringResource(Res.string.play_no_photo_message),
        modifier = modifier,
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAction(GameAction.OnFinish) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(Res.string.play_result_finish))
                }
                Button(onClick = { onAction(GameAction.OnReplay) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(Res.string.play_result_replay))
                }
            }
        },
    )
    if (isAbandonConfirmationOpen) {
        AbandonGameDialog(
            onKeep = { onAction(GameAction.OnKeepGameInProgress) },
            onAbandon = { onAction(GameAction.OnConfirmAbandon) },
        )
    }
}

/**
 * The bar of the game without time nor progress, a block centred in the space left, and the
 * actions at the bottom. The block scrolls with a large font.
 */
@Composable
private fun PreparationLayout(
    quizName: String?,
    onLeave: () -> Unit,
    illustration: @Composable () -> Unit,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    sideMargin: Dp = 16.dp,
    chips: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        GameTopBar(quizName, onLeave)
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = sideMargin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(144.dp), contentAlignment = Alignment.Center) { illustration() }
            Spacer(Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (chips != null) {
                Spacer(Modifier.height(24.dp))
                chips()
            }
        }
        if (actions != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) { actions() }
        }
    }
}

@Composable
private fun MissingPhotoIllustration() {
    Box(
        modifier = Modifier.size(144.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
    }
}

private val previewSettings = GameSettings.Level(GameLevel.INTERMEDIATE)

@Preview
@Composable
private fun PreparingPreview() {
    PlantaludumTheme {
        PreparingContent(
            state = GameUiState.Preparing(previewSettings, quizName = "Fleurs des champs", plantCount = 8),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        )
    }
}

@Preview
@Composable
private fun PlantsRemovedPreview() {
    PlantaludumTheme {
        PlantsRemovedContent(
            state = GameUiState.PlantsRemoved(
                quizName = "Fleurs des champs",
                settings = previewSettings,
                plantsWithoutPhoto = listOf(PlantLabel("4", "Petite pervenche", null)),
                plantsPlayed = 7,
                plantsAnnounced = 8,
            ),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        )
    }
}

@Preview
@Composable
private fun SeveralPlantsRemovedPreview() {
    PlantaludumTheme {
        PlantsRemovedContent(
            state = GameUiState.PlantsRemoved(
                quizName = "Fleurs des champs",
                settings = previewSettings,
                plantsWithoutPhoto = listOf(PlantLabel("4", "Petite pervenche", "Vinca minor"), PlantLabel("5", "Ciboulette", "Allium schoenoprasum")),
                plantsPlayed = 6,
                plantsAnnounced = 8,
            ),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        )
    }
}

@Preview
@Composable
private fun GameNotPossiblePreview() {
    PlantaludumTheme {
        GameNotPossibleContent("Fleurs des champs", onAction = {}, modifier = Modifier.background(MaterialTheme.colorScheme.surface))
    }
}

@Preview
@Composable
private fun NoPhotoLoadedPreview() {
    PlantaludumTheme {
        NoPhotoLoadedContent("Fleurs des champs", onAction = {}, modifier = Modifier.background(MaterialTheme.colorScheme.surface))
    }
}
