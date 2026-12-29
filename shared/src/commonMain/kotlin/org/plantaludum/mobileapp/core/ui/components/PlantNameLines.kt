package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.plantaludum.mobileapp.core.domain.PlantNames
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay

internal const val PLANT_VERNACULAR_NAME_TAG = "plant-vernacular-name"
internal const val PLANT_SCIENTIFIC_NAME_TAG = "plant-scientific-name"

/**
 * The names that a plant shows outside a game, as chosen in the settings. The root of the app
 * provides the stored choice, so that a change redraws every open screen without a reload. The
 * species search and the game do not read it: the search always shows both names, and a game has
 * its own setting.
 */
val LocalPlantNameDisplay = compositionLocalOf { PlantNameDisplay.BOTH }

/**
 * The names of a plant above its images, for the [display] that gave [names].
 *
 * The block has the same height for every plant of a list, so that the images below line up:
 * - with [PlantNameDisplay.BOTH] it always has two lines, and a missing name leaves its line
 *   blank instead of removing it;
 * - with the other choices it always has one line, limited to one line of text.
 */
@Composable
fun PlantNameLines(names: PlantNames, display: PlantNameDisplay, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (display == PlantNameDisplay.BOTH) {
            Text(
                text = nameLineText(names.first.takeUnless { names.firstIsScientific }),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                // One line max: a long vernacular must not make this card taller than its
                // neighbours and push its image out of line.
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(PLANT_VERNACULAR_NAME_TAG),
            )
            Text(
                text = nameLineText(if (names.firstIsScientific) names.first else names.second),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(PLANT_SCIENTIFIC_NAME_TAG),
            )
        } else {
            Text(
                text = names.first,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = if (names.firstIsScientific) FontStyle.Italic else FontStyle.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(if (names.firstIsScientific) PLANT_SCIENTIFIC_NAME_TAG else PLANT_VERNACULAR_NAME_TAG),
            )
        }
    }
}

/**
 * Text of a name line: the name, or a single space when there is none, so the line always
 * occupies the style's line height and the image below starts at the same y on every
 * card. A space (rather than an empty string) is what makes Text measure one line.
 */
internal fun nameLineText(name: String?): String = name?.takeIf { it.isNotBlank() } ?: " "
