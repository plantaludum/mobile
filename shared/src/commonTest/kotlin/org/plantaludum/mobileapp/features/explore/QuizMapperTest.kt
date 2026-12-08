package org.plantaludum.mobileapp.features.explore

import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.features.explore.data.mappers.toQuiz
import kotlin.test.Test
import kotlin.test.assertEquals

/** EXP-02C: author name and official origin traverse the network mapper without invention. */
class QuizMapperTest {

    private fun dto(type: QuizDtoOut.Type, authorName: String?) = QuizDtoOut(
        id = "q1",
        name = "Quiz",
        type = type,
        visibility = QuizDtoOut.Visibility.GLOBAL,
        species = emptyList(),
        createdAt = "2026-03-01T10:00:00",
        updatedAt = "2026-03-01T10:00:00",
        authorName = authorName,
    )

    @Test
    fun theAuthorNameIsCarriedAsIs() {
        assertEquals("jane.doe", dto(QuizDtoOut.Type.USER_REGISTERED, "jane.doe").toQuiz().authorName)
        assertEquals("Élodie", dto(QuizDtoOut.Type.USER_REGISTERED, "Élodie").toQuiz().authorName)
    }

    @Test
    fun aMissingOrBlankNameStaysNull() {
        assertEquals(null, dto(QuizDtoOut.Type.USER_REGISTERED, null).toQuiz().authorName)
        assertEquals(null, dto(QuizDtoOut.Type.USER_REGISTERED, "   ").toQuiz().authorName)
    }

    @Test
    fun onlyEditorialIsOfficial() {
        assertEquals(true, dto(QuizDtoOut.Type.EDITORIAL, null).toQuiz().isOfficial)
        assertEquals(false, dto(QuizDtoOut.Type.USER_REGISTERED, "x").toQuiz().isOfficial)
        assertEquals(false, dto(QuizDtoOut.Type.SYSTEM_GENERATED, null).toQuiz().isOfficial)
        assertEquals(false, dto(QuizDtoOut.Type.UNKNOWN_DEFAULT_OPEN_API, null).toQuiz().isOfficial)
    }
}
