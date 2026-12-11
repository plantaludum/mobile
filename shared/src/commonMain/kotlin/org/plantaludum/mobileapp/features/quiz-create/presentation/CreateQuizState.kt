package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import org.plantaludum.mobileapp.features.`quiz-create`.domain.MIN_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice

data class CreateQuizState(
    val name: String = "",
    val visibility: QuizVisibilityChoice = QuizVisibilityChoice.Private,
    val taxonIds: List<Long> = emptyList(),
    val isSubmitting: Boolean = false,
    val error: QuizCreateError? = null,
) {
    val hasEnoughSpecies: Boolean get() = taxonIds.size >= MIN_SPECIES

    /** The server accepts a name made of spaces; the form does not. */
    val canSubmit: Boolean get() = name.isNotBlank() && hasEnoughSpecies && !isSubmitting
}

sealed interface CreateQuizAction {
    data class OnNameChange(val name: String) : CreateQuizAction
    data class OnVisibilityChange(val visibility: QuizVisibilityChoice) : CreateQuizAction

    /**
     * The species selection (PLANT-35) sends its result here. Nothing in the app emits it yet, so
     * the publish button stays disabled until that screen exists.
     */
    data class OnSpeciesChanged(val taxonIds: List<Long>) : CreateQuizAction
    data object OnAddSpeciesClick : CreateQuizAction
    data object OnSubmit : CreateQuizAction
    data object OnBack : CreateQuizAction
}

sealed interface CreateQuizEvent {
    data object ShowComingSoon : CreateQuizEvent
    data class Created(val quizId: String) : CreateQuizEvent
}
