package org.plantaludum.mobileapp.features.favorites.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies

/**
 * Self-contained species snapshot, with image attribution and licence, because logout clears
 * the taxon cache that the feed cards rely on.
 */
@Serializable
private data class SnapshotSpecies(
    val taxonId: String,
    val scientificName: String,
    val vernacularName: String? = null,
    val imageUrl: String? = null,
    val attributionText: String? = null,
    val licenseType: String? = null,
)

private val snapshotJson = Json { ignoreUnknownKeys = true }
private val speciesSerializer = ListSerializer(SnapshotSpecies.serializer())

/** A favorite row of [ownerSubject] carrying the card snapshot of this quiz. */
fun Quiz.toFavoriteEntity(likedAt: String, ownerSubject: String? = null) = FavoriteQuizEntity(
    quizId = id,
    likedAt = likedAt,
    ownerSubject = ownerSubject,
    name = name,
    createdAt = createdAt,
    authorName = authorName,
    isOfficial = isOfficial,
    authorId = authorId,
    speciesJson = snapshotJson.encodeToString(
        speciesSerializer,
        species.map {
            SnapshotSpecies(it.taxonId, it.scientificName, it.vernacularName, it.imageUrl, it.attributionText, it.licenseType)
        },
    ),
)

/** The stored card, or null when no snapshot is known yet for this favorite. */
fun FavoriteQuizEntity.toQuizOrNull(): Quiz? {
    val name = name ?: return null
    val species = speciesJson
        ?.let { runCatching { snapshotJson.decodeFromString(speciesSerializer, it) }.getOrNull() }
        .orEmpty()
        .map { QuizSpecies(it.taxonId, it.scientificName, it.vernacularName, it.imageUrl, it.attributionText, it.licenseType) }
    return Quiz(
        id = quizId,
        name = name,
        species = species,
        createdAt = createdAt.orEmpty(),
        authorName = authorName,
        isOfficial = isOfficial,
        authorId = authorId,
    )
}
