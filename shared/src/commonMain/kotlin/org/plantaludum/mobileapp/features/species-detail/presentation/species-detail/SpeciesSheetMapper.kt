package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

import org.plantaludum.mobileapp.core.i18n.RangeTexts
import org.plantaludum.mobileapp.core.i18n.formatRange
import org.plantaludum.mobileapp.features.`species-detail`.domain.ChosenOption
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNode
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNodeType
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionValue
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription

/** The texts of the app that [speciesSheet] needs. Every other text comes from the description. */
class SpeciesSheetTexts(
    val typeFact: (PlantTypeFact) -> String,
    val range: RangeTexts,
    /** Label of the line that joins the soil reaction, the soil humidity and the nitrogen. */
    val soilLabel: String,
    /** A label followed by its value, for a value written inside a line: "Reaction: 7". */
    val labelledValue: (label: String, value: String) -> String,
)

private const val OPTION_SEPARATOR = ", "
private const val PART_SEPARATOR = "; "

/** A field that holds a value, with its place in the layout. */
private class Field(val path: String, val label: String, val node: DescriptionNode, val value: DescriptionValue)

/**
 * The sections of the species detail for [description], as [SpeciesSheetLayout] places its
 * fields. A path or an option key that the layout does not know is left out, never an error.
 */
fun speciesSheet(description: SpeciesDescription, texts: SpeciesSheetTexts): SpeciesSheet {
    val fields = buildList { description.sections.forEach { collectFields(it, inheritedLabel = null, into = this) } }
    fun field(path: String) = fields.firstOrNull { it.path == path }
    fun line(path: String) = field(path)?.toLine(texts)
    fun linesUnder(path: String) = fields.filter { it.path.startsWith("$path.") }.mapNotNull { it.toLine(texts) }

    val height = line(SpeciesSheetLayout.MAXIMAL_HEIGHT)
    val indigenous = field(SpeciesSheetLayout.INDIGENOUS)
    val indigenousLine = indigenous?.toLine(texts)

    val groups = listOf(
        RecogniseGroupKind.HABIT to linesUnder(SpeciesSheetLayout.HABIT) + listOfNotNull(line(SpeciesSheetLayout.PARTICULAR_SIGNS)),
        RecogniseGroupKind.LEAVES to linesUnder(SpeciesSheetLayout.LEAVES),
        RecogniseGroupKind.FLOWERS to linesUnder(SpeciesSheetLayout.FLOWERS),
        RecogniseGroupKind.FRUITS to linesUnder(SpeciesSheetLayout.FRUITS),
    ).filter { (_, lines) -> lines.isNotEmpty() }.map { (kind, lines) -> RecogniseGroup(kind, lines) }
    val lookAlikes = lookAlikes(description, texts)

    val flowering = field(SpeciesSheetLayout.FLOWERING_SEASON)?.toPeriod()
    val fruiting = field(SpeciesSheetLayout.FRUITING_SEASON)?.toPeriod()

    return SpeciesSheet(
        keyFacts = listOfNotNull(
            typeFact(field(SpeciesSheetLayout.PLANT_TYPE), field(SpeciesSheetLayout.DEVELOPMENT_TYPE), texts),
            height?.let { KeyFact(KeyFactKind.HEIGHT, it.text, it) },
            indigenousLine?.let { line ->
                val status = indigenous?.topOption()?.text()?.capitalized() ?: line.text
                KeyFact(KeyFactKind.INDIGENOUS, status, line)
            },
        ),
        didYouKnow = listOfNotNull(
            line(SpeciesSheetLayout.ANECDOTE)?.let { DidYouKnowText(DidYouKnowKind.ANECDOTE, it) },
            line(SpeciesSheetLayout.PROPERTIES)?.let { DidYouKnowText(DidYouKnowKind.PROPERTIES, it) },
        ),
        recognise = RecogniseSection(height, groups, lookAlikes)
            .takeIf { height != null || groups.isNotEmpty() || lookAlikes.isNotEmpty() },
        season = SeasonSection(flowering, fruiting).takeIf { flowering != null || fruiting != null },
        whereToFind = listOfNotNull(
            line(SpeciesSheetLayout.PREFERRED_HABITAT),
            line(SpeciesSheetLayout.ALTITUDE),
            indigenousLine,
            line(SpeciesSheetLayout.LIGHT),
            soilLine(
                listOfNotNull(
                    line(SpeciesSheetLayout.SOIL_REACTION),
                    line(SpeciesSheetLayout.SOIL_HUMIDITY),
                    line(SpeciesSheetLayout.NITROGEN),
                ),
                texts,
            ),
            line(SpeciesSheetLayout.POLLINATION),
            line(SpeciesSheetLayout.DISPERSAL),
        ),
        goodToKnow = listOfNotNull(line(SpeciesSheetLayout.HUMAN_TOXICITY)) +
            linesUnder(SpeciesSheetLayout.HUMAN_TOXICITY) +
            listOfNotNull(line(SpeciesSheetLayout.ALLERGY), line(SpeciesSheetLayout.USAGES)) +
            linesUnder(SpeciesSheetLayout.USAGES),
        valueCount = description.filledCount,
        verifiedCount = description.verifiedCount,
    )
}

