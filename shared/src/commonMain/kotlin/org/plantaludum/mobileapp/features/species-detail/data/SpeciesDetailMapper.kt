package org.plantaludum.mobileapp.features.`species-detail`.data

import org.plantaludum.api.sdk.model.DescriptionNodeDtoOut
import org.plantaludum.api.sdk.model.DescriptionSourceDtoOut
import org.plantaludum.api.sdk.model.DescriptionValueDtoOut
import org.plantaludum.api.sdk.model.SpeciesObservationDtoOut
import org.plantaludum.api.sdk.model.TaxonDescriptionDtoOut
import org.plantaludum.api.sdk.model.TaxonDtoOut
import org.plantaludum.api.sdk.model.TaxonPhotoPageDtoOut
import org.plantaludum.api.sdk.model.TaxonVernacularNamesDtoOut
import org.plantaludum.mobileapp.features.`species-detail`.domain.ChosenOption
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionFieldKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNode
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNodeType
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSourceKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionValue
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesClassification
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhoto
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhotosPage
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularName
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup

internal fun TaxonDtoOut.toSpeciesTaxon() = SpeciesTaxon(
    id = id,
    scientificName = scientificName,
    canonicalName = canonicalName?.trim()?.ifEmpty { null },
    classification = SpeciesClassification(
        kingdom = classification.kingdom,
        phylum = classification.phylum,
        clazz = classification.clazz,
        order = classification.order,
        family = classification.family,
        genus = classification.genus,
    ),
    vernacularName = vernacularName,
)

internal fun TaxonVernacularNamesDtoOut.toNameGroups(): List<VernacularNameGroup> = groups.map { group ->
    VernacularNameGroup(group.language, group.names.map { VernacularName(it.name, it.preferred) })
}

internal fun TaxonPhotoPageDtoOut.toPhotosPage() = SpeciesPhotosPage(
    items = items.map { it.toSpeciesPhoto() },
    page = page,
    size = propertySize,
    totalElements = totalElements,
    totalPages = totalPages,
    pending = pending,
)

private fun SpeciesObservationDtoOut.toSpeciesPhoto() = SpeciesPhoto(
    id = id,
    imageUrl = image.url,
    attributionText = image.attributionText,
    licenseType = image.licenseType,
    rightsHolder = image.rightsHolder,
    eventDate = eventDate,
    eventTime = eventTime,
    countryCode = countryCode,
    locality = locality,
    institutionCode = institutionCode,
)

internal fun TaxonDescriptionDtoOut.toSpeciesDescription() = SpeciesDescription(
    taxonId = taxonId,
    filledCount = filledCount,
    verifiedCount = verifiedCount,
    sections = sections.map { it.toDomain() },
)

private fun DescriptionNodeDtoOut.toDomain(): DescriptionNode = DescriptionNode(
    path = path,
    type = when (type) {
        DescriptionNodeDtoOut.Type.GROUP -> DescriptionNodeType.GROUP
        DescriptionNodeDtoOut.Type.LIST -> DescriptionNodeType.LIST
        DescriptionNodeDtoOut.Type.ITEM -> DescriptionNodeType.ITEM
        DescriptionNodeDtoOut.Type.FIELD -> DescriptionNodeType.FIELD
        DescriptionNodeDtoOut.Type.UNKNOWN_DEFAULT_OPEN_API -> DescriptionNodeType.UNKNOWN
    },
    label = label,
    openedBy = openedBy,
    kind = when (kind) {
        DescriptionNodeDtoOut.Kind.WEIGHTED_CHOICE -> DescriptionFieldKind.WEIGHTED_CHOICE
        DescriptionNodeDtoOut.Kind.MULTIPLE_CHOICE -> DescriptionFieldKind.MULTIPLE_CHOICE
        DescriptionNodeDtoOut.Kind.SINGLE_CHOICE -> DescriptionFieldKind.SINGLE_CHOICE
        DescriptionNodeDtoOut.Kind.TEXT -> DescriptionFieldKind.TEXT
        DescriptionNodeDtoOut.Kind.RANGE -> DescriptionFieldKind.RANGE
        DescriptionNodeDtoOut.Kind.TAXON_NAME -> DescriptionFieldKind.TAXON_NAME
        DescriptionNodeDtoOut.Kind.UNKNOWN_DEFAULT_OPEN_API -> DescriptionFieldKind.UNKNOWN
        // Every field has a kind, and the SDK reads one it does not know as null.
        null -> if (type == DescriptionNodeDtoOut.Type.FIELD) DescriptionFieldKind.UNKNOWN else null
    },
    unit = unit,
    value = value?.toDomain(),
    sources = sources.orEmpty().map { it.toDomain() },
    verified = verified == true,
    children = children.map { it.toDomain() },
)

/**
 * The API fills only the properties of the kind of the field, so the class is chosen from what
 * is filled. That also reads the value of a kind this version of the app does not know. Null
 * when nothing is filled.
 */
private fun DescriptionValueDtoOut.toDomain(): DescriptionValue? {
    val name = name
    val text = text
    val min = min
    val options = options
    return when {
        name != null -> DescriptionValue.TaxonName(name, taxonId?.trim()?.ifEmpty { null })
        options != null -> DescriptionValue.Choice(options.map { ChosenOption(it.key, it.label, it.weight) })
        min != null -> DescriptionValue.Range(min, max ?: min)
        text != null -> DescriptionValue.Text(text)
        else -> null
    }
}

private fun DescriptionSourceDtoOut.toDomain() = DescriptionSource(
    kind = when (kind) {
        DescriptionSourceDtoOut.Kind.ISBN -> DescriptionSourceKind.ISBN
        DescriptionSourceDtoOut.Kind.URL -> DescriptionSourceKind.URL
        DescriptionSourceDtoOut.Kind.DOI -> DescriptionSourceKind.DOI
        DescriptionSourceDtoOut.Kind.REFERENCE -> DescriptionSourceKind.REFERENCE
        DescriptionSourceDtoOut.Kind.OBSERVATION -> DescriptionSourceKind.OBSERVATION
        DescriptionSourceDtoOut.Kind.UNKNOWN_DEFAULT_OPEN_API -> DescriptionSourceKind.UNKNOWN
    },
    reference = reference,
)
