package org.plantaludum.mobileapp.features.favorites

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.UserQuizLikeDtoOut
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.favorite.FavoriteDao
import org.plantaludum.mobileapp.core.database.favorite.FavoritePendingOpEntity
import org.plantaludum.mobileapp.core.database.favorite.FavoriteQuizEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import org.plantaludum.mobileapp.features.favorites.data.network.FavoriteRemoteDataSource
import org.plantaludum.mobileapp.features.favorites.data.network.LikeOutcome

/**
 * In-memory [FavoriteDao]. Only the primitive queries are implemented here; the `@Transaction`
 * methods (toggle, reconcile, completePendingOp, ...) are the interface's own bodies, so the
 * tests exercise the production transaction logic.
 */
internal class FakeFavoriteDao : FavoriteDao {
    val favorites = MutableStateFlow<Map<String, FavoriteQuizEntity>>(emptyMap())
    val ops = mutableMapOf<String, FavoritePendingOpEntity>()

    override fun observeFavoriteIds(): Flow<List<String>> = favorites.map { it.keys.toList() }
    override fun observeFavorites(): Flow<List<FavoriteQuizEntity>> = favorites.map { sorted(it.values) }
    override suspend fun getFavorites() = sorted(favorites.value.values)
    override suspend fun getFavorite(quizId: String) = favorites.value[quizId]
    override suspend fun upsertFavorite(favorite: FavoriteQuizEntity) {
        favorites.value = favorites.value + (favorite.quizId to favorite)
    }
    override suspend fun deleteFavorite(quizId: String) {
        favorites.value = favorites.value - quizId
    }
    override suspend fun updateSnapshot(
        quizId: String, name: String?, createdAt: String?, authorName: String?, isOfficial: Boolean, speciesJson: String?,
        authorId: String?,
    ) {
        val row = favorites.value[quizId] ?: return
        upsertFavorite(row.copy(name = name, createdAt = createdAt, authorName = authorName, isOfficial = isOfficial, speciesJson = speciesJson, authorId = authorId))
    }
    override suspend fun getPendingOps(subject: String) =
        ops.values.filter { it.subject == subject }.sortedWith(compareBy({ it.queuedAt }, { it.quizId }))
    override suspend fun getPendingQuizIds() = ops.keys.toList()
    override suspend fun getLastQueuedAt() = ops.values.maxOfOrNull { it.queuedAt }
    override suspend fun upsertPendingOp(op: FavoritePendingOpEntity) { ops[op.quizId] = op }
    override suspend fun getPendingOp(quizId: String) = ops[quizId]
    override suspend fun deletePendingOp(quizId: String) { ops.remove(quizId) }

    private fun sorted(rows: Collection<FavoriteQuizEntity>) =
        rows.sortedWith(compareByDescending<FavoriteQuizEntity> { it.likedAt }.thenBy { it.quizId })
}

/**
 * Scripted server that remembers the likes it accepted, so that a later hydration sees them.
 * [outcomes] overrides the answer per quiz id (default: accepted).
 */
internal class FakeFavoriteRemote : FavoriteRemoteDataSource {
    val calls = mutableListOf<String>()
    val outcomes = mutableMapOf<String, LikeOutcome>()
    val server = mutableMapOf<String, String>()
    var likesError: DataError.Remote? = null
    var likesCalls = 0
    var page: Result<QuizPageDto, DataError.Remote> = Result.Success(QuizPageDto(emptyList(), 0, 20, 0, 0))
    var beforeCall: () -> Unit = {}

