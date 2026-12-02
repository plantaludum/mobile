package org.plantaludum.mobileapp.features.explore

import kotlinx.coroutines.runBlocking
import org.plantaludum.api.sdk.model.ClassificationDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.api.sdk.model.QuizTaxonDtoOut
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.repository.DefaultFilteredQuizRepository
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val NOW = 1_700_000_000_000L

private fun remoteTaxon(id: Long, scientificName: String, vernacularName: String? = null) =
    QuizTaxonDtoOut(
        id = id,
        scientificName = scientificName,
        classification = ClassificationDtoOut(family = "Asteraceae"),
        vernacularName = vernacularName,
    )

private fun remoteQuiz(
    id: String,
    name: String,
    taxonId: Long = 1,
    taxon: QuizTaxonDtoOut? = remoteTaxon(taxonId, "Remote sci $taxonId", "Remote vern $taxonId"),
) = QuizDtoOut(
    id = id,
    name = name,
    type = QuizDtoOut.Type.EDITORIAL,
    visibility = QuizDtoOut.Visibility.GLOBAL,
    species = listOf(
        QuizSpeciesDtoOut(
            taxonId = taxonId,
            observationIds = emptyList(),
            preview = null,
            taxon = taxon,
        )
    ),
    createdAt = "2026-01-01T10:00:00",
    updatedAt = "2026-01-01T10:00:00",
)

private class RecordingSearchRemote(
    var result: Result<QuizPageDto, DataError.Remote> = Result.Success(
        QuizPageDto(
            items = listOf(remoteQuiz("a", "La flore du printemps")),
            page = 0,
            size = 20,
            totalElements = 1,
            totalPages = 1,
        )
    ),
) : QuizSearchRemoteDataSource {
    data class Call(
        val name: String?,
        val filters: QuizFilters,
        val authorId: String?,
        val page: Int,
        val size: Int,
    )

    val calls = mutableListOf<Call>()

    override suspend fun searchQuizzes(
        name: String?,
        filters: QuizFilters,
        authorId: String?,
        page: Int,
        size: Int,
    ): Result<QuizPageDto, DataError.Remote> {
        calls += Call(name, filters, authorId, page, size)
        return result
    }
}

/**
 * Cache fake that fails loudly if a filtered view touches the Explorer feed cache:
 * reading [getCachedQuizzes] or writing [replaceFeed] is forbidden there.
 */
private class FeedCacheForbiddenLocal(
    val taxons: MutableMap<Long, TaxonMetadata> = mutableMapOf(),
) : QuizLocalDataSource {
    val requestedTaxonIds = mutableListOf<List<Long>>()
    val forbiddenCalls = mutableListOf<String>()

    override suspend fun getCachedQuizzes(): List<Quiz> {
        forbiddenCalls += "getCachedQuizzes"
        return listOf(Quiz(id = "cached", name = "Cached quiz", species = emptyList()))
    }

    override suspend fun getTaxons(taxonIds: List<Long>): List<TaxonMetadata> {
        requestedTaxonIds += taxonIds
        return taxonIds.mapNotNull { taxons[it] }
    }

    override suspend fun replaceFeed(
        quizzes: List<Quiz>,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy,
    ) {
        forbiddenCalls += "replaceFeed"
    }
}

private fun repository(
    remote: QuizSearchRemoteDataSource,
    local: QuizLocalDataSource,
) = DefaultFilteredQuizRepository(
    quizSearchRemoteDataSource = remote,
    taxonMetadataResolver = TaxonMetadataResolver(local),
    taxonCachePolicy = TaxonCachePolicy(),
    timeProvider = TimeProvider { NOW },
)

private fun taxonMeta(
    id: Long,
    scientificName: String = "Cached sci $id",
    vernacularName: String? = "Cached vern $id",
) = TaxonMetadata(
    taxonId = id,
    scientificName = scientificName,
    vernacularName = vernacularName,
    imageUrl = "http://img/$id",
    attributionText = "GBIF",
    licenseType = "CC BY 4.0",
    classificationJson = """{"family":"Asteraceae"}""",
    metadataJson = """{"observationIds":[]}""",
    cachedAt = NOW,
)

/**
 * Filtered Explorer views are network only and isolated from the Explorer feed cache (FR-009).
 */
class FilteredQuizRepositoryNoCacheTest {

    @Test
    fun filteredQuerySendsTheFiltersWithoutATerm() = runBlocking {
        val remote = RecordingSearchRemote()
        val filters = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.PLANT_COUNT)

        repository(remote, FeedCacheForbiddenLocal()).getQuizzes(
            filters = filters,
            authorId = null,
            page = 0,
            size = 20,
        )

        assertEquals(
            listOf(RecordingSearchRemote.Call(name = null, filters, authorId = null, page = 0, size = 20)),
            remote.calls,
        )
    }

    @Test
    fun mineForwardsTheViewModelAuthorId() = runBlocking {
        val remote = RecordingSearchRemote()

        repository(remote, FeedCacheForbiddenLocal()).getQuizzes(
            filters = QuizFilters(QuizOrigin.MINE, QuizSort.NEWEST),
            authorId = "subject-1",
        )

        assertEquals("subject-1", remote.calls.single().authorId)
    }

    @Test
    fun filteredViewNeverReadsNorWritesTheExplorerFeedCache() = runBlocking {
        val local = FeedCacheForbiddenLocal()

        repository(RecordingSearchRemote(), local).getQuizzes(QuizFilters.ExploreDefault.copy(), null)

        assertEquals(
            emptyList(),
            local.forbiddenCalls,
            "a filtered view must not call getCachedQuizzes/replaceFeed",
        )
    }

    @Test
    fun networkErrorIsReturnedInsteadOfTheCachedFeed() = runBlocking {
        val remote = RecordingSearchRemote(result = Result.Error(DataError.Remote.NO_INTERNET))
        val local = FeedCacheForbiddenLocal()

        val result = repository(remote, local).getQuizzes(
            QuizFilters(QuizOrigin.COMMUNITY, QuizSort.POPULAR),
            null,
        )

        assertTrue(result is Result.Error, "offline filtered views must fail, never serve the cache")
        assertEquals(DataError.Remote.NO_INTERNET, result.error)
        assertEquals(emptyList(), local.forbiddenCalls, "no cache fallback may be attempted")
    }

    @Test
    fun taxonCacheStaysReadableForResultCards() = runBlocking {
        val local = FeedCacheForbiddenLocal(taxons = mutableMapOf(1L to taxonMeta(1)))

        val species = (
            repository(RecordingSearchRemote(), local).getQuizzes(
                QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST),
                null,
            ) as Result.Success
            ).data.quizzes.single().species.single()

        assertEquals(listOf(listOf(1L)), local.requestedTaxonIds, "taxon metadata is read")
        assertEquals("Cached vern 1", species.vernacularName, "cached taxon wins for the card")
        assertEquals(emptyList(), local.forbiddenCalls, "reading taxons is not a feed cache access")
    }

    @Test
    fun filteredResultsAreNeverFlaggedAsComingFromTheCache() = runBlocking {
        val page = (
            repository(RecordingSearchRemote(), FeedCacheForbiddenLocal()).getQuizzes(
                QuizFilters(QuizOrigin.OFFICIAL, QuizSort.NEWEST),
                null,
            ) as Result.Success
            ).data

        assertTrue(!page.isFromCache, "filtered results are always server data")
        assertEquals(1, page.totalPages)
    }
}
