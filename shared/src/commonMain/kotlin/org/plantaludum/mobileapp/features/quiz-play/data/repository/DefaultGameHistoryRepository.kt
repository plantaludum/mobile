package org.plantaludum.mobileapp.features.`quiz-play`.data.repository

import kotlinx.coroutines.flow.Flow
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.data.AccountSectionCache
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionDao
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameHistoryStatus
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.GameRemoteDataSource
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.decodeLastGames
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.encodeLastGames
import org.plantaludum.mobileapp.features.`quiz-play`.data.network.toPastGameOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GAME_HISTORY_PAGE_SIZE
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameHistoryRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.LAST_GAMES_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGamePage

/**
 * Reads the completed games of the account from the history of the API. The `quiz_game` table is
 * not a source: after a restore it holds the last game of a few quizzes only.
 */
class DefaultGameHistoryRepository(
    private val remote: GameRemoteDataSource,
    private val accountGate: AccountGate,
    dao: AccountProfileSectionDao,
    profileSource: ProfileSource,
    calendar: Calendar,
) : GameHistoryRepository {

    private val preview = AccountSectionCache(
        section = AccountProfileSection.LAST_GAMES,
        dao = dao,
        profileSource = profileSource,
        accountGate = accountGate,
        calendar = calendar,
        encode = ::encodeLastGames,
        decode = ::decodeLastGames,
    )

    override suspend fun page(page: Int): Result<PastGamePage, DataError.Remote> {
        val subject = accountGate.currentSubject() ?: return Result.Success(PastGamePage(emptyList(), page, totalPages = 0))
        val answer = remote.history(page, GAME_HISTORY_PAGE_SIZE, GameHistoryStatus.COMPLETED)
        // The page was read with the token of [subject]: it must not be listed for an account that signed in meanwhile.
        if (accountGate.currentSubject() != subject) return Result.Success(PastGamePage(emptyList(), page, totalPages = 0))
        return answer.map { history ->
            PastGamePage(games = history.items.mapNotNull { it.toPastGameOrNull() }, page = history.page, totalPages = history.totalPages)
        }
    }

    override fun observePreview(): Flow<List<PastGame>?> = preview.observe()

    override suspend fun refreshPreview(): EmptyResult<DataError> = preview.refresh {
        remote.history(page = 0, size = LAST_GAMES_LIMIT, status = GameHistoryStatus.COMPLETED)
            .map { history -> history.items.mapNotNull { it.toPastGameOrNull() } }
    }
}
