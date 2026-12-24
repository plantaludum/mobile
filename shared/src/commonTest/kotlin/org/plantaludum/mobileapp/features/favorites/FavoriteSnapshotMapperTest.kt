package org.plantaludum.mobileapp.features.favorites

import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.favorites.data.local.toFavoriteEntity
import org.plantaludum.mobileapp.features.favorites.data.local.toQuizOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FavoriteSnapshotMapperTest {

    private val card = Quiz(
        id = "q1",
        name = "Flore des prés",
        species = listOf(QuizSpecies("5153", "Papaver rhoeas L.", "Coquelicot", "https://example.org/a.jpg", "Alex — CC_BY", "CC_BY")),
        createdAt = "2026-01-01T10:00:00",
        authorName = "jane.doe",
        authorId = "author-1",
    )

    @Test
    fun aFavoriteCardRoundTripKeepsTheAuthorId() {
        assertEquals(card, card.toFavoriteEntity(likedAt = "2026-02-01T00:00:00.000Z").toQuizOrNull())
    }

    @Test
    fun aSnapshotStoredBeforeTheAuthorIdWasKeptHasNone() {
        val stored = FavoriteQuizEntity(quizId = "q1", likedAt = "2026-02-01T00:00:00.000Z", ownerSubject = null, name = "Flore", authorName = "jane.doe")

        assertNull(stored.toQuizOrNull()?.authorId)
    }
}
