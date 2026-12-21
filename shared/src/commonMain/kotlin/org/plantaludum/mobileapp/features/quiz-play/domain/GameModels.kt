package org.plantaludum.mobileapp.features.`quiz-play`.domain

/** A photo that a question can show, with the credit that must stay next to it. */
data class PlantPhoto(
    val id: Long,
    val url: String,
    val attributionText: String,
    val licenseType: String,
)

/** One species of the quiz. It is playable when it has a photo; without one it is only a wrong answer. */
data class QuizPlant(
    val taxonId: String,
    val scientificName: String?,
    val vernacularName: String?,
    val photos: List<PlantPhoto>,
) {
    val isPlayable: Boolean get() = photos.isNotEmpty()
}

/** The species of a quiz, in its order. */
data class PlayableQuiz(
    val id: String,
    val name: String,
    val plants: List<QuizPlant>,
) {
    val playablePlants: List<QuizPlant> get() = plants.filter { it.isPlayable }
    val canBePlayed: Boolean get() = playablePlants.size >= MIN_PLANTS
}

/**
 * The names an answer shows. Both are null only for a plant without any name, which shows
 * [taxonId] instead.
 */
data class PlantLabel(
    val taxonId: String,
    val common: String?,
    val scientific: String?,
) {
    val text: String get() = listOfNotNull(common, scientific).joinToString(", ").ifEmpty { taxonId }
}

data class Answer(val taxonId: String, val label: PlantLabel)

data class Question(
    val plant: QuizPlant,
    /** Label of the right plant, the same as on its answer. */
    val label: PlantLabel,
    val photos: List<PlantPhoto>,
    /** In the order shown; exactly one is [plant]. */
    val answers: List<Answer>,
)

sealed interface Outcome {
    data object Right : Outcome

    /** [given] is the label of the wrong answer that the player validated. */
    data class Wrong(val given: PlantLabel) : Outcome
    data object Skipped : Outcome
    data object TimeUp : Outcome

    /**
     * No photo of the question could be shown, so the player passed it. The question does not
     * count: it is neither right nor a mistake, and it leaves the total.
     */
    data object NotShown : Outcome

    val counts: Boolean get() = this != NotShown
}

sealed interface GameIntent {
    /** The first tap on an answer selects it; a tap on the selected answer validates it. */
    data class TapAnswer(val taxonId: String) : GameIntent
    data object Skip : GameIntent
    data object TimeUp : GameIntent
    data object Continue : GameIntent

    /** "Skip" on a question of which no photo was visible. */
    data object PassWithoutPhoto : GameIntent
}

/**
 * A game in memory. The question at [index] is waiting for an answer while it has no outcome, and
 * shows the right answer once it has one.
 */
data class GameState(
    val questions: List<Question>,
    val index: Int = 0,
    /** Answer selected and not validated yet. */
    val selectedTaxonId: String? = null,
    /** One per question answered so far, in the order of the game. */
    val outcomes: List<Outcome> = emptyList(),
) {
    val isFinished: Boolean get() = index >= questions.size
    val question: Question? get() = questions.getOrNull(index)

    /** Outcome of the question on screen; null while the player can still answer. */
    val outcome: Outcome? get() = outcomes.getOrNull(index)
    val isAnswering: Boolean get() = !isFinished && outcome == null

    /**
     * The questions answered so far that count, in the order of the game. Every count of a game
     * reads this list, so that a question passed without a photo is left out of all of them.
     */
    val countedQuestions: List<CountedQuestion>
        get() = questions.zip(outcomes)
            .mapIndexedNotNull { index, (question, outcome) -> CountedQuestion(index, question, outcome).takeIf { outcome.counts } }

    val rightCount: Int get() = countedQuestions.count { it.outcome == Outcome.Right }

    /** Plants with at least one question, whatever its outcome. */
    val plantsPlayed: Int get() = questions.distinctBy { it.plant.taxonId }.size
}

/** A question with an outcome that counts. [index] is its position among every question of the game. */
data class CountedQuestion(val index: Int, val question: Question, val outcome: Outcome)
