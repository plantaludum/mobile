package org.plantaludum.mobileapp.features.`species-detail`.domain

import kotlinx.serialization.Serializable

/** A taxon as the taxon read serves it. */
@Serializable
data class SpeciesTaxon(
    val id: String,
    /** Full scientific name, with its authorship when known: "Papaver rhoeas L.". */
    val scientificName: String,
    /** The name without its authorship: "Papaver rhoeas". Null when the referential does not hold it. */
    val canonicalName: String? = null,
    val classification: SpeciesClassification,
    /** In the first requested language that has a name, else in English, else null. */
    val vernacularName: String? = null,
)

/** The ranks above a taxon. A rank is null when unknown. */
@Serializable
data class SpeciesClassification(
    val kingdom: String? = null,
    val phylum: String? = null,
    val clazz: String? = null,
    val order: String? = null,
    val family: String? = null,
    val genus: String? = null,
)

/** The vernacular names of a taxon in one language, the preferred name first. */
@Serializable
data class VernacularNameGroup(
    /** ISO 639-1 code when the language has one, else its ISO 639-3 code. */
    val language: String,
    val names: List<VernacularName>,
)

@Serializable
data class VernacularName(
    val name: String,
    val preferred: Boolean = false,
)

/** One page of the photos of a taxon, the most recent observation first. */
@Serializable
data class SpeciesPhotosPage(
    val items: List<SpeciesPhoto>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    /** True while the API is still fetching photos of this taxon: an empty page may fill soon. */
    val pending: Boolean = false,
)

/** One observation of a taxon with its displayable image. */
@Serializable
data class SpeciesPhoto(
    /** Observation id. */
    val id: Long,
    val imageUrl: String,
    /** Embeds the licence as its server enum name: show it through `humanizeLicence`. */
    val attributionText: String,
    /** Server enum name of the licence, such as `CC_BY_NC`. */
    val licenseType: String,
    val rightsHolder: String? = null,
    /** ISO 8601 date of the observation. */
    val eventDate: String,
    /** Local time at the place of the observation, `HH:mm:ss`. */
    val eventTime: String? = null,
    /** ISO 3166-1 alpha-2 code. */
    val countryCode: String? = null,
    /** Place name in the language of the source. */
    val locality: String? = null,
    val institutionCode: String? = null,
)
