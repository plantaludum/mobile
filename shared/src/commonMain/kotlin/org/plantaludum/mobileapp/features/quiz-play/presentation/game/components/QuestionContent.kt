package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ImageOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.attributionLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizPlant
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.AnswerMark
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.AnswerUi
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.FeedbackTone
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.FeedbackUi
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.PhotoDescription
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.PhotoStatus
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.announcesTimeLeft
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.answersUi
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.feedbackUi
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.formatClock
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.photoDescription
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.play_action_compare
import plantaludum.shared.generated.resources.play_action_continue
import plantaludum.shared.generated.resources.play_action_skip
import plantaludum.shared.generated.resources.play_cd_elapsed
import plantaludum.shared.generated.resources.play_cd_leave
import plantaludum.shared.generated.resources.play_cd_photo
import plantaludum.shared.generated.resources.play_cd_photo_loading
import plantaludum.shared.generated.resources.play_cd_photo_revealed
import plantaludum.shared.generated.resources.play_cd_time_left
import plantaludum.shared.generated.resources.play_leave_confirm
import plantaludum.shared.generated.resources.play_leave_message
import plantaludum.shared.generated.resources.play_leave_stay
import plantaludum.shared.generated.resources.play_leave_title
import plantaludum.shared.generated.resources.play_photo_failed_message
import plantaludum.shared.generated.resources.play_photo_failed_title
import plantaludum.shared.generated.resources.play_time_left
import plantaludum.shared.generated.resources.play_value_of_total
import kotlin.random.Random

/**
 * One question of a game (Figma `1053:5258` and its states, `1077:6309` for a photo that failed).
 * The photo and the answers scroll together on a small screen or with a large font, while the hint
 * and the actions stay at the bottom. "Compare" joins "Continue" after a wrong answer only: a
 * question skipped or out of time has no answer to compare.
 *
 * A photo is drawn only once it is loaded, and the page on screen reports it as visible when its
 * painter succeeds: a loaded photo that is not drawn yet does not open the answers.
 */
@Composable
fun QuestionContent(
    state: GameUiState.Playing,
    onAction: (GameAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    val question = game.question ?: return
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        GameTopBar(state.quizName, onLeave = { onAction(GameAction.OnLeaveClick) }) { GameProgress(state) }
        QuestionProgressBar(state)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val photoHeight = (maxHeight * PHOTO_HEIGHT_SHARE).coerceAtLeast(MIN_PHOTO_HEIGHT)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // A new question starts on its first photo, so the pager is not kept between questions.
                key(game.index) {
                    PhotoPager(
                        photos = question.photos,
                        statuses = state.photos,
                        height = photoHeight,
                        describe = { game.photoDescription(it) },
                        onAction = onAction,
                    )
                }
                Answers(
                    answers = game.answersUi(canAnswer = state.isPhotoVisible),
                    onTap = { onAction(GameAction.OnAnswerTap(it)) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
        game.feedbackUi(state.isPhotoVisible)?.let { Feedback(it) }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (game.isAnswering) {
                OutlinedButton(onClick = { onAction(GameAction.OnSkip) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.play_action_skip))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (game.outcome is Outcome.Wrong) {
                        OutlinedButton(onClick = { onAction(GameAction.OnCompare) }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(Res.string.play_action_compare))
                        }
                    }
                    Button(onClick = { onAction(GameAction.OnContinue) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.play_action_continue))
                    }
                }
            }
        }
    }
    if (state.isLeaveConfirmationOpen) {
        LeaveConfirmation(
            onStay = { onAction(GameAction.OnKeepPlaying) },
            onLeave = { onAction(GameAction.OnConfirmLeave) },
        )
    }
}

private const val PHOTO_HEIGHT_SHARE = 0.48f
private val MIN_PHOTO_HEIGHT = 180.dp

/**
 * The bar of a game and of its preparation: the cross, the name of the quiz once it is known, and
 * [trailing] for the time and the progress of a question.
 */
@Composable
internal fun GameTopBar(quizName: String?, onLeave: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onLeave) {
            Icon(Lucide.X, contentDescription = stringResource(Res.string.play_cd_leave))
        }
        Text(
            text = quizName.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        )
        trailing()
    }
}

