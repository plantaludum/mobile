package org.plantaludum.mobileapp.features.`species-detail`

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.plantaludum.api.sdk.model.ClassificationDtoOut
import org.plantaludum.api.sdk.model.SpeciesImageDtoOut
import org.plantaludum.api.sdk.model.SpeciesObservationDtoOut
import org.plantaludum.api.sdk.model.TaxonDescriptionDtoOut
import org.plantaludum.api.sdk.model.TaxonDtoOut
import org.plantaludum.api.sdk.model.TaxonPhotoPageDtoOut
import org.plantaludum.api.sdk.model.TaxonVernacularNamesDtoOut
import org.plantaludum.api.sdk.model.VernacularNameDtoOut
import org.plantaludum.api.sdk.model.VernacularNameGroupDtoOut
import org.plantaludum.mobileapp.core.database.species.SpeciesDetailDao
import org.plantaludum.mobileapp.core.database.species.SpeciesDetailEntity
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.data.DefaultSpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.data.SpeciesDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailCachePolicy
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRead
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val DAY = 24L * 60 * 60 * 1000

/** In-memory [SpeciesDetailDao]. `save` is the one of the interface, so the eviction under test is the real one. */
private class FakeSpeciesDetailDao : SpeciesDetailDao {
    val rows = mutableMapOf<String, SpeciesDetailEntity>()

    override suspend fun get(taxonId: String): SpeciesDetailEntity? {
        // A suspension point, as a real query has one: two writes at once would interleave here.
        yield()
        return rows[taxonId]
    }

    override suspend fun upsert(row: SpeciesDetailEntity) {
        yield()
        rows[row.taxonId] = row
    }

    override suspend fun touch(taxonId: String, now: Long) {
        rows[taxonId]?.let { rows[taxonId] = it.copy(lastAccessedAt = now) }
    }

    override suspend fun count(): Int = rows.size

    override suspend fun deleteLeastRecentlyOpened(count: Int) {
        rows.values.sortedWith(compareBy({ it.lastAccessedAt }, { it.taxonId })).take(count).forEach { rows.remove(it.taxonId) }
    }

    override suspend fun deleteCachedBefore(threshold: Long) {
        rows.values.filter { it.cachedAt < threshold }.forEach { rows.remove(it.taxonId) }
    }
}

/** Answers what the API would for the Coquelicot, or [failure] for the reads listed in [failing]. */
private class FakeRemote : SpeciesDetailRemoteDataSource {
    enum class Read { TAXON, NAMES, DESCRIPTION, PHOTOS }

    var failure: SpeciesDetailError? = null
    var failing: Set<Read> = Read.entries.toSet()
    var vernacularName = "coquelicot"
    var photoCount = 2
    val photoPagesAsked = mutableListOf<Int>()

    private fun <T> answer(read: Read, value: () -> T): Result<T, SpeciesDetailError> {
        val error = failure
        return if (error != null && read in failing) Result.Error(error) else Result.Success(value())
    }

    override suspend fun taxon(taxonId: String) = answer(Read.TAXON) {
        TaxonDtoOut(
            id = taxonId, scientificName = "Papaver rhoeas L.", canonicalName = "Papaver rhoeas",
            classification = ClassificationDtoOut(family = "Papaveraceae", genus = "Papaver"), vernacularName = vernacularName,
        )
    }

    override suspend fun vernacularNames(taxonId: String) = answer(Read.NAMES) {
        TaxonVernacularNamesDtoOut(taxonId, listOf(VernacularNameGroupDtoOut("fr", listOf(VernacularNameDtoOut("Coquelicot", true)))))
    }

    override suspend fun description(taxonId: String) = answer(Read.DESCRIPTION) {
        TaxonDescriptionDtoOut(taxonId = taxonId, filledCount = 0, verifiedCount = 0, sections = emptyList())
    }

