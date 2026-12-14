package org.plantaludum.mobileapp

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.gbif.sdk.occurrence.model.MediaObject
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private const val OCCURRENCE_PAGE_BODY = """{
  "endOfRecords": true,
  "count": 1,
  "results": [
    {
      "key": 4058873997,
      "kingdomKey": 6,
      "scientificName": "Papaver rhoeas L.",
      "decimalLatitude": 40.4168,
      "decimalLongitude": -3.7038,
      "media": [
        {
          "type": "StillImage",
          "format": "image/jpeg",
          "identifier": "https://example.org/papaver-rhoeas.jpg"
        }
      ]
    }
  ]
}"""

/**
 * Smoke test for the GBIF SDK wiring shared by both platforms.
 *
 * The call used to hit production and broke at every GBIF certificate rotation
 * (the iOS simulator gate rejected the chain renewed on 2026-11-29 while the
 * JVM host accepted it), so the engine is mocked: what stays under test is the
 * request the client builds and the page it parses, not the network.
 */
class SharedCommonTest {

    private fun engine(body: String) = MockEngine {
        respond(
            content = ByteReadChannel(body),
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )
    }

    @Test
    fun gbifOccurrenceTest() = runTest {
        val gbifClient = GbifClient(engine = engine(OCCURRENCE_PAGE_BODY))

        val occurrences = gbifClient.occurrence.search.searchOccurrence(
            kingdomKey = listOf(6),
            hasCoordinate = true,
            shuffle = Random.nextInt().toString(),
            limit = 20,
            mediaType = listOf(
                "StillImage"
            )
        ).body().results

        gbifClient.close()

        val page = assertNotNull(occurrences)
        assertEquals(1, page.size)
        val occurrence = page.single()
        assertEquals("Papaver rhoeas L.", occurrence.scientificName)
        assertEquals(MediaObject.Type.STILL_IMAGE, occurrence.media?.single()?.type)
    }
}
