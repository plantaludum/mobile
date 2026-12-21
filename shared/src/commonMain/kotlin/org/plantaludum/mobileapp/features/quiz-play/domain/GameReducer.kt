package org.plantaludum.mobileapp.features.`quiz-play`.domain

/**
 * The rules of a game in progress. An intent that does not apply to the current state leaves it
 * unchanged, so that a late tap or a late end of time cannot alter an answer already given.
 */
fun GameState.reduce(intent: GameIntent): GameState {
    val question = question ?: return this
    return when (intent) {
        is GameIntent.TapAnswer -> when {
            !isAnswering || question.answers.none { it.taxonId == intent.taxonId } -> this
            intent.taxonId != selectedTaxonId -> copy(selectedTaxonId = intent.taxonId)
            intent.taxonId == question.plant.taxonId -> answered(Outcome.Right)
            else -> answered(Outcome.Wrong(question.answers.first { it.taxonId == intent.taxonId }.label))
        }
        GameIntent.Skip -> if (isAnswering) answered(Outcome.Skipped) else this
        GameIntent.TimeUp -> if (isAnswering) answered(Outcome.TimeUp) else this
        GameIntent.Continue -> if (isAnswering) this else copy(index = index + 1)
        // One step, without the phase that shows the right answer: the player saw no photo to compare it with.
        GameIntent.PassWithoutPhoto -> if (isAnswering) answered(Outcome.NotShown).copy(index = index + 1) else this
    }
}

private fun GameState.answered(outcome: Outcome): GameState = copy(selectedTaxonId = null, outcomes = outcomes + outcome)
