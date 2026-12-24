package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.api.sdk.model.GameSettingsDto
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.RecordUserQuizGameDtoIn
import org.plantaludum.api.sdk.model.UserQuizGameHistoryItemDtoOut
import org.plantaludum.api.sdk.model.UserQuizGameHistoryPageDtoOut
import org.plantaludum.mobileapp.core.database.game.QuizGameEntity
import org.plantaludum.mobileapp.core.database.game.QuizGameStatus
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncDao
import org.plantaludum.mobileapp.core.database.game.QuizGameSyncStatus
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toEntity
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameHistoryStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.RecordOutcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus

/** The rows of `quiz_game` in memory, with the rules of the real queries, which `iosTest` checks on Room. */
internal class FakeQuizGameSyncDao : QuizGameSyncDao {
    val rows = LinkedHashMap<String, QuizGameEntity>()
    var fails = false

    fun add(vararg games: QuizGameEntity) = games.forEach { rows[it.id] = it }
    fun syncStatusOf(id: String): String = rows.getValue(id).syncStatus

    override suspend fun adoptCompleted(subject: String) {
        if (fails) error("disk full")
        rows.values.filter { it.ownerSubject == null && it.status == QuizGameStatus.COMPLETED }.forEach { rows[it.id] = it.copy(ownerSubject = subject) }
    }

    override suspend fun getPending(subject: String): List<QuizGameEntity> = rows.values
        .filter { it.status == QuizGameStatus.COMPLETED && it.syncStatus == QuizGameSyncStatus.PENDING && it.ownerSubject == subject }
        .sortedWith(compareBy({ it.endedAt }, { it.id }))

    override suspend fun setSyncStatus(id: String, syncStatus: String) {
        rows[id]?.let { rows[id] = it.copy(syncStatus = syncStatus) }
    }

    override suspend fun insertMissing(games: List<QuizGameEntity>) {
        games.forEach { if (it.id !in rows) rows[it.id] = it }
    }
}

/**
 * Scripted server. [outcomes] overrides the answer per game id (default: recorded), and [pages]
 * holds the history, one entry per page; a missing page is a failure of the network.
 */
internal class FakeGameRemote : GameRemoteDataSource {
    val recorded = mutableListOf<RecordUserQuizGameDtoIn>()
    val outcomes = mutableMapOf<String, RecordOutcome>()
    var beforeRecord: suspend (gameId: String) -> Unit = {}
    var pages: List<Result<UserQuizGameHistoryPageDtoOut, DataError.Remote>> = listOf(Result.Success(historyPage()))
    val historyCalls = mutableListOf<Pair<Int, Int>>()
    val historyStatuses = mutableListOf<GameHistoryStatus?>()
    var beforeHistory: () -> Unit = {}

    val recordedIds: List<String> get() = recorded.map { it.id }

    override suspend fun record(game: RecordUserQuizGameDtoIn): RecordOutcome {
        beforeRecord(game.id)
        recorded += game
        return outcomes[game.id] ?: RecordOutcome.RECORDED
    }

    override suspend fun history(page: Int, size: Int, status: GameHistoryStatus?): Result<UserQuizGameHistoryPageDtoOut, DataError.Remote> {
        beforeHistory()
        historyCalls += page to size
        historyStatuses += status
        return pages.getOrElse(page) { Result.Error(DataError.Remote.NO_INTERNET) }
    }
}

/** The row of a game of 8 questions that ended at [endedAt], as the device keeps it. */
internal fun completedRow(
    id: String,
    quizId: String = "q1",
    owner: String? = null,
    endedAt: Long = 2_000,
    played: List<Played> = List(8) { Played.RIGHT },
    settings: GameSettings = GameSettings.Level(GameLevel.INTERMEDIATE),
    startedAt: Long = 1_000,
): QuizGameEntity = savedGame(id, quizId, settings, played, status = GameStatus.COMPLETED)
    .toEntity(ownerSubject = owner, now = startedAt)
    .copy(endedAt = endedAt, updatedAt = endedAt)

internal fun historyItem(
    id: String,
    quizId: String,
    finishedAt: String = "2026-07-06T20:00:00Z",
    status: UserQuizGameHistoryItemDtoOut.Status = UserQuizGameHistoryItemDtoOut.Status.COMPLETED,
    quizName: String? = "Quiz $quizId",
    settings: GameSettingsDto = GameSettingsDto(GameSettingsDto.Level.DISCOVERY, plantCount = 5, photosPerQuestion = 3, names = GameSettingsDto.Names.BOTH),
    photo: MediaDtoOut? = MediaDtoOut("https://example.org/$quizId.jpg", "StillImage", "Alex", "CC_BY", allowsReuse = true),
) = UserQuizGameHistoryItemDtoOut(
    id = id,
    userId = "user",
    quizId = quizId,
    status = status,
    settings = settings,
    questionCount = 10,
    rightAnswerCount = 7,
    durationSeconds = 90,
    startedAt = "2026-07-06T19:58:30Z",
    finishedAt = finishedAt,
    errors = emptyList(),
    quizName = quizName,
    quizPhoto = photo.takeIf { quizName != null },
)

internal fun historyPage(vararg items: UserQuizGameHistoryItemDtoOut, page: Int = 0, totalPages: Int = 1) =
    UserQuizGameHistoryPageDtoOut(items.toList(), page = page, propertySize = 100, totalElements = items.size.toLong(), totalPages = totalPages)
