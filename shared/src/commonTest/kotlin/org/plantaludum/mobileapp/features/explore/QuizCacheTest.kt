package org.plantaludum.mobileapp.features.explore

import kotlinx.coroutines.runBlocking
import org.plantaludum.api.sdk.model.ClassificationDtoOut
import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoOut
import org.plantaludum.api.sdk.model.QuizTaxonDtoOut
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao
import org.plantaludum.mobileapp.core.database.quiz.QuizDao
import org.plantaludum.mobileapp.core.database.quiz.QuizEntity
import org.plantaludum.mobileapp.core.database.quiz.QuizTaxonCrossRef
import org.plantaludum.mobileapp.core.database.quiz.QuizWithTaxons
import org.plantaludum.mobileapp.core.database.quiz.TaxonEntity
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.data.local.QuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.local.RoomQuizLocalDataSource
import org.plantaludum.mobileapp.features.explore.data.local.toCache
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.explore.data.network.QuizRemoteDataSource
import org.plantaludum.mobileapp.features.explore.data.repository.DefaultQuizRepository
import org.plantaludum.mobileapp.features.explore.data.repository.TaxonMetadataResolver
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val NOW = 1_700_000_000_000L
private const val DAY = 24L * 60 * 60 * 1000
private val TTL = TaxonCachePolicy.THIRTY_DAYS_MILLIS

/**
 * In-memory [QuizDao] mirroring the SQL semantics (ON CONFLICT keeps isFavorite, FK cascade on
 * delete, cache ordering, LRU eviction). It inherits the real [QuizDao.replaceFeed] body, so its
 * orchestration is what's tested.
 */
private class FakeQuizDao : QuizDao {
    val quizzes = linkedMapOf<String, QuizEntity>()
    val taxons = linkedMapOf<String, TaxonEntity>()
    val crossRefs = mutableListOf<QuizTaxonCrossRef>()

    override suspend fun getQuizzesWithTaxons(): List<QuizWithTaxons> =
        quizzes.values
            .sortedWith(compareBy<QuizEntity> { it.feedPosition }.thenByDescending { it.createdAt }.thenBy { it.id })
            .map { quiz ->
                val linked = crossRefs.filter { it.quizId == quiz.id }.mapNotNull { taxons[it.taxonId] }
                QuizWithTaxons(quiz, linked)
            }

    override suspend fun upsertTaxons(taxons: List<TaxonEntity>) {
        taxons.forEach { this.taxons[it.taxonId] = it }
    }

    override suspend fun upsertQuizKeepingFavorite(
        id: String,
        name: String,
        cachedAt: Long,
        createdAt: String,
        authorName: String?,
        isOfficial: Boolean,
        authorId: String?,
        feedPosition: Int,
    ) {
        val existing = quizzes[id]
        quizzes[id] = existing?.copy(
            name = name, cachedAt = cachedAt, createdAt = createdAt, authorName = authorName, isOfficial = isOfficial,
            authorId = authorId, feedPosition = feedPosition,
        ) ?: QuizEntity(
            id = id, name = name, isFavorite = false, cachedAt = cachedAt, createdAt = createdAt,
            authorName = authorName, isOfficial = isOfficial, authorId = authorId, feedPosition = feedPosition,
        )
    }

    override suspend fun deleteStaleQuizzes(keepIds: List<String>) {
        val removed = quizzes.values.filter { it.id !in keepIds && !it.isFavorite }.map { it.id }
        removed.forEach { quizzes.remove(it) }
        crossRefs.removeAll { it.quizId in removed } // emulate ON DELETE CASCADE
    }

    override suspend fun deleteCrossRefsFor(quizIds: List<String>) {
        crossRefs.removeAll { it.quizId in quizIds }
    }

    override suspend fun insertCrossRefs(refs: List<QuizTaxonCrossRef>) {
        crossRefs.addAll(refs)
    }

    override suspend fun getTaxons(taxonIds: List<String>): List<TaxonEntity> =
        taxonIds.mapNotNull { taxons[it] }

    override suspend fun countTaxons(): Int = taxons.size

    override suspend fun touchTaxons(taxonIds: List<String>, now: Long) {
        taxonIds.forEach { id -> taxons[id]?.let { taxons[id] = it.copy(lastAccessedAt = now) } }
    }

