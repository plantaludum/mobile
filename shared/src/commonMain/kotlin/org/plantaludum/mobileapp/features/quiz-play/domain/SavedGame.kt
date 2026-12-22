package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlin.time.Duration

enum class GameStatus { IN_PROGRESS, COMPLETED, ABANDONED }

/**
 * The status that the device keeps for a game in this state. A game whose questions were all
 * passed without a photo is abandoned, not completed, so that it is neither listed among the
 * recent quizzes nor sent to the account.
 */
val GameState.status: GameStatus
    get() = when {
        !isFinished -> GameStatus.IN_PROGRESS
        countedQuestions.isEmpty() -> GameStatus.ABANDONED
        else -> GameStatus.COMPLETED
    }

/**
 * A game as the device keeps it: enough to resume it on the same question, with the same photos
 * and answers, and to replay the quiz without a request.
 */
data class SavedGame(
    /** Created on the device when the game starts, and never reused. */
    val id: String,
    /** Every plant of the quiz, also those not played: they can be wrong answers to compare. */
    val quiz: PlayableQuiz,
    val settings: GameSettings,
    /** The exact state, without the selected answer, which is never kept. */
    val state: GameState,
    /** Time spent on the questions before the current one. */
    val previousQuestionsElapsed: Duration,
    /** Time spent on the current question. */
    val questionElapsed: Duration,
    val status: GameStatus = GameStatus.IN_PROGRESS,
)

/** What the resume card shows of the game in progress. */
data class GameInProgress(
    val gameId: String,
    val quizId: String,
    val quizName: String,
    /** Question reached, from 1. */
    val questionNumber: Int,
    val questionCount: Int,
    val settings: GameSettings,
    /** A photo of the question reached. */
    val photo: PlantPhoto?,
)

/** A finished game, reduced to what the figures of a profile count. */
data class FinishedGame(
    /** Epoch milliseconds. */
    val endedAt: Long,
    /**
     * The species asked by the questions that were shown. A question passed without a photo is
     * left out, and a game whose content cannot be read has none.
     */
    val speciesIds: Set<String>,
)

/** The last finished game of a quiz, as the list of recent quizzes shows it. */
data class RecentQuiz(
    val gameId: String,
    val quizId: String,
    val quizName: String,
    /** Epoch milliseconds. */
    val endedAt: Long,
    val settings: GameSettings,
    val rightCount: Int,
    val questionCount: Int,
    /** A photo of the game. */
    val photo: PlantPhoto?,
)
