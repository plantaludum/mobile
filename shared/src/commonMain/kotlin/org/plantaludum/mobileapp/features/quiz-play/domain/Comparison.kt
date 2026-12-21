package org.plantaludum.mobileapp.features.`quiz-play`.domain

/** One plant of a comparison. [photo] is null for a plant without any photo. */
data class ComparedPlant(
    /** Both names, whatever names the settings of the game show. */
    val label: PlantLabel,
    val photo: PlantPhoto?,
)

/** A question not found, with the right plant and the plant chosen side by side. */
data class Comparison(
    val questionIndex: Int,
    /** Never [Outcome.Right] nor [Outcome.NotShown]. */
    val outcome: Outcome,
    val right: ComparedPlant,
    /** Null when the player gave no answer: the question was skipped or ran out of time. */
    val chosen: ComparedPlant?,
)

/**
 * The comparison of the question at [questionIndex], or null when it has no outcome yet, was
 * found or does not count. [plants] are every plant of the quiz, because the plant chosen may not be played.
 *
 * The photos depend only on the questions and on [questionIndex], never on the progress of the
 * game, so that the result shows the same ones as the game did.
 */
fun GameState.comparison(questionIndex: Int, plants: List<QuizPlant>): Comparison? {
    val question = questions.getOrNull(questionIndex) ?: return null
    val outcome = outcomes.getOrNull(questionIndex) ?: return null
    if (outcome == Outcome.Right || !outcome.counts) return null
    val chosen = (outcome as? Outcome.Wrong)?.let { wrong ->
        val plant = plants.firstOrNull { it.taxonId == wrong.given.taxonId }
        ComparedPlant(
            label = plant?.label(NameDisplay.BOTH) ?: wrong.given,
            photo = plant?.let { photoOfChosenPlant(it, questionIndex) },
        )
    }
    return Comparison(
        questionIndex = questionIndex,
        outcome = outcome,
        right = ComparedPlant(question.plant.label(NameDisplay.BOTH), question.photos.firstOrNull()),
        chosen = chosen,
    )
}

/**
 * A photo of [plant] that gives away as little as possible of the coming questions: first one that
 * a question up to [questionIndex] already showed, then one that no question uses, and only then
 * one of a coming question, because comparing two photos is the purpose of the screen.
 */
private fun GameState.photoOfChosenPlant(plant: QuizPlant, questionIndex: Int): PlantPhoto? {
    val (shown, coming) = questions
        .withIndex()
        .filter { it.value.plant.taxonId == plant.taxonId }
        .partition { it.index <= questionIndex }
        .let { (before, after) -> before.flatMap { it.value.photos } to after.flatMap { it.value.photos } }
    return shown.firstOrNull()
        ?: plant.photos.firstOrNull { it !in coming }
        ?: coming.firstOrNull()
}