    override suspend fun deleteLeastRecentlyUsedTaxons(count: Int) {
        taxons.values
            .sortedWith(compareBy<TaxonEntity> { it.lastAccessedAt }.thenBy { it.taxonId })
            .take(count)
            .forEach {
                taxons.remove(it.taxonId)
                crossRefs.removeAll { ref -> ref.taxonId == it.taxonId } // emulate ON DELETE CASCADE
            }
    }
}

private class FakeRemoteDataSource(
    var pages: MutableMap<Int, Result<QuizPageDto, DataError.Remote>> = mutableMapOf(),
) : QuizRemoteDataSource {
    val requestedPages = mutableListOf<Int>()

    override suspend fun getFeed(page: Int, size: Int): Result<QuizPageDto, DataError.Remote> {
        requestedPages += page
        return pages[page] ?: Result.Error(DataError.Remote.NO_INTERNET)
    }
}

private class FakeLocalDataSource(
    var cached: List<Quiz> = emptyList(),
    val taxons: MutableMap<String, TaxonMetadata> = mutableMapOf(),
) : QuizLocalDataSource {
    var lastPolicy: TaxonCachePolicy? = null

    override suspend fun getCachedQuizzes(): List<Quiz> = cached
    override suspend fun getTaxons(taxonIds: List<String>): List<TaxonMetadata> =
        taxonIds.mapNotNull { taxons[it] }

    override suspend fun replaceFeed(
        quizzes: List<Quiz>,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy,
    ) {
        cached = quizzes
        taxons.forEach { this.taxons[it.taxonId] = it }
        lastPolicy = policy
    }

    override suspend fun addFeedPage(
        quizzes: List<Quiz>,
        firstPosition: Int,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy,
    ) {
        cached = (cached + quizzes).distinctBy { it.id }
        taxons.forEach { this.taxons[it.taxonId] = it }
        lastPolicy = policy
    }
}

private class FakeCacheMaintenanceDao : CacheMaintenanceDao {
    val clearedTables = mutableListOf<String>()

    override suspend fun clearQuizzes() {
        clearedTables += "quiz"
    }

    override suspend fun clearTaxons() {
        clearedTables += "taxon"
    }

    override suspend fun clearAccountProfiles() {
        clearedTables += "account_profile"
    }

    override suspend fun clearAccountProfileSections() {
        clearedTables += "account_profile_section"
    }

    override suspend fun clearSpeciesDetails() {
        clearedTables += "species_detail_cache"
    }
}

private class FixedTime(private val now: Long) : TimeProvider {
    override fun nowMillis(): Long = now
}

private fun quiz(id: String, taxonId: String, createdAt: String = "2026-01-0${id.takeLast(1)}T10:00:00") = Quiz(
    id = id,
    name = "Quiz $id",
    createdAt = createdAt,
    species = listOf(
        QuizSpecies(
            taxonId = taxonId,
            scientificName = "Sci $taxonId",
            vernacularName = "Vern $taxonId",
            imageUrl = "http://img/$taxonId",
        )
    ),
)

private fun taxonMeta(
    id: String,
    cachedAt: Long,
    scientificName: String = "Sci $id",
    vernacularName: String? = "Vern $id",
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
    cachedAt = cachedAt,
)

private fun dtoTaxon(id: String, scientificName: String, vernacularName: String? = null) =
    QuizTaxonDtoOut(
        id = id,
        scientificName = scientificName,
        classification = ClassificationDtoOut(family = "Asteraceae"),
        vernacularName = vernacularName,
    )

private fun dtoQuiz(
    id: String,
    createdAt: String,
    taxonId: String = "1",
    taxon: QuizTaxonDtoOut? = dtoTaxon(taxonId, "Remote sci $taxonId", "Remote vern $taxonId"),
    preview: MediaDtoOut? = null,
) = QuizDtoOut(
    id = id,
    name = "Quiz $id",
    type = QuizDtoOut.Type.USER_REGISTERED,
    visibility = QuizDtoOut.Visibility.GLOBAL,
    species = listOf(
        QuizSpeciesDtoOut(
            taxonId = taxonId,
            observationIds = emptyList(),
            preview = preview,
            taxon = taxon,
        )
    ),
    createdAt = createdAt,
    updatedAt = createdAt,
)

