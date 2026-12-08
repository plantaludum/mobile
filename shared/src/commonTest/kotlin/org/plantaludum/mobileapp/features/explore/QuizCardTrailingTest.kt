package org.plantaludum.mobileapp.features.explore

import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizCardTrailing
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.toCardTrailing
import kotlin.test.Test
import kotlin.test.assertEquals

/** EXP-02C: the card shows the author line OR the "Official" badge OR nothing — never both. */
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
}
