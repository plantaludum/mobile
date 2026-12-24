package org.plantaludum.mobileapp.features.explore.data.mappers

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.plantaludum.api.sdk.model.ClassificationDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata

private val cacheJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun QuizDtoOut.toQuiz(taxons: Map<String, TaxonMetadata> = emptyMap()) = Quiz(
    id = id,
    name = name,
    createdAt = createdAt,
    // A blank name is treated as no name so that the card shows no empty author line.
    authorName = authorName?.takeIf { it.isNotBlank() },
    // Only the official/not-official distinction matters to the card; unknown types are not official.
    isOfficial = type == QuizDtoOut.Type.EDITORIAL,
    authorId = author?.takeIf { type == QuizDtoOut.Type.USER_REGISTERED && it.isNotBlank() },
    species = species.map { it.toQuizSpecies(taxons[it.taxonId]) },
)

/**
 * Maps one quiz species. [cached] wins when present because the repository only puts fresh
 * (or network-missing, stale) cache entries there; otherwise the payload values are used.
 * A missing vernacular name is not invented here — the UI falls back to the
 * scientific name via [QuizSpecies.displayName].
 */
fun QuizSpeciesDtoOut.toQuizSpecies(cached: TaxonMetadata? = null) = QuizSpecies(
    taxonId = taxonId,
    scientificName = cached?.scientificName ?: taxon?.scientificName.orEmpty(),
    vernacularName = cached?.vernacularName ?: taxon?.vernacularName,
    imageUrl = cached?.imageUrl ?: preview?.url,
    attributionText = cached?.attributionText ?: preview?.attributionText,
    licenseType = cached?.licenseType ?: preview?.licenseType,
)

/**
 * Everything worth caching about this species' taxon. Null when the API did not
 * attach taxon details (`includeTaxon=true` still leaves unregistered taxons null).
 */
fun QuizSpeciesDtoOut.toTaxonMetadata(now: Long, language: String): TaxonMetadata? {
    val taxon = taxon ?: return null
    return TaxonMetadata(
        taxonId = taxon.id,
        scientificName = taxon.scientificName,
        vernacularName = taxon.vernacularName,
        vernacularLanguage = language,
        imageUrl = preview?.url,
        attributionText = preview?.attributionText,
        licenseType = preview?.licenseType,
        // A1: keep the classification as a JSON blob so new fields don't need a migration.
        classificationJson = cacheJson.encodeToString(ClassificationDtoOut.serializer(), taxon.classification),
        metadataJson = buildJsonObject {
            preview?.let {
                put("previewType", it.type)
                put("previewAllowsReuse", it.allowsReuse)
            }
            put("observationIds", JsonArray(observationIds.map { id -> JsonPrimitive(id) }))
        }.toString(),
        cachedAt = now,
    )
}