private fun repository(
    remote: QuizRemoteDataSource,
    local: QuizLocalDataSource,
    now: Long = NOW,
    policy: TaxonCachePolicy = TaxonCachePolicy(),
    deviceTags: () -> List<String> = { listOf("fr-FR") },
) = DefaultQuizRepository(
    quizRemoteDataSource = remote,
    quizLocalDataSource = local,
    taxonMetadataResolver = TaxonMetadataResolver(local),
    deviceLanguage = DeviceLanguage(deviceTags),
    taxonCachePolicy = policy,
    timeProvider = FixedTime(now),
)

class QuizCacheTest {

    // --- Room cache mapping ---

    @Test
    fun localDataSourceRoundTripPreservesSpeciesMetadata() = runBlocking {
        val local = RoomQuizLocalDataSource(FakeQuizDao())
        val original = quiz("a", "1")

        local.replaceFeed(listOf(original), listOf(taxonMeta("1", cachedAt = NOW)), NOW, TaxonCachePolicy())
        val readBack = local.getCachedQuizzes()

        assertEquals(1, readBack.size)
        assertEquals(original.id, readBack[0].id)
        assertEquals(original.createdAt, readBack[0].createdAt)
        assertEquals("Vern 1", readBack[0].species[0].vernacularName)
        assertEquals("GBIF", readBack[0].species[0].attributionText)
        assertEquals("CC BY 4.0", readBack[0].species[0].licenseType)
    }

    @Test
    fun replaceFeedKeepsFavoritesAndPurgesStale() = runBlocking {
        val dao = FakeQuizDao()
        // Seed A (soon-favorite) and B (plain) sharing no taxon.
        val seed = listOf(quiz("A", "1"), quiz("B", "2")).toCache(now = 1L)
        dao.replaceFeed(seed.quizzes, emptyList(), seed.crossRefs)
        dao.quizzes["A"] = dao.quizzes.getValue("A").copy(isFavorite = true)

        // New feed contains only C.
        val next = listOf(quiz("C", "3")).toCache(now = 2L)
        dao.replaceFeed(next.quizzes, emptyList(), next.crossRefs)

        val ids = dao.quizzes.keys
        assertTrue("A" in ids, "favorite quiz must survive leaving the feed")
        assertTrue("B" !in ids, "non-favorite stale quiz must be purged")
        assertTrue("C" in ids, "new feed quiz must be present")
        assertTrue(dao.crossRefs.none { it.quizId == "B" })
        assertTrue(dao.crossRefs.any { it.quizId == "A" })
    }

    @Test
    fun favoriteFlagNotClobberedOnRefetch() = runBlocking {
        val dao = FakeQuizDao()
        val seed = listOf(quiz("A", "1")).toCache(now = 1L)
        dao.replaceFeed(seed.quizzes, emptyList(), seed.crossRefs)
        dao.quizzes["A"] = dao.quizzes.getValue("A").copy(isFavorite = true)

        // A comes back in a later feed (remote never sets isFavorite).
        val again = listOf(quiz("A", "1")).toCache(now = 5L)
        dao.replaceFeed(again.quizzes, emptyList(), again.crossRefs)

        assertTrue(dao.quizzes.getValue("A").isFavorite, "local favorite must survive a re-fetch")
    }

    @Test
    fun theCacheKeepsTheOrderReceivedWhateverTheCreationDates() = runBlocking {
        val local = RoomQuizLocalDataSource(FakeQuizDao())
        val quizzes = listOf(
            quiz("a", "1", createdAt = "2026-01-01T10:00:00"),
            quiz("b", "2", createdAt = "2026-03-01T10:00:00"),
            quiz("c", "3", createdAt = "2026-02-01T10:00:00"),
            quiz("d", "4", createdAt = "2026-02-01T10:00:00"),
        )

        local.replaceFeed(quizzes, quizzes.flatMap { it.species }.map { taxonMeta(it.taxonId, NOW) }, NOW, TaxonCachePolicy())

        assertEquals(listOf("a", "b", "c", "d"), local.getCachedQuizzes().map { it.id })
    }

