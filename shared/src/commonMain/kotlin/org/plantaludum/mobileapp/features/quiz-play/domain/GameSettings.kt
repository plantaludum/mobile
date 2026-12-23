package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A game needs this many plants with a photo, so that a question has at least three wrong answers. */
const val MIN_PLANTS = 4

const val MIN_PHOTOS_PER_QUESTION = 1
const val MAX_PHOTOS_PER_QUESTION = 3

/** Time for one question when the limit is on. */
val QUESTION_TIME_LIMIT: Duration = 20.seconds

/** [GameRules.plantCount] of a game that plays every playable plant of the quiz. */
const val ALL_PLANTS = Int.MAX_VALUE

/** Serializable, because the route of a game carries it, by its name. */
@Serializable
enum class NameDisplay { BOTH, COMMON, SCIENTIFIC }

/** The four values that shape a game. */
data class GameRules(
    /** Plants asked for; the game plays fewer when the quiz has fewer playable plants. */
    val plantCount: Int,
    val photosPerQuestion: Int,
    val names: NameDisplay,
    val timeLimited: Boolean,
) {
    /** Plants really played on a quiz of [playablePlants] plants with a photo. */
    fun plantsPlayed(playablePlants: Int): Int = minOf(plantCount, playablePlants)
}

enum class GameLevel(val rules: GameRules) {
    DISCOVERY(GameRules(plantCount = 5, photosPerQuestion = 3, names = NameDisplay.BOTH, timeLimited = false)),
    INTERMEDIATE(GameRules(plantCount = 8, photosPerQuestion = 2, names = NameDisplay.BOTH, timeLimited = false)),
    EXPERT(GameRules(plantCount = ALL_PLANTS, photosPerQuestion = 1, names = NameDisplay.SCIENTIFIC, timeLimited = true)),
}

/** What the player chose before a game: one of the simple levels, or their own values. */
sealed interface GameSettings {
    val rules: GameRules

    data class Level(val level: GameLevel) : GameSettings {
        override val rules: GameRules get() = level.rules
    }

    data class Custom(override val rules: GameRules) : GameSettings

    companion object {
        /** Proposed the first time, and when the stored settings cannot be read. */
        val Default: GameSettings = Level(GameLevel.INTERMEDIATE)
    }
}

/**
 * Custom values that fit a quiz of [playablePlants] plants with a photo. The stored values come
 * from another quiz or from an older version of the app, so each one is brought back into its
 * range.
 */
fun GameRules.fittedTo(playablePlants: Int): GameRules = copy(
    plantCount = plantCount.coerceIn(MIN_PLANTS, maxOf(MIN_PLANTS, playablePlants)),
    photosPerQuestion = photosPerQuestion.coerceIn(MIN_PHOTOS_PER_QUESTION, MAX_PHOTOS_PER_QUESTION),
)
