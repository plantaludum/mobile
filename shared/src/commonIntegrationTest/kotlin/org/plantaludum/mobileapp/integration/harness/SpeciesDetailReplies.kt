package org.plantaludum.mobileapp.integration.harness

import io.ktor.http.HttpStatusCode

internal fun taxonPath(taxonId: String): String = "/api/v1/taxons/$taxonId"

internal fun vernacularNamesPath(taxonId: String): String = "/api/v1/taxons/$taxonId/vernacular-names"

internal fun taxonDescriptionPath(taxonId: String): String = "/api/v1/taxons/$taxonId/description"

internal const val TAXON_PHOTOS_SIZE = 20

internal fun taxonPhotosPath(taxonId: String, page: Int = 0): String =
    "/api/v1/observations/taxa/$taxonId/photos?page=$page&size=$TAXON_PHOTOS_SIZE"

/** A taxon as the taxon read serves it. A null name or rank is left out of the answer. */
internal fun taxonJson(
    taxonId: String,
    scientificName: String,
    canonicalName: String? = null,
    vernacularName: String? = null,
    order: String? = null,
    family: String? = null,
    genus: String? = null,
): String {
    val ranks = listOfNotNull(order?.let { "order" to it }, family?.let { "family" to it }, genus?.let { "genus" to it })
    val names = listOfNotNull(canonicalName?.let { "canonicalName" to it }, vernacularName?.let { "vernacularName" to it })
    return """{"id":"$taxonId","scientificName":"$scientificName",""" + names.joinToString("") { (key, value) -> """"$key":"$value",""" } +
        """"classification":{${ranks.joinToString(",") { (key, value) -> """"$key":"$value"""" }}}}"""
}

/** The vernacular names of a taxon: each language with its names, the first one preferred. */
internal fun vernacularNamesJson(taxonId: String, vararg groups: Pair<String, List<String>>): String {
    val served = groups.joinToString(",") { (language, names) ->
        val list = names.mapIndexed { index, name -> """{"name":"$name","preferred":${index == 0}}""" }.joinToString(",")
        """{"language":"$language","names":[$list]}"""
    }
    return """{"taxonId":"$taxonId","groups":[$served]}"""
}

/** A description without any value, which is what the API answers for a taxon that has none. */
internal fun noDescriptionJson(taxonId: String): String = """{"taxonId":"$taxonId","filledCount":0,"verifiedCount":0,"sections":[]}"""

internal fun taxonPhotoUrl(id: Int): String = "https://example.org/taxon-photo-$id.jpg"

/** One photo of a taxon, at the address [taxonPhotoUrl]. Without a [locality] the photo has no place at all. */
internal fun taxonPhotoJson(id: Int, author: String, eventDate: String, locality: String? = null): String {
    val place = locality?.let { ""","countryCode":"FR","locality":"$it"""" }.orEmpty()
    return """{"id":$id,"image":{"url":"${taxonPhotoUrl(id)}","attributionText":"$author — CC_BY","licenseType":"CC_BY",""" +
        """"rightsHolder":"$author"},"eventDate":"$eventDate"$place}"""
}

/** The first page of the photos of a taxon. [pending] says that the API is still fetching photos. */
internal fun taxonPhotosJson(photos: List<String> = emptyList(), total: Int = photos.size, pending: Boolean = false): String =
    pageJson(photos, total, TAXON_PHOTOS_SIZE).dropLast(1) + ""","pending":$pending}"""

/**
 * The four answers that a species detail asks for when it opens: the taxon, its vernacular names,
 * its description and the first page of its photos. Without [names], [description] and [photos],
 * the species has no vernacular name, no description and no photo.
 */
internal fun speciesDetailReplies(
    taxonId: String,
    taxon: String,
    names: String = vernacularNamesJson(taxonId),
    description: String = noDescriptionJson(taxonId),
    photos: String = taxonPhotosJson(),
): List<Reply> = listOf(
    Reply(taxonPath(taxonId), taxon),
    Reply(vernacularNamesPath(taxonId), names),
    Reply(taxonDescriptionPath(taxonId), description),
    Reply(taxonPhotosPath(taxonId), photos),
)

/** The taxon read of an id that no taxon has. The species detail then asks for nothing else. */
internal fun taxonNotFoundReply(taxonId: String): Reply =
    Reply(taxonPath(taxonId), """{"code":"TAXON_NOT_FOUND","message":"No taxon has this id"}""", HttpStatusCode.NotFound)
