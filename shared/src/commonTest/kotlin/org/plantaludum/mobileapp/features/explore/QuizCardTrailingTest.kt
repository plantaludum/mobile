package org.plantaludum.mobileapp.features.explore

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCardTrailing
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.authorClick
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.toCardTrailing
import kotlin.test.Test
import kotlin.test.assertEquals

class QuizCardTrailingTest {

    private fun quiz(authorName: String? = null, isOfficial: Boolean = false) =
        Quiz(id = "q", name = "Quiz", species = emptyList(), authorName = authorName, isOfficial = isOfficial)

    @Test
    fun aCommunityQuizWithANameShowsTheAuthorLine() {
        assertEquals(QuizCardTrailing.Author("jane.doe"), quiz(authorName = "jane.doe").toCardTrailing())
    }

    @Test
    fun anOfficialQuizShowsTheBadgeEvenIfANameCameBack() {
        assertEquals(QuizCardTrailing.Official, quiz(isOfficial = true).toCardTrailing())
        assertEquals(QuizCardTrailing.Official, quiz(authorName = "unexpected", isOfficial = true).toCardTrailing())
    }

    @Test
    fun noNameShowsNothing() {
        assertEquals(QuizCardTrailing.None, quiz().toCardTrailing())
        assertEquals(QuizCardTrailing.None, quiz(authorName = "  ").toCardTrailing())
    }

    private fun clicked(quiz: Quiz): Pair<String, String>? {
        var opened: Pair<String, String>? = null
        quiz.authorClick { id, name -> opened = id to name }?.invoke()
        return opened
    }

    @Test
    fun theAuthorClickCarriesTheIdAndTheNameOfTheAuthor() {
        assertEquals("author-1" to "jane.doe", clicked(quiz(authorName = "jane.doe").copy(authorId = "author-1")))
    }

    @Test
    fun aCardHasNoAuthorClickWithoutAnIdWithoutANameOrWhenItIsOfficial() {
        assertEquals(null, quiz(authorName = "jane.doe").authorClick { _, _ -> })
        assertEquals(null, quiz().copy(authorId = "author-1").authorClick { _, _ -> })
        assertEquals(null, quiz(authorName = "jane.doe", isOfficial = true).copy(authorId = "author-1").authorClick { _, _ -> })
    }
}