    override suspend fun photos(taxonId: String, page: Int, size: Int): Result<TaxonPhotoPageDtoOut, SpeciesDetailError> {
        photoPagesAsked += page
        return answer(Read.PHOTOS) {
            TaxonPhotoPageDtoOut(
                items = (1..photoCount).map { index ->
                    SpeciesObservationDtoOut(
                        id = page * 100L + index,
                        image = SpeciesImageDtoOut("https://example.org/$page-$index.jpg", "Adrian Matala — CC_BY_NC", "CC_BY_NC"),
                        eventDate = "2026-04-12",
                    )
                },
                page = page, propertySize = size, totalElements = 45, totalPages = 3, pending = false,
            )
        }
    }
}

/**
 * The copy of a species detail kept on the device: scenarios of "Species detail kept on the
 * device", of "Copy of a species detail follows the device language" and of the neutral "Partial
 * species detail".
 */
class SpeciesDetailRepositoryTest {

    private val remote = FakeRemote()
    private val dao = FakeSpeciesDetailDao()
    private var now = 100 * DAY
    private var languages = listOf("fr-FR", "en-US")
    private val repository = DefaultSpeciesDetailRepository(remote, dao, SpeciesDetailCachePolicy(), { now }, { languages })

    private fun <T> SpeciesDetailResult<T>.read(): SpeciesDetailRead<T> = (this as Result.Success).data

    private fun <T> SpeciesDetailResult<T>.error(): SpeciesDetailError = (this as Result.Error).error

    private suspend fun openOnline(taxonId: String = COQUELICOT_ID) {
        remote.failure = null
        repository.taxon(taxonId)
        repository.vernacularNames(taxonId)
        repository.description(taxonId)
        repository.photos(taxonId)
    }

    private fun goOffline(error: SpeciesDetailError = SpeciesDetailError.NoConnection) {
        remote.failure = error
        remote.failing = FakeRemote.Read.entries.toSet()
    }

    @Test
    fun onlineEachReadComesFromTheApiAndIsKeptInItsColumn() = runTest {
        val taxon = repository.taxon(COQUELICOT_ID).read()
        assertFalse(taxon.fromDevice)
        assertEquals("Papaver rhoeas", taxon.value.canonicalName)
        assertFalse(repository.vernacularNames(COQUELICOT_ID).read().fromDevice)
        assertFalse(repository.description(COQUELICOT_ID).read().fromDevice)
        assertFalse(repository.photos(COQUELICOT_ID).read().fromDevice)

        val row = assertNotNull(dao.rows[COQUELICOT_ID])
        assertEquals("fr,en", row.language)
        assertEquals(listOf(now, now), listOf(row.cachedAt, row.lastAccessedAt))
        listOf(row.taxonJson, row.namesJson, row.descriptionJson, row.photosJson).forEach { assertNotNull(it) }
    }

    @Test
    fun offlineWithACopyOfTheDayBeforeTheDetailIsShownFromTheDeviceWithItsCredits() = runTest {
        openOnline()
        val online = repository.photos(COQUELICOT_ID).read().value
        now += DAY
        goOffline()

        val taxon = repository.taxon(COQUELICOT_ID).read()
        val names = repository.vernacularNames(COQUELICOT_ID).read()
        val description = repository.description(COQUELICOT_ID).read()
        val photos = repository.photos(COQUELICOT_ID).read()

        assertTrue(taxon.fromDevice && names.fromDevice && description.fromDevice && photos.fromDevice)
        assertEquals("coquelicot", taxon.value.vernacularName)
        assertEquals("Coquelicot", names.value.single().names.single().name)
        assertEquals(emptyList(), description.value.sections)
        assertEquals(online, photos.value)
        assertEquals(listOf("Adrian Matala — CC_BY_NC", "Adrian Matala — CC_BY_NC"), photos.value.items.map { it.attributionText })
        assertEquals(listOf("CC_BY_NC", "CC_BY_NC"), photos.value.items.map { it.licenseType })
    }

    @Test
    fun aTimeoutAlsoFallsBackToTheCopy() = runTest {
        openOnline()
        goOffline(SpeciesDetailError.Timeout)

        assertTrue(repository.taxon(COQUELICOT_ID).read().fromDevice)
        assertTrue(repository.photos(COQUELICOT_ID).read().fromDevice)
    }

