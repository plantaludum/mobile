package org.plantaludum.mobileapp.features.`species-detail`.domain

import kotlinx.serialization.Serializable

/** The description of a taxon: the nodes of the description schema that lead to a value. */
@Serializable
data class SpeciesDescription(
    val taxonId: String,
    /** Number of values of the whole description. */
    val filledCount: Int,
    /** Number of verified values of the whole description. */
    val verifiedCount: Int,
    /** Top-level nodes, in the order of the schema. Empty when the taxon has no value. */
    val sections: List<DescriptionNode>,
)

@Serializable
data class DescriptionNode(
    /**
     * Keys from the top of the schema joined by dots. An item of a list is its own segment,
     * `type` followed by its index: `morphology.vegetative.buds.type0.bud-length`.
     */
    val path: String,
    val type: DescriptionNodeType,
    /** In the first requested language that has a label, else in French. */
    val label: String? = null,
    /** Key of the option of the parent choice field that opens this node. */
    val openedBy: String? = null,
    /** Null for a node that is not a field. */
    val kind: DescriptionFieldKind? = null,
    /** Unit of a range field, such as `cm`. */
    val unit: String? = null,
    /** Null for a node that is not a field, and for a field that only leads to the fields its options open. */
    val value: DescriptionValue? = null,
    /** In the order they were given. Empty without a value. */
    val sources: List<DescriptionSource> = emptyList(),
    val verified: Boolean = false,
    /** In the order of the schema; the items of a list in the order of their index. */
    val children: List<DescriptionNode> = emptyList(),
)

/** [UNKNOWN] stands for a type this version of the app does not know. */
@Serializable
enum class DescriptionNodeType { GROUP, LIST, ITEM, FIELD, UNKNOWN }

/** [UNKNOWN] stands for a kind this version of the app does not know. */
@Serializable
enum class DescriptionFieldKind { WEIGHTED_CHOICE, MULTIPLE_CHOICE, SINGLE_CHOICE, TEXT, RANGE, TAXON_NAME, UNKNOWN }

/** A value. The kind of its field tells which class it is. */
@Serializable
sealed interface DescriptionValue {

    /** The chosen options of a choice field, in the order of the schema. */
    @Serializable
    data class Choice(val options: List<ChosenOption>) : DescriptionValue

    /** [max] equals [min] for a single number. */
    @Serializable
    data class Range(val min: Double, val max: Double) : DescriptionValue

    @Serializable
    data class Text(val text: String) : DescriptionValue

    /** A scientific name as it was entered. [taxonId] is set when exactly one taxon of the referential has this name. */
    @Serializable
    data class TaxonName(val name: String, val taxonId: String? = null) : DescriptionValue
}

@Serializable
data class ChosenOption(
    val key: String,
    val label: String? = null,
    /** Frequency of the option, above 0 and at most 1. */
    val weight: Double,
)

@Serializable
data class DescriptionSource(
    val kind: DescriptionSourceKind,
    val reference: String,
)

/**
 * [REFERENCE] is a work cited as free text, [OBSERVATION] a personal observation. [UNKNOWN]
 * stands for a kind this version of the app does not know.
 */
@Serializable
enum class DescriptionSourceKind { ISBN, URL, DOI, REFERENCE, OBSERVATION, UNKNOWN }
