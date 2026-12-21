package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SkipForward
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.attributionLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Mistake
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.components.AbandonGameDialog
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.formatClock
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.label
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_unavailable
import plantaludum.shared.generated.resources.play_cd_close
import plantaludum.shared.generated.resources.play_level_custom
import plantaludum.shared.generated.resources.play_result_cd_compare
import plantaludum.shared.generated.resources.play_result_cd_found
import plantaludum.shared.generated.resources.play_result_cd_missed
import plantaludum.shared.generated.resources.play_result_cd_score
import plantaludum.shared.generated.resources.play_result_cd_skipped
import plantaludum.shared.generated.resources.play_result_cd_time_up
import plantaludum.shared.generated.resources.play_result_credits
import plantaludum.shared.generated.resources.play_result_finish
import plantaludum.shared.generated.resources.play_result_flawless
import plantaludum.shared.generated.resources.play_result_flawless_message
import plantaludum.shared.generated.resources.play_result_flawless_time
import plantaludum.shared.generated.resources.play_result_limit
import plantaludum.shared.generated.resources.play_result_mistakes
import plantaludum.shared.generated.resources.play_result_not_counted
import plantaludum.shared.generated.resources.play_result_names_both
import plantaludum.shared.generated.resources.play_result_names_common
import plantaludum.shared.generated.resources.play_result_names_scientific
import plantaludum.shared.generated.resources.play_result_no_limit
import plantaludum.shared.generated.resources.play_result_replay
import plantaludum.shared.generated.resources.play_result_replay_expert
import plantaludum.shared.generated.resources.play_result_right_answer
import plantaludum.shared.generated.resources.play_result_score
import plantaludum.shared.generated.resources.play_result_skipped
import plantaludum.shared.generated.resources.play_result_species
import plantaludum.shared.generated.resources.play_result_time
import plantaludum.shared.generated.resources.play_result_time_up
import plantaludum.shared.generated.resources.play_result_your_answer
import plantaludum.shared.generated.resources.play_summary_photos
import plantaludum.shared.generated.resources.play_summary_plants
import kotlin.time.Duration.Companion.seconds

/**
 * Result of a game (Figma `1064:6018`), or its flawless variant (`1064:6213`). Each mistake opens
 * the comparison of its question. The thumbnails are too small for a credit, so "Photo credits"
 * lists the credit of every photo shown here.
 *
 * [scrollState] belongs to the caller, because the comparison replaces this content: the list must
 * be at the same position when the player comes back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultContent(
    quizName: String,
    result: GameResult,
    onAction: (GameAction) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    isAbandonConfirmationOpen: Boolean = false,
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    // The bar of a result with mistakes continues the green header that scrolls under it.
    val barColor = if (result.isFlawless) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer
    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(quizName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            },
            actions = {
                IconButton(onClick = { onAction(GameAction.OnLeaveClick) }) {
                    Icon(Lucide.X, contentDescription = stringResource(Res.string.play_cd_close))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = barColor, scrolledContainerColor = barColor),
        )
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState).testTag(RESULT_LIST_TAG),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (result.isFlawless) {
                Flawless(result)
                NotCountedNote(result, Modifier.padding(horizontal = 16.dp))
            } else {
                Summary(result, onMistakeClick = { onAction(GameAction.OnMistakeClick(it)) })
            }
            TextButton(onClick = { showCredits = true }, modifier = Modifier.padding(vertical = 8.dp)) {
                Text(stringResource(Res.string.play_result_credits))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { onAction(GameAction.OnFinish) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.play_result_finish))
            }
            if (result.offersExpert) {
                Button(onClick = { onAction(GameAction.OnReplayAtExpert) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.play_result_replay_expert), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Button(onClick = { onAction(GameAction.OnReplay) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(Res.string.play_result_replay))
                }
            }
        }
    }
    if (showCredits) PhotoCredits(result.plants, onDismiss = { showCredits = false })
    if (isAbandonConfirmationOpen) {
        AbandonGameDialog(
            onKeep = { onAction(GameAction.OnKeepGameInProgress) },
            onAbandon = { onAction(GameAction.OnConfirmAbandon) },
        )
    }
}

internal const val RESULT_LIST_TAG = "result-list"

/** Tag of the line of the mistake on the question at [questionIndex]. */
internal fun mistakeTag(questionIndex: Int) = "mistake-$questionIndex"

