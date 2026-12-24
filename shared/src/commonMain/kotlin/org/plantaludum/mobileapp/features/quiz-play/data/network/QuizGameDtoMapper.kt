package org.plantaludum.mobileapp.features.`quiz-play`.data.network

import org.plantaludum.api.sdk.model.GameSettingsDto
import org.plantaludum.api.sdk.model.RecordUserQuizGameDtoIn
import org.plantaludum.api.sdk.model.UserQuizGameErrorDtoIn
import org.plantaludum.api.sdk.model.UserQuizGameHistoryItemDtoOut
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.encodePhoto
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toSavedGameOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.CountedQuestion
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.encode
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * The body that records this completed game, or null when the row cannot be read.
 *
 * The numbers come from the saved outcomes, not from the columns: the `questionCount` column also
 * holds the questions passed without a photo, which the server must not count.
 */
@OptIn(ExperimentalTime::class)
internal fun QuizGameEntity.toRecordDtoOrNull(): RecordUserQuizGameDtoIn? {
    val game = toSavedGameOrNull() ?: return null
    val counted = game.state.countedQuestions
    return RecordUserQuizGameDtoIn(
        id = id,
        quizId = quizId,
        status = RecordUserQuizGameDtoIn.Status.COMPLETED,
        settings = game.settings.toDto(
            // Every plant with a question, also when none of its questions counts: the server
            // refuses fewer than 4 plants, and a game of 4 plants can lose one to a missing photo.
            plantsPlayed = game.state.questions.distinctBy { it.plant.taxonId }.size,
        ),
        questionCount = counted.size,
        rightAnswerCount = game.state.rightCount,
        durationSeconds = (elapsedMs + questionElapsedMs) / 1000,
        startedAt = utcInstant(startedAt),
        // The server refuses an end before the start, which a clock set back during the game gives.
        finishedAt = utcInstant(maxOf(endedAt ?: updatedAt, startedAt)),
        errors = counted.mapNotNull { it.toErrorOrNull() },
    )
}

private fun GameSettings.toDto(plantsPlayed: Int) = GameSettingsDto(
    level = when (this) {
        is GameSettings.Custom -> GameSettingsDto.Level.CUSTOM
        is GameSettings.Level -> when (level) {
            GameLevel.DISCOVERY -> GameSettingsDto.Level.DISCOVERY
            GameLevel.INTERMEDIATE -> GameSettingsDto.Level.INTERMEDIATE
            GameLevel.EXPERT -> GameSettingsDto.Level.EXPERT
        }
    },
    plantCount = plantsPlayed,
    photosPerQuestion = rules.photosPerQuestion,
    names = when (rules.names) {
        NameDisplay.BOTH -> GameSettingsDto.Names.BOTH
        NameDisplay.COMMON -> GameSettingsDto.Names.COMMON
        NameDisplay.SCIENTIFIC -> GameSettingsDto.Names.SCIENTIFIC
    },
    timeLimitSeconds = QUESTION_TIME_LIMIT.inWholeSeconds.toInt().takeIf { rules.timeLimited },
)

private fun CountedQuestion.toErrorOrNull(): UserQuizGameErrorDtoIn? {
    val correct = question.plant.taxonId
    return when (val outcome = outcome) {
        Outcome.Right, Outcome.NotShown -> null
        is Outcome.Wrong -> UserQuizGameErrorDtoIn(correct, UserQuizGameErrorDtoIn.Reason.WRONG_ANSWER, answeredTaxonId = outcome.given.taxonId)
        Outcome.Skipped -> UserQuizGameErrorDtoIn(correct, UserQuizGameErrorDtoIn.Reason.SKIPPED)
        Outcome.TimeUp -> UserQuizGameErrorDtoIn(correct, UserQuizGameErrorDtoIn.Reason.TIME_UP)
    }
}

@OptIn(ExperimentalTime::class)
private fun utcInstant(epochMillis: Long): String = Instant.fromEpochMilliseconds(epochMillis).toString()

/**
 * The row of a game of the account that this device does not have, owned by [subject]. Null for a
 * game that lists cannot show: abandoned, on a quiz that the account can no longer read, or with
 * a time that cannot be read.
 *
 * The row has no content, because the history does not carry the questions: it can be listed and
 * replayed, never opened or sent.
 */
@OptIn(ExperimentalTime::class)
internal fun UserQuizGameHistoryItemDtoOut.toRestoredEntityOrNull(subject: String): QuizGameEntity? {
    if (status != UserQuizGameHistoryItemDtoOut.Status.COMPLETED) return null
    val quizName = quizName ?: return null
    val started = Instant.parseOrNull(startedAt)?.toEpochMilliseconds() ?: return null
    val ended = Instant.parseOrNull(finishedAt)?.toEpochMilliseconds() ?: return null
    return QuizGameEntity(
        id = id,
        quizId = quizId,
        quizName = quizName,
        ownerSubject = subject,
        status = QuizGameStatus.COMPLETED,
        settings = settings.toGameSettings().encode(),
        questionCount = questionCount,
        questionIndex = questionCount,
        rightCount = rightAnswerCount,
        startedAt = started,
        updatedAt = ended,
        endedAt = ended,
        elapsedMs = durationSeconds * 1000,
        questionElapsedMs = 0,
        photoJson = encodePhoto(quizPhoto?.let { PlantPhoto(id = 0, url = it.url, attributionText = it.attributionText, licenseType = it.licenseType) }),
        contentJson = "",
        outcomesJson = "[]",
        syncStatus = QuizGameSyncStatus.SENT,
    )
}

/** A level that this version does not know is read as custom settings, which carry the same values. */
internal fun GameSettingsDto.toGameSettings(): GameSettings = when (level) {
    GameSettingsDto.Level.DISCOVERY -> GameSettings.Level(GameLevel.DISCOVERY)
    GameSettingsDto.Level.INTERMEDIATE -> GameSettings.Level(GameLevel.INTERMEDIATE)
    GameSettingsDto.Level.EXPERT -> GameSettings.Level(GameLevel.EXPERT)
    GameSettingsDto.Level.CUSTOM, GameSettingsDto.Level.UNKNOWN_DEFAULT_OPEN_API -> GameSettings.Custom(
        GameRules(
            plantCount = plantCount,
            photosPerQuestion = photosPerQuestion,
            names = when (names) {
                GameSettingsDto.Names.COMMON -> NameDisplay.COMMON
                GameSettingsDto.Names.SCIENTIFIC -> NameDisplay.SCIENTIFIC
                GameSettingsDto.Names.BOTH, GameSettingsDto.Names.UNKNOWN_DEFAULT_OPEN_API -> NameDisplay.BOTH
            },
            timeLimited = timeLimitSeconds != null,
        ),
    )
}