@Composable
private fun GameProgress(state: GameUiState.Playing) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        GameTime(state)
        Text(
            text = stringResource(Res.string.play_value_of_total, state.game.index + 1, state.game.questions.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuestionProgressBar(state: GameUiState.Playing) {
    val number = state.game.index + 1
    val total = state.game.questions.size
    LinearProgressIndicator(
        progress = { number.toFloat() / total },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp).clearAndSetSemantics { },
    )
}

/**
 * The elapsed time, or the time left with a limit. The elapsed time is never a live region. The
 * time left becomes one for its last seconds only, so that a screen reader announces them and
 * nothing else.
 */
@Composable
private fun GameTime(state: GameUiState.Playing) {
    val remaining = state.remainingSeconds
    if (remaining == null) {
        val clock = formatClock(state.elapsedSeconds)
        val description = stringResource(Res.string.play_cd_elapsed, clock)
        Text(
            text = clock,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        )
        return
    }
    val description = pluralStringResource(Res.plurals.play_cd_time_left, remaining, remaining)
    val announced = announcesTimeLeft(remaining, state.game.isAnswering)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clearAndSetSemantics {
                contentDescription = description
                if (announced) liveRegion = LiveRegionMode.Assertive
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Lucide.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
        Text(
            text = stringResource(Res.string.play_time_left, remaining),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun PhotoPager(
    photos: List<PlantPhoto>,
    statuses: Map<Long, PhotoStatus>,
    height: Dp,
    describe: (Int) -> PhotoDescription?,
    onAction: (GameAction) -> Unit,
) {
    val pagerState = rememberPagerState { photos.size }
    Box(Modifier.fillMaxWidth().height(height).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val photo = photos[page]
            Photo(
                photo = photo,
                status = statuses[photo.id] ?: PhotoStatus.READY,
                description = describe(page),
                isOnScreen = page == pagerState.currentPage,
                onAction = onAction,
            )
        }
        // The credit follows the photo on screen (licence obligation). A photo that is not loaded shows nothing to credit.
        photos.getOrNull(pagerState.currentPage)?.takeIf { (statuses[it.id] ?: PhotoStatus.READY) == PhotoStatus.READY }?.let { photo ->
            attributionLabel(photo.attributionText, photo.licenseType)?.let { credit ->
                Text(
                    text = credit,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp, end = 80.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        if (photos.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 20.dp).clearAndSetSemantics { },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                photos.indices.forEach { index ->
                    val dot = Modifier.size(12.dp).clip(CircleShape)
                    // The dot of the photo on screen is a ring, so that it does not rely on colour alone.
                    Box(if (index == pagerState.currentPage) dot.border(2.dp, Color.White, CircleShape) else dot.background(Color.White.copy(alpha = 0.6f)))
                }
            }
        }
    }
}

/**
 * One photo of the question. It is requested by the screen only once the view model has loaded
 * it, so that a photo is never downloaded twice at the same time. [isOnScreen] tells the page
 * shown from its neighbours, which the pager composes too: only the page shown reports its photo
 * as visible.
 */
@Composable
private fun Photo(
    photo: PlantPhoto,
    status: PhotoStatus,
    description: PhotoDescription?,
    isOnScreen: Boolean,
    onAction: (GameAction) -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (status) {
            PhotoStatus.FAILED -> PhotoFailed(onRetry = { onAction(GameAction.OnPhotoRetry(photo)) })
            PhotoStatus.LOADING -> PhotoLoading(description)
            PhotoStatus.READY -> {
                val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.url))
                val painterState by painter.state.collectAsState()
                val currentOnAction by rememberUpdatedState(onAction)
                val spoken = description?.let {
                    if (it.plant == null) stringResource(Res.string.play_cd_photo, it.number, it.count)
                    else stringResource(Res.string.play_cd_photo_revealed, it.number, it.count, it.plant)
                }
                Image(painter = painter, contentDescription = spoken, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                when (painterState) {
                    is AsyncImagePainter.State.Success ->
                        LaunchedEffect(photo.id, isOnScreen) { if (isOnScreen) currentOnAction(GameAction.OnPhotoVisible(photo)) }
                    is AsyncImagePainter.State.Error -> LaunchedEffect(photo.id) { currentOnAction(GameAction.OnPhotoFailed(photo)) }
                    else -> PhotoLoading(description = null)
                }
            }
        }
    }
}

/** A photo on its way. The description never names the plant, whatever the state of the question. */
@Composable
private fun PhotoLoading(description: PhotoDescription?) {
    val spoken = description?.let { stringResource(Res.string.play_cd_photo_loading, it.number, it.count) }
    CircularProgressIndicator(
        modifier = Modifier.testTag(PHOTO_LOADING_TAG).clearAndSetSemantics { if (spoken != null) contentDescription = spoken },
    )
}

/** In place of a photo that could not be loaded. Nothing here names the plant. */
@Composable
private fun PhotoFailed(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Lucide.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        Text(
            text = stringResource(Res.string.play_photo_failed_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            text = stringResource(Res.string.play_photo_failed_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp).widthIn(min = 160.dp).heightIn(min = 48.dp)) {
            Text(stringResource(Res.string.feed_retry))
        }
    }
}

internal const val PHOTO_LOADING_TAG = "photo-loading"

@Composable
private fun Answers(answers: List<AnswerUi>, onTap: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        answers.forEach { answer -> AnswerRow(answer, onTap = { onTap(answer.taxonId) }) }
    }
}

@Composable
private fun AnswerRow(answer: AnswerUi, onTap: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (answer.mark) {
        AnswerMark.NONE -> colors.surfaceContainer to colors.onSurface
        AnswerMark.SELECTED -> colors.secondaryContainer to colors.onSecondaryContainer
        AnswerMark.RIGHT -> colors.primaryContainer to colors.onPrimaryContainer
        AnswerMark.WRONG -> colors.errorContainer to colors.onErrorContainer
    }
    val outcome = answer.outcomeLabel?.let { stringResource(it) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (answer.mark == AnswerMark.NONE) 4.dp else 16.dp))
            .background(container)
            .clickable(
                enabled = answer.isEnabled,
                onClickLabel = answer.actionLabel?.let { stringResource(it) },
                role = Role.RadioButton,
                onClick = onTap,
            )
            .semantics {
                selected = answer.isSelected
                if (outcome != null) stateDescription = outcome
            }
            // An answer with a single name is as tall as one with two, so that it stays easy to tap.
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlantNames(answer.label, content, Modifier.weight(1f))
        when (answer.mark) {
            AnswerMark.RIGHT -> Icon(Lucide.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
            AnswerMark.WRONG -> Icon(Lucide.X, contentDescription = null, tint = colors.error, modifier = Modifier.size(24.dp))
            else -> Unit
        }
    }
}

