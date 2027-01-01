package org.plantaludum.mobileapp.features.`species-detail`

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.data.PlantaludumSpeciesDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`species-detail`.data.toNameGroups
import org.plantaludum.mobileapp.features.`species-detail`.data.toPhotosPage
import org.plantaludum.mobileapp.features.`species-detail`.data.toSpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.data.toSpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.ChosenOption
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionFieldKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNodeType
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSourceKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionValue
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesClassification
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhoto
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularName
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val TAXON_BODY = """{"id":"4C6QK","scientificName":"Papaver rhoeas L.","canonicalName":"Papaver rhoeas",
"classification":{"kingdom":"Plantae","order":"Ranunculales","family":"Papaveraceae","genus":"Papaver"},"vernacularName":"coquelicot"}"""

private const val NAMES_BODY = """{"taxonId":"4C6QK","groups":[
{"language":"fr","names":[{"name":"Coquelicot","preferred":true},{"name":"Ponceau","preferred":false}]},
{"language":"zxx","names":[{"name":"Mak polny","preferred":false}]}]}"""

private const val PHOTOS_BODY = """{"items":[
{"id":12,"image":{"url":"https://example.org/12.jpg","attributionText":"Adrian Matala — CC_BY_NC","licenseType":"CC_BY_NC","rightsHolder":"Adrian Matala"},
 "eventDate":"2026-04-12","eventTime":"10:30:00","countryCode":"FR","locality":"Provence-Alpes-Côte d'Azur","institutionCode":"iNaturalist"},
{"id":11,"image":{"url":"https://example.org/11.jpg","attributionText":"Louis Aureglia — CC_BY","licenseType":"CC_BY"},"eventDate":"2026-04-10"}],
"page":0,"size":20,"totalElements":2,"totalPages":1,"pending":true}"""

private const val LOOK_ALIKES = "not-confuse.confusion-threat.yes"

private const val DESCRIPTION_BODY = """{"taxonId":"4C6QK","filledCount":242,"verifiedCount":185,"schemaVersion":"abc","sections":[
{"path":"morphology","key":"morphology","type":"GROUP","label":"Description morphologique","children":[
 {"path":"morphology.outlook.maximal-height","key":"maximal-height","type":"FIELD","kind":"RANGE","unit":"cm","label":"Hauteur maximale",
  "value":{"min":0.0,"max":80.0},"sources":[{"kind":"ISBN","reference":"9782410013184"},{"kind":"PODCAST","reference":"x"}],"verified":true,"children":[]},
 {"path":"morphology.vegetative.type","key":"type","type":"FIELD","kind":"MULTIPLE_CHOICE","label":"Type de plante",
  "value":{"options":[{"key":"herbaceous","label":"herbacée","weight":0.9},{"key":"woody","weight":0.1}]},"sources":[],"verified":false,
  "children":[{"path":"morphology.vegetative.type.herbaceous","key":"herbaceous","type":"GROUP","openedBy":"herbaceous","children":[]}]},
 {"path":"morphology.future","key":"future","type":"HOLOGRAM","children":[]},
 {"path":"morphology.later","key":"later","type":"FIELD","kind":"SOUND","label":"Chant","children":[]}]},
{"path":"not-confuse","key":"not-confuse","type":"GROUP","children":[
 {"path":"$LOOK_ALIKES","key":"yes","type":"LIST","children":[
  {"path":"$LOOK_ALIKES.type0","key":"type0","type":"ITEM","children":[
   {"path":"$LOOK_ALIKES.type0.name","key":"name","type":"FIELD","kind":"TAXON_NAME","label":"Nom","value":{"name":"Papaver dubium","taxonId":"6SDQP"},"sources":[],"verified":false,"children":[]},
   {"path":"$LOOK_ALIKES.type0.description","key":"description","type":"FIELD","kind":"TEXT","label":"Différences","value":{"text":"Pétales plus pâles."},"sources":[],"verified":false,"children":[]}]},
  {"path":"$LOOK_ALIKES.type1","key":"type1","type":"ITEM","children":[
   {"path":"$LOOK_ALIKES.type1.name","key":"name","type":"FIELD","kind":"TAXON_NAME","label":"Nom","value":{"name":"Papaver argemone"},"sources":[],"verified":false,"children":[]}]}]}]}]}"""

private const val NOT_FOUND_BODY = """{"code":"TAXON_NOT_FOUND","message":"No taxon has this id"}"""

class SpeciesDetailRemoteDataSourceTest {

