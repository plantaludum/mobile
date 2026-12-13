package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MAX_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MIN_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice

data class CreateQuizState(
    val name: String = "",
    val visibility: QuizVisibilityChoice = QuizVisibilityChoice.Private,
    /** In the order the species were added, which is the order the quiz is published with. */
    val species: List<DraftSpecies> = emptyList(),
    val isSubmitting: Boolean = false,
    val error: QuizCreateError? = null,
    /** The species whose removal waits for the user's confirmation; null when no dialog is open. */
    val pendingRemoval: DraftSpecies? = null,
) {
    val taxonIds: List<String> get() = species.map { it.taxonId }

    val hasEnoughSpecies: Boolean get() = species.size >= MIN_SPECIES

    val isAtCapacity: Boolean get() = species.size >= MAX_SPECIES

    val remainingSlots: Int get() = (MAX_SPECIES - species.size).coerceAtLeast(0)

    /** The server accepts a name made of spaces; the form does not. */
    val canSubmit: Boolean get() = name.isNotBlank() && hasEnoughSpecies && !isSubmitting
}

sealed interface CreateQuizAction {
    data class OnNameChange(val name: String) : CreateQuizAction
    data class OnVisibilityChange(val visibility: QuizVisibilityChoice) : CreateQuizAction

    /** The species screen confirmed a selection; it goes after the species already in the draft. */
    data class OnSpeciesAdded(val species: List<DraftSpecies>) : CreateQuizAction

    /** The trash icon of a row: asks for a confirmation, the draft does not change yet. */
    data class OnRemoveSpeciesClick(val taxonId: String) : CreateQuizAction

    /** The confirmation of the dialog: the species leaves the draft. */
    data class OnSpeciesRemoved(val taxonId: String) : CreateQuizAction

    /** "Cancel" or a dismissal of the dialog: the draft stays as it is. */
    data object OnRemovalDismissed : CreateQuizAction
    data object OnAddSpeciesClick : CreateQuizAction
    data object OnSubmit : CreateQuizAction
    data object OnBack : CreateQuizAction
}

sealed interface CreateQuizEvent {
    /** Opens the species screen, which leaves out the draft's species and fills at most [remainingSlots]. */
    data class OpenSpeciesSelect(val excludedTaxonIds: List<String>, val remainingSlots: Int) : CreateQuizEvent
    data class Created(val quizId: String) : CreateQuizEvent
}
