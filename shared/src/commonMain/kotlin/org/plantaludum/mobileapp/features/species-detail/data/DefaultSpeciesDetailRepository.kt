package org.plantaludum.mobileapp.features.`species-detail`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.plantaludum.mobileapp.core.database.species.SpeciesDetailDao
import org.plantaludum.mobileapp.core.database.species.SpeciesDetailEntity
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.languages
import org.plantaludum.mobileapp.features.`species-detail`.domain.SPECIES_PHOTOS_PAGE_SIZE
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailCachePolicy
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRead
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailResult
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhotosPage
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup

/**
 * Network first. Each read that succeeds replaces its column of the copy kept on the device; a
 * read that got no answer falls back to its column when the copy is fresh and was made in the
 * current languages of the device. Any other failure is returned as it is: a server that
 * answered is believed, also when it says that the species does not exist.
 *
 * The copy is marked with the whole list of the device languages, because a name served as a
 * fallback depends on the list and not only on its first language.
 */
class DefaultSpeciesDetailRepository(
    private val remote: SpeciesDetailRemoteDataSource,
    private val dao: SpeciesDetailDao,
    private val policy: SpeciesDetailCachePolicy,
    private val time: TimeProvider,
    private val deviceLanguage: DeviceLanguage,
) : SpeciesDetailRepository {

    // The reads of one species run together and share a row: a write reads the row, changes one
    // column and saves it, so two writes at once would lose a column.
    private val writes = Mutex()

    override suspend fun taxon(taxonId: String): SpeciesDetailResult<SpeciesTaxon> =
        read(taxonId, TAXON, opensSpecies = true) { remote.taxon(taxonId).map { it.toSpeciesTaxon() } }

    override suspend fun vernacularNames(taxonId: String): SpeciesDetailResult<List<VernacularNameGroup>> =
        read(taxonId, NAMES) { remote.vernacularNames(taxonId).map { it.toNameGroups() } }

    override suspend fun description(taxonId: String): SpeciesDetailResult<SpeciesDescription> =
        read(taxonId, DESCRIPTION) { remote.description(taxonId).map { it.toSpeciesDescription() } }

    override suspend fun photos(taxonId: String): SpeciesDetailResult<SpeciesPhotosPage> =
        read(taxonId, PHOTOS) { remote.photos(taxonId, page = 0, size = SPECIES_PHOTOS_PAGE_SIZE).map { it.toPhotosPage() } }

    override suspend fun photosPage(taxonId: String, page: Int): SpeciesDetailResult<SpeciesPhotosPage> {
        if (page <= 0) return photos(taxonId)
        return when (val answer = remote.photos(taxonId, page = page, size = SPECIES_PHOTOS_PAGE_SIZE)) {
            is Result.Success -> Result.Success(SpeciesDetailRead(answer.data.toPhotosPage()))
            is Result.Error -> answer
        }
    }

    private suspend fun <T> read(
        taxonId: String,
        column: Column<T>,
        opensSpecies: Boolean = false,
        fetch: suspend () -> Result<T, SpeciesDetailError>,
    ): SpeciesDetailResult<T> = when (val answer = fetch()) {
        is Result.Success -> {
            keep(taxonId, column, answer.data)
            Result.Success(SpeciesDetailRead(answer.data))
        }
        is Result.Error -> when (answer.error) {
            SpeciesDetailError.NoConnection, SpeciesDetailError.Timeout ->
                kept(taxonId, column, opensSpecies)?.let { Result.Success(SpeciesDetailRead(it, fromDevice = true)) } ?: answer
            SpeciesDetailError.NotFound, SpeciesDetailError.Other -> answer
        }
    }

    /** The copy is a best-effort fallback: a write that fails does not fail the read that succeeded. */
    private suspend fun <T> keep(taxonId: String, column: Column<T>, value: T) {
        try {
            val json = JSON.encodeToString(column.serializer, value)
            val now = time.nowMillis()
            val language = deviceLanguage.languages()
            writes.withLock {
                // The row holds one language and one date: the contents of another language, or too
                // old to be shown, leave it when a new content comes in.
                val current = dao.get(taxonId)?.takeIf { it.isShowable(language, now) }
                val row = current ?: SpeciesDetailEntity(taxonId = taxonId, language = language, cachedAt = now, lastAccessedAt = now)
                dao.save(column.write(row, json).copy(cachedAt = now, lastAccessedAt = now), policy.maxEntries)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "The copy of a species detail could not be written" }
        }
    }

    private suspend fun <T> kept(taxonId: String, column: Column<T>, opensSpecies: Boolean): T? = try {
        val now = time.nowMillis()
        val row = dao.get(taxonId)?.takeIf { it.isShowable(deviceLanguage.languages(), now) }
        val value = row?.let(column.read)?.let { JSON.decodeFromString(column.serializer, it) }
        if (value != null && opensSpecies) dao.touch(taxonId, now)
        value
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.w(e) { "The copy of a species detail could not be read" }
        null
    }

    private fun SpeciesDetailEntity.isShowable(language: String, now: Long): Boolean =
        this.language == language && policy.isFresh(cachedAt, now)

    /** One of the four contents of a row. */
    private class Column<T>(
        val serializer: KSerializer<T>,
        val read: (SpeciesDetailEntity) -> String?,
        val write: (SpeciesDetailEntity, String) -> SpeciesDetailEntity,
    )

    private companion object {
        // Unknown keys are ignored so that a copy written by a later version of the app is still read.
        val JSON = Json { ignoreUnknownKeys = true }

        val TAXON = Column(SpeciesTaxon.serializer(), { it.taxonJson }) { row, json -> row.copy(taxonJson = json) }
        val NAMES = Column(ListSerializer(VernacularNameGroup.serializer()), { it.namesJson }) { row, json -> row.copy(namesJson = json) }
        val DESCRIPTION = Column(SpeciesDescription.serializer(), { it.descriptionJson }) { row, json -> row.copy(descriptionJson = json) }
        val PHOTOS = Column(SpeciesPhotosPage.serializer(), { it.photosJson }) { row, json -> row.copy(photosJson = json) }
    }
}