    @Test
    fun rowsThatShareAPositionAreOrderedByCreationThenId() = runBlocking {
        val dao = FakeQuizDao()
        listOf("a" to "2026-01-01T10:00:00", "b" to "2026-03-01T10:00:00", "c" to "2026-02-01T10:00:00", "d" to "2026-02-01T10:00:00")
            .forEach { (id, createdAt) -> dao.quizzes[id] = QuizEntity(id = id, name = id, isFavorite = false, cachedAt = 1L, createdAt = createdAt) }

        assertEquals(listOf("b", "c", "d", "a"), RoomQuizLocalDataSource(dao).getCachedQuizzes().map { it.id })
    }

    @Test
    fun aQuizIsCachedAtThePageNumberTimesThePageSizePlusItsIndex() = runBlocking {
        val dao = FakeQuizDao()
        val local = RoomQuizLocalDataSource(dao)
        val first = listOf(quiz("a", "1"), quiz("b", "2"))
        val second = listOf(quiz("c", "3"), quiz("d", "4"))
        val taxons = (first + second).flatMap { it.species }.map { taxonMeta(it.taxonId, NOW) }

        local.replaceFeed(first, taxons, NOW, TaxonCachePolicy())
        local.addFeedPage(second, firstPosition = 2, taxons, NOW, TaxonCachePolicy())

        assertEquals(mapOf("a" to 0, "b" to 1, "c" to 2, "d" to 3), dao.quizzes.mapValues { it.value.feedPosition })
        assertEquals(listOf("a", "b", "c", "d"), local.getCachedQuizzes().map { it.id })
        assertEquals(listOf("Vern 3"), local.getCachedQuizzes()[2].species.map { it.vernacularName })
    }

    @Test
    fun aFirstPageReplacesTheCachedPositions() = runBlocking {
        val dao = FakeQuizDao()
        val local = RoomQuizLocalDataSource(dao)
        val all = listOf(quiz("a", "1"), quiz("b", "2"), quiz("c", "3"))
        val taxons = all.flatMap { it.species }.map { taxonMeta(it.taxonId, NOW) }
        local.replaceFeed(all.take(2), taxons, NOW, TaxonCachePolicy())
        local.addFeedPage(all.drop(2), firstPosition = 2, taxons, NOW, TaxonCachePolicy())

        local.replaceFeed(listOf(all[2], all[0]), taxons, NOW, TaxonCachePolicy())

        assertEquals(mapOf("c" to 0, "a" to 1), dao.quizzes.mapValues { it.value.feedPosition })
        assertEquals(listOf("c", "a"), local.getCachedQuizzes().map { it.id })
    }

    // --- Taxon cache: TTL + stale serving ---

