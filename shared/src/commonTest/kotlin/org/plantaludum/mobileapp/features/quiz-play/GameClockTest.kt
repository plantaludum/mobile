package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameClock
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class GameClockTest {

    private val time = TestTimeSource()

    @Test
    fun theTimeDoesNotRunBeforeTheFirstResume() {
        val clock = GameClock(time, questionLimit = null)
        time += 10.seconds
        assertEquals(Duration.ZERO, clock.elapsed)
        assertFalse(clock.isRunning)
    }

    @Test
    fun aPauseStopsTheTimeAndAResumeContinuesFromTheSameValue() {
        val clock = GameClock(time, questionLimit = null)
        clock.resume()
        time += 8.seconds
        clock.pause()
        time += 1.minutes
        assertEquals(8.seconds, clock.elapsed)

        clock.resume()
        assertTrue(clock.isRunning)
        time += 4.seconds
        assertEquals(12.seconds, clock.elapsed)
    }

    @Test
    fun resumingTwiceOrPausingTwiceChangesNothing() {
        val clock = GameClock(time, questionLimit = null)
        clock.resume()
        time += 3.seconds
        clock.resume()
        time += 2.seconds
        clock.pause()
        clock.pause()
        assertEquals(5.seconds, clock.elapsed)
    }

    @Test
    fun withoutALimitThereIsNoTimeLeft() {
        assertNull(GameClock(time, questionLimit = null).remaining)
    }

    @Test
    fun theTimeLeftStartsFromTheLimitAndStopsDuringAPause() {
        val clock = GameClock(time, QUESTION_TIME_LIMIT)
        assertEquals(20.seconds, clock.remaining)
        clock.resume()
        time += 8.seconds
        clock.pause()
        time += 1.minutes
        assertEquals(12.seconds, clock.remaining)
        clock.resume()
        assertEquals(12.seconds, clock.remaining)
    }

    @Test
    fun theTimeLeftStopsAtZeroAndTheQuestionCountsNoMoreThanTheLimit() {
        val clock = GameClock(time, QUESTION_TIME_LIMIT)
        clock.resume()
        time += 27.seconds
        assertEquals(Duration.ZERO, clock.remaining)
        assertEquals(20.seconds, clock.elapsed)
        clock.pause()
        assertEquals(20.seconds, clock.elapsed)
    }

    @Test
    fun eachQuestionStartsPausedWithItsWholeLimit() {
        val clock = GameClock(time, QUESTION_TIME_LIMIT)
        clock.resume()
        time += 15.seconds
        clock.pause()

        clock.nextQuestion()

        assertFalse(clock.isRunning)
        assertEquals(20.seconds, clock.remaining)
        assertEquals(Duration.ZERO, clock.questionElapsed)
        time += 30.seconds
        assertEquals(20.seconds, clock.remaining)
    }

    @Test
    fun theElapsedTimeAddsTheQuestionsOfTheGame() {
        val clock = GameClock(time, questionLimit = null)
        clock.resume()
        time += 50.seconds
        clock.pause()
        time += 30.seconds
        clock.nextQuestion()
        clock.resume()
        time += 34.seconds

        assertEquals(84.seconds, clock.elapsed)
        assertEquals(34.seconds, clock.questionElapsed)
    }

    @Test
    fun aQuestionLeftWhileTheTimeRunsCountsUpToThatMoment() {
        val clock = GameClock(time, questionLimit = null)
        clock.resume()
        time += 6.seconds
        clock.nextQuestion()
        time += 6.seconds
        assertEquals(6.seconds, clock.elapsed)
    }

    @Test
    fun aResumedGameContinuesFromItsSavedTimes() {
        val clock = GameClock(time, questionLimit = null, previousQuestionsElapsed = 50.seconds, questionElapsed = 34.seconds)
        assertFalse(clock.isRunning)
        time += 1.minutes
        assertEquals(84.seconds, clock.elapsed)
        assertEquals(34.seconds, clock.questionElapsed)

        clock.resume()
        time += 6.seconds
        assertEquals(90.seconds, clock.elapsed)

        clock.nextQuestion()
        assertEquals(90.seconds, clock.previousQuestionsElapsed)
        assertEquals(Duration.ZERO, clock.questionElapsed)
    }

    @Test
    fun aResumedQuestionKeepsTheTimeItHadLeft() {
        val clock = GameClock(time, QUESTION_TIME_LIMIT, previousQuestionsElapsed = 40.seconds, questionElapsed = 8.seconds)
        assertEquals(12.seconds, clock.remaining)

        clock.resume()
        time += 5.seconds
        assertEquals(7.seconds, clock.remaining)
        time += 30.seconds
        assertEquals(Duration.ZERO, clock.remaining)
        assertEquals(60.seconds, clock.elapsed)
    }

    @Test
    fun aQuestionSavedAtTheEndOfItsLimitHasNoTimeLeft() {
        val clock = GameClock(time, QUESTION_TIME_LIMIT, questionElapsed = 25.seconds)
        assertEquals(Duration.ZERO, clock.remaining)
        assertEquals(20.seconds, clock.questionElapsed)
    }
}
