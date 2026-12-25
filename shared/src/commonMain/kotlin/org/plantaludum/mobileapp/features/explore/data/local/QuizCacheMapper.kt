package org.plantaludum.mobileapp.features.explore.data.local

import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import org.plantaludum.mobileapp.core.database.quiz.QuizTaxonCrossRef
import org.plantaludum.mobileapp.core.database.quiz.QuizWithTaxons
import org.plantaludum.mobileapp.core.database.quiz.TaxonEntity
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata

fun QuizWithTaxons.toQuiz() = Quiz(
    id = quiz.id,
    name = quiz.name,
    createdAt = quiz.createdAt,
    authorName = quiz.authorName,
    isOfficial = quiz.isOfficial,
    authorId = quiz.authorId,
    species = taxons.map {
        QuizSpecies(
            taxonId = it.taxonId,
            scientificName = it.scientificName,
            vernacularName = it.vernacularName,
            imageUrl = it.imageUrl,
            attributionText = it.imageAttributionText,
            licenseType = it.imageLicenseType,
        )
    },
)

fun TaxonEntity.toTaxonMetadata() = TaxonMetadata(
    taxonId = taxonId,
    scientificName = scientificName,
    vernacularName = vernacularName,
    vernacularLanguage = vernacularLanguage,
    imageUrl = imageUrl,
    attributionText = imageAttributionText,
    licenseType = imageLicenseType,
    classificationJson = classificationJson,
    metadataJson = metadataJson,
    cachedAt = cachedAt,
)

/**
 * Flattens quizzes of the feed, in the order of the server, into the (quizzes, cross-refs) rows
 * of the cache. [firstPosition] is the position in the feed of the first quiz.
 */
fun List<Quiz>.toCache(now: Long, firstPosition: Int = 0): CacheRows {
    val quizzes = mapIndexed { index, it -> QuizEntity(
            id = it.id,
            name = it.name,
            isFavorite = false,
            cachedAt = now,
            createdAt = it.createdAt,
            authorName = it.authorName,
            isOfficial = it.isOfficial,
            authorId = it.authorId,
            feedPosition = firstPosition + index,
        ) }
    val crossRefs = flatMap { quiz -> quiz.species.map { QuizTaxonCrossRef(quiz.id, it.taxonId) } }
    return CacheRows(quizzes, crossRefs)
}

data class CacheRows(
    val quizzes: List<QuizEntity>,
    val crossRefs: List<QuizTaxonCrossRef>,
)
