package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource

/** The sections of a species detail that come from its description. An empty list or a null section is not shown. */
data class SpeciesSheet(
    /** Up to three, in this order: type, height, indigenous status. */
    val keyFacts: List<KeyFact> = emptyList(),
    /** The anecdote first. */
    val didYouKnow: List<DidYouKnowText> = emptyList(),
    val recognise: RecogniseSection? = null,
    val season: SeasonSection? = null,
    val whereToFind: List<SheetLine> = emptyList(),
    val goodToKnow: List<SheetLine> = emptyList(),
    /** Number of values of the whole description, shown or not. */
    val valueCount: Int = 0,
    /** Number of verified values of the whole description, shown or not. */
    val verifiedCount: Int = 0,
) {
    /** True when at least one value shown carries the verified mark, which the footer then explains. */
    val showsVerifiedValue: Boolean
        get() = keyFacts.any { it.line.showsVerifiedMark } ||
            didYouKnow.any { it.line.showsVerifiedMark } ||
            recognise?.let { section ->
                section.height?.showsVerifiedMark == true ||
                    section.groups.any { group -> group.lines.any { it.showsVerifiedMark } } ||
                    section.lookAlikes.any { it.line.showsVerifiedMark }
            } == true ||
            season?.let { it.flowering?.verified == true || it.fruiting?.verified == true } == true ||
            whereToFind.any { it.showsVerifiedMark } ||
            goodToKnow.any { it.showsVerifiedMark }
}

/**
 * One line of the detail, with what the sheet of its sources shows. A line made of several
 * values lists them in [parts]: it is verified when each of them is, and its sources are theirs.
 */
data class SheetLine(
    /** As the API served it. */
    val label: String,
    val text: String,
    val verified: Boolean,
    val sources: List<DescriptionSource>,
    val parts: List<SheetLine> = emptyList(),
) {
    /** True when the line or one of its [parts] is verified. */
    val showsVerifiedMark: Boolean get() = verified || parts.any { it.verified }
}

enum class KeyFactKind { TYPE, HEIGHT, INDIGENOUS }

/** A short fact of the header: [text] is what the header shows, [line] the value it comes from. */
data class KeyFact(val kind: KeyFactKind, val text: String, val line: SheetLine)

enum class DidYouKnowKind { ANECDOTE, PROPERTIES }

data class DidYouKnowText(val kind: DidYouKnowKind, val line: SheetLine)

data class RecogniseSection(
    val height: SheetLine? = null,
    /** Only the groups that have a line, in the order of [RecogniseGroupKind]. */
    val groups: List<RecogniseGroup> = emptyList(),
    val lookAlikes: List<LookAlike> = emptyList(),
)

enum class RecogniseGroupKind { HABIT, LEAVES, FLOWERS, FRUITS }

/** [lines] is never empty and follows the order of the description. */
data class RecogniseGroup(val kind: RecogniseGroupKind, val lines: List<SheetLine>)

/** A species the plant is confused with. [taxonId] is null when its detail cannot be opened. */
data class LookAlike(
    val name: String,
    val description: String?,
    val taxonId: String?,
    /** The name as a line, for the sheet of its sources. */
    val line: SheetLine,
)

/** At least one of the two periods is set. */
data class SeasonSection(val flowering: SeasonPeriod? = null, val fruiting: SeasonPeriod? = null) {
    val flowerMonths: Set<Int> get() = flowering?.months.orEmpty()
    val fruitMonths: Set<Int> get() = fruiting?.months.orEmpty()
}

/** [months] is never empty and holds numbers from 1 to 12. The screen writes the period in words. */
data class SeasonPeriod(
    val label: String,
    val months: Set<Int>,
    val verified: Boolean,
    val sources: List<DescriptionSource>,
)
