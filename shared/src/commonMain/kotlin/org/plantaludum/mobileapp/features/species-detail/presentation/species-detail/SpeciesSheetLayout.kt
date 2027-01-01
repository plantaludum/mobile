package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

/**
 * Which field of a description goes where on the species detail. The paths are those of the
 * description schema, without list indexes: compare them with [normalized] paths. A field that
 * is not named here is not shown. To show one more field, add its path here and read it in
 * [speciesSheet].
 */
object SpeciesSheetLayout {
    const val PLANT_TYPE = "morphology.vegetative.type"
    const val DEVELOPMENT_TYPE = "morphology.life-mode.dev-type"
    const val MAXIMAL_HEIGHT = "morphology.outlook.maximal-height"
    const val INDIGENOUS = "repartition.indigenous"

    const val ANECDOTE = "properties.anecdote"
    const val PROPERTIES = "properties.property"

    /** The fields under this path, not the field itself, make the group of the habit and the stem. */
    const val HABIT = PLANT_TYPE
    const val PARTICULAR_SIGNS = "morphology.particular-signs"
    const val LEAVES = "morphology.vegetative.leaves"
    const val FLOWERS = "morphology.reproductive.flower.inflorescence"
    const val FRUITS = "morphology.reproductive.flower.fruit"

    /** The list whose items are the look-alikes. */
    const val LOOK_ALIKES = "not-confuse.confusion-threat.yes"
    const val LOOK_ALIKE_NAME = "$LOOK_ALIKES.name"
    const val LOOK_ALIKE_DESCRIPTION = "$LOOK_ALIKES.description"

    const val FLOWERING_SEASON = "morphology.reproductive.flower.season-flower"
    const val FRUITING_SEASON = "morphology.reproductive.flower.season-fruit"

    /** Option keys of the two season fields, in the order of the schema: the first one is January. */
    val MONTH_KEYS = listOf(
        "january", "february", "march", "april", "may", "june",
        "july", "august", "september", "october", "november", "december",
    )

    const val PREFERRED_HABITAT = "ecology.habitat.preferred-habitat"
    const val ALTITUDE = "ecology.habitat.amplitude"
    const val LIGHT = "ecology.preferences.light"
    const val SOIL_REACTION = "ecology.preferences.ph"
    const val SOIL_HUMIDITY = "ecology.preferences.soil-humidity"
    const val NITROGEN = "ecology.preferences.nitrogen"
    const val POLLINATION = "ecology.reprod.pollination"
    const val DISPERSAL = "ecology.reprod.dispersion"

    const val HUMAN_TOXICITY = "properties.human-toxicity"
    const val ALLERGY = "properties.allergy"
    const val USAGES = "properties.usages"

    private val TYPE_FACTS = mapOf(
        ("herbaceous" to "annual") to PlantTypeFact.ANNUAL_HERB,
        ("herbaceous" to "biennial") to PlantTypeFact.BIENNIAL_HERB,
        ("herbaceous" to "perennial") to PlantTypeFact.PERENNIAL_HERB,
        ("woody" to "perennial") to PlantTypeFact.WOODY_PERENNIAL,
    )

    // The API writes an item of a list as `type` and its index, and never at the top of a path.
    private val ITEM_SEGMENT = Regex("type(0|[1-9][0-9]*)")

    /** [path] without the segments of its list items: `a.list.type0.field` gives `a.list.field`. */
    fun normalized(path: String): String =
        path.split('.').filterIndexed { index, segment -> index == 0 || !ITEM_SEGMENT.matches(segment) }.joinToString(".")

    /** The month, from 1 to 12, of an option key of a season field; null for a key that is not a month. */
    fun monthOf(optionKey: String): Int? = MONTH_KEYS.indexOf(optionKey).takeIf { it >= 0 }?.plus(1)

    /** The fact the app has a text for, from the option keys of [PLANT_TYPE] and [DEVELOPMENT_TYPE]. */
    fun typeFact(plantTypeKey: String, developmentTypeKey: String): PlantTypeFact? =
        TYPE_FACTS[plantTypeKey to developmentTypeKey]
}

/** A type of plant with its type of development that the app words itself. */
enum class PlantTypeFact { ANNUAL_HERB, BIENNIAL_HERB, PERENNIAL_HERB, WOODY_PERENNIAL }
