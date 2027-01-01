package org.plantaludum.mobileapp.features.`quiz-detail`.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Clock4
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Earth
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.domain.PlantNames
import org.plantaludum.mobileapp.core.domain.plantNames
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.SpeciesObservation
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.InfoRow
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.observationRows
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.core.ui.components.ImageAttribution
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.PlantNameLines
import org.plantaludum.mobileapp.core.ui.components.opensSpeciesPage
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.detail_images_loading
import plantaludum.shared.generated.resources.detail_info_hide
import plantaludum.shared.generated.resources.detail_info_show
import plantaludum.shared.generated.resources.detail_info_title
import plantaludum.shared.generated.resources.feed_image_unavailable

private val IMAGE_CARD_WIDTH = 223.dp
private val IMAGE_HEIGHT = 223.dp

/**
 * One species of the detail: its names, then up to three image cards served by the API. A species
 * still being filled from GBIF shows placeholders; a species without images shows the same
 * "image unavailable" text as the feed. With [onNamesClick], the names are a button that opens the
 * page of the species; an image keeps its own tap.
 */
@Composable
fun SpeciesDetailCard(
    species: QuizDetailSpecies,
    formatter: LocaleFormatter,
    modifier: Modifier = Modifier,
    onNamesClick: (() -> Unit)? = null,
) {
    val display = LocalPlantNameDisplay.current
    // A taxon that the API does not know has no name: its id takes the line of the scientific name.
    val names = plantNames(species.vernacularName, species.scientificName, display)
        ?: PlantNames(first = species.taxonId, firstIsScientific = true)
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlantNameLines(
            names = names,
            display = display,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onNamesClick != null) Modifier.opensSpeciesPage(onNamesClick) else Modifier)
                .padding(horizontal = 16.dp),
        )
        when {
            species.availability == ObservationsAvailability.PENDING -> PendingImages()
            species.observations.isEmpty() -> ImageUnavailable()
            else -> LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                items(species.observations, key = { it.id }) { observation ->
                    ObservationImageCard(observation, names.first, formatter)
                }
            }
        }
    }
}

/**
 * An image that a tap turns into its "Information" panel and back. A card whose observation
 * has no information at all does not toggle, so the screen reader never announces a toggle that
 * does nothing.
 */
@Composable
fun ObservationImageCard(
    observation: SpeciesObservation,
    speciesName: String,
    formatter: LocaleFormatter,
    modifier: Modifier = Modifier,
) {
    val rows = observationRows(observation, formatter)
    var showInfo by rememberSaveable(observation.id) { mutableStateOf(false) }
    val actionLabel = stringResource(if (showInfo) Res.string.detail_info_hide else Res.string.detail_info_show)
    val toggle = if (rows.isEmpty()) Modifier else Modifier
        .semantics { contentDescription = actionLabel }
        .clickable(onClickLabel = actionLabel) { showInfo = !showInfo }

    Column(modifier = modifier.width(IMAGE_CARD_WIDTH), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IMAGE_HEIGHT)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(toggle),
            contentAlignment = Alignment.Center,
        ) {
            if (showInfo && rows.isNotEmpty()) {
                InformationPanel(rows)
            } else {
                val painter = rememberAsyncImagePainter(model = displayImageUrl(observation.imageUrl))
                val state by painter.state.collectAsState()
                Image(
                    painter = painter,
                    contentDescription = speciesName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (state is AsyncImagePainter.State.Error) ImageUnavailableText()
            }
        }
        // The credit stays under the image in both views (licence obligation).
        ImageAttribution(attributionText = observation.attributionText, licenseType = observation.licenseType)
    }
}

@Composable
private fun InformationPanel(rows: List<InfoRow>) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(Res.string.detail_info_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        rows.forEach { row ->
            when (row) {
                is InfoRow.Place -> PlaceLines(row)
                is InfoRow.When -> WhenLine(row)
                is InfoRow.Institution -> InfoLine(Lucide.Database, row.name)
            }
        }
    }
}

@Composable
private fun PlaceLines(row: InfoRow.Place) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoIcon(Lucide.Earth)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            row.country?.let { InfoText(it, modifier = Modifier, maxLines = 1) }
            row.locality?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WhenLine(row: InfoRow.When) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        row.date?.let {
            InfoIcon(Lucide.Calendar)
            InfoText(it, modifier = Modifier, maxLines = 1)
        }
        row.time?.let {
            InfoIcon(Lucide.Clock4)
            InfoText(it, modifier = Modifier, maxLines = 1)
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoIcon(icon)
        InfoText(text, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun InfoIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
}

@Composable
private fun InfoText(text: String, modifier: Modifier, maxLines: Int = 2) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun PendingImages() {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
        items(3) { index ->
            Box(
                modifier = Modifier
                    .width(IMAGE_CARD_WIDTH)
                    .height(IMAGE_HEIGHT)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (index == 0) ImageUnavailableText(stringResource(Res.string.detail_images_loading))
            }
        }
    }
}

@Composable
private fun ImageUnavailable() {
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .width(IMAGE_CARD_WIDTH)
            .height(IMAGE_HEIGHT)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        ImageUnavailableText()
    }
}

@Composable
private fun ImageUnavailableText(text: String = stringResource(Res.string.feed_image_unavailable)) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