private fun collectFields(node: DescriptionNode, inheritedLabel: String?, into: MutableList<Field>) {
    val label = node.label?.takeIf { it.isNotBlank() } ?: inheritedLabel
    val value = node.value
    if (node.type == DescriptionNodeType.FIELD && value != null) {
        into += Field(SpeciesSheetLayout.normalized(node.path), label ?: node.path.substringAfterLast('.'), node, value)
    }
    node.children.forEach { collectFields(it, label, into) }
}

private fun ChosenOption.text(): String = label?.takeIf { it.isNotBlank() } ?: key

private fun String.capitalized(): String = replaceFirstChar { it.titlecase() }

// sortedByDescending is stable: options of the same weight keep the order of the schema.
private fun DescriptionValue.Choice.byWeight(): List<ChosenOption> = options.sortedByDescending { it.weight }

private fun Field.topOption(): ChosenOption? = (value as? DescriptionValue.Choice)?.byWeight()?.firstOrNull()

private fun Field.text(texts: SpeciesSheetTexts): String? = when (value) {
    is DescriptionValue.Choice -> value.byWeight().joinToString(OPTION_SEPARATOR) { it.text() }
    is DescriptionValue.Range ->
        formatRange(value.min, value.max, node.unit, texts.range, upToFromZero = path != SpeciesSheetLayout.ALTITUDE)
    is DescriptionValue.Text -> value.text.trim()
    is DescriptionValue.TaxonName -> value.name.trim()
}.takeIf { it.isNotBlank() }

private fun Field.toLine(texts: SpeciesSheetTexts): SheetLine? =
    text(texts)?.let { SheetLine(label, it, node.verified, node.sources) }

private fun Field.toPeriod(): SeasonPeriod? {
    val months = (value as? DescriptionValue.Choice)?.options.orEmpty().mapNotNull { SpeciesSheetLayout.monthOf(it.key) }.toSet()
    return SeasonPeriod(label, months, node.verified, node.sources).takeIf { months.isNotEmpty() }
}

private fun joined(label: String, text: String, parts: List<SheetLine>) = SheetLine(
    label = label,
    text = text,
    verified = parts.all { it.verified },
    sources = parts.flatMap { it.sources }.distinct(),
    parts = parts,
)

private fun typeFact(plantType: Field?, developmentType: Field?, texts: SpeciesSheetTexts): KeyFact? {
    val type = plantType?.topOption()
    val development = developmentType?.topOption()
    val parts = listOfNotNull(
        plantType?.takeIf { type != null }?.toLine(texts),
        developmentType?.takeIf { development != null }?.toLine(texts),
    )
    if (parts.isEmpty()) return null
    val known = if (type != null && development != null) SpeciesSheetLayout.typeFact(type.key, development.key) else null
    val text = known?.let(texts.typeFact) ?: listOfNotNull(type, development).joinToString(" ") { it.text() }.capitalized()
    return KeyFact(KeyFactKind.TYPE, text, parts.singleOrNull() ?: joined(parts.first().label, text, parts))
}

private fun soilLine(parts: List<SheetLine>, texts: SpeciesSheetTexts): SheetLine? {
    if (parts.isEmpty()) return null
    return joined(texts.soilLabel, parts.joinToString(PART_SEPARATOR) { texts.labelledValue(it.label, it.text) }, parts)
}

private fun lookAlikes(description: SpeciesDescription, texts: SpeciesSheetTexts): List<LookAlike> {
    val items = buildList { description.sections.forEach { collectLookAlikeItems(it, this) } }
    return items.mapNotNull { item ->
        val fields = buildList { collectFields(item, inheritedLabel = null, into = this) }
        val name = fields.firstOrNull { it.path == SpeciesSheetLayout.LOOK_ALIKE_NAME } ?: return@mapNotNull null
        val line = name.toLine(texts) ?: return@mapNotNull null
        LookAlike(
            name = line.text,
            description = fields.firstOrNull { it.path == SpeciesSheetLayout.LOOK_ALIKE_DESCRIPTION }?.text(texts),
            taxonId = (name.value as? DescriptionValue.TaxonName)?.taxonId?.takeIf { it.isNotBlank() },
            line = line,
        )
    }
}

private fun collectLookAlikeItems(node: DescriptionNode, into: MutableList<DescriptionNode>) {
    if (node.type == DescriptionNodeType.ITEM && SpeciesSheetLayout.normalized(node.path) == SpeciesSheetLayout.LOOK_ALIKES) {
        into += node
    } else {
        node.children.forEach { collectLookAlikeItems(it, into) }
    }
}