    @Test
    fun offlineWithoutACopyEachReadSaysThatTheConnectionIsMissing() = runTest {
        goOffline()

        assertEquals(SpeciesDetailError.NoConnection, repository.taxon(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.vernacularNames(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.description(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.photos(COQUELICOT_ID).error())
        assertTrue(dao.rows.isEmpty())
    }

    @Test
    fun aCopyOlderThan30DaysIsNotShown() = runTest {
        openOnline()
        now += 30 * DAY
        goOffline()
        assertTrue(repository.taxon(COQUELICOT_ID).read().fromDevice, "30 days")

        now += 10 * DAY

        assertEquals(SpeciesDetailError.NoConnection, repository.taxon(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.photos(COQUELICOT_ID).error())
    }

    @Test
    fun aCopyMadeInAnotherLanguageIsTreatedAsMissing() = runTest {
        openOnline()
        languages = listOf("en-US")
        goOffline()

        assertEquals(SpeciesDetailError.NoConnection, repository.taxon(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.vernacularNames(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.description(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.NoConnection, repository.photos(COQUELICOT_ID).error())

        languages = listOf("fr-CH", "en-GB")
        assertTrue(repository.taxon(COQUELICOT_ID).read().fromDevice, "same languages, other regions")
    }

    @Test
    fun aReadInANewLanguageRemovesTheContentsOfTheOtherLanguageFromTheCopy() = runTest {
        openOnline()
        languages = listOf("en-US")
        remote.vernacularName = "common poppy"

        repository.taxon(COQUELICOT_ID)

        val row = assertNotNull(dao.rows[COQUELICOT_ID])
        assertEquals("en", row.language)
        assertNotNull(row.taxonJson)
        assertEquals(listOf<String?>(null, null, null), listOf(row.namesJson, row.descriptionJson, row.photosJson))
        goOffline()
        assertEquals("common poppy", repository.taxon(COQUELICOT_ID).read().value.vernacularName)
        assertEquals(SpeciesDetailError.NoConnection, repository.vernacularNames(COQUELICOT_ID).error())
    }

    @Test
    fun aReadAfter30DaysRemovesTheOldContentsFromTheCopy() = runTest {
        openOnline()
        now += 40 * DAY

        repository.taxon(COQUELICOT_ID)

        goOffline()
        assertTrue(repository.taxon(COQUELICOT_ID).read().fromDevice)
        assertEquals(SpeciesDetailError.NoConnection, repository.description(COQUELICOT_ID).error())
    }

    @Test
    fun theCopyIsNotUsedWhenTheServerAnswersAFailure() = runTest {
        openOnline()

        goOffline(SpeciesDetailError.Other)
        assertEquals(SpeciesDetailError.Other, repository.taxon(COQUELICOT_ID).error())
        assertEquals(SpeciesDetailError.Other, repository.photos(COQUELICOT_ID).error())

        goOffline(SpeciesDetailError.NotFound)
        assertEquals(SpeciesDetailError.NotFound, repository.taxon(COQUELICOT_ID).error())
    }

    @Test
    fun aFailureOfTheDescriptionLeavesTheTaxonTheNamesAndThePhotosRead() = runTest {
        remote.failure = SpeciesDetailError.Other
        remote.failing = setOf(FakeRemote.Read.DESCRIPTION)

        assertEquals("Papaver rhoeas L.", repository.taxon(COQUELICOT_ID).read().value.scientificName)
        assertEquals(1, repository.vernacularNames(COQUELICOT_ID).read().value.size)
        assertEquals(2, repository.photos(COQUELICOT_ID).read().value.items.size)
        assertEquals(SpeciesDetailError.Other, repository.description(COQUELICOT_ID).error())
        assertNull(dao.rows.getValue(COQUELICOT_ID).descriptionJson)
    }

    @Test
    fun aFailureOfThePhotosLeavesTheTaxonAndTheDescriptionRead() = runTest {
        remote.failure = SpeciesDetailError.NoConnection
        remote.failing = setOf(FakeRemote.Read.PHOTOS)

        assertFalse(repository.taxon(COQUELICOT_ID).read().fromDevice)
        assertFalse(repository.description(COQUELICOT_ID).read().fromDevice)
        assertEquals(SpeciesDetailError.NoConnection, repository.photos(COQUELICOT_ID).error())
    }

    @Test
    fun aPartThatFailsKeepsItsEarlierCopyForALaterOpeningWithoutNetwork() = runTest {
        openOnline()
        remote.failure = SpeciesDetailError.Other
        remote.failing = setOf(FakeRemote.Read.NAMES)
        repository.taxon(COQUELICOT_ID)
        assertEquals(SpeciesDetailError.Other, repository.vernacularNames(COQUELICOT_ID).error())

        goOffline()

        assertTrue(repository.vernacularNames(COQUELICOT_ID).read().fromDevice)
    }

    @Test
    fun aNewAnswerReplacesTheCopyOfItsRead() = runTest {
        openOnline()
        remote.vernacularName = "pavot coquelicot"
        remote.photoCount = 1
        now += DAY
        openOnline()

        goOffline()

        assertEquals("pavot coquelicot", repository.taxon(COQUELICOT_ID).read().value.vernacularName)
        assertEquals(1, repository.photos(COQUELICOT_ID).read().value.items.size)
        assertEquals(now, dao.rows.getValue(COQUELICOT_ID).cachedAt)
    }

    @Test
    fun theFourReadsMadeTogetherAreAllKept() = runTest {
        listOf(
            async { repository.taxon(COQUELICOT_ID) },
            async { repository.vernacularNames(COQUELICOT_ID) },
            async { repository.description(COQUELICOT_ID) },
            async { repository.photos(COQUELICOT_ID) },
        ).awaitAll()

        val row = dao.rows.getValue(COQUELICOT_ID)
        listOf(row.taxonJson, row.namesJson, row.descriptionJson, row.photosJson).forEach { assertNotNull(it) }
    }

    @Test
    fun onlyTheFirstPageOfThePhotosIsKept() = runTest {
        openOnline()
        val first = repository.photosPage(COQUELICOT_ID, 0).read()
        val second = repository.photosPage(COQUELICOT_ID, 1).read()
        assertFalse(first.fromDevice || second.fromDevice)
        assertEquals(listOf(101L, 102L), second.value.items.map { it.id })
        assertEquals(listOf(0, 0, 1), remote.photoPagesAsked)

        goOffline()

        assertEquals(listOf(1L, 2L), repository.photosPage(COQUELICOT_ID, 0).read().value.items.map { it.id })
        assertTrue(repository.photosPage(COQUELICOT_ID, 0).read().fromDevice)
        assertEquals(SpeciesDetailError.NoConnection, repository.photosPage(COQUELICOT_ID, 1).error())
    }

    @Test
    fun the201stSpeciesMakesTheLeastRecentlyOpenedLeave() = runTest {
        (1..200).forEach {
            now += 1
            repository.taxon("taxon-$it")
        }
        assertEquals(200, dao.rows.size)
        // Opened again without network: the copy is shown, and it is no longer the first to leave.
        now += 1
        goOffline()
        assertTrue(repository.taxon("taxon-1").read().fromDevice)
        remote.failure = null

        now += 1
        repository.taxon("taxon-201")

        assertEquals(200, dao.rows.size)
        assertNull(dao.rows["taxon-2"])
        assertNotNull(dao.rows["taxon-1"])
        assertNotNull(dao.rows["taxon-3"])
        assertNotNull(dao.rows["taxon-201"])
    }

    @Test
    fun aCopyThatCannotBeReadIsTreatedAsMissing() = runTest {
        dao.rows[COQUELICOT_ID] = SpeciesDetailEntity(COQUELICOT_ID, language = "fr,en", taxonJson = "{not json", cachedAt = now, lastAccessedAt = now)
        goOffline()

        assertEquals(SpeciesDetailError.NoConnection, repository.taxon(COQUELICOT_ID).error())
    }
}