@Composable
private fun Summary(result: GameResult, onMistakeClick: (Int) -> Unit) {
    val scoreDescription = stringResource(Res.string.play_result_cd_score, result.rightCount, result.questionCount)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.play_result_score, result.rightCount, result.questionCount),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.clearAndSetSemantics { contentDescription = scoreDescription },
        )
        Text(
            text = stringResource(Res.string.play_result_time, formatClock(result.elapsed.inWholeSeconds)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
    SettingsChips(result.settings, result.plantsPlayed, Arrangement.Start, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
    NotCountedNote(result, Modifier.fillMaxWidth().padding(horizontal = 16.dp))
    PlantCarousel(pluralStringResource(Res.plurals.play_result_species, result.plantsPlayed, result.plantsPlayed), result.plants)
    SectionTitle(pluralStringResource(Res.plurals.play_result_mistakes, result.mistakes.size, result.mistakes.size), contentPadding = RESULT_TITLE_PADDING)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        result.mistakes.forEach { mistake -> MistakeCard(mistake, onClick = { onMistakeClick(mistake.questionIndex) }) }
    }
}

/** Says how many questions left the total because none of their photos could be shown. */
@Composable
private fun NotCountedNote(result: GameResult, modifier: Modifier = Modifier) {
    if (result.notShownCount == 0) return
    Text(
        text = pluralStringResource(Res.plurals.play_result_not_counted, result.notShownCount, result.notShownCount),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

private const val PLANTS_ON_SCREEN = 2

/** Two plants fill the width, and a swipe moves by one plant. */
private val TwoPlantsWide = object : PageSize {
    override fun Density.calculateMainAxisPageSize(availableSpace: Int, pageSpacing: Int): Int =
        (availableSpace - pageSpacing * (PLANTS_ON_SCREEN - 1)) / PLANTS_ON_SCREEN
}

/** The plants played, two on screen at a time, with the position on the line of the title. */
@Composable
private fun PlantCarousel(title: String, plants: List<PlantResult>) {
    val pagerState = rememberPagerState { plants.size }
    // The last plants cannot reach the start of the row, so there are fewer positions than plants.
    val positions = (plants.size - PLANTS_ON_SCREEN + 1).coerceAtLeast(1)
    val position = pagerState.currentPage.coerceAtMost(positions - 1)
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(title, Modifier.weight(1f), contentPadding = RESULT_TITLE_PADDING)
            if (positions > 1) {
                Row(
                    modifier = Modifier.padding(end = 16.dp, top = 8.dp).clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(positions) { index ->
                        val current = index == position
                        // The dot of the position on screen is longer, so that it does not rely on colour alone.
                        Box(
                            Modifier
                                .size(width = if (current) 20.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            pageSize = TwoPlantsWide,
            contentPadding = PaddingValues(horizontal = 16.dp),
            // As wide as the side padding, so that the neighbours stay out of sight until they are swiped in.
            pageSpacing = 16.dp,
            verticalAlignment = Alignment.Top,
        ) { page ->
            PlantThumbnail(plants[page], Modifier.fillMaxWidth())
        }
    }
}

/** The titles of the result have room above them, because they follow content and not a top bar. */
private val RESULT_TITLE_PADDING = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)

/**
 * The settings of a game: level, plants really played, photos per question, names and time limit.
 * [plants] is null while the number of plants played is not known, and its chip is then left out.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsChips(settings: GameSettings, plants: Int?, arrangement: Arrangement.Horizontal, modifier: Modifier = Modifier) {
    val rules = settings.rules
    val chips = listOfNotNull(
        when (settings) {
            is GameSettings.Level -> stringResource(settings.level.label)
            is GameSettings.Custom -> stringResource(Res.string.play_level_custom)
        },
        plants?.let { pluralStringResource(Res.plurals.play_summary_plants, it, it) },
        pluralStringResource(Res.plurals.play_summary_photos, rules.photosPerQuestion, rules.photosPerQuestion),
        stringResource(
            when (rules.names) {
                NameDisplay.BOTH -> Res.string.play_result_names_both
                NameDisplay.COMMON -> Res.string.play_result_names_common
                NameDisplay.SCIENTIFIC -> Res.string.play_result_names_scientific
            },
        ),
        if (rules.timeLimited) stringResource(Res.string.play_result_limit, QUESTION_TIME_LIMIT.inWholeSeconds.toInt())
        else stringResource(Res.string.play_result_no_limit),
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, alignment(arrangement)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { chip ->
            Text(
                text = chip,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

private fun alignment(arrangement: Arrangement.Horizontal): Alignment.Horizontal =
    if (arrangement == Arrangement.Center) Alignment.CenterHorizontally else Alignment.Start

private data class OutcomeIcon(val icon: ImageVector, val label: StringResource, val isRight: Boolean)

/** Null for an outcome that does not count, which the result never shows. */
private fun Outcome.icon(): OutcomeIcon? = when (this) {
    Outcome.Right -> OutcomeIcon(Lucide.Check, Res.string.play_result_cd_found, isRight = true)
    is Outcome.Wrong -> OutcomeIcon(Lucide.X, Res.string.play_result_cd_missed, isRight = false)
    Outcome.Skipped -> OutcomeIcon(Lucide.SkipForward, Res.string.play_result_cd_skipped, isRight = false)
    Outcome.TimeUp -> OutcomeIcon(Lucide.Timer, Res.string.play_result_cd_time_up, isRight = false)
    Outcome.NotShown -> null
}

/** One plant played: a photo seen in the game, its name, and one icon per question on it. */
@Composable
private fun PlantThumbnail(plant: PlantResult, modifier: Modifier = Modifier) {
    val outcomes = plant.outcomes.mapNotNull { it.icon() }
    val description = (listOf(plant.label.text) + outcomes.map { stringResource(it.label) }).joinToString(", ")
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PlantPhotoImage(plant.photo, RoundedCornerShape(24.dp), Modifier.fillMaxWidth().aspectRatio(1f))
        Text(
            text = plant.label.common ?: plant.label.scientific ?: plant.label.taxonId,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = if (plant.label.common == null) FontStyle.Italic else FontStyle.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            outcomes.forEach { outcome ->
                Icon(
                    imageVector = outcome.icon,
                    contentDescription = null,
                    tint = if (outcome.isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PlantPhotoImage(photo: PlantPhoto, shape: Shape, modifier: Modifier = Modifier) {
    val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.url))
    val painterState by painter.state.collectAsState()
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (painterState is AsyncImagePainter.State.Error) {
            Text(
                text = stringResource(Res.string.feed_image_unavailable),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * One question not found: the right plant, then what the player did. Each part has its own line,
 * icon and caption, so that two plants with two names each are never read as one sentence. The
 * whole card is one button that opens the comparison of its question, and the arrow shows it.
 */
@Composable
private fun MistakeCard(mistake: Mistake, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainer)
            .testTag(mistakeTag(mistake.questionIndex))
            .clickable(onClickLabel = stringResource(Res.string.play_result_cd_compare), role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            MistakePart(Lucide.Check, colors.primary, stringResource(Res.string.play_result_right_answer), mistake.plant)
            HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(start = 56.dp))
            when (val outcome = mistake.outcome) {
                is Outcome.Wrong -> MistakePart(Lucide.X, colors.error, stringResource(Res.string.play_result_your_answer), outcome.given)
                Outcome.TimeUp -> MistakePart(Lucide.Timer, colors.error, stringResource(Res.string.play_result_time_up), plant = null)
                Outcome.Skipped, Outcome.Right, Outcome.NotShown ->
                    MistakePart(Lucide.SkipForward, colors.error, stringResource(Res.string.play_result_skipped), plant = null)
            }
        }
        Icon(
            imageVector = Lucide.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.padding(end = 16.dp).size(24.dp),
        )
    }
}

/** A caption over the names of [plant], or the caption alone as the text when there is no plant. */
@Composable
private fun MistakePart(icon: ImageVector, tint: Color, caption: String, plant: PlantLabel?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        if (plant == null) {
            Text(caption, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column {
                Text(caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlantNames(plant, MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Flawless(result: GameResult) {
    val shapes = listOf(
        MaterialShapes.Cookie9Sided, MaterialShapes.Flower, MaterialShapes.Clover8Leaf, MaterialShapes.Sunny,
        MaterialShapes.Cookie12Sided, MaterialShapes.Cookie6Sided, MaterialShapes.SoftBurst, MaterialShapes.Cookie7Sided,
    ).map { it.toShape() }
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        result.plants.forEachIndexed { index, plant ->
            val name = plant.label.text
            PlantPhotoImage(
                photo = plant.photo,
                shape = shapes[index % shapes.size],
                modifier = Modifier.size(96.dp).semantics { contentDescription = name },
            )
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.play_result_flawless),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = pluralStringResource(Res.plurals.play_result_flawless_message, result.plantsPlayed, result.plantsPlayed),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.play_result_flawless_time, formatClock(result.elapsed.inWholeSeconds)),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        SettingsChips(result.settings, result.plantsPlayed, Arrangement.Center, Modifier.padding(top = 16.dp))
    }
}

/** The author and the licence of every photo of the result, next to the name of its plant. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoCredits(plants: List<PlantResult>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.play_result_credits),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            plants.forEach { plant ->
                Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
                    PlantNames(plant.label, MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = photoCredit(plant.photo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The credit of a photo as the result lists it; the raw attribution when it cannot be made readable. */
internal fun photoCredit(photo: PlantPhoto): String =
    attributionLabel(photo.attributionText, photo.licenseType) ?: photo.attributionText.ifBlank { photo.licenseType }

private fun previewPlant(index: Int, common: String, vararg outcomes: Outcome) = PlantResult(
    label = PlantLabel("$index", common, null),
    photo = PlantPhoto(index.toLong(), "https://example.org/$index.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC"),
    outcomes = outcomes.toList(),
)

private val previewGiven = PlantLabel("9", "Souci officinal", "Calendula officinalis")

@Preview
@Composable
private fun ResultPreview() {
    val plants = listOf(
        previewPlant(1, "Fleur de souci", Outcome.Right, Outcome.Wrong(previewGiven)),
        previewPlant(2, "Petit coquelicot", Outcome.Right, Outcome.Right),
        previewPlant(3, "Bleuet", Outcome.Right, Outcome.TimeUp),
        previewPlant(4, "Petite pervenche", Outcome.Right, Outcome.Skipped),
        previewPlant(5, "Armérie maritime", Outcome.Right, Outcome.Right),
    )
    PlantaludumTheme {
        ResultContent(
            quizName = "Fleurs des champs",
            result = GameResult(
                rightCount = 7, questionCount = 10, elapsed = 252.seconds,
                settings = GameSettings.Level(GameLevel.INTERMEDIATE), plantsPlayed = 5, plants = plants,
                mistakes = listOf(
                    Mistake(0, plants[0].label, Outcome.Wrong(previewGiven)),
                    Mistake(4, plants[2].label, Outcome.TimeUp),
                    Mistake(6, plants[3].label, Outcome.Skipped),
                ),
            ),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        )
    }
}

@Preview
@Composable
private fun FlawlessPreview() {
    val plants = List(8) { previewPlant(it, "Plante $it", Outcome.Right, Outcome.Right) }
    PlantaludumTheme {
        ResultContent(
            quizName = "Fleurs des champs",
            result = GameResult(
                rightCount = 16, questionCount = 16, elapsed = 188.seconds,
                settings = GameSettings.Level(GameLevel.INTERMEDIATE), plantsPlayed = 8, plants = plants, mistakes = emptyList(),
            ),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        )
    }
}
