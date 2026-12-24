package org.plantaludum.mobileapp.features.`quiz-play`.data.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.plantaludum.api.sdk.model.UserQuizGameHistoryItemDtoOut
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.PhotoJson
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toDomain
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toJson
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.decodeGameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.encode
import kotlin.time.Instant

/**
 * A game of the history as the app lists it. Null for a game that is not completed, whatever the
 * filter sent, and for a game whose end time cannot be read.
 *
 * A null `quizName` means that the account can no longer read the quiz. The photo is then dropped
 * too, so that an unavailable quiz never shows anything of it.
 */
internal fun UserQuizGameHistoryItemDtoOut.toPastGameOrNull(): PastGame? {
    if (status != UserQuizGameHistoryItemDtoOut.Status.COMPLETED) return null
    val ended = Instant.parseOrNull(finishedAt) ?: return null
    return PastGame(
        gameId = id,
        quizId = quizId,
        quizName = quizName,
        photo = quizPhoto?.takeIf { quizName != null }
            ?.let { PlantPhoto(id = 0, url = it.url, attributionText = it.attributionText, licenseType = it.licenseType) },
        endedAt = ended,
        settings = settings.toGameSettings(),
        plantCount = settings.plantCount,
        rightCount = rightAnswerCount,
        questionCount = questionCount,
    )
}

/*
 * JSON form of the last games kept in `account_profile_section`. A property keeps its name for
 * ever; a new one needs a default value, because the rows already kept do not have it.
 */

@Serializable
private class PastGameJson(
    val id: String,
    val quizId: String,
    val quizName: String? = null,
    val photo: PhotoJson? = null,
    val endedAt: Long,
    val settings: String,
    val plants: Int,
    val right: Int,
    val questions: Int,
)

private val lastGamesSerializer = ListSerializer(PastGameJson.serializer())
private val json = Json { ignoreUnknownKeys = true }

internal fun encodeLastGames(games: List<PastGame>): String = json.encodeToString(
    lastGamesSerializer,
    games.map { game ->
        PastGameJson(
            id = game.gameId,
            quizId = game.quizId,
            quizName = game.quizName,
            photo = game.photo?.toJson(),
            endedAt = game.endedAt.toEpochMilliseconds(),
            settings = game.settings.encode(),
            plants = game.plantCount,
            right = game.rightCount,
            questions = game.questionCount,
        )
    },
)

/** Throws when [text] is not a list written by [encodeLastGames]. */
internal fun decodeLastGames(text: String): List<PastGame> = json.decodeFromString(lastGamesSerializer, text).map { game ->
    PastGame(
        gameId = game.id,
        quizId = game.quizId,
        quizName = game.quizName,
        photo = game.photo?.toDomain(),
        endedAt = Instant.fromEpochMilliseconds(game.endedAt),
        settings = decodeGameSettings(game.settings),
        plantCount = game.plants,
        rightCount = game.right,
        questionCount = game.questions,
    )
}
