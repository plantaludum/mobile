package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlin.time.Duration

/** What the player learns at the end of a game. It holds no points; the device keeps the game it comes from. */
data class GameResult(
    val rightCount: Int,
    /** The questions that count: those passed without a photo are left out. */
    val questionCount: Int,
    val elapsed: Duration,
    val settings: GameSettings,
    /** Plants really played, which a level larger than the quiz does not tell. */
    val plantsPlayed: Int,
    /** Every plant with a question that counts, in the order of its first one. */
    val plants: List<PlantResult>,
    /** Every question not found, in the order of the game. */
    val mistakes: List<Mistake>,
    /** Questions passed because none of their photos could be shown. */
    val notShownCount: Int = 0,
) {
    /** False when every question was passed without a photo: there is then no result to show. */
    val hasQuestionThatCounts: Boolean get() = questionCount > 0

    val isFlawless: Boolean get() = mistakes.isEmpty() && rightCount > 0

    /** A flawless game offers the Expert level, unless it was already played at this level. */
    val offersExpert: Boolean get() = isFlawless && settings != GameSettings.Level(GameLevel.EXPERT)
}

data class PlantResult(
    val label: PlantLabel,
    /** A photo of the plant that the game showed. */
    val photo: PlantPhoto,
    /** Outcome of each question on this plant that counts, in the order of the game. */
    val outcomes: List<Outcome>,
)

data class Mistake(
    /** Position of the question in the game, which opens its comparison. */
    val questionIndex: Int,
    /** The right plant of the question. */
    val plant: PlantLabel,
    /** Never [Outcome.Right] nor [Outcome.NotShown]. */
    val outcome: Outcome,
)

/** The result of a finished game, played with [settings] in [elapsed]. */
fun GameState.toResult(settings: GameSettings, elapsed: Duration): GameResult {
    val counted = countedQuestions
    val byPlant = counted.groupBy { it.question.plant.taxonId }
    return GameResult(
        rightCount = rightCount,
        questionCount = counted.size,
        elapsed = elapsed,
        settings = settings,
        plantsPlayed = byPlant.size,
        plants = byPlant.values.map { ofPlant ->
            val first = ofPlant.first().question
            PlantResult(label = first.label, photo = first.photos.first(), outcomes = ofPlant.map { it.outcome })
        },
        mistakes = counted
            .filter { it.outcome != Outcome.Right }
            .map { Mistake(it.index, it.question.label, it.outcome) },
        notShownCount = outcomes.size - counted.size,
    )
}
