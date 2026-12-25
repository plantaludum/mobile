package org.plantaludum.mobileapp.features.credits

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.domain.Library
import org.plantaludum.mobileapp.features.credits.domain.LibraryError
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository
import org.plantaludum.mobileapp.features.credits.domain.PHOTO_SOURCES_PAGE_SIZE
import org.plantaludum.mobileapp.features.credits.domain.PhotoSource
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcePage
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcesRepository

internal const val APACHE_NAME = "Apache License 2.0"
internal const val APACHE_TEXT = "Apache License\nVersion 2.0, January 2004"

internal val ALL_TARGETS = listOf("android", "iosArm64", "iosSimulatorArm64")

/** One library as the build exports it. [licenses] are keys of the licences of [librariesJson]. */
internal fun libraryJson(
    id: String,
    name: String,
    version: String? = "1.0.0",
    licenses: List<String> = listOf("Apache-2.0"),
    targets: List<String> = ALL_TARGETS,
    website: String? = null,
): String {
    val fields = listOfNotNull(
        """"uniqueId":"$id"""",
        version?.let { """"artifactVersion":"$it"""" },
        """"name":"$name"""",
        website?.let { """"website":"$it"""" },
        """"developers":[]""",
        """"licenses":[${licenses.joinToString(",") { "\"$it\"" }}]""",
        """"targets":[${targets.joinToString(",") { "\"$it\"" }}]""",
    )
    return "{${fields.joinToString(",")}}"
}

/** A list as the build exports it, with the Apache licence and its text, and the MIT licence without its text. */
internal fun librariesJson(vararg libraries: String): String = """
    {
      "libraries": [${libraries.joinToString(",")}],
      "licenses": {
        "Apache-2.0": {"name":"$APACHE_NAME","url":"https://spdx.org/licenses/Apache-2.0.html","spdxId":"Apache-2.0","content":"Apache License\nVersion 2.0, January 2004","hash":"Apache-2.0"},
        "MIT": {"name":"MIT License","url":"https://spdx.org/licenses/MIT.html","spdxId":"MIT","hash":"MIT"}
      }
    }
""".trimIndent()

internal fun library(
    id: String,
    name: String = id,
    version: String? = "1.0.0",
    licenseName: String? = APACHE_NAME,
    licenseText: String? = APACHE_TEXT,
    website: String? = null,
) = Library(id, name, version, licenseName, licenseText, website)

internal class FakeLibraryRepository(var answer: Result<List<Library>, LibraryError> = Result.Success(emptyList())) : LibraryRepository {
    var reads = 0

    override suspend fun libraries(): Result<List<Library>, LibraryError> {
        reads++
        return answer
    }

    override suspend fun library(id: String): Result<Library, LibraryError> = when (val all = libraries()) {
        is Result.Error -> all
        is Result.Success -> all.data.firstOrNull { it.id == id }?.let { Result.Success(it) } ?: Result.Error(LibraryError.NotFound)
    }
}

internal const val INATURALIST_KEY = "50c9509d-22c7-4a22-a47d-8c48425ef4a7"
internal const val INATURALIST_URL = "https://doi.org/10.15468/ab3s5x"

internal val inaturalist = PhotoSource(INATURALIST_KEY, "iNaturalist Research-grade Observations", "iNaturalist.org", "CC_BY_NC", INATURALIST_URL)

/** A source as the server lists it before it has read its dataset. */
internal fun unreadSource(key: String) = PhotoSource(key, null, null, null, "https://www.gbif.org/dataset/$key")

internal fun numberedSources(count: Int): List<PhotoSource> =
    (1..count).map { PhotoSource("key-$it", "Source ${it.toString().padStart(3, '0')}", "Publisher", "CC_BY", "https://doi.org/10.1/$it") }

/** Serves [sources] by pages of [PHOTO_SOURCES_PAGE_SIZE]. The page of [failingPages] fails with its error. */
internal class FakePhotoSourcesRepository(var sources: List<PhotoSource> = emptyList()) : PhotoSourcesRepository {
    val failingPages = mutableMapOf<Int, DataError.Remote>()
    val askedPages = mutableListOf<Int>()

    override suspend fun page(page: Int): Result<PhotoSourcePage, DataError.Remote> {
        askedPages += page
        failingPages[page]?.let { return Result.Error(it) }
        val pages = sources.chunked(PHOTO_SOURCES_PAGE_SIZE)
        return Result.Success(PhotoSourcePage(pages.getOrElse(page) { emptyList() }, pages.size))
    }
}
