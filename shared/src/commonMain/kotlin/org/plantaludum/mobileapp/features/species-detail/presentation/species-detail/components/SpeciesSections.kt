package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Cherry
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Flower2
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Ruler
import com.composables.icons.lucide.Sprout
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.ui.components.MonthWheel
import org.plantaludum.mobileapp.core.ui.components.MonthWheelRing
import org.plantaludum.mobileapp.core.ui.components.MonthWheelRingMark
import org.plantaludum.mobileapp.core.ui.components.SectionTitleDefaults
import org.plantaludum.mobileapp.core.ui.components.monthPeriodText
import org.plantaludum.mobileapp.core.ui.components.opensSpeciesPage
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.DidYouKnowText
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.LookAlike
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.RecogniseGroup
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.RecogniseGroupKind
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.RecogniseSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SeasonPeriod
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SeasonSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SheetLine
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesSheet
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.species_cd_sources_of
import plantaludum.shared.generated.resources.species_did_you_know_position
import plantaludum.shared.generated.resources.species_flowering_now
import plantaludum.shared.generated.resources.species_group_flowers
import plantaludum.shared.generated.resources.species_group_fruits
import plantaludum.shared.generated.resources.species_group_habit
import plantaludum.shared.generated.resources.species_group_leaves
import plantaludum.shared.generated.resources.species_look_alikes
import plantaludum.shared.generated.resources.species_rank_family
import plantaludum.shared.generated.resources.species_rank_genus
import plantaludum.shared.generated.resources.species_rank_order
import plantaludum.shared.generated.resources.species_rank_species
import plantaludum.shared.generated.resources.species_section_classification
import plantaludum.shared.generated.resources.species_section_did_you_know
import plantaludum.shared.generated.resources.species_section_good_to_know
import plantaludum.shared.generated.resources.species_section_other_names
import plantaludum.shared.generated.resources.species_section_recognise
import plantaludum.shared.generated.resources.species_section_season
import plantaludum.shared.generated.resources.species_section_sources
import plantaludum.shared.generated.resources.species_section_where
import plantaludum.shared.generated.resources.species_see_all_names
import plantaludum.shared.generated.resources.species_show_more
import plantaludum.shared.generated.resources.species_source_classification
import plantaludum.shared.generated.resources.species_source_description
import plantaludum.shared.generated.resources.species_source_photos
import plantaludum.shared.generated.resources.species_source_with_detail
import plantaludum.shared.generated.resources.species_verified_count
import plantaludum.shared.generated.resources.species_verified_legend

const val SPECIES_DID_YOU_KNOW_CARD_TAG = "species-did-you-know-card"
const val SPECIES_DID_YOU_KNOW_COUNTER_TAG = "species-did-you-know-counter"

/** Prefix of the tag of a group of "Recognise it", followed by the name of its [RecogniseGroupKind]. */
const val SPECIES_GROUP_TAG = "species-group-"

/** Prefix of the tag of "Show more", followed by the name of the [RecogniseGroupKind] of its group. */
const val SPECIES_SHOW_MORE_TAG = "species-show-more-"
const val SPECIES_LOOK_ALIKE_TAG = "species-look-alike"
const val SPECIES_LOOK_ALIKE_SOURCES_TAG = "species-look-alike-sources"
const val SPECIES_SEASON_LINE_TAG = "species-season-line"
const val SPECIES_FLOWERING_NOW_TAG = "species-flowering-now"
const val SPECIES_RANK_TAG = "species-rank"
const val SPECIES_NAMES_GROUP_TAG = "species-names-group"
const val SPECIES_SEE_ALL_NAMES_TAG = "species-see-all-names"
const val SPECIES_FOOTER_TAG = "species-footer"
const val SPECIES_VERIFIED_LEGEND_TAG = "species-verified-legend"

/** Lines of a group of "Recognise it" shown before "Show more". */
private const val GROUP_LINES_SHOWN = 4

/** Languages of "Other names" shown before the control that reveals all of them. */
private const val LANGUAGES_SHOWN = 3

private const val NAME_SEPARATOR = ", "

/** The name of the species line of the classification: without its authorship when the taxon read serves that name. */
internal fun speciesLineName(taxon: SpeciesTaxon): String = taxon.canonicalName?.takeIf { it.isNotBlank() } ?: taxon.scientificName

/** One card per text, swiped sideways; the counter follows the card shown and is absent with one card. */
@Composable
internal fun DidYouKnowSection(texts: List<DidYouKnowText>, onLineClick: (SheetLine) -> Unit, modifier: Modifier = Modifier) {
    val pagerState = rememberPagerState { texts.size }
    SheetSection(
        section = SpeciesSection.DID_YOU_KNOW,
        title = stringResource(Res.string.species_section_did_you_know),
        modifier = modifier,
        trailing = if (texts.size > 1) {
            {
                SectionTitleDefaults.TrailingText(
                    text = stringResource(Res.string.species_did_you_know_position, pagerState.currentPage + 1, texts.size),
                    modifier = Modifier.testTag(SPECIES_DID_YOU_KNOW_COUNTER_TAG),
                )
            }
        } else {
            null
        },
    ) {
        HorizontalPager(
            state = pagerState,
            // The end padding lets the next card show its edge, and lets the last card snap to the start.
            contentPadding = PaddingValues(start = 16.dp, end = if (texts.size > 1) 64.dp else 16.dp),
            pageSpacing = 12.dp,
            verticalAlignment = Alignment.Top,
        ) { page ->
            val line = texts[page].line
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.testTag(SPECIES_DID_YOU_KNOW_CARD_TAG).opensSources { onLineClick(line) }.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(line.text, style = MaterialTheme.typography.bodyLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(line.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        if (line.showsVerifiedMark) VerifiedMark()
                    }
                }
            }
        }
    }
}

