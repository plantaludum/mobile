package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.EditableQuiz
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MAX_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MIN_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice

/** The form creates a quiz, or edits one that exists. */
enum class QuizFormMode { Create, Edit }

/** The read of the quiz to edit. The creation form is ready at once. */
sealed interface QuizFormLoad {
    data object Ready : QuizFormLoad
    data object Loading : QuizFormLoad
    data class Failed(val error: QuizCreateError) : QuizFormLoad
    data object NotFound : QuizFormLoad
}

data class CreateQuizState(
    val mode: QuizFormMode = QuizFormMode.Create,
    val load: QuizFormLoad = QuizFormLoad.Ready,
    /** The quiz as the server gave it, which the edit is compared with; null in the creation form. */
    val original: EditableQuiz? = null,
    val name: String = "",
    val visibility: QuizVisibilityChoice = QuizVisibilityChoice.Private,
    /** In the order the species were added, which is the order the quiz is published with. */
    val species: List<DraftSpecies> = emptyList(),
    val isSubmitting: Boolean = false,
    val error: QuizCreateError? = null,
    /** The species whose removal waits for the user's confirmation; null when no dialog is open. */
    val pendingRemoval: DraftSpecies? = null,
    /** The dialog that asks whether to discard the changes is open. */
    val pendingDiscard: Boolean = false,
) {
    val taxonIds: List<String> get() = species.map { it.taxonId }

    val hasEnoughSpecies: Boolean get() = species.size >= MIN_SPECIES

    val isAtCapacity: Boolean get() = species.size >= MAX_SPECIES

    val remainingSlots: Int get() = (MAX_SPECIES - species.size).coerceAtLeast(0)

    /**
     * The form differs from the quiz being edited. A quiz whose visibility the form does not offer
     * always differs, because a save changes that visibility.
     */
    val isDirty: Boolean
        get() = original != null &&
            (name.trim() != original.name.trim() || visibility != original.visibility || taxonIds != original.species.map { it.taxonId })

    /** The server accepts a name made of spaces; the form does not. */
    val canSubmit: Boolean
        get() = name.isNotBlank() && hasEnoughSpecies && !isSubmitting && (mode == QuizFormMode.Create || isDirty)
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

    /** Leaves the form, or asks first when an edit would be lost. */
    data object OnBack : CreateQuizAction

    /** The confirmation of the discard dialog: the form closes without a save. */
    data object OnDiscardConfirmed : CreateQuizAction
    data object OnDiscardDismissed : CreateQuizAction

    /** "Retry" after the quiz to edit could not be read. */
    data object OnRetryLoad : CreateQuizAction
}

sealed interface CreateQuizEvent {
    /** Opens the species screen, which leaves out the draft's species and fills at most [remainingSlots]. */
    data class OpenSpeciesSelect(val excludedTaxonIds: List<String>, val remainingSlots: Int) : CreateQuizEvent
    data class Created(val quizId: String) : CreateQuizEvent
    data object Saved : CreateQuizEvent
    data object Close : CreateQuizEvent
}
