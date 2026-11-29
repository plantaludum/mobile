package org.plantaludum.mobileapp.features.explore.data.local

import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import org.plantaludum.mobileapp.core.database.quiz.QuizTaxonCrossRef
import org.plantaludum.mobileapp.core.database.quiz.QuizWithTaxons
import org.plantaludum.mobileapp.core.database.quiz.TaxonEntity
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies

fun QuizWithTaxons.toQuiz() = Quiz(
    id = quiz.id,
    name = quiz.name,
    isFavorite = quiz.isFavorite,
    species = taxons.map {
        QuizSpecies(
            taxonId = it.taxonId,
            scientificName = it.scientificName,
            commonName = it.commonName.orEmpty(),
            imageUrl = it.imageUrl,
        )
    },
)

/** Flattens a feed of domain quizzes into the (quizzes, taxons, cross-refs) rows for replaceFeed. */
fun List<Quiz>.toCache(now: Long): CacheRows {
    val quizzes = map { QuizEntity(id = it.id, name = it.name, isFavorite = it.isFavorite, cachedAt = now) }
    val taxons = flatMap { it.species }
        .distinctBy { it.taxonId }
        .map {
            TaxonEntity(
                taxonId = it.taxonId,
                scientificName = it.scientificName,
                commonName = it.commonName.ifBlank { null },
                imageUrl = it.imageUrl,
                cachedAt = now,
            )
        }
    val crossRefs = flatMap { quiz -> quiz.species.map { QuizTaxonCrossRef(quiz.id, it.taxonId) } }
    return CacheRows(quizzes, taxons, crossRefs)
}

data class CacheRows(
    val quizzes: List<QuizEntity>,
    val taxons: List<TaxonEntity>,
    val crossRefs: List<QuizTaxonCrossRef>,
)