    override suspend fun like(quizId: String): LikeOutcome {
        beforeCall(); calls += "like:$quizId"
        return (outcomes[quizId] ?: LikeOutcome.DONE).also { if (it == LikeOutcome.DONE) server[quizId] = "2026-03-01T00:00:00" }
    }
    override suspend fun unlike(quizId: String): LikeOutcome {
        beforeCall(); calls += "unlike:$quizId"
        return (outcomes[quizId] ?: LikeOutcome.DONE).also { if (it == LikeOutcome.DONE) server.remove(quizId) }
    }
    override suspend fun likes(): Result<List<UserQuizLikeDtoOut>, DataError.Remote> {
        beforeCall(); likesCalls++; calls += "likes"
        return likesError?.let { Result.Error(it) } ?: Result.Success(server.map { (id, at) -> like(id, at) })
    }
    override suspend fun likedQuizzes(page: Int, size: Int): Result<QuizPageDto, DataError.Remote> {
        beforeCall(); calls += "page:$page"; return this.page
    }
}

internal class FakeProfileSource(subject: String? = null) : ProfileSource {
    private val state = MutableStateFlow(subject?.let(::profile))
    override val profile: StateFlow<UserProfile?> = state
    fun signIn(subject: String?, username: String? = null) { state.value = subject?.let { profile(it, username) } }
    private fun profile(subject: String, username: String? = null) = UserProfile(subject, null, username, null, null, null, null)
}

internal class EmptyQuizLocalDataSource : QuizLocalDataSource {
    override suspend fun getCachedQuizzes(): List<Quiz> = emptyList()
    override suspend fun getTaxons(taxonIds: List<String>): List<TaxonMetadata> = emptyList()
    override suspend fun replaceFeed(quizzes: List<Quiz>, taxons: List<TaxonMetadata>, now: Long, policy: TaxonCachePolicy) =
        error("favorites never write the feed cache")
    override suspend fun addFeedPage(quizzes: List<Quiz>, firstPosition: Int, taxons: List<TaxonMetadata>, now: Long, policy: TaxonCachePolicy) =
        error("favorites never write the feed cache")
}

internal fun quiz(id: String) = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(QuizSpecies("1", "Bellis perennis", "Pâquerette", "https://img/1.jpg", "© Jane", "CC-BY")),
    createdAt = "2026-01-01T00:00:00",
    authorName = "jane",
)

internal fun like(quizId: String, likedAt: String) = UserQuizLikeDtoOut("like-$quizId", "user", quizId, likedAt)

internal fun quizDto(id: String) = QuizDtoOut(
    id = id, name = "Quiz $id", type = QuizDtoOut.Type.USER_REGISTERED, visibility = QuizDtoOut.Visibility.GLOBAL,
    species = emptyList(), createdAt = "2026-01-01T00:00:00", updatedAt = "2026-01-01T00:00:00",
)

/** Favorites store for ViewModel tests: records toggles and snapshots, no server. */
internal class FakeFavoriteRepository(
    initial: Set<String> = emptySet(),
    private val anonymousCards: List<Quiz> = emptyList(),
) : org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository {
    private val ids = MutableStateFlow(initial)
    val toggled = mutableListOf<String>()
    val snapshots = mutableListOf<String>()
    val forgotten = mutableListOf<String>()
    var syncCalls = 0
    var pages: MutableMap<Int, Result<org.plantaludum.mobileapp.features.explore.domain.QuizPage, DataError.Remote>> = mutableMapOf()
    val requestedPages = mutableListOf<Int>()

    override val favoriteIds: Flow<Set<String>> = ids
    override fun observeFavoriteQuizzes(): Flow<List<Quiz>> = ids.map { set -> anonymousCards.filter { it.id in set } }
    override suspend fun toggle(quiz: Quiz) {
        toggled += quiz.id
        ids.value = if (quiz.id in ids.value) ids.value - quiz.id else ids.value + quiz.id
    }
    override suspend fun forget(quizId: String) {
        forgotten += quizId
        ids.value = ids.value - quizId
    }
    override suspend fun sync() { syncCalls++ }
    override suspend fun rememberSnapshots(quizzes: List<Quiz>) { snapshots += quizzes.map { it.id } }
    override suspend fun likedPage(page: Int, size: Int): Result<org.plantaludum.mobileapp.features.explore.domain.QuizPage, DataError.Remote> {
        requestedPages += page
        return pages[page] ?: Result.Error(DataError.Remote.NO_INTERNET)
    }
}
