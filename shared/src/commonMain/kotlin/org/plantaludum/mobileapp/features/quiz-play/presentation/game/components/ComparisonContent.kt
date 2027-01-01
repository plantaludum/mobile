package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ImageOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.opensSpeciesPage
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`quiz-play`.domain.ComparedPlant
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_unavailable
import plantaludum.shared.generated.resources.play_action_continue
import plantaludum.shared.generated.resources.play_compare_back
import plantaludum.shared.generated.resources.play_compare_no_photo
import plantaludum.shared.generated.resources.play_compare_skipped
import plantaludum.shared.generated.resources.play_compare_time_up
import plantaludum.shared.generated.resources.play_result_right_answer
import plantaludum.shared.generated.resources.play_result_your_answer

/** How the comparison is left: on to the game, or back to the result. */
enum class ComparisonExit { CONTINUE, BACK }

internal const val COMPARISON_RIGHT_TAG = "comparison-right"
internal const val COMPARISON_CHOSEN_TAG = "comparison-chosen"

/**
 * The right plant, then the plant chosen, each with one photo and both names (Figma `1054:5851`
 * during a game, `1111:6549` from the result, `1111:6632` without an answer). Each photo is a
 * single one, without the dots of the mockup. The plants scroll on a small screen, while the
 * action stays at the bottom. [onPhotoVisible] gets each photo once it is drawn, because a photo
 * compared counts as seen. A tap on a plant gives its taxon id to [onPlantClick], which opens the
 * page of the species.
 */
@Composable
fun ComparisonContent(
    comparison: Comparison,
    exit: ComparisonExit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    onPhotoVisible: (PlantPhoto) -> Unit = {},
    onPlantClick: (taxonId: String) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().background(colors.surface).statusBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            ComparedPlantBlock(
                plant = comparison.right,
                caption = stringResource(Res.string.play_result_right_answer),
                icon = Lucide.Check,
                container = colors.primaryContainer,
                content = colors.onPrimaryContainer,
                iconTint = colors.primary,
                tag = COMPARISON_RIGHT_TAG,
                onPhotoVisible = onPhotoVisible,
                onClick = { onPlantClick(comparison.right.label.taxonId) },
            )
            val chosen = comparison.chosen
            if (chosen != null) {
                ComparedPlantBlock(
                    plant = chosen,
                    caption = stringResource(Res.string.play_result_your_answer),
                    icon = Lucide.X,
                    container = colors.errorContainer,
                    content = colors.onErrorContainer,
                    iconTint = colors.error,
                    tag = COMPARISON_CHOSEN_TAG,
                    onPhotoVisible = onPhotoVisible,
                    onClick = { onPlantClick(chosen.label.taxonId) },
                )
            } else {
                Text(
                    text = stringResource(
                        if (comparison.outcome == Outcome.TimeUp) Res.string.play_compare_time_up else Res.string.play_compare_skipped,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
        }
        Button(onClick = onExit, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(if (exit == ComparisonExit.CONTINUE) Res.string.play_action_continue else Res.string.play_compare_back))
        }
    }
}

private val COMPARED_PHOTO_HEIGHT = 280.dp

/**
 * One plant: its photo with the credit, then a card with the caption, the names and an icon. The
 * caption and the icon tell the two plants apart, so that the colour of the card is never the only
 * difference. The card is the button that a screen reader announces, in one go: the caption, the
 * names, then that a tap opens the species page. The photo opens the page too, without being a
 * second button with the same action.
 */
@Composable
private fun ComparedPlantBlock(
    plant: ComparedPlant,
    caption: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    iconTint: Color,
    tag: String,
    onPhotoVisible: (PlantPhoto) -> Unit,
    onClick: () -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    Column(Modifier.fillMaxWidth()) {
        ComparedPhoto(
            photo = plant.photo,
            onVisible = onPhotoVisible,
            modifier = Modifier.pointerInput(Unit) { detectTapGestures(onTap = { currentOnClick() }) },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                .background(container)
                .testTag(tag)
                .opensSpeciesPage(onClick)
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(caption, style = MaterialTheme.typography.labelMedium, color = content)
                ComparedNames(plant.label, content)
            }
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
        }
    }
}

/** Both names when the plant has them. A name that is missing is left out, and a plant without any shows its id. */
@Composable
private fun ComparedNames(label: PlantLabel, color: Color) = PlantNames(label, color)

/**
 * The photo with its author and licence, or a placeholder for a plant without a photo and for a
 * photo that cannot be loaded. The names of the plant are in the card below, so the image itself
 * says nothing to a screen reader.
 */
@Composable
private fun ComparedPhoto(photo: PlantPhoto?, onVisible: (PlantPhoto) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth().height(COMPARED_PHOTO_HEIGHT).background(colors.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (photo == null) {
            PhotoPlaceholder(stringResource(Res.string.play_compare_no_photo))
            return@Box
        }
        val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.url))
        val painterState by painter.state.collectAsState()
        Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (painterState is AsyncImagePainter.State.Error) PhotoPlaceholder(stringResource(Res.string.feed_image_unavailable))
        val currentOnVisible by rememberUpdatedState(onVisible)
        if (painterState is AsyncImagePainter.State.Success) LaunchedEffect(photo.id) { currentOnVisible(photo) }
        // The credit stays next to the photo (licence obligation), also when the photo failed to load.
        Text(
            text = photoCredit(photo),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PhotoPlaceholder(text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Lucide.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

private fun previewPlant(id: String, common: String?, scientific: String?, withPhoto: Boolean = true) = ComparedPlant(
    label = PlantLabel(id, common, scientific),
    photo = if (withPhoto) PlantPhoto(id.toLong(), "https://example.org/$id.jpg", "Adrian Matala", "CC_BY_NC") else null,
)

private val previewRight = previewPlant("1", "Petit coquelicot", "Papaver dubium")
private val previewChosen = previewPlant("2", "Souci officinal", "Calendula officinalis")

@Preview
@Composable
private fun ComparisonDuringTheGamePreview() {
    PlantaludumTheme {
        ComparisonContent(
            comparison = Comparison(2, Outcome.Wrong(previewChosen.label), previewRight, previewChosen),
            exit = ComparisonExit.CONTINUE,
            onExit = {},
        )
    }
}

@Preview
@Composable
private fun ComparisonFromTheResultPreview() {
    PlantaludumTheme {
        ComparisonContent(
            comparison = Comparison(2, Outcome.Wrong(previewChosen.label), previewRight, previewChosen),
            exit = ComparisonExit.BACK,
            onExit = {},
        )
    }
}

@Preview
@Composable
private fun ComparisonWithoutAnAnswerPreview() {
    PlantaludumTheme {
        ComparisonContent(comparison = Comparison(2, Outcome.Skipped, previewRight, chosen = null), exit = ComparisonExit.BACK, onExit = {})
    }
}

@Preview
@Composable
private fun ComparisonWithoutAPhotoPreview() {
    PlantaludumTheme {
        val chosen = previewPlant("3", common = null, scientific = "Calendula officinalis", withPhoto = false)
        ComparisonContent(
            comparison = Comparison(2, Outcome.Wrong(chosen.label), previewRight, chosen),
            exit = ComparisonExit.CONTINUE,
            onExit = {},
        )
    }
}