@Composable
internal fun RecogniseSectionContent(
    recognise: RecogniseSection,
    onLineClick: (SheetLine) -> Unit,
    onLookAlikeClick: (taxonId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetSection(SpeciesSection.RECOGNISE, stringResource(Res.string.species_section_recognise), modifier) {
        recognise.groups.forEach { RecogniseGroupLines(it, onLineClick) }
        recognise.height?.let { SheetLineRow(it, onClick = { onLineClick(it) }, icon = Lucide.Ruler) }
        if (recognise.lookAlikes.isNotEmpty()) {
            SubTitle(stringResource(Res.string.species_look_alikes))
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recognise.lookAlikes.forEach { LookAlikeRow(it, onLineClick, onLookAlikeClick) }
            }
        }
    }
}

@Composable
private fun SubTitle(text: String, icon: ImageVector? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun RecogniseGroupLines(group: RecogniseGroup, onLineClick: (SheetLine) -> Unit) {
    var showAll by rememberSaveable(group.kind) { mutableStateOf(false) }
    val (title, icon) = when (group.kind) {
        RecogniseGroupKind.HABIT -> Res.string.species_group_habit to Lucide.Sprout
        RecogniseGroupKind.LEAVES -> Res.string.species_group_leaves to Lucide.Leaf
        RecogniseGroupKind.FLOWERS -> Res.string.species_group_flowers to Lucide.Flower2
        RecogniseGroupKind.FRUITS -> Res.string.species_group_fruits to Lucide.Cherry
    }
    Column(Modifier.fillMaxWidth().testTag(SPECIES_GROUP_TAG + group.kind.name)) {
        SubTitle(stringResource(title), icon)
        val lines = if (showAll) group.lines else group.lines.take(GROUP_LINES_SHOWN)
        lines.forEach { line -> SheetLineRow(line, onClick = { onLineClick(line) }, modifier = Modifier.padding(start = 32.dp)) }
        if (!showAll && group.lines.size > GROUP_LINES_SHOWN) {
            TextButton(
                onClick = { showAll = true },
                modifier = Modifier.padding(start = 36.dp).testTag(SPECIES_SHOW_MORE_TAG + group.kind.name),
            ) {
                Text(stringResource(Res.string.species_show_more))
            }
        }
    }
}

/**
 * A species the plant is confused with. With a taxon, its name is a button that opens its detail;
 * without, it is text. Its sources have their own button, since the tap on the name is taken.
 */
@Composable
private fun LookAlikeRow(lookAlike: LookAlike, onLineClick: (SheetLine) -> Unit, onLookAlikeClick: (taxonId: String) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .testTag(SPECIES_LOOK_ALIKE_TAG)
                    .then(if (lookAlike.taxonId != null) Modifier.opensSpeciesPage { onLookAlikeClick(lookAlike.taxonId) } else Modifier)
                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = lookAlike.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (lookAlike.line.showsVerifiedMark) VerifiedMark()
                    }
                    lookAlike.description?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (lookAlike.taxonId != null) {
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
            IconButton(onClick = { onLineClick(lookAlike.line) }, modifier = Modifier.testTag(SPECIES_LOOK_ALIKE_SOURCES_TAG)) {
                Icon(
                    imageVector = Lucide.Info,
                    contentDescription = stringResource(Res.string.species_cd_sources_of, lookAlike.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * The wheel of the months with its legend: one line per ring that has months, written in words,
 * and what the plant does in [currentMonth] when it flowers then.
 */
@Composable
internal fun SeasonSectionContent(
    season: SeasonSection,
    currentMonth: Int?,
    formatter: LocaleFormatter,
    onLineClick: (SheetLine) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetSection(SpeciesSection.SEASON, stringResource(Res.string.species_section_season), modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonthWheel(season.flowerMonths, season.fruitMonths, currentMonth, formatter = formatter)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                season.flowering?.let { SeasonLine(MonthWheelRing.FLOWERS, it, formatter, onLineClick) }
                season.fruiting?.let { SeasonLine(MonthWheelRing.FRUITS, it, formatter, onLineClick) }
                if (currentMonth != null && currentMonth in season.flowerMonths) {
                    Row(
                        modifier = Modifier
                            .padding(start = 12.dp, top = 4.dp, end = 16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag(SPECIES_FLOWERING_NOW_TAG)
                            .semantics(mergeDescendants = true) { },
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Lucide.Flower2, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(Res.string.species_flowering_now, formatter.monthName(currentMonth)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonLine(ring: MonthWheelRing, period: SeasonPeriod, formatter: LocaleFormatter, onLineClick: (SheetLine) -> Unit) {
    val line = SheetLine(period.label, monthPeriodText(period.months, formatter), period.verified, period.sources)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(SPECIES_SEASON_LINE_TAG)
            .opensSources { onLineClick(line) }
            .padding(start = 12.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonthWheelRingMark(ring)
        Column(Modifier.weight(1f)) {
            Text(line.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(line.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        if (line.showsVerifiedMark) VerifiedMark()
    }
}

@Composable
internal fun LinesSection(
    section: SpeciesSection,
    lines: List<SheetLine>,
    onLineClick: (SheetLine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when (section) {
        SpeciesSection.GOOD_TO_KNOW -> Res.string.species_section_good_to_know
        else -> Res.string.species_section_where
    }
    SheetSection(section, stringResource(title), modifier) {
        lines.forEach { line -> SheetLineRow(line, onClick = { onLineClick(line) }) }
    }
}

private class Rank(val label: String, val name: String, val italic: Boolean, val isSpecies: Boolean = false)

/** The order, the family, the genus and the species, each indented under the rank above. An unknown rank has no line. */
@Composable
internal fun ClassificationSection(taxon: SpeciesTaxon, modifier: Modifier = Modifier) {
    val classification = taxon.classification
    val ranks = listOfNotNull(
        classification.order?.takeIf { it.isNotBlank() }?.let { Rank(stringResource(Res.string.species_rank_order), it, italic = false) },
        classification.family?.takeIf { it.isNotBlank() }?.let { Rank(stringResource(Res.string.species_rank_family), it, italic = false) },
        classification.genus?.takeIf { it.isNotBlank() }?.let { Rank(stringResource(Res.string.species_rank_genus), it, italic = true) },
        Rank(stringResource(Res.string.species_rank_species), speciesLineName(taxon), italic = true, isSpecies = true),
    )
    SheetSection(SpeciesSection.CLASSIFICATION, stringResource(Res.string.species_section_classification), modifier) {
        ranks.forEachIndexed { index, rank ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .then(if (rank.isSpecies) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp)) else Modifier)
                    .padding(start = 10.dp + 12.dp * index, end = 10.dp, top = 8.dp, bottom = 8.dp)
                    .testTag(SPECIES_RANK_TAG)
                    .semantics(mergeDescendants = true) { },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = rank.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = if (rank.italic) FontStyle.Italic else FontStyle.Normal,
                    color = if (rank.isSpecies) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(rank.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The title of a group of names: the language in the language of the app, or its code when the device cannot name it. */
internal fun languageTitle(code: String, formatter: LocaleFormatter): String =
    formatter.languageName(code)?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.titlecase() } ?: code

/** The vernacular names by language, whatever the choice of the species names. [groups] holds at least one name. */
@Composable
internal fun OtherNamesSection(groups: List<VernacularNameGroup>, formatter: LocaleFormatter, modifier: Modifier = Modifier) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val nameCount = groups.sumOf { it.names.size }
    SheetSection(SpeciesSection.OTHER_NAMES, stringResource(Res.string.species_section_other_names), modifier) {
        (if (showAll) groups else groups.take(LANGUAGES_SHOWN)).forEach { group ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag(SPECIES_NAMES_GROUP_TAG)
                    .semantics(mergeDescendants = true) { },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = languageTitle(group.language, formatter),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(84.dp).padding(top = 2.dp),
                )
                Text(
                    text = group.names.joinToString(NAME_SEPARATOR) { it.name },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (!showAll && groups.size > LANGUAGES_SHOWN) {
            TextButton(onClick = { showAll = true }, modifier = Modifier.padding(horizontal = 4.dp).testTag(SPECIES_SEE_ALL_NAMES_TAG)) {
                Text(pluralStringResource(Res.plurals.species_see_all_names, nameCount, nameCount))
            }
        }
    }
}

/**
 * The end of the detail: what the verified mark means when the detail shows one, how many values
 * of the description are verified, and where the information comes from. [sheet] is null for a
 * species without a description, which names neither Botascopia nor a count.
 */
@Composable
internal fun SourcesFooter(sheet: SpeciesSheet?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 20.dp)
            .testTag(SPECIES_FOOTER_TAG),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.species_section_sources),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (sheet?.showsVerifiedValue == true) {
            Row(
                modifier = Modifier.testTag(SPECIES_VERIFIED_LEGEND_TAG).semantics(mergeDescendants = true) { },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerifiedMark(Modifier.padding(top = 2.dp))
                FooterText(stringResource(Res.string.species_verified_legend))
            }
        }
        if (sheet != null) {
            FooterText(
                stringResource(
                    Res.string.species_source_with_detail,
                    stringResource(Res.string.species_source_description),
                    stringResource(Res.string.species_verified_count, sheet.verifiedCount, sheet.valueCount),
                ),
            )
        }
        FooterText(stringResource(Res.string.species_source_photos))
        FooterText(stringResource(Res.string.species_source_classification))
    }
}

@Composable
private fun FooterText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
