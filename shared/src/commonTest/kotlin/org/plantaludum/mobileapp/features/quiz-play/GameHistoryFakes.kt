package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGamePage
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import kotlin.time.Instant

/** A finished Expert game of 8 questions on 4 plants, 7 of them right. A null [quizName] is an unavailable quiz. */
internal fun pastGame(
    id: String,
    endedAt: Instant = Instant.fromEpochMilliseconds(0),
    quizName: String? = "Quiz $id",
    photo: PlantPhoto? = PlantPhoto(0, "https://example.org/$id.jpg", "Alex — CC_BY", "CC_BY"),
) = PastGame(
    gameId = id,
    quizId = "quiz-$id",
    quizName = quizName,
    photo = photo.takeIf { quizName != null },
    endedAt = endedAt,
    settings = GameSettings.Level(GameLevel.EXPERT),
    plantCount = 4,
    rightCount = 7,
    questionCount = 8,
)

/**
 * [pages] is the history of the server, one entry per page: a missing page is a missing
 * connection. [kept] is the preview that the device holds, and [onRefresh] the request, which may
 * change [kept] as the real one does. [beforePage] runs inside each page request.
 */
internal class FakeGameHistoryRepository : GameHistoryRepository {
    var pages: List<Result<PastGamePage, DataError.Remote>> = listOf(Result.Success(PastGamePage(emptyList(), 0, 0)))
    val pageCalls = mutableListOf<Int>()
    var beforePage: suspend (page: Int) -> Unit = {}
    val kept = MutableStateFlow<List<PastGame>?>(null)
    var refreshCalls = 0
    var onRefresh: suspend () -> EmptyResult<DataError> = { Result.Success(Unit) }

    override suspend fun page(page: Int): Result<PastGamePage, DataError.Remote> {
        pageCalls += page
        beforePage(page)
        return pages.getOrElse(page) { Result.Error(DataError.Remote.NO_INTERNET) }
    }

    override fun observePreview(): Flow<List<PastGame>?> = kept

    override suspend fun refreshPreview(): EmptyResult<DataError> {
        refreshCalls++
        return onRefresh()
    }
}