/** The names of a plant: the common name first, the scientific name in italics. */
@Composable
internal fun PlantNames(label: PlantLabel, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        when {
            label.common != null -> {
                Text(label.common, style = MaterialTheme.typography.bodyLarge, color = color)
                label.scientific?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = color)
                }
            }
            label.scientific != null -> Text(label.scientific, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, color = color)
            else -> Text(label.taxonId, style = MaterialTheme.typography.bodyLarge, color = color)
        }
    }
}

@Composable
private fun Feedback(feedback: FeedbackUi) {
    val spoken = if (feedback.rightPlant == null) stringResource(feedback.spoken) else stringResource(feedback.spoken, feedback.rightPlant)
    // A hidden text still takes its line, so that the action below does not move between the states.
    val text = if (feedback.isShown) stringResource(feedback.text) else spoken
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = when (feedback.tone) {
            FeedbackTone.HINT -> MaterialTheme.colorScheme.onSurfaceVariant
            FeedbackTone.RIGHT -> MaterialTheme.colorScheme.primary
            FeedbackTone.MISSED -> MaterialTheme.colorScheme.error
        },
        textAlign = TextAlign.Center,
        maxLines = if (feedback.isShown) Int.MAX_VALUE else 1,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .alpha(if (feedback.isShown) 1f else 0f)
            // A screen reader hears the outcome as soon as it is known, and the hint when it changes.
            .clearAndSetSemantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    )
}

/** The game is saved when the player leaves, so the confirmation says that it can be resumed (Figma `1054:5937`). */
@Composable
private fun LeaveConfirmation(onStay: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(Res.string.play_leave_title)) },
        text = { Text(stringResource(Res.string.play_leave_message)) },
        confirmButton = { TextButton(onClick = onLeave) { Text(stringResource(Res.string.play_leave_confirm)) } },
        dismissButton = { TextButton(onClick = onStay) { Text(stringResource(Res.string.play_leave_stay)) } },
    )
}