    private fun engine(status: HttpStatusCode, body: String = "{}") = MockEngine {
        respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    private fun source(engine: MockEngine, languages: List<String> = listOf("fr-FR", "en-US")) =
        PlantaludumSpeciesDetailRemoteDataSource(ApiClient(engine, languageTags = { languages }) { null })

    private fun <T> Result<T, SpeciesDetailError>.data(): T = (this as Result.Success).data

    private fun <T> Result<T, SpeciesDetailError>.error(): SpeciesDetailError = (this as Result.Error).error

    @Test
    fun a404WithTheTaxonNotFoundCodeIsNotFoundForEachReadOfTheTaxon() = runTest {
        val source = source(engine(HttpStatusCode.NotFound, NOT_FOUND_BODY))

        assertEquals(SpeciesDetailError.NotFound, source.taxon("nope").error())
        assertEquals(SpeciesDetailError.NotFound, source.vernacularNames("nope").error())
        assertEquals(SpeciesDetailError.NotFound, source.description("nope").error())
    }

    @Test
    fun a404WithoutTheCodeIsNotASpeciesThatDoesNotExist() = runTest {
        assertEquals(SpeciesDetailError.Other, source(engine(HttpStatusCode.NotFound)).taxon("4C6QK").error())
        assertEquals(SpeciesDetailError.Other, source(engine(HttpStatusCode.NotFound, """{"code":"NOT_FOUND"}""")).taxon("4C6QK").error())
        assertEquals(SpeciesDetailError.Other, source(engine(HttpStatusCode.NotFound, "<html>")).taxon("4C6QK").error())
    }

    @Test
    fun aRequestWithoutAnAnswerIsNoConnectionAndATimeoutIsATimeout() = runTest {
        val offline = MockEngine { throw IllegalStateException("offline") }
        val slow = MockEngine { throw HttpRequestTimeoutException("https://example.org", 30_000) }

        assertEquals(SpeciesDetailError.NoConnection, source(offline).taxon("4C6QK").error())
        assertEquals(SpeciesDetailError.NoConnection, source(offline).photos("4C6QK", 0, 20).error())
        assertEquals(SpeciesDetailError.Timeout, source(slow).description("4C6QK").error())
        assertEquals(SpeciesDetailError.Timeout, source(engine(HttpStatusCode.RequestTimeout)).vernacularNames("4C6QK").error())
    }

    @Test
    fun anAnswerOfTheServerThatIsNotTheContentIsAnotherFailure() = runTest {
        listOf(HttpStatusCode.InternalServerError, HttpStatusCode.TooManyRequests, HttpStatusCode.Unauthorized, HttpStatusCode.BadRequest).forEach {
            assertEquals(SpeciesDetailError.Other, source(engine(it)).taxon("4C6QK").error(), "$it")
        }
        assertEquals(SpeciesDetailError.Other, source(engine(HttpStatusCode.OK, """{"unexpected":true}""")).taxon("4C6QK").error())
    }

    @Test
    fun eachReadAsksItsRouteInTheLanguagesOfTheReaderWithoutAToken() = runTest {
        val engine = engine(HttpStatusCode.InternalServerError)
        val source = source(engine)

        source.taxon("4C6QK")
        source.vernacularNames("4C6QK")
        source.description("4C6QK")
        source.photos("4C6QK", page = 2, size = 20)

        assertEquals(
            listOf(
                "/api/v1/taxons/4C6QK",
                "/api/v1/taxons/4C6QK/vernacular-names",
                "/api/v1/taxons/4C6QK/description",
                "/api/v1/observations/taxa/4C6QK/photos",
            ),
            engine.requestHistory.map { it.url.encodedPath },
        )
        engine.requestHistory.forEach {
            assertEquals("fr-FR,en-US", it.headers[HttpHeaders.AcceptLanguage], it.url.encodedPath)
            assertNull(it.headers[HttpHeaders.Authorization], it.url.encodedPath)
        }
        val photos = engine.requestHistory.last().url.parameters
        assertEquals("2", photos["page"])
        assertEquals("20", photos["size"])
        assertNull(engine.requestHistory[2].url.parameters["verification"])
    }

    @Test
    fun theTaxonIsMappedWithItsCanonicalNameAndItsClassification() = runTest {
        val taxon = source(engine(HttpStatusCode.OK, TAXON_BODY)).taxon("4C6QK").data().toSpeciesTaxon()

        assertEquals(
            SpeciesTaxon(
                id = "4C6QK",
                scientificName = "Papaver rhoeas L.",
                canonicalName = "Papaver rhoeas",
                classification = SpeciesClassification(kingdom = "Plantae", order = "Ranunculales", family = "Papaveraceae", genus = "Papaver"),
                vernacularName = "coquelicot",
            ),
            taxon,
        )
    }

    @Test
    fun aTaxonServedWithoutACanonicalNameOrAVernacularNameIsMapped() = runTest {
        val body = """{"id":"X","scientificName":"Rosa L.","canonicalName":" ","classification":{}}"""

        val taxon = source(engine(HttpStatusCode.OK, body)).taxon("X").data().toSpeciesTaxon()

        assertEquals(SpeciesTaxon(id = "X", scientificName = "Rosa L.", classification = SpeciesClassification()), taxon)
    }

    @Test
    fun theVernacularNamesKeepTheOrderOfTheGroupsAndThePreferredFlag() = runTest {
        val groups = source(engine(HttpStatusCode.OK, NAMES_BODY)).vernacularNames("4C6QK").data().toNameGroups()

        assertEquals(
            listOf(
                VernacularNameGroup("fr", listOf(VernacularName("Coquelicot", preferred = true), VernacularName("Ponceau"))),
                VernacularNameGroup("zxx", listOf(VernacularName("Mak polny"))),
            ),
            groups,
        )
        assertEquals(emptyList(), source(engine(HttpStatusCode.OK, """{"taxonId":"X","groups":[]}""")).vernacularNames("X").data().toNameGroups())
    }

    @Test
    fun aPhotosPageIsMappedWithItsPendingFlagAndAPhotoWithoutAPlace() = runTest {
        val page = source(engine(HttpStatusCode.OK, PHOTOS_BODY)).photos("4C6QK", 0, 20).data().toPhotosPage()

        assertTrue(page.pending)
        assertEquals(listOf(0, 20, 1), listOf(page.page, page.size, page.totalPages))
        assertEquals(2L, page.totalElements)
        assertEquals(
            SpeciesPhoto(
                id = 12, imageUrl = "https://example.org/12.jpg", attributionText = "Adrian Matala — CC_BY_NC", licenseType = "CC_BY_NC",
                rightsHolder = "Adrian Matala", eventDate = "2026-04-12", eventTime = "10:30:00", countryCode = "FR",
                locality = "Provence-Alpes-Côte d'Azur", institutionCode = "iNaturalist",
            ),
            page.items[0],
        )
        assertEquals(
            SpeciesPhoto(id = 11, imageUrl = "https://example.org/11.jpg", attributionText = "Louis Aureglia — CC_BY", licenseType = "CC_BY", eventDate = "2026-04-10"),
            page.items[1],
        )
    }

    @Test
    fun anEmptyPhotosPageThatFetchesNothingIsMapped() = runTest {
        val body = """{"items":[],"page":0,"size":20,"totalElements":0,"totalPages":0,"pending":false}"""

        val page = source(engine(HttpStatusCode.OK, body)).photos("4C6QK", 0, 20).data().toPhotosPage()

        assertEquals(emptyList(), page.items)
        assertFalse(page.pending)
    }

    @Test
    fun theDescriptionIsMappedWithItsValuesItsSourcesAndALookAlikeWithoutAnId() = runTest {
        val description = source(engine(HttpStatusCode.OK, DESCRIPTION_BODY)).description("4C6QK").data().toSpeciesDescription()

        assertEquals(listOf(242, 185), listOf(description.filledCount, description.verifiedCount))
        val (height, type, future, later) = description.sections[0].children
        assertEquals(DescriptionNodeType.GROUP, description.sections[0].type)
        assertEquals("Description morphologique", description.sections[0].label)

        assertEquals(DescriptionFieldKind.RANGE, height.kind)
        assertEquals("cm", height.unit)
        assertEquals(DescriptionValue.Range(0.0, 80.0), height.value)
        assertTrue(height.verified)
        assertEquals(
            listOf(DescriptionSource(DescriptionSourceKind.ISBN, "9782410013184"), DescriptionSource(DescriptionSourceKind.UNKNOWN, "x")),
            height.sources,
        )

        assertEquals(
            DescriptionValue.Choice(listOf(ChosenOption("herbaceous", "herbacée", 0.9), ChosenOption("woody", null, 0.1))),
            type.value,
        )
        assertFalse(type.verified)
        assertEquals("herbaceous", type.children.single().openedBy)

        // A type and a kind that this version of the app does not know are read, not refused.
        assertEquals(DescriptionNodeType.UNKNOWN, future.type)
        assertEquals(DescriptionFieldKind.UNKNOWN, later.kind)
        assertNull(later.value)
        assertEquals(emptyList(), later.sources)

        val (inReferential, outside) = description.sections[1].children.single().children
        assertEquals(DescriptionNodeType.ITEM, inReferential.type)
        assertEquals(DescriptionValue.TaxonName("Papaver dubium", "6SDQP"), inReferential.children[0].value)
        assertEquals(DescriptionValue.Text("Pétales plus pâles."), inReferential.children[1].value)
        assertEquals(DescriptionValue.TaxonName("Papaver argemone", taxonId = null), outside.children.single().value)
    }

    @Test
    fun aSpeciesWithoutADescriptionAnswersOneWithoutSections() = runTest {
        val body = """{"taxonId":"4C6QK","filledCount":0,"verifiedCount":0,"sections":[]}"""

        val description = source(engine(HttpStatusCode.OK, body)).description("4C6QK").data().toSpeciesDescription()

        assertEquals(noDescription, description)
    }
}
