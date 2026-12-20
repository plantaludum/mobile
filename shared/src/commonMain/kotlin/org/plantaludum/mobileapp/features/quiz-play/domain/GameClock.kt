package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Time spent on the questions of a game. It runs only between [resume] and [pause], so the caller
 * pauses it while the right answer is shown, while a confirmation is open and in the background.
 *
 * The values are read from [timeSource] on demand and never counted by a ticker, so a late tick
 * causes no drift. The source must be monotonic: a change of the device clock must not alter them.
 */
class GameClock(
    private val timeSource: TimeSource.WithComparableMarks,
    /** Time for one question, or null without a limit. */
    private val questionLimit: Duration?,
    /** Time already spent on the questions before the current one, for a game that resumes. */
    previousQuestionsElapsed: Duration = Duration.ZERO,
    /** Time already spent on the current question, for a game that resumes. */
    questionElapsed: Duration = Duration.ZERO,
) {
    private var previousQuestions = previousQuestionsElapsed
    private var questionBeforePause = questionElapsed
    private var runningSince: ComparableTimeMark? = null

    val isRunning: Boolean get() = runningSince != null

    /** Time spent on the current question. It stops at the limit, even if the end is noticed late. */
    val questionElapsed: Duration
        get() {
            val elapsed = questionBeforePause + (runningSince?.elapsedNow() ?: Duration.ZERO)
            return if (questionLimit != null) elapsed.coerceAtMost(questionLimit) else elapsed
        }

    /** Time spent on the questions before the current one. */
    val previousQuestionsElapsed: Duration get() = previousQuestions

    /** Time spent on every question since the start of the game. */
    val elapsed: Duration get() = previousQuestions + questionElapsed

    /** Time left for the current question, or null without a limit. */
    val remaining: Duration? get() = questionLimit?.let { it - questionElapsed }

    fun resume() {
        if (runningSince == null) runningSince = timeSource.markNow()
    }

    fun pause() {
        questionBeforePause = questionElapsed
        runningSince = null
    }

    /** Ends the current question and starts the next one paused, with its whole limit. */
    fun nextQuestion() {
        previousQuestions += questionElapsed
        questionBeforePause = Duration.ZERO
        runningSince = null
    }
}
