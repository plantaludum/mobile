package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SheetLine
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.species_cd_see_sources
import plantaludum.shared.generated.resources.species_verified

const val SPECIES_LINE_TAG = "species-line"
const val SPECIES_VERIFIED_MARK_TAG = "species-verified-mark"

/** Prefix of the tag of a section of the detail, followed by the name of its [SpeciesSection]. */
const val SPECIES_SECTION_TAG = "species-section-"

/** The sections of the detail, in the order of the screen. Those of [shortcuts] have a shortcut under the header. */
enum class SpeciesSection {
    DID_YOU_KNOW, RECOGNISE, SEASON, WHERE, CLASSIFICATION, GOOD_TO_KNOW, OTHER_NAMES;

    companion object {
        val shortcuts = listOf(RECOGNISE, SEASON, WHERE, CLASSIFICATION, GOOD_TO_KNOW)
    }
}

/**
 * The mark of a verified value: a check in a badge, so that its shape tells it apart and not its
 * colour. Inside a line, a screen reader hears "verified" after the label and the value.
 */
@Composable
internal fun VerifiedMark(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Lucide.BadgeCheck,
        contentDescription = stringResource(Res.string.species_verified),
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(16.dp).testTag(SPECIES_VERIFIED_MARK_TAG),
    )
}

/** Makes the element a button that opens the sheet of the sources of the value it shows. */
@Composable
internal fun Modifier.opensSources(onClick: () -> Unit): Modifier =
    clickable(onClickLabel = stringResource(Res.string.species_cd_see_sources), role = Role.Button, onClick = onClick)

/** A section of the detail under a divider: its title, announced as a heading, then its content. */
@Composable
internal fun SheetSection(
    section: SpeciesSection,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().testTag(SPECIES_SECTION_TAG + section.name)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SectionTitle(
            title = title,
            color = MaterialTheme.colorScheme.onSurface,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            trailing = trailing,
        )
        content()
        Spacer(Modifier.height(16.dp))
    }
}

/**
 * One value of the description: its label as the API served it, its value, and the verified mark
 * when it carries one. A tap opens the sheet of its sources.
 */
@Composable
internal fun SheetLineRow(
    line: SheetLine,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(SPECIES_LINE_TAG)
            .opensSources(onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(line.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(line.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        if (line.showsVerifiedMark) VerifiedMark()
    }
}
