package org.plantaludum.mobileapp.features.search

import kotlinx.coroutines.runBlocking
import org.plantaludum.api.sdk.model.ClassificationDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.api.sdk.model.QuizTaxonDtoOut
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.network.QuizSearchRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import org.plantaludum.mobileapp.features.search.data.repository.DefaultSearchQuizRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val NOW = 1_700_000_000_000L

private fun dtoTaxon(id: String, scientificName: String, vernacularName: String? = null) =
    QuizTaxonDtoOut(
        id = id,
        scientificName = scientificName,
        classification = ClassificationDtoOut(family = "Asteraceae"),
        vernacularName = vernacularName,
    )

private fun dtoQuiz(
    id: String,
    name: String,
    taxonId: String = "1",
    taxon: QuizTaxonDtoOut? = dtoTaxon(taxonId, "Remote sci $taxonId", "Remote vern $taxonId"),
) = QuizDtoOut(
    id = id,
    name = name,
    type = QuizDtoOut.Type.USER_REGISTERED,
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

private class RecordingRemote(
    var result: Result<QuizPageDto, DataError.Remote> = Result.Success(
        QuizPageDto(
            items = listOf(dtoQuiz("a", "La flore du printemps")),
            page = 0,
            size = 20,
            totalElements = 1,
            totalPages = 1,
        )
    ),
) : QuizSearchRemoteDataSource {
    data class Call(val page: Int, val size: Int, val name: String)

    val calls = mutableListOf<Call>()

    override suspend fun searchQuizzes(
        name: String?,
        filters: QuizFilters,
        authorId: String?,
        page: Int,
        size: Int,
    ): Result<QuizPageDto, DataError.Remote> {
        calls += Call(page, size, name.orEmpty())
        return result
    }

    override suspend fun quizzesOfAuthor(authorId: String, visibility: String?, page: Int, size: Int, communityOnly: Boolean): Result<QuizPageDto, DataError.Remote> =
        error("the search never lists the quizzes of one author")
}

/**
 * Cache fake that fails loudly if the search path touches the Explorer feed cache:
 * reading [getCachedQuizzes] or writing [replaceFeed] or [addFeedPage] is forbidden on search.
 */
private class FeedCacheForbiddenLocal(
    val taxons: MutableMap<String, TaxonMetadata> = mutableMapOf(),
) : QuizLocalDataSource {
    val requestedTaxonIds = mutableListOf<List<String>>()
    var forbiddenCalls = mutableListOf<String>()

    override suspend fun getCachedQuizzes(): List<Quiz> {
        forbiddenCalls += "getCachedQuizzes"
        return listOf(Quiz(id = "cached", name = "Cached quiz", species = emptyList()))
    }

    override suspend fun getTaxons(taxonIds: List<String>): List<TaxonMetadata> {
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

    override suspend fun addFeedPage(
        quizzes: List<Quiz>,
        firstPosition: Int,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy,
    ) {
        forbiddenCalls += "addFeedPage"
    }
}

private fun repository(
    remote: QuizSearchRemoteDataSource,
    local: QuizLocalDataSource,
    deviceTags: List<String> = listOf("fr-FR"),
) = DefaultSearchQuizRepository(
    quizSearchRemoteDataSource = remote,
    taxonMetadataResolver = TaxonMetadataResolver(local),
    deviceLanguage = DeviceLanguage { deviceTags },
    taxonCachePolicy = TaxonCachePolicy(),
    timeProvider = TimeProvider { NOW },
)

private fun taxonMeta(
    id: String,
    scientificName: String = "Cached sci $id",
    vernacularName: String? = "Cached vern $id",
) = TaxonMetadata(
    taxonId = id,
    scientificName = scientificName,
    vernacularName = vernacularName,
    vernacularLanguage = "fr",
    imageUrl = "http://img/$id",
    attributionText = "GBIF",
    licenseType = "CC BY 4.0",
    classificationJson = """{"family":"Asteraceae"}""",
    metadataJson = """{"observationIds":[]}""",
    cachedAt = NOW,
)

/**
 * The search path is network only and isolated from the Explorer feed cache.
 */
class SearchRepositoryNoCacheTest {

    @Test
    fun searchForwardsTheTermToTheRemoteAsTheNameFilter() = runBlocking {
        val remote = RecordingRemote()
        val local = FeedCacheForbiddenLocal()

        val result = repository(remote, local).searchQuizzes("flore", page = 0, size = 20)

        assertTrue(result is Result.Success)
        assertEquals(
            listOf(RecordingRemote.Call(page = 0, size = 20, name = "flore")),
            remote.calls,
            "the normalized term must be sent as the `name` filter, nothing else",
        )
    }

    @Test
    fun searchNeverReadsNorWritesTheExplorerFeedCache() = runBlocking {
        val remote = RecordingRemote()
        val local = FeedCacheForbiddenLocal()

        repository(remote, local).searchQuizzes("flore")

        assertEquals(
            emptyList(),
            local.forbiddenCalls,
            "search must not call getCachedQuizzes/replaceFeed/addFeedPage",
        )
    }

    @Test
    fun networkErrorIsReturnedInsteadOfTheCachedFeed() = runBlocking {
        val remote = RecordingRemote(result = Result.Error(DataError.Remote.NO_INTERNET))
        val local = FeedCacheForbiddenLocal()

        val result = repository(remote, local).searchQuizzes("flore")

        assertTrue(result is Result.Error, "offline search must fail, never serve the feed cache")
        assertEquals(DataError.Remote.NO_INTERNET, result.error)
        assertEquals(emptyList(), local.forbiddenCalls, "no cache fallback may be attempted")
    }

    @Test
    fun taxonCacheStaysReadableForResultCards() = runBlocking {
        val remote = RecordingRemote()
        val local = FeedCacheForbiddenLocal(taxons = mutableMapOf("1" to taxonMeta("1")))

        val species = (repository(remote, local).searchQuizzes("flore") as Result.Success)
            .data.quizzes.single().species.single()

        assertEquals(listOf(listOf("1")), local.requestedTaxonIds, "taxon metadata is read")
        assertEquals("Cached vern 1", species.vernacularName, "cached taxon wins for the card")
        assertEquals(emptyList(), local.forbiddenCalls, "reading taxons is not a feed cache access")
    }

    @Test
    fun searchResultsAreNeverFlaggedAsComingFromTheCache() = runBlocking {
        val page = (repository(RecordingRemote(), FeedCacheForbiddenLocal()).searchQuizzes("flore") as Result.Success)
            .data

        assertTrue(!page.isFromCache, "search results are always server data")
        assertEquals(1, page.totalPages)
        assertEquals("La flore du printemps", page.quizzes.single().name)
    }

    private suspend fun vernacularNameOfTheCard(cachedFor: String, deviceTags: List<String>): String? {
        val local = FeedCacheForbiddenLocal(taxons = mutableMapOf("1" to taxonMeta("1").copy(vernacularLanguage = cachedFor)))
        val page = repository(RecordingRemote(), local, deviceTags).searchQuizzes("flore") as Result.Success
        return page.data.quizzes.single().species.single().vernacularName
    }

    @Test
    fun aNameCachedForTheSameLanguagesInTheSameOrderIsKept() = runBlocking {
        assertEquals("Cached vern 1", vernacularNameOfTheCard(cachedFor = "fr,de", deviceTags = listOf("fr-FR", "de-DE")))
    }

    @Test
    fun aNameCachedBeforeTheSecondLanguageChangedIsReplaced() = runBlocking {
        assertEquals("Remote vern 1", vernacularNameOfTheCard(cachedFor = "fr,de", deviceTags = listOf("fr-FR", "it-IT")))
        assertEquals("Remote vern 1", vernacularNameOfTheCard(cachedFor = "fr,de", deviceTags = listOf("de-DE", "fr-FR")))
    }

    @Test
    fun aNameCachedForAnotherRegionOfTheSameLanguageIsKept() = runBlocking {
        assertEquals("Cached vern 1", vernacularNameOfTheCard(cachedFor = "fr", deviceTags = listOf("fr-CH")))
    }

    @Test
    fun aNameCachedForASingleLanguageIsReplacedOnADeviceWithSeveral() = runBlocking {
        assertEquals("Remote vern 1", vernacularNameOfTheCard(cachedFor = "fr", deviceTags = listOf("fr-FR", "de-DE")))
    }

    @Test
    fun serverOrderAndPaginationArePreservedWithoutClientSorting() = runBlocking {
        val remote = RecordingRemote(
            result = Result.Success(
                QuizPageDto(
                    items = listOf(
                        dtoQuiz("b", "Flore B", taxonId = "1"),
                        dtoQuiz("a", "Flore A", taxonId = "2"),
                    ),
                    page = 2,
                    size = 20,
                    totalElements = 42,
                    totalPages = 3,
                )
            )
        )

        val page = (repository(remote, FeedCacheForbiddenLocal()).searchQuizzes("flore", page = 2) as Result.Success)
            .data

        assertEquals(listOf("b", "a"), page.quizzes.map { it.id }, "server order is kept")
        assertEquals(2, page.page)
        assertEquals(3, page.totalPages)
        assertEquals(listOf(RecordingRemote.Call(2, QuizRepository.DEFAULT_PAGE_SIZE, "flore")), remote.calls)
    }
}
