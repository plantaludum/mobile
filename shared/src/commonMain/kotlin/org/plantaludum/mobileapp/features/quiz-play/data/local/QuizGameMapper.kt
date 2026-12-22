package org.plantaludum.mobileapp.features.`quiz-play`.data.local

import org.plantaludum.mobileapp.core.database.game.CompletedQuizGame
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.core.database.game.QuizGameSummary
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.decodeGameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.encode
import kotlin.time.Duration.Companion.milliseconds

internal fun GameStatus.toColumn(): String = when (this) {
    GameStatus.IN_PROGRESS -> QuizGameStatus.IN_PROGRESS
    GameStatus.COMPLETED -> QuizGameStatus.COMPLETED
    GameStatus.ABANDONED -> QuizGameStatus.ABANDONED
}

private fun statusOf(column: String): GameStatus? = GameStatus.entries.firstOrNull { it.toColumn() == column }

internal val SavedGame.rightCount: Int get() = state.rightCount

/**
 * The photo that lists show: one of the question reached, so that the resume card shows what the
 * player will see, or one of the first question once the game is over.
 */
internal val SavedGame.listPhoto: PlantPhoto? get() = (state.question ?: state.questions.firstOrNull())?.photos?.firstOrNull()

/** The row of a game that starts at [now] for [ownerSubject]. */
internal fun SavedGame.toEntity(ownerSubject: String?, now: Long) = QuizGameEntity(
    id = id,
    quizId = quiz.id,
    quizName = quiz.name,
    ownerSubject = ownerSubject,
    status = status.toColumn(),
    settings = settings.encode(),
    questionCount = state.questions.size,
    questionIndex = state.index,
    rightCount = rightCount,
    startedAt = now,
    updatedAt = now,
    endedAt = null,
    elapsedMs = previousQuestionsElapsed.inWholeMilliseconds,
    questionElapsedMs = questionElapsed.inWholeMilliseconds,
    photoJson = encodePhoto(listPhoto),
    contentJson = encodeContent(quiz.plants, state.questions),
    outcomesJson = encodeOutcomes(state.outcomes),
)

/**
 * The game of this row, or null when it cannot be read: an unknown status, a content or outcomes
 * that do not decode, or a position that does not fit the outcomes.
 */
internal fun QuizGameEntity.toSavedGameOrNull(): SavedGame? {
    val status = statusOf(status) ?: return null
    val content = decodeContent(contentJson) ?: return null
    val outcomes = decodeOutcomes(outcomesJson, content.questions) ?: return null
    // The question reached is waiting for an answer or shows its right answer, never further.
    if (questionIndex < 0 || questionIndex > content.questions.size) return null
    if (outcomes.size != questionIndex && outcomes.size != questionIndex + 1) return null
    return SavedGame(
        id = id,
        quiz = PlayableQuiz(quizId, quizName, content.plants),
        settings = decodeGameSettings(settings),
        state = GameState(questions = content.questions, index = questionIndex, outcomes = outcomes),
        previousQuestionsElapsed = elapsedMs.milliseconds,
        questionElapsed = questionElapsedMs.milliseconds,
        status = status,
    )
}

internal fun SavedGame.toGameInProgress() = GameInProgress(
    gameId = id,
    quizId = quiz.id,
    quizName = quiz.name,
    questionNumber = state.index + 1,
    questionCount = state.questions.size,
    settings = settings,
    photo = listPhoto,
)

/** Null for a row without an end time, which a completed game always has. */
internal fun QuizGameSummary.toRecentQuizOrNull(): RecentQuiz? {
    return RecentQuiz(
        gameId = id,
        quizId = quizId,
        quizName = quizName,
        endedAt = endedAt ?: return null,
        settings = decodeGameSettings(settings),
        rightCount = rightCount,
        questionCount = questionCount,
        photo = decodePhoto(photoJson),
    )
}

/** Null for a row without an end time, which a completed game always has. */
internal fun CompletedQuizGame.toFinishedGameOrNull(): FinishedGame? =
    FinishedGame(endedAt = endedAt ?: return null, speciesIds = shownSpeciesIds(contentJson, outcomesJson))
