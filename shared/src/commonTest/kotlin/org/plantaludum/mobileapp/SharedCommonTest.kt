package org.plantaludum.mobileapp

import kotlinx.coroutines.runBlocking
import org.plantaludum.gbif.sdk.GbifClient
import org.plantaludum.gbif.sdk.occurrence.model.MediaObject
import org.plantaludum.gbif.sdk.occurrence.model.MediaType
import kotlin.random.Random
import kotlin.test.Test

class SharedCommonTest {

    @Test
    fun gbifOccurrenceTest() = runBlocking {
        val gbifClient = GbifClient() // production; GbifClient(baseUrl = GbifClient.UAT_BASE_URL) for UAT

        val occurrences = gbifClient.occurrence.search.searchOccurrence(
            kingdomKey = listOf(6),
            hasCoordinate = true,
            shuffle = Random.nextInt().toString(),
            limit = 20,
            mediaType = listOf(
                MediaType(
                    type = MediaObject.Type.STILL_IMAGE.value
                )
            )
        ).body().results

        println(occurrences)

        gbifClient.close()
    }
}