private val previewQuiz = PlayableQuiz(
    id = "q1",
    name = "Fleurs des champs",
    plants = listOf(
        "Petit coquelicot" to "Papaver dubium",
        "Millepertuis perforé" to "Hypericum perforatum",
        "Souci officinal" to "Calendula officinalis",
        "Petite pervenche" to "Vinca minor",
        "Ciboulette" to "Allium schoenoprasum",
    ).mapIndexed { index, (common, scientific) ->
        QuizPlant(
            taxonId = "$index",
            scientificName = scientific,
            vernacularName = common,
            photos = List(3) { PlantPhoto(index * 10L + it, "https://example.org/$index-$it.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC") },
        )
    },
)

private fun previewGame(limited: Boolean = false, then: GameState.() -> GameState = { this }): GameUiState.Playing {
    val rules = GameRules(plantCount = 5, photosPerQuestion = 2, names = NameDisplay.BOTH, timeLimited = limited)
    val game = GameState(generateQuestions(previewQuiz, rules, Random(3))!!, index = 2).then()
    return GameUiState.Playing(
        quizName = previewQuiz.name,
        game = game,
        elapsedSeconds = 84,
        remainingSeconds = if (limited) 12 else null,
        isPhotoVisible = true,
    )
}

/** The question while its photos have the given [status]: no photo was visible yet. */
private fun GameUiState.Playing.withPhotos(status: PhotoStatus) =
    copy(photos = game.question!!.photos.associate { it.id to status }, isPhotoVisible = false)

private fun GameState.tapWrong() = reduce(GameIntent.TapAnswer(question!!.answers.first { it.taxonId != question!!.plant.taxonId }.taxonId))
private fun GameState.tapRight() = reduce(GameIntent.TapAnswer(question!!.plant.taxonId))

@Preview
@Composable
private fun QuestionPreview() {
    PlantaludumTheme { QuestionContent(previewGame(), onAction = {}) }
}

@Preview
@Composable
private fun QuestionSelectedPreview() {
    PlantaludumTheme { QuestionContent(previewGame { tapWrong() }, onAction = {}) }
}

@Preview
@Composable
private fun QuestionRightPreview() {
    PlantaludumTheme { QuestionContent(previewGame { tapRight().tapRight() }, onAction = {}) }
}

@Preview
@Composable
private fun QuestionWrongPreview() {
    PlantaludumTheme { QuestionContent(previewGame { tapWrong().tapWrong() }, onAction = {}) }
}

@Preview
@Composable
private fun QuestionSkippedPreview() {
    PlantaludumTheme { QuestionContent(previewGame { tapWrong().reduce(GameIntent.Skip) }, onAction = {}) }
}

@Preview
@Composable
private fun QuestionTimeLeftPreview() {
    PlantaludumTheme { QuestionContent(previewGame(limited = true), onAction = {}) }
}

@Preview
@Composable
private fun QuestionTimeUpPreview() {
    PlantaludumTheme {
        QuestionContent(previewGame(limited = true) { reduce(GameIntent.TimeUp) }.copy(remainingSeconds = 0), onAction = {})
    }
}

@Preview
@Composable
private fun QuestionLeavePreview() {
    PlantaludumTheme { QuestionContent(previewGame { tapWrong() }.copy(isLeaveConfirmationOpen = true), onAction = {}) }
}

@Preview
@Composable
private fun QuestionPhotoLoadingPreview() {
    PlantaludumTheme { QuestionContent(previewGame().withPhotos(PhotoStatus.LOADING), onAction = {}) }
}

@Preview
@Composable
private fun QuestionPhotoFailedPreview() {
    PlantaludumTheme { QuestionContent(previewGame().withPhotos(PhotoStatus.FAILED), onAction = {}) }
}

@Preview
@Composable
private fun QuestionPhotoFailedWithLimitPreview() {
    PlantaludumTheme {
        QuestionContent(previewGame(limited = true).withPhotos(PhotoStatus.FAILED).copy(remainingSeconds = 20), onAction = {})
    }
}