    @Test
    fun freshTaxonIsServedFromCacheWithoutRefresh() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to Result.Success(
                    QuizPageDto(
                        items = listOf(dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1")),
                        page = 0, size = 20, totalElements = 1, totalPages = 1,
                    )
                )
            )
        )
        val local = FakeLocalDataSource(taxons = mutableMapOf("1" to taxonMeta("1", cachedAt = NOW - DAY)))
        val repo = repository(remote, local)

        val result = repo.getQuizzes(0, 20)

        val species = (result as Result.Success).data.quizzes.single().species.single()
        assertEquals("Sci 1", species.scientificName, "fresh cache wins over payload")
        assertEquals(NOW - DAY, local.taxons.getValue("1").cachedAt, "fresh entry must not reset its TTL")
    }

    @Test
    fun staleTaxonIsRefreshedFromPayload() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to Result.Success(
                    QuizPageDto(
                        items = listOf(dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1")),
                        page = 0, size = 20, totalElements = 1, totalPages = 1,
                    )
                )
            )
        )
        val local = FakeLocalDataSource(taxons = mutableMapOf("1" to taxonMeta("1", cachedAt = NOW - TTL)))
        val repo = repository(remote, local)

        val result = repo.getQuizzes(0, 20)

        val species = (result as Result.Success).data.quizzes.single().species.single()
        assertEquals("Remote sci 1", species.scientificName)
        assertEquals(NOW, local.taxons.getValue("1").cachedAt, "stale entry must be refreshed at now")
    }

    @Test
    fun staleCacheServesWhenPayloadHasNoTaxon() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to Result.Success(
                    QuizPageDto(
                        items = listOf(dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1", taxon = null)),
                        page = 0, size = 20, totalElements = 1, totalPages = 1,
                    )
                )
            )
        )
        val local = FakeLocalDataSource(taxons = mutableMapOf("1" to taxonMeta("1", cachedAt = NOW - 2 * TTL)))
        val repo = repository(remote, local)

        val species = (repo.getQuizzes(0, 20) as Result.Success).data.quizzes.single().species.single()

        assertEquals("Sci 1", species.scientificName)
        assertEquals("Vern 1", species.vernacularName)
    }

    private suspend fun vernacularNameAfterFeed(
        cached: TaxonMetadata,
        language: String,
        taxon: QuizTaxonDtoOut? = dtoTaxon("1", "Remote sci 1", "Remote vern 1"),
    ): String? {
        val species = QuizSpeciesDtoOut(taxonId = "1", observationIds = emptyList(), taxon = taxon)
        val resolved = TaxonMetadataResolver(FakeLocalDataSource(taxons = mutableMapOf("1" to cached)))
            .resolve(listOf(species), NOW, TaxonCachePolicy(), language)
        return resolved.getValue("1").vernacularName
    }

    @Test
    fun anEntryOfAnotherLanguageIsRefreshed() = runBlocking {
        assertEquals("Remote vern 1", vernacularNameAfterFeed(taxonMeta("1", cachedAt = NOW), language = "de"))
    }

    @Test
    fun anEntryWithoutLanguageMarkerIsRefreshed() = runBlocking {
        val legacy = taxonMeta("1", cachedAt = NOW).copy(vernacularLanguage = null)

        assertEquals("Remote vern 1", vernacularNameAfterFeed(legacy, language = "fr"))
    }

    @Test
    fun anEntryOfAnotherLanguageIsServedWhenThePayloadHasNoTaxon() = runBlocking {
        assertEquals("Vern 1", vernacularNameAfterFeed(taxonMeta("1", cachedAt = NOW), language = "de", taxon = null))
    }

    @Test
    fun anEnglishFallbackStaysFreshForTheRequestedLanguageOnly() = runBlocking {
        val englishUnderGerman = taxonMeta("1", cachedAt = NOW, vernacularName = "Daisy").copy(vernacularLanguage = "de")

        assertEquals("Daisy", vernacularNameAfterFeed(englishUnderGerman, language = "de"))
        assertEquals("Remote vern 1", vernacularNameAfterFeed(englishUnderGerman, language = "fr"))
    }

    @Test
    fun theRoomRowKeepsTheRequestedLanguage() = runBlocking {
        val local = RoomQuizLocalDataSource(FakeQuizDao())

        local.replaceFeed(emptyList(), listOf(taxonMeta("1", cachedAt = NOW)), NOW, TaxonCachePolicy())

        assertEquals("fr", local.getTaxons(listOf("1")).single().vernacularLanguage)
    }

    @Test
    fun lruEvictsLeastRecentlyAccessedTaxons() = runBlocking {
        val dao = FakeQuizDao()
        dao.taxons["1"] = TaxonEntity(taxonId = "1", scientificName = "old", cachedAt = 1, lastAccessedAt = 1)
        dao.taxons["2"] = TaxonEntity(taxonId = "2", scientificName = "mid", cachedAt = 1, lastAccessedAt = 2)
        dao.taxons["3"] = TaxonEntity(taxonId = "3", scientificName = "new", cachedAt = 1, lastAccessedAt = 3)
        val local = RoomQuizLocalDataSource(dao)

        local.replaceFeed(emptyList(), emptyList(), NOW, TaxonCachePolicy(maxEntries = 2))

        assertEquals(setOf("2", "3"), dao.taxons.keys)
    }

    // --- Repository pagination + offline fallback ---

    @Test
    fun serverOrderIsPreservedAndPagesAccumulate() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to Result.Success(
                    QuizPageDto(
                        items = listOf(
                            dtoQuiz("a", "2026-03-01T10:00:00", taxonId = "1"),
                            dtoQuiz("b", "2026-02-01T10:00:00", taxonId = "2"),
                        ),
                        page = 0, size = 2, totalElements = 4, totalPages = 2,
                    )
                ),
                1 to Result.Success(
                    QuizPageDto(
                        items = listOf(
                            dtoQuiz("c", "2026-01-15T10:00:00", taxonId = "3"),
                            dtoQuiz("d", "2026-01-01T10:00:00", taxonId = "4"),
                        ),
                        page = 1, size = 2, totalElements = 4, totalPages = 2,
                    )
                ),
            )
        )
        val local = FakeLocalDataSource()
        val repo = repository(remote, local)

        val first = (repo.getQuizzes(0, 2) as Result.Success).data
        val second = (repo.getQuizzes(1, 2) as Result.Success).data

        assertEquals(listOf("a", "b"), first.quizzes.map { it.id })
        assertEquals(listOf("c", "d"), second.quizzes.map { it.id })
        assertEquals(listOf("a", "b", "c", "d"), local.cached.map { it.id }, "pages must accumulate in the cache")
    }

    private fun feedPage(page: Int, totalPages: Int, vararg quizzes: QuizDtoOut) =
        Result.Success(QuizPageDto(items = quizzes.toList(), page = page, size = 2, totalElements = totalPages * 2L, totalPages = totalPages))

    @Test
    fun theCachedFeedKeepsTheOrderOfTheServerOverTwoPages() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to feedPage(0, 2, dtoQuiz("old-french", "2026-01-01T10:00:00", taxonId = "1"), dtoQuiz("older-french", "2025-06-01T10:00:00", taxonId = "2")),
                1 to feedPage(1, 2, dtoQuiz("english", "2026-02-01T10:00:00", taxonId = "3"), dtoQuiz("recent-finnish", "2026-03-01T10:00:00", taxonId = "4")),
            )
        )
        val local = RoomQuizLocalDataSource(FakeQuizDao())
        val repo = repository(remote, local)
        repo.getQuizzes(0, 2)
        repo.getQuizzes(1, 2)

        remote.pages.clear()
        val first = (repo.getQuizzes(0, 2) as Result.Success).data
        val second = (repo.getQuizzes(1, 2) as Result.Success).data

        assertTrue(first.isFromCache && second.isFromCache)
        assertEquals(listOf("old-french", "older-french"), first.quizzes.map { it.id })
        assertEquals(listOf("english", "recent-finnish"), second.quizzes.map { it.id })
    }

    @Test
    fun aFirstPageLoadedAgainReplacesTheCachedOrder() = runBlocking {
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to feedPage(0, 2, dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1"), dtoQuiz("b", "2026-03-01T10:00:00", taxonId = "2")),
                1 to feedPage(1, 2, dtoQuiz("c", "2026-02-01T10:00:00", taxonId = "3"), dtoQuiz("d", "2026-04-01T10:00:00", taxonId = "4")),
            )
        )
        val dao = FakeQuizDao()
        val repo = repository(remote, RoomQuizLocalDataSource(dao))
        repo.getQuizzes(0, 2)
        repo.getQuizzes(1, 2)

        remote.pages[0] = feedPage(0, 1, dtoQuiz("d", "2026-04-01T10:00:00", taxonId = "4"), dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1"))
        repo.getQuizzes(0, 2)
        remote.pages.clear()

        assertEquals(mapOf("d" to 0, "a" to 1), dao.quizzes.mapValues { it.value.feedPosition })
        assertEquals(listOf("d", "a"), (repo.getQuizzes(0, 2) as Result.Success).data.quizzes.map { it.id })
    }

    @Test
    fun theCachedOrderStaysWhenTheDeviceLanguageChangesWithoutNetwork() = runBlocking {
        var deviceTags = listOf("fr-FR")
        val remote = FakeRemoteDataSource(
            mutableMapOf(0 to feedPage(0, 1, dtoQuiz("old-french", "2026-01-01T10:00:00", taxonId = "1"), dtoQuiz("recent-german", "2026-03-01T10:00:00", taxonId = "2")))
        )
        val repo = repository(remote, RoomQuizLocalDataSource(FakeQuizDao()), deviceTags = { deviceTags })
        repo.getQuizzes(0, 2)

        deviceTags = listOf("de-DE")
        remote.pages.clear()

        assertEquals(listOf("old-french", "recent-german"), (repo.getQuizzes(0, 2) as Result.Success).data.quizzes.map { it.id })
    }

    private suspend fun vernacularNameOfTheFeedCard(cachedFor: String, deviceTags: List<String>): String? {
        val remote = FakeRemoteDataSource(mutableMapOf(0 to feedPage(0, 1, dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1"))))
        val local = FakeLocalDataSource(taxons = mutableMapOf("1" to taxonMeta("1", cachedAt = NOW).copy(vernacularLanguage = cachedFor)))
        val page = repository(remote, local, deviceTags = { deviceTags }).getQuizzes(0, 2) as Result.Success
        return page.data.quizzes.single().species.single().vernacularName
    }

    @Test
    fun aNameCachedForTheSameLanguagesInTheSameOrderIsKept() = runBlocking {
        assertEquals("Vern 1", vernacularNameOfTheFeedCard(cachedFor = "fr,de", deviceTags = listOf("fr-FR", "de-DE")))
    }

    @Test
    fun aNameCachedBeforeTheSecondLanguageChangedIsReplaced() = runBlocking {
        assertEquals("Remote vern 1", vernacularNameOfTheFeedCard(cachedFor = "fr,de", deviceTags = listOf("fr-FR", "it-IT")))
        assertEquals("Remote vern 1", vernacularNameOfTheFeedCard(cachedFor = "fr,de", deviceTags = listOf("de-DE", "fr-FR")))
    }

    @Test
    fun aNameCachedForAnotherRegionOfTheSameLanguageIsKept() = runBlocking {
        assertEquals("Vern 1", vernacularNameOfTheFeedCard(cachedFor = "fr", deviceTags = listOf("fr-CH")))
    }

    @Test
    fun aNameCachedForASingleLanguageIsReplacedOnADeviceWithSeveral() = runBlocking {
        assertEquals("Remote vern 1", vernacularNameOfTheFeedCard(cachedFor = "fr", deviceTags = listOf("fr-FR", "de-DE")))
    }

    @Test
    fun aNameIsCachedUnderTheWholeListOfLanguages() = runBlocking {
        val remote = FakeRemoteDataSource(mutableMapOf(0 to feedPage(0, 1, dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1"))))
        val local = FakeLocalDataSource()

        repository(remote, local, deviceTags = { listOf("fr-FR", "de-DE") }).getQuizzes(0, 2)

        assertEquals("fr,de", local.taxons.getValue("1").vernacularLanguage)
    }

    @Test
    fun networkErrorServesTheRequestedCachePage() = runBlocking {
        val local = FakeLocalDataSource(cached = listOf(quiz("a", "1"), quiz("b", "2"), quiz("c", "3")))

        val page = (repository(FakeRemoteDataSource(), local).getQuizzes(1, 2) as Result.Success).data

        assertEquals(listOf("c"), page.quizzes.map { it.id })
        assertEquals(2, page.totalPages)
        assertTrue(page.isFromCache)
    }

    @Test
    fun networkErrorWithEmptyCacheReturnsError() = runBlocking {
        val repo = repository(FakeRemoteDataSource(), FakeLocalDataSource())

        val result = repo.getQuizzes(0, 20)

        assertTrue(result is Result.Error)
        assertEquals(DataError.Remote.NO_INTERNET, result.error)
    }

    // --- Logout purge ---

    @Test
    fun logoutPurgesQuizAndTaxonCaches() = runBlocking {
        val dao = FakeCacheMaintenanceDao()

        dao.clearCache()

        assertEquals(listOf("quiz", "taxon", "account_profile", "account_profile_section", "species_detail_cache"), dao.clearedTables)
    }

    // --- Vernacular fallback ---

    @Test
    fun missingVernacularFallsBackToScientificName() {
        val noVernacular = QuizSpecies("1", "Bellis perennis L.", vernacularName = null)
        val blankVernacular = QuizSpecies("2", "Papaver dubium L.", vernacularName = " ")

        assertEquals("Bellis perennis L.", noVernacular.displayName)
        assertEquals("Papaver dubium L.", blankVernacular.displayName)
    }

    @Test
    fun mapperKeepsAttributionAndVernacular() {
        val preview = MediaDtoOut(
            url = "http://img/1",
            type = "StillImage",
            attributionText = "Museum",
            licenseType = "CC0",
            allowsReuse = true,
        )
        val remote = FakeRemoteDataSource(
            mutableMapOf(
                0 to Result.Success(
                    QuizPageDto(
                        items = listOf(dtoQuiz("a", "2026-01-01T10:00:00", taxonId = "1", preview = preview)),
                        page = 0, size = 20, totalElements = 1, totalPages = 1,
                    )
                )
            )
        )

        val species = runBlocking {
            (repository(remote, FakeLocalDataSource()).getQuizzes(0, 20) as Result.Success)
                .data.quizzes.single().species.single()
        }

        assertEquals("Remote vern 1", species.vernacularName)
        assertEquals("Museum", species.attributionText)
        assertEquals("CC0", species.licenseType)
        assertEquals("http://img/1", species.imageUrl)
    }

    @Test
    fun authorNameAndOfficialOriginRoundTripThroughTheCache() = runBlocking {
        val local = RoomQuizLocalDataSource(FakeQuizDao())
        val community = quiz("a", "1").copy(authorName = "jane.doe")
        val official = quiz("b", "2").copy(isOfficial = true)

        local.replaceFeed(listOf(community, official), listOf(taxonMeta("1", cachedAt = NOW), taxonMeta("2", cachedAt = NOW)), NOW, TaxonCachePolicy())
        val readBack = local.getCachedQuizzes().associateBy { it.id }

        assertEquals("jane.doe", readBack.getValue("a").authorName)
        assertEquals(false, readBack.getValue("a").isOfficial)
        assertEquals(null, readBack.getValue("b").authorName)
        assertEquals(true, readBack.getValue("b").isOfficial)
    }

    @Test
    fun theAuthorIdRoundTripsThroughTheCacheAndARefreshUpdatesIt() = runBlocking {
        val dao = FakeQuizDao()
        val local = RoomQuizLocalDataSource(dao)
        val taxons = listOf(taxonMeta("1", cachedAt = NOW))

        local.replaceFeed(listOf(quiz("a", "1").copy(authorName = "jane.doe", authorId = "author-1")), taxons, NOW, TaxonCachePolicy())
        assertEquals("author-1", local.getCachedQuizzes().single().authorId)

        local.replaceFeed(listOf(quiz("a", "1").copy(authorName = "jane.doe", authorId = "author-2")), taxons, NOW, TaxonCachePolicy())
        assertEquals("author-2", local.getCachedQuizzes().single().authorId)
    }

    @Test
    fun aRowCachedBeforeTheAuthorIdWasKeptHasNone() = runBlocking {
        val dao = FakeQuizDao()
        dao.quizzes["old"] = QuizEntity(id = "old", name = "Ancien", isFavorite = false, cachedAt = 1L, authorName = "jane.doe")

        assertEquals(null, RoomQuizLocalDataSource(dao).getCachedQuizzes().single().authorId)
    }

    @Test
    fun aRefreshUpdatesTheAuthorNameAndKeepsTheFavorite() = runBlocking {
        val dao = FakeQuizDao()
        val first = listOf(quiz("A", "1").copy(authorName = "old-name")).toCache(now = 1L)
        dao.replaceFeed(first.quizzes, emptyList(), first.crossRefs)
        dao.quizzes["A"] = dao.quizzes.getValue("A").copy(isFavorite = true)

        val next = listOf(quiz("A", "1").copy(authorName = "new-name")).toCache(now = 2L)
        dao.replaceFeed(next.quizzes, emptyList(), next.crossRefs)

        assertEquals("new-name", dao.quizzes.getValue("A").authorName)
        assertTrue(dao.quizzes.getValue("A").isFavorite)
    }

    @Test
    fun aPreFeatureCacheEntryHasNeitherNameNorBadge() = runBlocking {
        val dao = FakeQuizDao()
        // A v2 row read through v3: the migration defaults (NULL, 0).
        dao.quizzes["old"] = QuizEntity(id = "old", name = "Ancien", isFavorite = false, cachedAt = 1L, createdAt = "2026-01-01T10:00:00")
        val readBack = RoomQuizLocalDataSource(dao).getCachedQuizzes().single()
        assertEquals(null, readBack.authorName)
        assertEquals(false, readBack.isOfficial)
    }
}
