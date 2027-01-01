package org.plantaludum.mobileapp.integration.harness

import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val TAXON = "t1"

class SpeciesDetailRepliesTest {

    private fun <T> SpeciesDetailResult<T>.value(): T = (this as Result.Success).data.value

    @Test
    fun theProductionRepositoryReadsTheRepliesOfASpeciesDetail() = runBlocking {
        val replies = speciesDetailReplies(
            taxonId = TAXON,
            taxon = taxonJson(TAXON, "Rosa canina L.", canonicalName = "Rosa canina", vernacularName = "églantier", family = "Rosaceae"),
            names = vernacularNamesJson(TAXON, "fr" to listOf("Églantier", "Rosier des chiens")),
            photos = taxonPhotosJson(
                listOf(taxonPhotoJson(1, "Ana", "1969-06-01", locality = "Camargue"), taxonPhotoJson(2, "Bea", "1969-05-01")),
                total = 45,
                pending = true,
            ),
        )
        TestApp(replies).use { app ->
            val repository = app.get<SpeciesDetailRepository>()

            val taxon = repository.taxon(TAXON).value()
            assertEquals(listOf("Rosa canina L.", "Rosa canina", "églantier"), listOf(taxon.scientificName, taxon.canonicalName, taxon.vernacularName))
            assertEquals("Rosaceae", taxon.classification.family)
            assertNull(taxon.classification.order)

            val names = repository.vernacularNames(TAXON).value().single()
            assertEquals("fr", names.language)
            assertEquals(listOf("Églantier" to true, "Rosier des chiens" to false), names.names.map { it.name to it.preferred })

            assertTrue(repository.description(TAXON).value().sections.isEmpty())

            val photos = repository.photos(TAXON).value()
            assertEquals(listOf(45L, 3L), listOf(photos.totalElements, photos.totalPages.toLong()))
            assertTrue(photos.pending)
            assertEquals(listOf(taxonPhotoUrl(1), taxonPhotoUrl(2)), photos.items.map { it.imageUrl })
            assertEquals(listOf("FR" to "Camargue", null to null), photos.items.map { it.countryCode to it.locality })
        }
    }

    @Test
    fun theProductionRepositoryReadsTheNotFoundReplyAsASpeciesThatDoesNotExist() = runBlocking {
        TestApp(listOf(taxonNotFoundReply("nope"))).use { app ->
            val answer = app.get<SpeciesDetailRepository>().taxon("nope")

            assertEquals(SpeciesDetailError.NotFound, (answer as Result.Error).error)
        }
    }
}
