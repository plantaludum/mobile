package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlin.time.Duration

/** What the player learns at the end of a game. It holds no points; the device keeps the game it comes from. */
data class GameResult(
    val rightCount: Int,
    val questionCount: Int,
    val elapsed: Duration,
    val settings: GameSettings,
    /** Plants really played, which a level larger than the quiz does not tell. */
    val plantsPlayed: Int,
    /** Every plant played, in the order of its first question. */
    val plants: List<PlantResult>,
    /** Every question not found, in the order of the game. */
    val mistakes: List<Mistake>,
) {
    val isFlawless: Boolean get() = mistakes.isEmpty()

    /** A flawless game offers the Expert level, unless it was already played at this level. */
    val offersExpert: Boolean get() = isFlawless && settings != GameSettings.Level(GameLevel.EXPERT)
}

data class PlantResult(
    val label: PlantLabel,
    /** A photo of the plant that the game showed. */
    val photo: PlantPhoto,
    /** Outcome of each question on this plant, in the order of the game. */
    val outcomes: List<Outcome>,
)

data class Mistake(
    /** Position of the question in the game, which opens its comparison. */
    val questionIndex: Int,
    /** The right plant of the question. */
    val plant: PlantLabel,
    /** Never [Outcome.Right]. */
    val outcome: Outcome,
)

/** The result of a finished game, played with [settings] in [elapsed]. */
fun GameState.toResult(settings: GameSettings, elapsed: Duration): GameResult {
    val answered = questions.zip(outcomes)
    val byPlant = answered.groupBy({ it.first.plant.taxonId }, { it })
    return GameResult(
        rightCount = outcomes.count { it == Outcome.Right },
        questionCount = questions.size,
        elapsed = elapsed,
        settings = settings,
        plantsPlayed = byPlant.size,
        plants = byPlant.values.map { ofPlant ->
            val first = ofPlant.first().first
            PlantResult(label = first.label, photo = first.photos.first(), outcomes = ofPlant.map { it.second })
        },
        mistakes = answered.withIndex()
            .filter { it.value.second != Outcome.Right }
            .map { (index, answer) -> Mistake(index, answer.first.label, answer.second) },
    )
}
